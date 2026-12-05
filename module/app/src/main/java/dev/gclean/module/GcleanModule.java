package dev.gclean.module;

import android.content.pm.ApplicationInfo;
import android.os.Process;

import dev.gclean.module.hooks.AdConfigHook;
import dev.gclean.module.hooks.AdConfigRewriter;
import dev.gclean.module.hooks.AdPositionHook;
import dev.gclean.module.hooks.BottomTabHook;
import dev.gclean.module.hooks.AntiTamperHook;
import dev.gclean.module.hooks.ExtraPurifyHook;
import dev.gclean.module.hooks.NetAdBlockHook;
import dev.gclean.module.hooks.AdaptDialog;
import dev.gclean.module.hooks.PlayQualityHook;
import dev.gclean.module.hooks.PlaySpeedHook;
import dev.gclean.module.hooks.DialogPurifyHook;
import dev.gclean.module.hooks.FloatWindowPurifyHook;
import dev.gclean.module.hooks.ExtraAdHook;
import dev.gclean.module.hooks.FloatCleanHook;
import dev.gclean.module.hooks.KylinSettingsEntry;
import dev.gclean.module.hooks.NativeSettingsEntry;
import dev.gclean.module.hooks.RecyclerViewEntryHook;
import dev.gclean.module.hooks.RefreshRateHook;
import dev.gclean.module.hooks.SettingsEntryHook;
import dev.gclean.module.hooks.SplashAdHook;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

/**
 * 净果（Gclean）—— 红果短剧 / 红果漫剧 中插广告拦截模块。
 *
 * <p>只改本地广告配置的判定结果，不伪造会员、不请求服务端、不联网，
 * 也不碰用户主动点击的激励视频与金币入口。
 *
 * @author HarrySuta (GitHub: <a href="https://github.com/ilhmtfmlt2">ilhmtfmlt2</a>)
 * @version 1.0.0
 */
public class GcleanModule extends XposedModule {

    private static final String BUILD_TAG = "gclean-1.0.0 by HarrySuta";

    private final AdConfigRewriter mRewriter = new AdConfigRewriter();

    private volatile String mProcessName = "";
    private volatile boolean mInstalled;

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        GcleanLog.attach(this);
        HookPrefs.attach(this);
        mProcessName = param.getProcessName();
        GcleanLog.i("onModuleLoaded: proc=" + mProcessName);
        GcleanLog.i(BUILD_TAG + " loaded in " + mProcessName
                + ", framework=" + getFrameworkName() + " " + getFrameworkVersion()
                + ", api=" + getApiVersion());
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        String pkg = param.getPackageName();
        if (!Constants.TARGET_PACKAGES.contains(pkg)) {
            return;
        }
        if (!param.isFirstPackage()) {
            return;
        }
        if (!pkg.equals(mProcessName)) {
            // 只处理主进程，:push / :sandbox 等子进程不装 hook
            GcleanLog.d("跳过非主进程: " + mProcessName);
            return;
        }
        if (mInstalled) {
            return;
        }
        mInstalled = true;

        ClassLoader cl = param.getClassLoader();
        ApplicationInfo ai = param.getApplicationInfo();
        // 告诉配置层「当前是哪个 App」，分应用配置靠它决定读哪一组 key
        HookPrefs.setPackage(pkg);
        GcleanLog.i("开始安装 hooks, pkg=" + pkg + ", apk=" + ai.sourceDir);

        int configHooks = 0;
        try {
            configHooks = AdConfigHook.install(this, cl, mRewriter);
        } catch (Throwable t) {
            GcleanLog.e("配置层安装失败", t);
        }

        int facadeHooks = 0;
        try {
            facadeHooks = AdPositionHook.installFacade(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("位置层门面安装失败", t);
        }

        int refreshHooks = 0;
        try {
            refreshHooks = RefreshRateHook.install(this);
        } catch (Throwable t) {
            GcleanLog.e("高刷安装失败", t);
        }

        int purifyHooks = 0;
        try {
            purifyHooks = FloatCleanHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("界面净化安装失败", t);
        }

        int tabHooks = 0;
        try {
            tabHooks = BottomTabHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("底部导航安装失败", t);
        }

        int splashHooks = 0;
        try {
            // 只装不依赖 dex 反查的部分；反查实现类放到后台（见下面的扫描线程）
            splashHooks = SplashAdHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("开屏广告安装失败", t);
        }

        int extraHooks = 0;
        try {
            extraHooks = ExtraAdHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("补充广告闸门安装失败", t);
        }

        try {
            PlayQualityHook.install(this, cl);
            // 倍速已改用 PlaybackParams.setSpeed（readguo 实测的唯一写速出口），
            // 不再 hook ClassLoader（那个会拖垮类加载）。
            PlaySpeedHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("播放调优安装失败", t);
        }

        try {
            NetAdBlockHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("网络层安装失败", t);
        }

        try {
            ExtraPurifyHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("补充净化安装失败", t);
        }

        try {
            AntiTamperHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("防反制安装失败", t);
        }

        try {
            DialogPurifyHook.install(this, cl);
            FloatWindowPurifyHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("弹窗净化安装失败", t);
        }

        // 漫剧的设置页是原生 RecyclerView（红果短剧是 Compose），走另一条插入路径
        try {
            // 暫时停用：往宿主的 RecyclerView 里插项，ViewHolder 类型不匹配会把设置页搞崩。
        // 等找到可靠的插法再开。漫剧的入口先走浮层兜底（SettingsEntryHook）。
        // RecyclerViewEntryHook.install(this, cl);
        } catch (Throwable t) {
            GcleanLog.e("设置入口(RecyclerView)安装失败", t);
        }

        // 设置页入口：优先做成宿主原生的一行（改 Compose 的数据源），
        // 结构对不上才退回「底部浮层卡片」这个次优方案。
        // 入口按宿主分流：
        //   红果短剧（Compose 设置页）→ 原生行，hongguo 那套
        //   红果漫剧（RecyclerView 设置页）→ 路线 E，插到 RecyclerView 上方兄弟位
        //   其它 → 浮层兜底
        int entryHooks = 0;
        try {
            if ("com.phoenix.read".equals(pkg)) {
                entryHooks = NativeSettingsEntry.install(this, cl);
            } else {
                entryHooks = KylinSettingsEntry.install(this, cl);
            }
            // 任何置顶路线装不上（含短剧 7.2.5.32 无 KmpSettingsPageKt）都退回浮层兜底，
            // 不允许出现「有功能没入口」（矩阵 F5/F6，硬约束）。
            if (entryHooks == 0) {
                entryHooks = SettingsEntryHook.install(this, cl);
            }
        } catch (Throwable t) {
            GcleanLog.e("入口安装失败", t);
        }
        // 注意：不要再装 InHostPanelPageHook——二级页现在是「数据源直接返回宿主的开关行」，
        // 由宿主自己渲染；再套一层自绘 View 反而会把它盖掉。

        HookPrefs.readNow();

        // onPackageReady 时 Application 常常还没挂上，拿不到 Context 就读不到宿主配置。
        // 修 F2（冷启竞态）：0/50/100/200/400ms 快速重试拿到 Context，拿到后立刻重读
        // 并打一行「配置就绪」真实快照——之前 300ms 单次等待窗口内 isOn 全是默认值。
        tryAttachContext(pkg, ai, cl, 0);
        GcleanLog.i("install summary: config=" + configHooks + " gate=" + facadeHooks
                + " refresh=" + refreshHooks + " purify=" + purifyHooks
                + " tabs=" + tabHooks + " splash=" + splashHooks + " extra=" + extraHooks
                + " entry=" + entryHooks + " | " + HookPrefs.summary());

        // DEX 反查需要读 APK，放后台并降到后台优先级，避免和首屏渲染抢 IO/CPU
        final ClassLoader classLoader = cl;
        final ApplicationInfo appInfo = ai;
        Thread scan = new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
            try {
                // 首次（或宿主升级后）要扫 APK 里的 dex，实测 12 个文件约 1.9s。
                // 推迟 10s，避开首屏渲染；之后命中缓存，第二个进程起直接 0 开销。
                Thread.sleep(10000L);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            if (!sDiscoveryRun.compareAndSet(false, true)) {
                return;
            }
            try {
                int n = AdPositionHook.installDiscovered(this, classLoader, appInfo);
                // 全屏广告管理器要按接口反查实现类，同样需要扫 APK，一起放后台
                int m = SplashAdHook.installManagerHooks(this, classLoader, appInfo);
                GcleanLog.i("install summary: gate-discovered=" + n + " splash-manager=" + m
                        + " | " + PerfStats.summary());
                // 反查结束后状态有更新（gate/splash 可能从 skip 变 mounted），再报一次
                publishStatus(pkg, appInfo);
            } catch (Throwable th) {
                GcleanLog.e("位置层反查安装失败", th);
            }
        }, "gclean-dex-scan");
        scan.setDaemon(true);
        scan.start();

        Thread perf = new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
            for (int i = 0; i < 2; i++) {
                try {
                    Thread.sleep(i == 0 ? 8000L : 12000L);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    return;
                }
                GcleanLog.i(PerfStats.summary());
            }
        }, "gclean-perf");
        perf.setDaemon(true);
        perf.start();
    }

    /** dex 反查只跑一次（首启弹窗与后台线程共用）。 */
    private static final java.util.concurrent.atomic.AtomicBoolean sDiscoveryRun =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    /** 前台检测跑的那一遍反查（与后台线程同一个实现，靠 sDiscoveryRun 防重复挂） */
    private void runDiscovery(ClassLoader cl, ApplicationInfo ai) {
        if (!sDiscoveryRun.compareAndSet(false, true)) {
            return;
        }
        try {
            int n = AdPositionHook.installDiscovered(this, cl, ai);
            int m = SplashAdHook.installManagerHooks(this, cl, ai);
            GcleanLog.i("适配检测: gate-discovered=" + n + " splash-manager=" + m);
        } catch (Throwable th) {
            GcleanLog.e("适配检测: 反查失败（跳过，不影响宿主）", th);
        }
    }

    // ───────────────────────── 状态上报 ─────────────────────────

    /**
     * F2 修复：快速重试拿 Application Context（0/50/100/200/400ms），
     * 拿到后 attachContext + 重读配置 + 打「配置就绪」真实快照。
     */
    private void tryAttachContext(String pkg, ApplicationInfo ai, ClassLoader cl, int attempt) {
        android.content.Context ctx = null;
        try {
            Class<?> thread = Class.forName("android.app.ActivityThread");
            java.lang.reflect.Method m = thread.getDeclaredMethod("currentApplication");
            m.setAccessible(true);
            Object app = m.invoke(null);
            if (app instanceof android.content.Context) {
                ctx = (android.content.Context) app;
            }
        } catch (Throwable t) {
            GcleanLog.d("拿 Context 失败: " + t);
        }
        if (ctx == null) {
            long[] delays = {0L, 50L, 100L, 200L, 400L};
            if (attempt >= delays.length) {
                GcleanLog.w("配置就绪: 等不到 Application，本轮走默认值（F2 窗口未关闭）");
                return;
            }
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
                    () -> tryAttachContext(pkg, ai, cl, attempt + 1), delays[attempt]);
            return;
        }
        final android.content.Context appCtx = ctx;
        HookPrefs.attachContext(appCtx);
        GcleanLog.attachContext(appCtx);
        HookPrefs.readNow();
        GcleanLog.i("配置就绪: " + HookPrefs.summary());
        runAsync(() -> publishStatus(pkg, ai));
        // 首次进宿主（每版本一次）：宿主内弹「正在检测功能」→ 扫描 → 重启宿主
        try {
            int versionCode = (int) appCtx.getPackageManager()
                    .getPackageInfo(pkg, 0).getLongVersionCode();
            if (versionCode > 0 && !AdaptDialog.isDone(appCtx, versionCode)
                    && appCtx instanceof android.app.Application) {
                AdaptDialog.maybeShow((android.app.Application) appCtx, versionCode,
                        () -> runDiscovery(cl, ai));
            }
        } catch (Throwable ignored) {
            // 拿不到版本就不弹，避免反复打扰
        }
    }

    /** 起一个一次性后台线程（不要在主线程做 IPC）。 */
    private static void runAsync(Runnable r) {
        Thread t = new Thread(() -> {
            try {
                r.run();
            } catch (Throwable ignored) {
                // 上报失败不影响功能
            }
        }, "gclean-status");
        t.setDaemon(true);
        t.start();
    }

    /**
     * 把 {@link HookRegistry} 的台账 + 宿主版本推给模块 App（扫描诊断的数据源）。
     * 同时拉一次「清适配缓存」命令；有命令就删宿主侧的 dex 缓存并回报 cleared。
     */
    private void publishStatus(String pkg, ApplicationInfo ai) {
        try {
            android.content.Context ctx = HookPrefs.hostContext();
            if (ctx == null) {
                GcleanLog.d("状态上报: 还没有 Context，跳过");
                return;
            }
            StatusStore.Host h = new StatusStore.Host();
            h.pkg = pkg;
            try {
                android.content.pm.PackageInfo pi = ctx.getPackageManager().getPackageInfo(pkg, 0);
                h.version = pi.versionName != null ? pi.versionName : "";
                h.code = (int) pi.getLongVersionCode();
            } catch (Throwable ignored) {
                h.version = "";
                h.code = 0;
            }
            h.time = System.currentTimeMillis();
            h.framework = getFrameworkName() + " " + getFrameworkVersion();
            h.api = getApiVersion();
            h.process = mProcessName;
            int mounted = 0;
            for (java.util.Map.Entry<String, HookRegistry.Entry> e
                    : HookRegistry.snapshot().entrySet()) {
                HookRegistry.Entry v = e.getValue();
                h.keys.put(e.getKey(), new String[]{
                        v.state(), v.reason() == null ? "" : v.reason(),
                        String.valueOf(v.hits())});
                if (HookRegistry.MOUNTED.equals(v.state()) || HookRegistry.HIT.equals(v.state())) {
                    mounted++;
                }
            }
            h.summary = "已挂载 " + mounted + " 项 / 未适配 " + HookRegistry.skippedCount() + " 项";

            String blob = StatusStore.encode(h);

            // 通道 1：ContentProviderClient.call（DOUX 同款姿势）。
            // 用 acquireUnstableContentProviderClient 而不是 ContentResolver.call——
            // 后者在 Android 11+ 包可见性下会报 Unknown authority，前者实测可通过。
            boolean viaProvider = false;
            try {
                android.content.ContentProviderClient cp = ctx.getContentResolver()
                        .acquireUnstableContentProviderClient(
                                android.net.Uri.parse("content://" + ConfigProvider.AUTHORITY));
                if (cp != null) {
                    try {
                        android.os.Bundle b2 = new android.os.Bundle();
                        b2.putString("pkg", pkg);
                        b2.putString("blob", blob);
                        cp.call(ConfigProvider.M_PUSH_STATUS, null, b2);
                        viaProvider = true;
                    } finally {
                        cp.close();
                    }
                }
            } catch (Throwable t) {
                GcleanLog.d("状态上报: provider 通道不可用("
                        + t.getClass().getSimpleName() + ")，回落广播");
            }

            // 通道 2（兜底）：显式广播。注意模块 App 处于 stopped（刚安装未打开）时不收，
            // 用户打开过一次模块 App 后即恢复。
            if (!viaProvider) {
                android.content.Intent it = new android.content.Intent(StatusReceiver.ACTION);
                it.setClassName(Constants.MODULE_PKG, StatusReceiver.class.getName());
                it.putExtra(StatusReceiver.EXTRA_PKG, pkg);
                it.putExtra(StatusReceiver.EXTRA_BLOB, blob);
                it.putExtra(StatusReceiver.EXTRA_TOKEN, StatusReceiver.TOKEN);
                ctx.sendBroadcast(it);
                GcleanLog.d("状态上报: 已发送广播 " + pkg);
            }

            // 命令组（模块 App 经框架写、注入侧只读）：清适配缓存
            try {
                android.content.SharedPreferences cmdPrefs =
                        getRemotePreferences(StatusStore.REMOTE_COMMANDS);
                if (cmdPrefs != null && "1".equals(cmdPrefs.getString("clear", "0"))) {
                    clearHostCaches(ai);
                    dev.gclean.module.hooks.AdaptDialog.requestRescan(ctx);
                    GcleanLog.i("状态上报: 已按请求清除宿主适配缓存");
                }
                if (cmdPrefs != null) {
                    // 「详细调试日志」开关（模块 App 写，默认开）
                    GcleanLog.setVerbose(!"0".equals(cmdPrefs.getString("verbose", "1")));
                }
            } catch (Throwable ignored) {
                // 命令读取失败不影响状态上报
            }
        } catch (Throwable t) {
            GcleanLog.d("状态上报失败(不影响功能): " + t);
        }
    }

    /** 删宿主侧的 dex 适配缓存（gclean_dex*.cache，含位置层与 DexIndex 两层）。 */
    private static void clearHostCaches(ApplicationInfo ai) {
        try {
            java.io.File dir = new java.io.File(ai.dataDir);
            java.io.File[] fs = dir.listFiles();
            if (fs == null) {
                return;
            }
            for (java.io.File f : fs) {
                if (f.getName().startsWith("gclean_dex")) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
            }
        } catch (Throwable ignored) {
            // 删不掉只是下次重扫
        }
    }

}
