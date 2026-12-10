package dev.gclean.module;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 接收注入侧推送的状态快照（显式广播，仅本模块 App 的组件能收到）。
 *
 * <p>为什么不用 ContentProvider：Android 11+ 包可见性会让宿主进程调用
 * 模块 App 的 provider 时报 {@code Unknown authority}；remote prefs 注入侧只读。
 * 显式广播是唯一不需要额外权限的双向可用通道：注入侧 sendBroadcast(显式组件)，
 * 本接收器落 {@link StatusStore}。
 *
 * <p>数据非敏感（功能挂载状态），额外带一个固定 token 做最低限度的来源校验。
 *
 * @author HarrySuta (GitHub: HarrySuta)
 */
public class StatusReceiver extends BroadcastReceiver {

    public static final String ACTION = "dev.gclean.STATUS_PUSH";
    public static final String EXTRA_PKG = "pkg";
    public static final String EXTRA_BLOB = "blob";
    public static final String EXTRA_TOKEN = "token";
    /** 最低来源校验：与注入侧写死的值一致。 */
    public static final String TOKEN = "gclean-v1";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            if (intent == null || !ACTION.equals(intent.getAction())) {
                return;
            }
            if (!TOKEN.equals(intent.getStringExtra(EXTRA_TOKEN))) {
                return;
            }
            String pkg = intent.getStringExtra(EXTRA_PKG);
            String blob = intent.getStringExtra(EXTRA_BLOB);
            if (pkg == null || blob == null || !Constants.TARGET_PACKAGES.contains(pkg)) {
                return;
            }
            StatusStore.save(context, pkg, blob);
            // 落盘后通知 UI 重组：主页/设置页立刻读到新快照
            dev.gclean.module.ui.SettingsStore.notifyStateChanged();
        } catch (Throwable ignored) {
            // 状态接收失败不影响任何功能
        }
    }
}
