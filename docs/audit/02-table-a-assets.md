# 表 A · 代码资产（阶段 2）

宿主归属：短剧=`com.phoenix.read` / 漫剧=`com.kylin.read` / 共用 / 模块=模块 App。
可达性=从 GcleanModule.onPackageReady 或模块 App 入口是否可达。首末 commit 见 `01-mech-gate.md` §7。

## 入口与总装

| 文件 | 层次 | 宿主 | 可达 | 干什么、为什么存在 |
|---|---|---|---|---|
| `GcleanModule.java` | 入口 | 共用 | 是 | hook 总装：onPackageReady 按序 install + 后台 dex 扫描 |
| `hooks/NativeSettingsEntry.java` | 入口 | 短剧 | 是 | Compose 设置页数据源插「净果设置」行（hongguo 做法） |
| `hooks/KylinSettingsEntry.java` | 入口 | 漫剧 | 是 | 设置页 RecyclerView 上方兄弟位插行（路线 E，不碰 Adapter） |
| `hooks/SettingsEntryHook.java` | 入口 | 共用 | 仅漫剧装不上时 | 「浮层兜底」=设置页底部贴一行；仅 KylinSettingsEntry.install()==0 才装 |
| `hooks/RecyclerViewEntryHook.java` | 入口 | 漫剧 | **否（停用）** | 旧 Adapter 插桩方案，会崩（ClassCastException），a72f31a 注释掉 |
| `hooks/EntryGestureHook.java` | 入口 | 共用 | **否（死代码）** | 长按顶部中央唤设置页，无任何调用点，自创建起未接线 |
| `InHostPanel.java` | 视图 | 共用 | 是 | 宿主内分级面板：4 卡片→二级开关、全选、返回键、深浅色 Palette |
| `ui/SettingsActivity.java` | 视图 | 模块 | 是 | 模块 App：状态/指引/能力探测/诊断/隐藏图标 |
| `ui/SettingsStore.java` | 配置 | 模块 | **部分** | 仅 init/connected/frameworkInfo 被用；读写开关的 API 全部无人调用（旧架构遗骸） |

## 核心机制

| 文件 | 层次 | 宿主 | 可达 | 干什么、为什么存在 |
|---|---|---|---|---|
| `HookPrefs.java` | 配置 | 共用 | 是 | 注入侧配置读取（宿主 SP→remote file 迁移→switches 快照，isOn 缺省 true）。含死代码 readFromProvider/separate/hideIcon 字段 |
| `HostConfig.java` | 配置 | 共用 | 是 | 宿主 SP（gclean_conf）读写，**当前配置唯一真源**（Android 11+ 可见性取舍） |
| `ConfigProvider.java` | 配置 | 模块 | **否（死代码）** | 跨进程 provider 遗骸：manifest 仍注册且 exported，无调用路径 |
| `CapabilityProbe.java` | 决策 | 共用 | 是 | 能力锚点表；模块侧扫 APK、注入侧 anchorClass。CAP_AD_CONFIG/PENDANT_TIPS/GROWTH_CASH 三锚点无 UI 消费（仅诊断统计） |
| `Constants.java` | 决策 | 共用 | 是 | 广告位清单（21 被动+21 主动放行）、分类、shouldBlock。MODULE_PKG/SETTINGS_CLASS 仅被死代码引用 |
| `UiSchema.java` | 视图/配置 | 共用 | 是 | UI 结构唯一来源 + unregisteredKeys 自检。byId() 死方法 |
| `GcleanLog.java` / `PerfStats.java` | 基础 | 共用 | 是 | 日志 / 性能计数 |
| `dex/DexIndex.java` | 基础 | 共用 | 是 | dex class_def 解析反查实现类 + 双层缓存；scanBytes 供 PC 离线验证 |

## hook 实现（hooks/）

| 文件 | 层次 | 宿主 | 可达 | 干什么、为什么存在 |
|---|---|---|---|---|
| `AdConfigHook.java` | 配置 | 共用 | 是 | Gson.fromJson 4 重载→rewriter |
| `AdConfigRewriter.java` | 配置 | 共用 | 是 | 有界 BFS 改写广告配置（3 boolean + adAvailableConfig）。CONFIG_PKG_PREFIX 无引用残留 |
| `AdPositionHook.java` | 决策 | 共用 | 是 | 位置层 checkAdAvailable（门面+dex 反查）+指纹缓存。stats() 无调用点 |
| `ExtraAdHook.java` | 网络 | 共用 | 是 | 补充闸门 5 条 hookFalseIf，运行时读开关 |
| `SplashAdHook.java` | 网络 | 共用 | 是 | 开屏/全屏 7+ 反查条。⚠ install 期判断 isOn("ad.splash")（反模式） |
| `FloatCleanHook.java` | 视图 | 共用 | 是 | 净化主力 + INSTALL_RESULT。CLS_MAIN_FLOAT/GROWTH_ENTRIES 残留 |
| `ExtraPurifyHook.java` | 视图 | 共用 | 是 | 红包卡置 GONE、金币宝盒恒拦（⚠无开关）、我的页、p1#f（⚠死分支） |
| `FloatWindowPurifyHook.java` | 视图 | 共用 | 是 | WindowManagerGlobal 兜底移除促销浮层；借力判定 purify.mainFloat |
| `DialogPurifyHook.java` | 视图 | 共用 | 是 | Dialog.show 拦推广弹窗 + 控制层白名单 |
| `NetAdBlockHook.java` | 网络 | 共用 | 是 | 广告域 DNS 置空。⚠ 效果未知 |
| `AntiTamperHook.java` | 决策 | 共用 | 是 | 热修复/升级弹窗短路，无开关恒拦（自保护）。漫剧 h() 未匹配 |
| `PlayQualityHook.java` / `PlaySpeedHook.java` | 视图 | 共用 | 是 | 1080P / 1.5x 倍速三层。⚠ 倍速体感未确认；Javadoc 与实现矛盾 |
| `BottomTabHook.java` | 视图 | 共用 | 是 | 底栏 tab 按文案隐藏。attachLongPress 死代码 |
| `RefreshRateHook.java` | 视图 | 共用 | 是 | 清 preferredDisplayModeId |
| `HookUtil.java` | 基础 | 共用 | 是 | hook 小工具。hookFalse() 无调用点 |

## 仓库杂项（迭代残留，不参与构建）

| 资产 | 判定 |
|---|---|
| 根 `0`（3KB Java 片段拷贝）、`0]`、`1.5。 && git push -q && git log --oneline -1`、`setGroup(a` | 命令行误输出垃圾，**已被 git 跟踪** |
| 根 `log.txt`(1MB)、`log_ky.txt`(907KB)、`ui.xml`、`conf.xml` | 调试日志/dump/配置 dump，**已被 git 跟踪**（`*.log` 拦不住 log.txt） |
| 根 `shot_*.png` ×60 | 历史调试截图，.gitignore 已挡（未跟踪） |
| `tools/*.py` 11 个勘察脚本 | 一次性探针，已跟踪；dexscan.py 仍被环境文档引用 |
| `tools/DexProbe.java`、`tools/test/RewriterTest.java`(+android.util.Log 替身) | 离线验证工具；⚠ 环境文档编译命令过期（引用旧名 Const.java/GLog.java） |
| `tools/` 下 apktool/jadx/svc101/libxposed/probe*/bin/lib | 第三方工具与产物，.gitignore 排除 |
| `docs/ref-*.md`×3、`参考项目索引.md`、`环境与工具链.md`、`上架清单.md` | 调研/环境/上架文档（环境文档有过期命令与代理信息） |
| `docs/交接文档.md` | 交接材料（本次审计输入） |
| `dream-hook/`、`refs/`、`apk/` | 嵌套仓库/第三方源码/宿主 APK，.gitignore 排除 |
| `SUMMARY`/`SOURCE_URL`/`LICENSE`/`README.md` | 上架材料；README 有过期表述（见审计报告） |
| `module/keystore/signing.properties` | 本地签名配置（gitignore）；⚠ **git 历史含明文口令 `gclean2026`（fa4709b 删除前两个提交），仓库 public** |
