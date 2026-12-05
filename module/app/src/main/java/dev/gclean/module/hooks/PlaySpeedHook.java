package dev.gclean.module.hooks;

import java.lang.reflect.Method;

import dev.gclean.module.GcleanLog;
import dev.gclean.module.HookPrefs;
import io.github.libxposed.api.XposedInterface;

/**
 * 默认倍速。
 *
 * <p>挂点来自 readguo v2.45 的实测结论：{@code com.ss.ttm.player.PlaybackParams#setSpeed(float)}
 * 是**唯一**的写速出口——起播时宿主写 1.0，弹层选速也走它。比之前扫
 * {@code ClassLoader.loadClass} 安全得多（那个把类加载拖垮，导致长按面板失效）。
 *
 * <h3>只改写 1.0 的理由</h3>
 * 宿主除「用户选速」外还有一条**长按临时倍速**通路（硬编码 2.0），走的也是这个方法。
 * readguo 用调用栈区分来源，这里用更简单的判据：**只把 1.0 改成目标倍速**。
 * <ul>
 *   <li>起播写 1.0 → 改成 1.5 ✓</li>
 *   <li>长按临时 2.0 → 不是 1.0，原样放行 ✓（长按提速正常）</li>
 *   <li>用户手动选 1.25/2.0 → 不是 1.0，原样放行 ✓</li>
 * </ul>
 * 唯一副作用：用户手动选回 1.0 会被改成 1.5——关掉开关即可，可接受。
 *
 * <p>开关 {@code play.speed}，默认开启。
 *
 * @author HarrySuta (GitHub: ilhmtfmlt2)
 */
public final class PlaySpeedHook {

    private static final String CLS_PARAMS = "com.ss.ttm.player.PlaybackParams";
    /** 目标倍速。 */
    private static final float TARGET = 1.5f;
    /** 起播时宿主写的原始值。 */
    private static final float ORIGINAL = 1.0f;

    private static volatile boolean sLogged;
    private static volatile boolean sApplied;
    private static volatile int N;

    /** 从调用栈里挑出最近的非系统帧，用于确认「谁在设倍速」。 */
    private static String caller() {
        try {
            for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
                String cn = e.getClassName();
                if (cn.startsWith("java.")
                        || cn.startsWith("android.")
                        || cn.startsWith("de.robv")
                        || cn.startsWith("io.github.libxposed")
                        || cn.startsWith("dev.gclean")
                        || cn.startsWith("com.ss.ttm.player.PlaybackParams")) {
                    continue;
                }
                return cn + "." + e.getMethodName() + ":" + e.getLineNumber();
            }
        } catch (Throwable ignored) {
            // 诊断失败无所谓
        }
        return "?";
    }

    private PlaySpeedHook() {
    }

    public static int install(XposedInterface xposed, ClassLoader cl) {
        Class<?> cls = HookUtil.load(cl, CLS_PARAMS);
        if (cls == null) {
            dev.gclean.module.HookRegistry.skip(dev.gclean.module.Constants.CAP_PLAY_SPEED,
                    "PlaybackParams 类不存在");
            GcleanLog.d("播放调优: 无 PlaybackParams，倍速跳过");
            return 0;
        }
        Method setSpeed = HookUtil.methodOf(cls, "setSpeed", "float");
        if (setSpeed == null) {
            dev.gclean.module.HookRegistry.skip(dev.gclean.module.Constants.CAP_PLAY_SPEED,
                    "setSpeed(float) 不存在");
            GcleanLog.d("播放调优: PlaybackParams 没有 setSpeed(float)");
            return 0;
        }
        try {
            xposed.deoptimize(setSpeed);
        } catch (Throwable ignored) {
        }
        try {
            xposed.hook(setSpeed)
                    .setId("playtuning.speed")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object arg = chain.getArg(0);
                        if (!HookPrefs.isOn("play.speed") || !(arg instanceof Float)) {
                            return chain.proceed();
                        }
                        float v = (Float) arg;
                        // 无条件替换（readguo v2.45 的做法）：宿主起播写 1.0、恢复记忆值、
                        // 甚至 setted 之后再覆盖一次，都会经过这里。只改 1.0 不够——
                        // 实测宿主会在我们改完之后再写一次，把值抹回去。
                        //
                        // 代价：长按画面的临时倍速（宿主硬编码 2.0）也会被拉成目标值。
                        // 用户更在意「默认倍速」，这个取舍先接受。
                        if (Math.abs(v - TARGET) < 0.001f) {
                            return chain.proceed();   // 已经是目标值，不用改
                        }
                        dev.gclean.module.HookRegistry.hit(dev.gclean.module.Constants.CAP_PLAY_SPEED);
                        if (!sLogged) {
                            sLogged = true;
                            GcleanLog.i("播放调优: 倍速 " + v + " -> " + TARGET);
                        }
                        // 诊断：每次调用都记来源，确认主播放器是否走这条路
                        N++;
                        if (N <= 8) {
                            GcleanLog.i("播放调优: setSpeed(" + v + ") #" + N
                                    + " from " + caller());
                        }
                        return chain.proceed(new Object[]{TARGET});
                    });
            GcleanLog.i("播放调优: 倍速 hook 已装（PlaybackParams.setSpeed）");
            // 第二层：把参数**应用给引擎**的那一刻再改一次。
            //
            // 实测宿主 create PlaybackParams → setSpeed(1.0) → setPlaybackParams(...)
            // 这条链上 setSpeed 只调了 1 次（我们改成了 1.5），但实际播放仍是 1.0——
            // 说明真正生效的是 setPlaybackParams 传进引擎的那个对象（可能是另一个实例）。
            // 所以在应用入口再反射改一次，保证送到引擎的一定是目标值。
            int n = 1;
            n += hookApplyParams(xposed, cl, "com.ss.ttvideoengine.TTVideoEngineImpl");
            n += hookApplyParams(xposed, cl, "com.ss.ttvideoengine.TTVideoEngine");
            // 第三层：起播后延迟重应用。引擎可能在 start 时把参数重置回默认值，
            // 起播后再贴一次能覆盖这种时序。
            n += hookPlayReapply(xposed, cl, "com.ss.ttvideoengine.TTVideoEngine");
            n += hookPlayReapply(xposed, cl, "com.ss.ttvideoengine.TTVideoEngineImpl");
            dev.gclean.module.HookRegistry.mounted(dev.gclean.module.Constants.CAP_PLAY_SPEED);
            GcleanLog.i("播放调优: 倍速 arm " + n + " 处（setSpeed + setPlaybackParams + 起播重贴）");
            return n;
        } catch (Throwable t) {
            GcleanLog.d("播放调优: 倍速 hook 失败 " + t);
            return 0;
        }
    }

    /** 记住最后一次被应用的参数对象与引擎实例，供起播后重贴。 */
    private static volatile Object sLastParams;
    private static volatile Object sLastEngine;
    private static volatile boolean sReapplied;

    /** 起播后延迟 800ms 再贴一次倍速（覆盖引擎 start 时重置参数的时序）。 */
    private static int hookPlayReapply(XposedInterface xposed, ClassLoader cl, String className) {
        Class<?> cls = HookUtil.load(cl, className);
        if (cls == null) {
            return 0;
        }
        int n = 0;
        for (String method : new String[]{"play", "start"}) {
            Method m = HookUtil.methodOf(cls, method);
            if (m == null) {
                continue;
            }
            try {
                xposed.deoptimize(m);
            } catch (Throwable ignored) {
            }
            try {
                xposed.hook(m)
                        .setId("playtuning.reapply." + className.substring(className.lastIndexOf('.') + 1) + "." + method)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept(chain -> {
                            Object r = chain.proceed();
                            if (!HookPrefs.isOn("play.speed")) {
                                return r;
                            }
                            final Object engine = chain.getThisObject();
                            final Object params = sLastParams;
                            if (engine != null && params != null) {
                                new android.os.Handler(android.os.Looper.getMainLooper())
                                        .postDelayed(() -> reapply(engine, params), 800L);
                            }
                            return r;
                        });
                n++;
            } catch (Throwable t) {
                GcleanLog.d("播放调优: 重贴 hook 失败 " + t);
            }
        }
        return n;
    }

    private static void reapply(Object engine, Object params) {
        try {
            Method ss = params.getClass().getMethod("setSpeed", float.class);
            ss.invoke(params, TARGET);
            Method apply = HookUtil.methodOf(engine.getClass(), "setPlaybackParams",
                    "com.ss.ttm.player.PlaybackParams");
            if (apply != null) {
                apply.invoke(engine, params);
                if (!sReapplied) {
                    sReapplied = true;
                    GcleanLog.i("播放调优: 起播后重贴倍速 " + TARGET);
                }
            }
        } catch (Throwable ignored) {
            // 重贴失败不影响播放
        }
    }

    /**
     * 在 {@code setPlaybackParams(PlaybackParams)} 应用前，把参数里的倍速改掉。
     *
     * <p>宿主可能自己 new 一个参数对象、setSpeed 之后传进来；也可能复用缓存对象。
     * 在「应用」这一层改，不管上游怎么造对象都能兜住。
     */
    private static int hookApplyParams(XposedInterface xposed, ClassLoader cl, String className) {
        Class<?> cls = HookUtil.load(cl, className);
        if (cls == null) {
            return 0;
        }
        Method m = HookUtil.methodOf(cls, "setPlaybackParams",
                "com.ss.ttm.player.PlaybackParams");
        if (m == null) {
            return 0;
        }
        try {
            xposed.deoptimize(m);
        } catch (Throwable ignored) {
        }
        try {
            xposed.hook(m)
                    .setId("playtuning.applyParams." + className.substring(className.lastIndexOf('.') + 1))
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object p = chain.getArg(0);
                        if (HookPrefs.isOn("play.speed") && p != null) {
                            // 记下最后一次应用的对象，供起播后重贴
                            sLastParams = p;
                            sLastEngine = chain.getThisObject();
                            try {
                                Method ss = p.getClass().getMethod("setSpeed", float.class);
                                ss.invoke(p, TARGET);
                                if (!sApplied) {
                                    sApplied = true;
                                    // 读回一次，确认真的是目标值（这是送到引擎的对象）
                                    String check = "?";
                                    try {
                                        Object got = p.getClass().getMethod("getSpeed").invoke(p);
                                        check = String.valueOf(got);
                                    } catch (Throwable ignored) {
                                        // 读不回就算了
                                    }
                                    GcleanLog.i("播放调优: 应用参数 " + className
                                            + " speed=" + check + "（目标 " + TARGET + "）");
                                }
                            } catch (Throwable ignored) {
                                // 反射失败就原样应用
                            }
                        }
                        return chain.proceed();
                    });
            return 1;
        } catch (Throwable t) {
            GcleanLog.d("播放调优: " + className + " setPlaybackParams hook 失败 " + t);
            return 0;
        }
    }
} 
