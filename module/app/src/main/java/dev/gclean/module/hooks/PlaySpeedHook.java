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

    private PlaySpeedHook() {
    }

    public static int install(XposedInterface xposed, ClassLoader cl) {
        Class<?> cls = HookUtil.load(cl, CLS_PARAMS);
        if (cls == null) {
            GcleanLog.d("播放调优: 无 PlaybackParams，倍速跳过");
            return 0;
        }
        Method setSpeed = HookUtil.methodOf(cls, "setSpeed", "float");
        if (setSpeed == null) {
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
                        if (!sLogged) {
                            sLogged = true;
                            GcleanLog.i("播放调优: 倍速 " + v + " -> " + TARGET);
                        }
                        return chain.proceed(new Object[]{TARGET});
                    });
            GcleanLog.i("播放调优: 倍速 hook 已装（PlaybackParams.setSpeed）");
            return 1;
        } catch (Throwable t) {
            GcleanLog.d("播放调优: 倍速 hook 失败 " + t);
            return 0;
        }
    }
} 
