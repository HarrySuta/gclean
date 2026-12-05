package dev.gclean.module.ui;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.gclean.module.Constants;
import dev.gclean.module.GcleanLog;
import dev.gclean.module.HookRegistry;
import dev.gclean.module.StatusStore;

/**
 * 模块自身的主页：**双状态卡 + 扫描诊断入口 + 兼容与缓存 + 关于/诊断**。
 *
 * <h3>这一页回答什么问题</h3>
 * <ul>
 *   <li>两个宿主各自「注入成功了吗、上次什么时候」（每行独立判定，不合并成一个总开关）</li>
 *   <li>点已连接的行 → 扫描诊断（逐 capKey 已命中 / 已挂载 / 未适配+原因）</li>
 *   <li>缓存坏了 → 重新扫描 / 清除适配缓存（缓存 key 带宿主版本号，升级自动失效）</li>
 * </ul>
 *
 * <p>所有功能开关仍在宿主内（我的 → 设置 → 净果设置）；模块这边只读展示，唯一开关是
 * 「隐藏桌面图标」（模块自己的存在方式）。
 *
 * @author HarrySuta (GitHub: ilhmtfmlt2)
 */
public class SettingsActivity extends Activity {

    /** 桌面入口别名：AGP 按 namespace 解析，实名是 dev.gclean.module.LauncherAlias。 */
    private static final String LAUNCHER_ALIAS = "dev.gclean.module.LauncherAlias";

    private UiKit.Palette mP;
    private LinearLayout mStatusCard;
    private final Map<String, TextView> mStatusLines = new LinkedHashMap<>();
    private final Map<String, TextView> mVersionLines = new LinkedHashMap<>();

    private android.os.Handler mHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mP = UiKit.palette(this);
        SettingsStore.init(this);
        mHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        setContentView(build());
        pollService(0);
        maybeShowCompatWarning();
    }

    private static boolean sCompatWarned;

    /** 首启检测（DOUX 同款）：宿主版本不在适配表 → 直接弹提示，每进程一次。 */
    private void maybeShowCompatWarning() {
        if (sCompatWarned) {
            return;
        }
        HostState bad = null;
        for (String[] hp : new String[][]{
                {Constants.PKG_HONGGUO, "红果短剧"}, {Constants.PKG_MANJU, "红果漫剧"}}) {
            HostState h = hostState(hp[0], hp[1]);
            if (h.installed && !StatusStore.inCompat(hp[0], h.version)) {
                bad = h;
                break;
            }
        }
        if (bad == null) {
            return;
        }
        final HostState warn = bad;
        sCompatWarned = true;
        new android.app.AlertDialog.Builder(this)
                .setTitle(warn.label + " 版本超出适配表")
                .setMessage(warn.label + " 当前 " + warn.version + " 不在适配表内。\n"
                        + "部分功能会静默跳过；点「查看诊断」看每一项到底挂没挂上。")
                .setPositiveButton("查看诊断", (d, w) -> ScanDialog.show(this, warn.pkg))
                .setNegativeButton("知道了", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从宿主切回来时拉一次最新快照（注入侧每次宿主启动都会推）
        StatusStore.pullFromFramework(this);
        refreshStatusCard();
    }

    @Override
    protected void onDestroy() {
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        super.onDestroy();
    }

    /** 框架服务是异步绑定的：每 250ms 试一次，连上后拉状态并停。 */
    private void pollService(int attempt) {
        if (isFinishing()) {
            return;
        }
        if (SettingsStore.connected()) {
            StatusStore.pullFromFramework(this);
            refreshStatusCard();
            return;
        }
        if (attempt < 20 && mHandler != null) {
            mHandler.postDelayed(() -> pollService(attempt + 1), 250);
        }
    }

    // ───────────────────────── 页面骨架 ─────────────────────────

    private ScrollView build() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(mP.bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UiKit.dp(this, 18), UiKit.dp(this, 24), UiKit.dp(this, 18), UiKit.dp(this, 28));
        scroll.addView(root);

        root.addView(UiKit.text(this, "净果 Gclean", 24, mP.title, true));
        TextView sub = UiKit.text(this, "两个宿主各自独立判定；点运行状态任意一行查看诊断",
                12, mP.sub, false);
        sub.setPadding(0, UiKit.dp(this, 6), 0, UiKit.dp(this, 16));
        root.addView(sub);

        mStatusCard = card("运行状态");
        root.addView(mStatusCard);
        refreshStatusCard();

        buildDiagnosisCard(root);
        buildManageCard(root);
        buildGuide(root);
        buildAbout(root);

        TextView foot = UiKit.text(this,
                "配置在宿主内修改；诊断信息本地生成，不上传。", 11, mP.sub, false);
        foot.setPadding(0, UiKit.dp(this, 14), 0, 0);
        root.addView(foot);
        return scroll;
    }

    private LinearLayout card(String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(UiKit.round(mP.card, UiKit.dp(this, 14)));
        box.setPadding(UiKit.dp(this, 16), UiKit.dp(this, 12), UiKit.dp(this, 16), UiKit.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiKit.dp(this, 12);
        box.setLayoutParams(lp);
        if (title != null) {
            TextView t = UiKit.text(this, title, 12, mP.sub, true);
            t.setPadding(0, 0, 0, UiKit.dp(this, 4));
            box.addView(t);
        }
        return box;
    }

    // ───────────────────────── 运行状态（双宿主独立两行） ─────────────────────────

    /** 一个宿主的判定结果。 */
    private static final class HostState {
        String pkg;
        String label;
        boolean installed;
        String version = "";
        int code;
        StatusStore.Host snap;
        boolean connected;
        String reason = "";
    }

    private void refreshStatusCard() {
        if (mStatusCard == null) {
            return;
        }
        mStatusCard.removeAllViews();
        TextView t = UiKit.text(this, "运行状态", 12, mP.sub, true);
        t.setPadding(0, 0, 0, UiKit.dp(this, 4));
        mStatusCard.addView(t);

        HostState a = hostState(Constants.PKG_HONGGUO, "红果短剧");
        HostState b = hostState(Constants.PKG_MANJU, "红果漫剧");
        mStatusCard.addView(hostRow(a));
        mStatusCard.addView(UiKit.divider(this, mP.line));
        mStatusCard.addView(hostRow(b));
    }

    /** 独立判定：已连接 = 当前安装版本有对应注入快照且在兼容表内。 */
    private HostState hostState(String pkg, String label) {
        HostState h = new HostState();
        h.pkg = pkg;
        h.label = label;
        try {
            PackageInfo info = getPackageManager().getPackageInfo(pkg, 0);
            h.installed = true;
            h.version = info.versionName != null ? info.versionName : "";
            h.code = (int) info.getLongVersionCode();
        } catch (Throwable ignored) {
            h.installed = false;
        }
        h.snap = StatusStore.get(this, pkg);
        if (!h.installed) {
            h.reason = "宿主未安装";
        } else if (h.snap == null || h.snap.keys.isEmpty()) {
            h.reason = SettingsStore.connected()
                    ? "进程未注入（需强停重开）" : "框架未激活";
        } else if (h.snap.code != h.code || !h.version.equals(h.snap.version)) {
            h.reason = "进程未注入（需强停重开）";
        } else if (!StatusStore.inCompat(pkg, h.version)) {
            h.reason = "版本超出适配表（静默跳过）";
        } else {
            h.connected = true;
        }
        return h;
    }

    private View hostRow(HostState h) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, UiKit.dp(this, 10), 0, UiKit.dp(this, 10));
        row.setOnClickListener(v -> ScanDialog.show(this, h.pkg));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = UiKit.text(this, h.label, 15, mP.title, true);
        name.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(name);
        TextView pkg = UiKit.text(this, h.pkg, 10, mP.sub, false);
        top.addView(pkg);
        row.addView(top);

        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, UiKit.dp(this, 6), 0, 0);

        String status;
        int color;
        if (h.connected) {
            int mounted = 0;
            for (String[] v : h.snap.keys.values()) {
                if (!HookRegistry.SKIP.equals(v[0])) {
                    mounted++;
                }
            }
            status = "已适配 · " + h.version + " · 已挂载 " + mounted + " 项（点开看明细）";
            color = mP.accent;
        } else {
            status = "未适配 · " + h.reason;
            color = mP.warn;
        }
        TextView s = UiKit.text(this, status, 12, color, false);
        s.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        line.addView(s);
        TextView arrow = UiKit.text(this, "›", 18, mP.sub, false);
        line.addView(arrow);
        row.addView(line);
        return row;
    }


    // ───────────────────────── 诊断摘要（DOUX「N 项异常 · 通过」） ─────────────────────────

    private void buildDiagnosisCard(LinearLayout root) {
        LinearLayout box = card("诊断");
        int pass = 0;
        int bad = 0;
        for (String[] hp : new String[][]{
                {Constants.PKG_HONGGUO, "红果短剧"}, {Constants.PKG_MANJU, "红果漫剧"}}) {
            HostState h = hostState(hp[0], hp[1]);
            if (!h.connected) {
                bad++;
                continue;
            }
            for (String[] v : h.snap.keys.values()) {
                if (HookRegistry.SKIP.equals(v[0])) {
                    bad++;
                } else {
                    pass++;
                }
            }
        }
        String sum;
        if (pass == 0 && bad <= 2) {
            sum = "打开宿主后同步摘要";   // 一个宿主都没同步到（DOUX 未同步态）
        } else if (bad == 0) {
            sum = pass + " 项全部就绪";
        } else {
            sum = bad + " 项异常 · 通过 " + pass;
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiKit.dp(this, 11), 0, UiKit.dp(this, 11));
        row.setOnClickListener(v -> ScanDialog.show(this, null));
        TextView k = UiKit.text(this, "诊断", 14, mP.title, false);
        k.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(k);
        TextView v = UiKit.text(this, sum + "  ›", 12, bad > 0 ? mP.warn : mP.accent, false);
        row.addView(v);
        box.addView(row);
        root.addView(box);
    }

    // ───────────────────────── 管理（DOUX 设置行：清除适配缓存 / 适配日志） ─────────────────────────

    private void buildManageCard(LinearLayout root) {
        LinearLayout box = card("管理");
        // DOUX 结构：管理项集中在「兼容性检查」二级页（page.diagnostics 七项）
        box.addView(manageRow("兼容性检查", v -> showDiagnosticsPage()));
        root.addView(box);
    }

    // ───────────────────────── 兼容性检查（DOUX page.diagnostics 七项） ─────────────────────────

    private boolean mDiagPage;

    @Override
    public void onBackPressed() {
        if (mDiagPage) {
            mDiagPage = false;
            setContentView(build());
            return;
        }
        super.onBackPressed();
    }

    private void showDiagnosticsPage() {
        mDiagPage = true;
        setContentView(buildDiagPage());
    }

    private ScrollView buildDiagPage() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(mP.bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UiKit.dp(this, 18), UiKit.dp(this, 20), UiKit.dp(this, 18), UiKit.dp(this, 28));
        scroll.addView(root);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = UiKit.text(this, "←", 20, mP.title, false);
        back.setPadding(0, UiKit.dp(this, 4), UiKit.dp(this, 10), UiKit.dp(this, 4));
        back.setOnClickListener(v -> {
            mDiagPage = false;
            setContentView(build());
        });
        bar.addView(back);
        bar.addView(UiKit.text(this, "兼容性检查", 19, mP.title, true));
        root.addView(bar);

        TextView desc = UiKit.text(this, "适配缓存、日志与排障摘要（本地生成，不上传）",
                11, mP.sub, false);
        desc.setPadding(0, UiKit.dp(this, 4), 0, UiKit.dp(this, 12));
        root.addView(desc);

        LinearLayout box = card(null);
        box.addView(diagRow("清除适配缓存", "重新前台扫描后须重启宿主", v ->
                new android.app.AlertDialog.Builder(this)
                        .setTitle("清除适配缓存")
                        .setMessage("清除当前宿主的扫描缓存，宿主下次启动时重新扫描。"
                                + "功能设置与运行故障记录不受影响；清除后需要重启宿主，模块才会重新校验。")
                        .setPositiveButton("清除", (d, w) -> {
                            boolean ok = StatusStore.requestClearCache(this);
                            toast("缓存已清除，请重启宿主后重新校验");
                            if (!ok) {
                                toast("框架未连接，重启宿主后重试");
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show()));
        box.addView(UiKit.divider(this, mP.line));
        box.addView(diagRow("本地适配缓存", "宿主私有目录 gclean_dex*.cache，按版本命名", v ->
                new android.app.AlertDialog.Builder(this)
                        .setTitle("本地适配缓存")
                        .setMessage("缓存位于宿主私有目录（gclean_dex*.cache），"
                                + "按宿主 versionName/versionCode 命名；宿主升级后自动失效。")
                        .setPositiveButton("知道了", null)
                        .show()));
        box.addView(UiKit.divider(this, mP.line));
        box.addView(diagRow("适配日志", "复制诊断摘要（含每项适配结果）", v -> {
            copyDiagnostics();
            toast("适配日志已复制");
        }));
        box.addView(UiKit.divider(this, mP.line));
        box.addView(diagRow("运行日志", "宿主 files/gclean.log（root 可读）", v -> {
            copyText("运行日志位置：/data/data/<宿主>/files/gclean.log\n"
                    + "（MIUI 吞 logcat，模块日志写文件；需 root 或文件管理器查看）");
            toast("运行日志路径已复制");
        }));
        box.addView(UiKit.divider(this, mP.line));
        box.addView(diagRow("LSPosed日志", "管理器里的模块日志（tag=Gclean）", v -> {
            copyText("LSPosed/Vector → 日志 → 搜索 tag=Gclean");
            toast("LSPosed 日志路径已复制");
        }));
        box.addView(UiKit.divider(this, mP.line));
        box.addView(diagToggle("详细调试日志",
                StatusStore.verboseEnabled(this) ? "开" : "关",
                (button, checked) -> {
                    boolean ok = StatusStore.setVerbose(this, checked);
                    toast(ok ? (checked ? "详细日志已开，重启宿主生效" : "详细日志已关，重启宿主生效")
                            : "框架未连接");
                    return ok;
                }));
        box.addView(UiKit.divider(this, mP.line));
        box.addView(diagRow("复制环境摘要", "版本 / 框架 / 设备 / 适配结果", v -> copyDiagnostics()));
        root.addView(box);
        return scroll;
    }

    private View diagRow(String title, String desc, View.OnClickListener onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, UiKit.dp(this, 9), 0, UiKit.dp(this, 9));
        row.setOnClickListener(onClick);
        row.addView(UiKit.text(this, title, 13, mP.title, false));
        TextView d = UiKit.text(this, desc, 10, mP.sub, false);
        d.setPadding(0, UiKit.dp(this, 3), 0, 0);
        row.addView(d);
        return row;
    }

    /** 带开关的行（详细调试日志）。 */
    private View diagToggle(String title, String state,
                            java.util.function.BiFunction<CompoundButton, Boolean, Boolean> apply) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiKit.dp(this, 9), 0, UiKit.dp(this, 9));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        texts.addView(UiKit.text(this, title, 13, mP.title, false));
        TextView d = UiKit.text(this, "记录扫描候选与 hook 轨迹（当前" + state + "）", 10, mP.sub, false);
        d.setPadding(0, UiKit.dp(this, 3), 0, 0);
        texts.addView(d);
        row.addView(texts);

        Switch sw = new Switch(this);
        sw.setChecked("开".equals(state));
        sw.setOnCheckedChangeListener((button, checked) -> {
            if (!apply.apply(button, checked)) {
                button.setChecked(!checked);
            }
        });
        row.addView(sw);
        return row;
    }

    private void copyText(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("gclean", text));
            }
        } catch (Throwable ignored) {
            // 剪贴板不可用
        }
    }

    private View manageRow(String label, View.OnClickListener onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiKit.dp(this, 11), 0, UiKit.dp(this, 11));
        row.setOnClickListener(onClick);
        TextView k = UiKit.text(this, label, 13, mP.title, false);
        k.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(k);
        row.addView(UiKit.text(this, "›", 16, mP.sub, false));
        return row;
    }


    // ───────────────────────── 一行指路 ─────────────────────────

    private void buildGuide(LinearLayout root) {
        LinearLayout box = card(null);
        TextView t = UiKit.text(this,
                "开关在宿主内：我的 → 设置 → 净果设置（漫剧：我的 → 右上菜单 → 设置）",
                12, mP.title, false);
        t.setPadding(0, UiKit.dp(this, 6), 0, UiKit.dp(this, 6));
        box.addView(t);
        root.addView(box);
    }


    // ───────────────────────── 关于 + 诊断 ─────────────────────────

    private void buildAbout(LinearLayout root) {
        LinearLayout box = card("关于");
        box.addView(UiKit.row(this, "模块版本", moduleVersion(), 13, 12, mP.title, mP.sub));
        box.addView(UiKit.divider(this, mP.line));
        box.addView(UiKit.row(this, "GitHub", "github.com/ilhmtfmlt2", 13, 12, mP.title, mP.sub));
        box.addView(UiKit.divider(this, mP.line));

        LinearLayout swRow = new LinearLayout(this);
        swRow.setOrientation(LinearLayout.HORIZONTAL);
        swRow.setGravity(Gravity.CENTER_VERTICAL);
        swRow.setPadding(0, UiKit.dp(this, 10), 0, UiKit.dp(this, 10));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        texts.addView(UiKit.text(this, "隐藏桌面图标", 13, mP.title, false));
        TextView d = UiKit.text(this, "隐藏后仍可从 LSPosed / Vector 的模块列表进入",
                10, mP.sub, false);
        d.setPadding(0, UiKit.dp(this, 3), 0, 0);
        texts.addView(d);
        swRow.addView(texts);

        boolean hidden = !isLauncherEnabled();
        Switch sw = new Switch(this);
        sw.setChecked(hidden);
        sw.setOnCheckedChangeListener((button, checked) -> {
            if (setLauncherVisible(!checked)) {
                toast(checked ? "已隐藏桌面图标" : "已恢复桌面图标");
            } else {
                button.setChecked(!checked);
                toast("切换失败");
            }
        });
        swRow.addView(sw);
        box.addView(swRow);
        root.addView(box);

        TextView copy = UiKit.text(this, "复制诊断信息", 14, mP.chipText, true);
        copy.setGravity(Gravity.CENTER);
        copy.setPadding(0, UiKit.dp(this, 13), 0, UiKit.dp(this, 13));
        copy.setBackground(UiKit.round(mP.accent, UiKit.dp(this, 12)));
        copy.setOnClickListener(v -> copyDiagnostics());
    }

    private String moduleVersion() {
        try {
            return dev.gclean.module.BuildConfig.VERSION_NAME;
        } catch (Throwable t) {
            return "未知";
        }
    }


    // ───────────────────────── 诊断信息（与扫描弹窗同源） ─────────────────────────

    private void copyDiagnostics() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("gclean-diag", diagText()));
            }
            toast("诊断信息已复制（排障快照，不是功能状态）");
        } catch (Throwable t) {
            toast("复制失败");
        }
    }

    private String diagText() {
        StringBuilder sb = new StringBuilder("=== 净果 Gclean 诊断 ===\n");
        sb.append("模块: ").append(moduleVersion()).append('\n');
        sb.append("框架: ").append(SettingsStore.frameworkInfo()).append('\n');
        sb.append("设备: ").append(android.os.Build.MANUFACTURER).append(' ')
                .append(android.os.Build.MODEL)
                .append(" / Android ").append(android.os.Build.VERSION.RELEASE)
                .append(" (").append(android.os.Build.VERSION.SDK_INT).append(")\n");
        sb.append("（本地生成，不上传）\n");

        for (String[] hp : new String[][]{
                {Constants.PKG_HONGGUO, "红果短剧"}, {Constants.PKG_MANJU, "红果漫剧"}}) {
            HostState h = hostState(hp[0], hp[1]);
            sb.append('\n').append('[').append(hp[1]).append("] ").append(hp[0]).append('\n');
            sb.append("  版本: ").append(h.installed ? h.version : "未安装")
                    .append(" / 兼容表: ").append(StatusStore.inCompat(hp[0], h.version) ? "在" : "不在").append('\n');
            if (!h.connected) {
                sb.append("  状态: 未连接 · ").append(h.reason).append('\n');
                continue;
            }
            sb.append("  状态: 已连接 · 上次注入 ")
                    .append(fmtTime(h.snap.time)).append('\n');
            for (String key : Constants.ALL_CAP_KEYS) {
                String[] v = h.snap.keys.get(key);
                if (v == null) {
                    continue;
                }
                sb.append("    ").append(key).append(" = ").append(v[0]);
                if (HookRegistry.SKIP.equals(v[0])) {
                    sb.append(" · ").append(v[1].isEmpty() ? "未匹配" : v[1]);
                } else if (v.length > 2) {
                    sb.append(" · hits=").append(v[2]);
                }
                sb.append('\n');
            }
        }

        List<String> missing = dev.gclean.module.UiSchema.unregisteredKeys();
        if (!missing.isEmpty()) {
            sb.append("\n⚠ 未登记的开关 key（开关会失效）:\n");
            for (String k : missing) {
                sb.append("  ").append(k).append('\n');
            }
        }
        sb.append("\n配置位置: 宿主私有目录 shared_prefs/gclean_conf.xml\n");
        return sb.toString();
    }

    private String fmtTime(long t) {
        try {
            return new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(new Date(t));
        } catch (Throwable e) {
            return "?";
        }
    }


    // ───────────────────────── 桌面图标 ─────────────────────────

    private boolean isLauncherEnabled() {
        try {
            ComponentName alias = new ComponentName(this, LAUNCHER_ALIAS);
            int state = getPackageManager().getComponentEnabledSetting(alias);
            return state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        } catch (Throwable t) {
            GcleanLog.d("读桌面图标状态失败: " + t);
            return true;
        }
    }

    private boolean setLauncherVisible(boolean visible) {
        try {
            ComponentName alias = new ComponentName(this, LAUNCHER_ALIAS);
            getPackageManager().setComponentEnabledSetting(alias,
                    visible ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                            : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
            return true;
        } catch (Throwable t) {
            GcleanLog.w("切换桌面图标失败: " + t);
            return false;
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

}
