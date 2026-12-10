# 架构说明（逐文件）

> **已不再支持红果漫剧**（\com.kylin.read\）。以下文档中关于漫剧的记录仅作历史留档，不代表当前能力。


> 终态文档。与 `docs/audit/` 的审计表配套：表 A 讲来历，本文讲结构。
> 设计因果见 `docs/PROJECT_CONTEXT.md`。

## 运行拓扑

```
模块 App（io.github.harrysuta.gclean）        宿主进程（com.phoenix.read / com.kylin.read）
┌─────────────────────────────┐            ┌──────────────────────────────────┐
│ ui/SettingsActivity          │  广播       │ GcleanModule (XposedModule)       │
│   双状态行/管理/指路/关于     │◄───────────│   onPackageReady → 各 hook install │
│ ui/ScanDialog  分宿主诊断    │ StatusPush │   tryAttachContext（F2 重试）     │
│ ui/UiKit     统一控件/色板    │            │   AdaptDialog 首次进宿主检测弹窗  │
│ StatusStore  状态快照（SP）   │            │   publishStatus → 广播快照        │
│ StatusReceiver 收快照        │            │ hooks/*  19 键功能实现            │
│ ui/SettingsStore 框架服务     │            │ HookPrefs  单一配置读取器         │
└─────────────────────────────┘            │ HostConfig → shared_prefs/        │
        ▲                                  │   gclean_conf.xml（真源）          │
        │ remote prefs（模块写→注入读）      │ HookRegistry 挂载/命中/跳过台账    │
        └── 清缓存命令、verbose 开关        │ GcleanLog → files/gclean.log      │
                                           └──────────────────────────────────┘
```

## 逐文件

### 入口与装配

| 文件 | 职责 |
|---|---|
| `GcleanModule.java` | XposedModule 入口。onPackageReady 按包名分流装配全部 hook；`tryAttachContext`（0/50/100/200/400ms 重试拿 Application，修 F2）；`runDiscovery`（dex 反查，单次）；`publishStatus`（广播状态快照 + 拉清缓存命令）；`clearHostCaches` |
| `Constants.java` | 包名/类名/CAP 台账键/兼容表（COMPAT）/广告位清单。唯一键名来源 |
| `GcleanLog.java` | 三通道日志：x.log + logcat best-effort + **宿主 files/gclean.log 必写**（MIUI 吞 logcat，文件是稳定取证通道）；`setVerbose` |

### 配置

| 文件 | 职责 |
|---|---|
| `HookPrefs.java` | **唯一配置读取器**。真源=宿主 `shared_prefs/gclean_conf.xml`（`HostConfig`）；首装空时从 remote file 迁移一次。`isOn` 缺省开；`isConfigReady`（F2 fail-open 判据，readNow 真跑过才算）；`scope()` 固定 `shared.` |
| `HostConfig.java` | 宿主 SP 读写（面板直接写） |
| `SettingsStore.java` | 模块 App 侧 libxposed service 连接（init/connected/frameworkInfo/service） |

### 状态与诊断

| 文件 | 职责 |
|---|---|
| `HookRegistry.java` | 注入侧台账：mounted / hit / skip+原因。面板显隐、扫描弹窗、诊断文本三处共用 |
| `StatusStore.java` | 模块 App 侧快照存取（SP + remote prefs 同步）；清缓存命令下发 |
| `StatusReceiver.java` | 收注入侧显式广播（provider 通道被包可见性拦死，D3 已删） |
| `ui/SettingsActivity.java` | 模块 App 主页：双宿主状态行（已适配/未适配）、管理（兼容性检查页 7 项）、指路、关于、隐藏桌面图标 |
| `ui/ScanDialog.java` | 分宿主诊断弹窗（点哪行看哪行）：逐项 已适配/已接入/未适配+原因，问题优先 |
| `ui/UiKit.java` | 统一控件/色板/`confirm` 自绘确认面板（替代系统 AlertDialog） |

### hook 实现（hooks/）

| 文件 | 层次 | 说明 |
|---|---|---|
| `AdConfigHook` | 配置层 | Gson 包装广告配置改写（21 位联动分类键） |
| `AdConfigRewriter` | 配置层 | 字段改写器 |
| `AdPositionHook` | 位置层 | NsAdConfigManagerApi 反查 + 广告位判定拦截；缓存 key 带版本 |
| `ExtraAdHook` | 决策层 | 补充广告闸门（hookFalseIf 运行时门控） |
| `SplashAdHook` | 决策层 | 开屏/全屏；**运行时读 ad.splash**（F15 修复，不再 install 期判断） |
| `HookUtil` | 工具 | hookReturnFalse/hookNoOp/hookFalseIf + **If 版（运行时读开关 + F2 fail-open）**；`probeOnce` 首次拦截探针（R3） |
| `FloatCleanHook` | 视图层 | 净化挂件（增长条/悬浮球/红包…），hookNull + 台账 |
| `FloatWindowPurifyHook` | 视图层 | WindowManager 兜底（漫剧 mainFloat 兜底值） |
| `ExtraPurifyHook` | 视图层 | 红包卡/金币盒/我的页/首页弹窗 p1 |
| `DialogPurifyHook` | 视图层 | 弹窗净化 |
| `BottomTabHook` | 视图层 | 底栏 tab 隐藏（语义反转） |
| `RefreshRateHook` | 视图层 | 清 preferredDisplayModeId 强制高刷 |
| `PlayQualityHook` / `PlaySpeedHook` | 视图层 | 1080P / 1.5x（运行时开关） |
| `AntiTamperHook` | 自保护 | 恒拦，无用户开关（K4） |
| `NativeSettingsEntry` | 入口 | 短剧 Compose 数据源插行（KmpSettingsPageKt） |
| `KylinSettingsEntry` | 入口 | 漫剧设置页 RecyclerView 置顶行（路线 E）；运行期失败 → `SettingsEntryHook.attach` 真退回（R1） |
| `SettingsEntryHook` | 入口 | 底部浮层兜底（短剧装不上也回落，R2）；样式走 UiKit 色板 |
| `AdaptDialog` | 首启检测 | 宿主内「正在检测功能→扫描→重启宿主」（DOUX 同款流程，每 versionCode 一次） |

### 构建

| 文件 | 说明 |
|---|---|
| `module/app/build.gradle.kts` | 签名读 `keystore/signing.properties`（不入库）；无钥可构建未签名 APK |
| `module/keystore/` | **不入库**。旧钥已轮换（R10） |
| `AndroidManifest.xml` | 静态作用域；StatusReceiver；Theme.Gclean（状态栏透明，修顶栏色） |
| `res/values/themes.xml` + `values-night/` | 日/夜主题 |

## 关键数据流

1. **开关**：宿主面板（InHostPanel，两宿主共用）→ `HostConfig.put` → `gclean_conf.xml`；hook 拦截时 `HookPrefs.isOn`（缺省开）。
2. **状态**：hook 安装/命中 → `HookRegistry` → `publishStatus` 广播 → `StatusReceiver` → `StatusStore` → 模块 App 状态行/扫描弹窗。
3. **清缓存**：模块 App（remote prefs 命令位）→ 注入侧 `pullCommands` → 删 `gclean_dex*.cache` + `AdaptDialog.requestRescan`（下次启动重弹检测）。
4. **日志**：一切日志落宿主 `files/gclean.log`（logcat/框架日志不可靠）。

## 验证

- `tools/audit/u2_ui_matrix.py`：UI 全量矩阵（元素级）
- `tools/audit/u2_scan_scope.py` / `u2_panel_size.py` / `u2_style_check.py` / `u2_diag_page.py`：专项
- `tools/mech_gate.py`：机械门（未用 import/幽灵引用/死符号）
- 证据索引：`docs/audit/05-verification-matrix.md`、`08-ui-acceptance.md`
