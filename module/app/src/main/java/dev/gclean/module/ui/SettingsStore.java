package dev.gclean.module.ui;

import android.content.Context;

import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

/**
 * 模块 App 侧的框架服务连接（libxposed service）。
 *
 * <p>旧版这里还有一整套「开关读写 API」（readSwitches/writeSwitch/readHiddenTabs…），
 * 那是「模块 App 直接写 remote file」时代的遗骸；现在配置真源是
 * 宿主内面板 → 宿主 {@code shared_prefs/gclean_conf.xml}（{@code HostConfig}），
 * 模块 App 只读注入侧推送的状态快照（{@code StatusStore}）。
 * 旧 API 已删（审计 D4），防止出现第二套配置口径。
 *
 * @author HarrySuta (GitHub: ilhmtfmlt2)
 */
public final class SettingsStore {

    private static volatile XposedService sService;
    private static volatile boolean sInited;

    private SettingsStore() {
    }

    public static void init(Context ctx) {
        if (sInited) {
            return;
        }
        sInited = true;
        XposedServiceHelper.registerListener(new XposedServiceHelper.OnServiceListener() {
            @Override
            public void onServiceBind(XposedService service) {
                sService = service;
            }

            @Override
            public void onServiceDied(XposedService service) {
                if (sService == service) {
                    sService = null;
                }
            }
        });
    }

    public static boolean connected() {
        return sService != null;
    }

    /** 框架服务句柄（remote prefs 通道用；null = 框架未连接）。 */
    public static XposedService service() {
        return sService;
    }

    public static String frameworkInfo() {
        XposedService s = sService;
        if (s == null) {
            return "未连接";
        }
        try {
            return s.getFrameworkName() + " " + s.getFrameworkVersion();
        } catch (Throwable t) {
            return "未知";
        }
    }
}
