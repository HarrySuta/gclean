# DOUX（抖X）UI 状态流转分析

样本：`C:\Users\15093\OneDrive\Desktop\261203202218.apk.1`（12.2MB，package `io.github.shijiu.doux`，
单一 classes.dex）。工具：apktool 2.11.1 解包（资源+smali，约 15s）；**jadx 1.5.1 在本机不可用**
（全量与 `--single-class` 都无产出，已弃用）。以下全部结论只来自 smali/资源实际内容，
标「不确定」处未做动态验证。

## 1. 组件与入口

| 组件 | 作用（从 manifest+代码命名推断） |
|---|---|
| `com.shijiuyyds.doux.MainActivity` | 模块主界面「模块状态与管理」：版本校验弹窗 + 诊断摘要入口 |
| `com.shijiuyyds.doux.SettingsActivity` | 功能开关大盘（`settings.f1` 里 78 条文案：刷新率、状态栏、缓存、隐私…） |
| `com.shijiuyyds.doux.compatibility.DiagnosticSummaryProvider` | **诊断数据提供者**，authority `io.github.shijiu.doux.diagnostics`，exported |
| `ModuleAppearanceConnectionActivity/Service` | 外观连接（图标/主题类） |
| `Launcher`（activity-alias，`enabled=false`） | 桌面入口别名，默认禁用 |

## 2. 首次进入的检测弹窗（用户问的核心）

**修正（以 smali 与用户实测为准）**：检测弹窗不是长在模块 App 里，而是**宿主进程内的前台检测浮层**：

| 环节 | 证据（smali） |
|---|---|
| 宿主内弹「正在适配抖音 / 正在扫描功能接口，请稍候。」+ 进度条 | `compatibility/a0.smali`：`const-string "正在适配抖音"`（22sp）、`"正在扫描功能接口，请稍候。"`、`"适配检查进度"`、`"正在检查功能状态"` |
| 扫描是**不可跳过的前台扫描** | `a0.smali`：「前台扫描」「重新前台扫描，完成后须重启」；`settings/f1.smali` 清除缓存确认文案「…然后进行不可跳过的前台扫描…扫描完成后必须重启抖音，模块才会重新启用」 |
| 检测完点按钮**杀掉宿主进程**，用户重开 | `compatibility/p.smali` / `q.smali`：`invoke-static {}, Landroid/os/Process;->myPid()I` + `invoke-static {p0}, Landroid/os/Process;->killProcess(I)V` |
| 每版本一次 | `compatibility/p.smali` 里有 `"未检测"` 初始状态 + 进度/完成文案；`a0.smali` 有「后台静默适配」用于非首次 |

即完整用户流程：**装好模块 → 打开宿主 → 宿主里弹「正在检测功能」→ 扫描完显示
「已挂载 N 项 / 未适配 M 项」→ 点「重启抖音」→ 进程被杀 → 用户重开 → 生效，不再弹。**

模块 App 的 `MainActivity` 另有一个版本过低阻断弹窗（`抖音版本过低` / `请将抖音升级到
41.0.0 或更高版本后使用抖X。`），与本流程是两回事。
- 非版本问题时没有额外启动弹窗；主界面直接显示摘要。
- **不确定**：版本比较用 versionName 还是 versionCode（smali 里只看到字符串常量，
  比较逻辑在截图范围外未逐行确认）。

## 3. 诊断数据的通道（架构级学习点）

`DiagnosticSummaryProvider` 的 call 方法集合：`publish` / `identity` / `loggingSync` / `loggingRead`。
注入侧（抖音进程内，`com.shijiuyyds.doux.compatibility.a0`）实际调用链：

```
Context.getContentResolver()
  .acquireUnstableContentProviderClient(uri)
  .call("publish", null, bundle)
```

模块 App 侧：

```
getContentResolver().registerContentObserver(uri, false, observer)
```

→ **写入端 publish、读取端 observer 实时刷新**。这是「宿主内 hook 状态 → 模块 App 界面」
的双向通道实现（我们实测 provider 被 Android 11+ 包可见性拦（acquireUnstableContentProviderClient
返回 null），改用显式广播 + onResume 拉取达成同等效果；DOUX 为何能通过未复现，标「不确定」）。

## 4. 视图词汇（决定交互形态）

| 类别 | 实际文案 |
|---|---|
| 状态档位 | 已适配 / 未适配 / 适配中（正在适配）/ 部分适配 / 适配失败 / 适配异常 |
| 摘要 | 「N 项异常 · 通过」（异常在前） |
| 入口 | 「诊断」「模块状态与管理」 |
| 操作 | 查看当前适配结果 / 查看适配诊断 / 清除适配缓存 |
| 结果提示 | 缓存已清除，请重启抖音重新校验 / 缓存已清除，正在重新检查 / 清除适配缓存失败 / 清除未完成，请查看 LSPosed 日志后重试 |
| 设置行 | 本地适配缓存 / 适配日志 / 缓存保护 / 缓存失效保护 |
| 过程语 | 后台静默适配 / 自动适配 / 本轮适配 / 适配进度 / 等待当前账号与适配就绪 / 当前适配尚未… |

## 5. 与我们实现的对照（已落地部分）

| DOUX 形态 | Gclean 落地 |
|---|---|
| 首启版本校验阻断弹窗 | `SettingsActivity.maybeShowCompatWarning()`：宿主版本不在适配表 → AlertDialog「版本超出适配表」+ 查看诊断 |
| 状态摘要「N 项异常 · 通过」 | 主页每宿主独立行「已连接 · 版本 · 已挂载 N 项」；弹窗总判断「已注入 · 已挂载 N · 已命中 M · 未适配 K」 |
| 逐项状态来自注入侧 | `HookRegistry` 台账（registered/hit/skip+原因），模块 App 不再扫 dex |
| provider publish + observer | provider 被可见性拦 → 显式广播 `StatusReceiver` + `onResume` 拉取；**observer 实时性未达成（限制：广播仅在宿主启动时发）** |
| 清除适配缓存 + 重启宿主提示 | 「清除适配缓存」→ remote prefs 命令位 → 宿主下次启动删 `gclean_dex*.cache`；Toast「已请求清除，请强停宿主 App 后重新打开」 |
| 适配日志 | 宿主侧 `files/gclean.log`（文件日志通道），模块 App 诊断文本引用 |
| 后台静默适配 | 注入时同步装 hook + 后台 10s dex 反查，对应「本轮适配」 |

## 6. 不确定清单

1. DOUX 的 provider 为何能跨可见性调用（未复现，可能依赖抖音的 QUERY_ALL_PACKAGES 或其它姿势）。
2. 「适配」失败后的重试/回滚策略（smali 未逐行读完）。
3. 「部分适配」的判定口径（疑似按 capKey 计数，未确认）。
