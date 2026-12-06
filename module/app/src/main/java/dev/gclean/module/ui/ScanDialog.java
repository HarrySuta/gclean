package dev.gclean.module.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import dev.gclean.module.Constants;
import dev.gclean.module.HookRegistry;
import dev.gclean.module.StatusStore;

/**
 * 扫描诊断弹窗：双宿主分段、逐 capKey 三档（已命中 / 已挂载 / 未适配+原因）。
 *
 * <p>数据只读注入侧台账（{@link StatusStore}），模块 App 不扫宿主 dex。
 * 已连接宿主整段展开；未连接宿主只给「原因 + 排查项」。
 *
 * @author HarrySuta (GitHub: HarrySuta)
 */
public final class ScanDialog {

    private ScanDialog() {
    }

    /** 一个宿主的展示状态。 */
    private static final class HostView {
        String label;
        String pkg;
        boolean installed;
        String version = "";
        int code;
        StatusStore.Host snap;
        boolean connected;
        String reason = "";
        int mounted;
        int hit;
        int skipped;
    }

    /** 弹诊断：focusPkg 非空时只显示该宿主（点哪行看哪行），null 显示全部。 */
    public static void show(Activity a, String focusPkg) {
        UiKit.Palette p = UiKit.palette(a);
        Dialog dialog = new Dialog(a);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(UiKit.round(p.card, UiKit.dp(a, 18)));
        root.setPadding(UiKit.dp(a, 18), UiKit.dp(a, 16), UiKit.dp(a, 18), UiKit.dp(a, 14));

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = UiKit.text(a, "扫描诊断", 17, p.title, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);
        TextView close = UiKit.text(a, "×", 24, p.sub, false);
        close.setPadding(UiKit.dp(a, 8), 0, UiKit.dp(a, 8), 0);
        close.setOnClickListener(v -> dialog.dismiss());
        head.addView(close);
        root.addView(head);

        TextView sub = UiKit.text(a,
                "数据来自注入侧台账；宿主每次启动时同步。未适配项会写明卡在哪。",
                11, p.sub, false);
        sub.setPadding(0, UiKit.dp(a, 6), 0, UiKit.dp(a, 10));
        root.addView(sub);

        ScrollView scroll = new ScrollView(a);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(a, 460)));

        List<HostView> hosts = new ArrayList<>();
        if (focusPkg == null || Constants.PKG_HONGGUO.equals(focusPkg)) {
            hosts.add(loadHost(a, Constants.PKG_HONGGUO, "红果短剧"));
        }
        if (focusPkg == null || Constants.PKG_MANJU.equals(focusPkg)) {
            hosts.add(loadHost(a, Constants.PKG_MANJU, "红果漫剧"));
        }

        boolean first = true;
        for (HostView h : hosts) {
            if (!first) {
                LinearLayout wrap = new LinearLayout(a);
                wrap.setPadding(0, UiKit.dp(a, 10), 0, UiKit.dp(a, 10));
                wrap.addView(UiKit.divider(a, p.line));
                list.addView(wrap);
            }
            first = false;
            addHostSection(a, p, list, h);
        }

        LinearLayout foot = new LinearLayout(a);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, UiKit.dp(a, 10), 0, 0);
        TextView done = UiKit.chip(a, "关闭", p.accent, p.chipText, 13);
        done.setPadding(UiKit.dp(a, 22), UiKit.dp(a, 8), UiKit.dp(a, 22), UiKit.dp(a, 8));
        done.setOnClickListener(v -> dialog.dismiss());
        foot.addView(done);
        root.addView(foot);

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.92);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    /** 读一个宿主的当前状态（安装信息 + 注入快照 + 兼容性）。 */
    private static HostView loadHost(Activity a, String pkg, String label) {
        HostView h = new HostView();
        h.label = label;
        h.pkg = pkg;
        try {
            PackageInfo info = a.getPackageManager().getPackageInfo(pkg, 0);
            h.installed = true;
            h.version = info.versionName != null ? info.versionName : "";
            h.code = (int) info.getLongVersionCode();
        } catch (Throwable t) {
            h.installed = false;
        }
        h.snap = StatusStore.get(a, pkg);
        Boolean inScope = SettingsStore.scopeContains(pkg);
        if (!h.installed) {
            h.reason = "宿主未安装";
        } else if (inScope == null) {
            h.reason = "框架未激活";
        } else if (!inScope) {
            h.reason = "作用域未勾选（在 LSPosed/Vector 中勾选后强停宿主）";
            h.snap = null;
        } else if (h.snap == null || h.snap.keys.isEmpty()) {
            h.reason = "进程未注入（需强停重开）";
        } else if (h.snap.code != h.code || !h.version.equals(h.snap.version)) {
            h.reason = "宿主已更新，进程未注入（需强停重开）";
        } else if (!StatusStore.inCompat(pkg, h.version)) {
            h.reason = "版本超出适配表（静默跳过）";
        } else {
            h.connected = true;
        }
        if (h.snap != null) {
            for (String[] v : h.snap.keys.values()) {
                if (HookRegistry.SKIP.equals(v[0])) {
                    h.skipped++;
                } else {
                    h.mounted++;
                    if (HookRegistry.HIT.equals(v[0])) {
                        h.hit++;
                    }
                }
            }
        }
        return h;
    }

    private static void addHostSection(Activity a, UiKit.Palette p,
                                       LinearLayout list, HostView h) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(UiKit.round(p.bg, UiKit.dp(a, 12)));
        card.setPadding(UiKit.dp(a, 12), UiKit.dp(a, 10), UiKit.dp(a, 12), UiKit.dp(a, 10));
        list.addView(card);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = UiKit.text(a, h.label, 15, p.title, true);
        name.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(name);
        String chipText = h.connected ? ("已适配 · " + h.version)
                : (h.installed ? "未适配" : "未安装");
        head.addView(UiKit.chip(a, chipText,
                h.connected ? p.okBg : p.warnBg, h.connected ? p.accent : p.warn, 11));
        card.addView(head);

        TextView pkgLine = UiKit.text(a, h.pkg, 10, p.sub, false);
        pkgLine.setPadding(0, UiKit.dp(a, 3), 0, 0);
        card.addView(pkgLine);

        if (!h.connected) {
            TextView why = UiKit.text(a, "未适配 · " + h.reason, 12, p.warn, false);
            why.setPadding(0, UiKit.dp(a, 10), 0, UiKit.dp(a, 4));
            card.addView(why);
            String[] checks = {
                    "① 打开 LSPosed / Vector，确认模块已启用",
                    "② 强停宿主 App 后重新打开（作用域由 scope.list 静态决定，管理器里勾选不生效）",
                    "③ 宿主要打开过一次设置页，入口才会出现",
                    "④ 仍不行则「管理 → 适配日志」复制诊断信息（本地生成，不上传）",
            };
            for (String c : checks) {
                TextView t = UiKit.text(a, c, 11, p.sub, false);
                t.setPadding(0, UiKit.dp(a, 2), 0, 0);
                card.addView(t);
            }
            return;
        }

        String judge = h.label + "：已适配 · 已挂载 " + h.mounted + " 项"
                + " · 已命中 " + h.hit + " 项 · 未适配 " + h.skipped + " 项"
                + (h.snap != null ? " · 注入于 " + fmtTime(h.snap.time) : "");
        TextView j = UiKit.text(a, judge, 12, p.title, false);
        j.setPadding(0, UiKit.dp(a, 8), 0, UiKit.dp(a, 6));
        card.addView(j);

        List<String[]> rows = new ArrayList<>();
        for (String key : Constants.ALL_CAP_KEYS) {
            String[] v = h.snap.keys.get(key);
            if (v == null) {
                continue;
            }
            rows.add(new String[]{key, v[0], v.length > 1 ? v[1] : "",
                    v.length > 2 ? v[2] : "0"});
        }
        rows.sort((x, y) -> rank(x[1]) - rank(y[1]));
        for (String[] r : rows) {
            addItemRow(a, p, card, h, r[0], r[1], r[2], r[3]);
        }

        TextView foot = UiKit.text(a, "上次注入 "
                + fmtTime(h.snap.time) + " · " + h.snap.framework, 10, p.sub, false);
        foot.setPadding(0, UiKit.dp(a, 8), 0, 0);
        card.addView(foot);
    }

    private static int rank(String state) {
        if (HookRegistry.SKIP.equals(state)) {
            return 0;
        }
        if (HookRegistry.MOUNTED.equals(state)) {
            return 1;
        }
        return 2;
    }

    private static void addItemRow(Activity a, UiKit.Palette p, LinearLayout card,
                                   HostView h, String key, String state,
                                   String reason, String hits) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiKit.dp(a, 6), 0, UiKit.dp(a, 6));

        LinearLayout texts = new LinearLayout(a);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        boolean skipped = HookRegistry.SKIP.equals(state);
        TextView t = UiKit.text(a, Constants.labelOf(key), 12, skipped ? p.warn : p.title, false);
        texts.addView(t);
        String note = noteOf(h, key, state, reason, hits);
        if (!note.isEmpty()) {
            TextView d = UiKit.text(a, note, 10, skipped ? p.warn : p.sub, false);
            d.setPadding(0, UiKit.dp(a, 2), 0, 0);
            texts.addView(d);
        }
        row.addView(texts);

        String label = skipped ? "未适配"
                : (HookRegistry.HIT.equals(state) ? "已适配" : "已接入");
        row.addView(UiKit.chip(a, label,
                skipped ? p.warnBg : p.okBg, skipped ? p.warn : p.accent, 10));
        card.addView(row);
    }

    /** 每行的补充说明：未适配原因 / 已知假值标注 / 命中次数。 */
    private static String noteOf(HostView h, String key, String state,
                                 String reason, String hits) {
        if (HookRegistry.SKIP.equals(state)) {
            return reason == null || reason.isEmpty() ? "目标类/方法未匹配" : reason;
        }
        if (Constants.CAP_REFRESH.equals(key)) {
            return "无条件显示，未做检测";
        }
        if (Constants.CAP_PURIFY_MAIN_FLOAT.equals(key) && Constants.PKG_MANJU.equals(h.pkg)) {
            return "兜底值，非探测结果（WindowManager 兜底层）";
        }

        int n;
        try {
            n = Integer.parseInt(hits);
        } catch (Throwable t) {
            n = 0;
        }
        return n > 0 ? ("运行期命中 " + n + " 次") : "行为待触发";
    }

    private static String fmtTime(long t) {
        try {
            return new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(new Date(t));
        } catch (Throwable e) {
            return "?";
        }
    }
}
