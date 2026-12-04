package dev.gclean.module.hooks;

import java.lang.reflect.Method;

import dev.gclean.module.GcleanLog;
import dev.gclean.module.HookPrefs;
import io.github.libxposed.api.XposedInterface;

/**
 * 解锁 1080P 画质：hook 字节公开 SDK 的档位列表，追加最高档。
 *
 * <p>{@code com.ss.ttvideoengine.model.VideoModel#getSupportResolutions()} 返回宿主
 * 支持的档位。proceed 后把 {@code Resolution.ExtremelyHigh}（1080p）追加进去，
 * 画质列表里就会出现 1080P。枚举值经反编译漫剧 7.4.7.32 确认
 * （{@code ExtremelyHigh("1080p", "original")}）。类名是公开 SDK，不混淆。
 *
 * <p>开关 {@code play.quality}，默认开启。
 *
 * @author HarrySuta (GitHub: ilhmtfmlt2)
 */
public final class PlayQualityHook {

    private static final String CLS_MODEL = "com.ss.ttvideoengine.model.VideoModel";
    private static final String QUALITY_NAME = "ExtremelyHigh";

    private static volatile boolean sLogged;

    private PlayQualityHook() {
    }

    public static int install(XposedInterface xposed, ClassLoader cl) {
        Class<?> model = HookUtil.load(cl, CLS_MODEL);
        if (model == null) {
            GcleanLog.d("播放调优: 无 VideoModel，跳过画质");
            return 0;
        }
        Method m = HookUtil.methodOf(model, "getSupportResolutions");
        if (m == null) {
            GcleanLog.d("播放调优: VideoModel 没有 getSupportResolutions");
            return 0;
        }
        try {
            xposed.deoptimize(m);
        } catch (Throwable ignored) {
        }
        try {
            xposed.hook(m)
                    .setId("playtuning.quality")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object r = chain.proceed();
                        if (!HookPrefs.isOn("play.quality") || !(r instanceof Object[])) {
                            return r;
                        }
                        Object[] arr = (Object[]) r;
                        for (Object o : arr) {
                            if (o != null && QUALITY_NAME.equals(((Enum<?>) o).name())) {
                                return r;
                            }
                        }
                        if (arr.length == 0 || arr[0] == null) {
                            return r;
                        }
                        Class<?> resEnum = arr[0].getClass();
                        if (!resEnum.isEnum()) {
                            return r;
                        }
                        Object target = null;
                        for (Object c : resEnum.getEnumConstants()) {
                            if (QUALITY_NAME.equals(((Enum<?>) c).name())) {
                                target = c;
                                break;
                            }
                        }
                        if (target == null) {
                            return r;
                        }
                        Object[] out = new Object[arr.length + 1];
                        System.arraycopy(arr, 0, out, 0, arr.length);
                        out[arr.length] = target;
                        if (!sLogged) {
                            sLogged = true;
                            GcleanLog.i("播放调优: 画质列表已追加 1080P");
                        }
                        return out;
                    });
            GcleanLog.i("播放调优: 画质解锁 hook 已安装");
            return 1;
        } catch (Throwable t) {
            GcleanLog.d("播放调优: 画质 hook 失败 " + t);
            return 0;
        }
    }
}  
