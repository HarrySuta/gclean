package dev.gclean.module.hooks;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import dev.gclean.module.GcleanLog;
import dev.gclean.module.HookPrefs;
import io.github.libxposed.api.XposedInterface;

/**
 * 默认倍速（mytomato v2 同款行为）：类名混淆但方法名稳定——
 * {@code setPlaySpeed(int)}（百分比制，100=1.0x）、{@code setSpeed(float)}。
 * 通过 ClassLoader.loadClass 监听宿主类加载，发现带这些方法的类就 hook，
 * 只强制播放器首次设置那一次，之后用户手动调速不再覆盖。
 *
 * <p>开关 {@code play.speed}，默认关闭（有人不爱倍速）。
 */
public final class PlaySpeedHook {

    private static final String[] SPEED_METHODS = {"setPlaySpeed", "setSpeed", "setPlaybackSpeed"};
    private static final String[] HOST_PREFIXES = {"com.dragon.read.", "com.phoenix."};

    private static final Set<String> SCANNED = ConcurrentHashMap.newKeySet();
    private static final Map<Object, Boolean> APPLIED =
            java.util.Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean sLogged;

    private PlaySpeedHook() {
    }

    public static int install(XposedInterface xposed, ClassLoader cl) {
        try {
            Method m = ClassLoader.class.getDeclaredMethod("loadClass", String.class, boolean.class);
            try {
                xposed.deoptimize(m);
            } catch (Throwable ignored) {
            }
            xposed.hook(m)
                    .setId("playtuning.loadclass")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object r = chain.proceed();
                        if (r instanceof Class) {
                            scanForSpeed((Class<?>) r, xposed);
                        }
                        return r;
                    });
            GcleanLog.i("播放调优: 倍速扫描已挂到 ClassLoader.loadClass");
            return 1;
        } catch (Throwable t) {
            GcleanLog.d("播放调优: loadClass hook 失败 " + t);
            return 0;
        }
    }

    private static void scanForSpeed(Class<?> clazz, XposedInterface xposed) {
        String name = clazz.getName();
        boolean host = false;
        for (String p : HOST_PREFIXES) {
            if (name.startsWith(p)) {
                host = true;
                break;
            }
        }
        if (!host || name.contains("ttvideoengine")) {
            return;
        }
        if (!SCANNED.add(name)) {
            return;
        }
        try {
            for (Method m : clazz.getDeclaredMethods()) {
                String mn = m.getName();
                boolean isInt = "setPlaySpeed".equals(mn) && m.getParameterCount() == 1
                        && m.getParameterTypes()[0] == int.class;
                boolean isFloat = ("setSpeed".equals(mn) || "setPlaybackSpeed".equals(mn))
                        && m.getParameterCount() == 1
                        && m.getParameterTypes()[0] == float.class;
                if (!isInt && !isFloat) {
                    continue;
                }
                final boolean intBased = isInt;
                try {
                    xposed.deoptimize(m);
                } catch (Throwable ignored) {
                }
                xposed.hook(m)
                        .setId("playtuning.speed." + mn)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept(chain -> {
                            Object self = chain.getThisObject();
                            if (!HookPrefs.isOn("play.speed")) {
                                return chain.proceed();
                            }
                            if (APPLIED.put(self, Boolean.TRUE) == null) {
                                if (intBased) {
                                    if (!sLogged) {
                                        sLogged = true;
                                        GcleanLog.i("播放调优: 默认倍速已设 1.5x（仅首次）");
                                    }
                                    return chain.proceed(new Object[]{150});
                                }
                                if (!sLogged) {
                                    sLogged = true;
                                    GcleanLog.i("播放调优: 默认倍速已设 1.5x（仅首次）");
                                }
                                return chain.proceed(new Object[]{1.5f});
                            }
                            return chain.proceed();
                        });
                GcleanLog.d("播放调优: 已 hook " + name + "#" + mn);
            }
        } catch (Throwable ignored) {
            // 扫描失败不影响宿主
        }
    }
}  
