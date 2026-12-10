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
 * @author HarrySuta (GitHub: HarrySuta)
 */
public final class SettingsStore {

    private static volatile XposedService sService;
    private static volatile boolean sInited;

    /** 状态/连接变化监听（UI 重组用）：框架绑定/断开、快照推送时各触发一次。 */
    private static final java.util.List<Runnable> sListeners =
            new java.util.concurrent.CopyOnWriteArrayList<>();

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
                notifyStateChanged();
            }

            @Override
            public void onServiceDied(XposedService service) {
                if (sService == service) {
                    sService = null;
                    notifyStateChanged();
                }
            }
        });
    }

    /** 注册状态变化回调（框架连接、状态推送）。 */
    public static void addOnStateListener(Runnable r) {
        sListeners.add(r);
    }

    public static void removeOnStateListener(Runnable r) {
        sListeners.remove(r);
    }

    /** 通知 UI 数据/连接有变（StatusReceiver 落盘后也调它）。 */
    public static void notifyStateChanged() {
        for (Runnable r : sListeners) {
            try {
                r.run();
            } catch (Throwable ignored) {
            }
        }
    }

    public static boolean connected() {
        return sService != null;
    }

    /** 框架服务句柄（remote prefs 通道用；null = 框架未连接）。 */
    public static XposedService service() {
        return sService;
    }

    /**
     * 该包当前是否在模块作用域内（libxposed service 实时查询）。
     * 这是「是否接入」的硬判据：Vector/LSPosed 里取消勾选后会立刻反映，
     * 不依赖宿主是否重启、也不看旧快照。
     *
     * @return true=在作用域；false=不在；null=框架未连接（无法判断）
     */
    public static Boolean scopeContains(String pkg) {
        XposedService s = sService;
        if (s == null) {
            return null;
        }
        try {
            java.util.List<String> scope = s.getScope();
            return scope != null && scope.contains(pkg);
        } catch (Throwable t) {
            return null;
        }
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
