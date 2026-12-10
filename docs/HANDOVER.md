# 项目交接文档

> 面向接手者（开发者 / AI）。目标：看完本文即可独立继续开发、构建、发布。

---

## 一、项目概述

**净果 Gclean** 是一个 Android **Xposed 模块**（LSPosed / libxposed API 102），用于拦截红果短剧（`com.phoenix.read`）中的插播广告与界面推广元素。

**核心能力**

| 分类 | 内容 |
|---|---|
| 广告拦截 | 切集插播 · 暂停位 · 片尾 · 角标 · 阅读器 · 听书 · 信息流 |
| 界面净化 | 红包金币挂件 · 继续看悬浮球 · 增长条 · 首页弹窗 · 我的页推广 |
| 会员权益 | VIP 标识 · 付费章节 · TTS · 离线（**本地判定**，不改订单/票据/服务端校验） |
| 导航与显示 | 底栏 tab 显隐 · 强制高刷 · 1080P |
| 系统与安全 | 禁下拉刷新 · 禁更新提示 · 禁评价弹窗 · 反环境检测（Java 层） |

**设计原则**

- 只拦用户未主动触发的广告；**激励视频不拦**（用户主动点击）。
- 适配按**类与方法的存在性**判定，不锁版本号。版本超出适配范围时功能静默跳过，状态栏显示原因。
- 会员权益为本地判定链，不伪造订单、票据或服务端校验结果。

---

## 二、当前状态

### 2.1 已实现

- 全部 5 组功能开关（面板 5 组 / 23 个细粒度键 / 20 个能力键），功能生效率 **100%**
- 宿主内设置面板（分组开关、功能生效率、逐项明细、日志查看与复制）
- 模块 App（状态展示、兼容性检查、恢复默认配置、清除适配缓存、隐藏桌面图标）
- 命令通道：**remote prefs + 定向广播** 双通道，serial 去重（红果在跑立即生效，没开则下次启动补执行）
- 配置真源收敛：`HostConfig`（宿主 `gclean_conf`）为唯一开关真源
- 图标：赤陶渐变圆缺（矢量，含 Android 13+ 单色主题图标）

### 2.2 已修复的缺陷（17 处 + 本轮）

**P0（用户设置被架空 / 功能漏装）**

| # | 缺陷 | 修法 |
|---|---|---|
| D1 | 读配置失败被当成「空配置 = 全部默认开」，用户设置被静默架空 | `HostConfig.readAll` 失败返回 `null`；`readNow` 保留上次快照、不置就绪 |
| D2 | 「强制高刷」读一个从未被赋值的死字段，开关永久失效 | 改读 `isOn(KEY_REFRESH)`，删死字段 |
| D3 | 注释与实现的默认值不一致 | 统一为默认开，`DEFAULT_OFF` 集合留作扩展点 |
| I1 | 五组 hook 共用一个 try，一处异常全灭 | 每组独立 try/catch |
| F1 | fail-open 双标（部分拦截体只判 `isOn`） | `isOn()` 收口：**未就绪一律不动作** |

**P1（稳定性 / 可诊断性）**

| # | 缺陷 | 修法 |
|---|---|---|
| I2 | Application 晚到 750ms 就永久放弃 | 重试窗口 → 6.4s |
| I3 | 广播接收器「先置位后注册」，失败无重试 | 注册成功才置位 |
| F7 | 广播异常冒泡到宿主 ActivityThread（可能带崩） | `onReceive` 包 try/catch |
| F3 | 位置层缓存只存一个实现类 → 「首启全挂、之后挂一半」 | 缓存逗号分隔的**全部**实现类 |
| F5 | hook 失败只打 debug（被 MIUI 吞掉） | 7 处提到 `warn` |

**P2（架构债）**

| # | 缺陷 | 修法 |
|---|---|---|
| F4a | `SplashAdHook` 盲挂所有零参 boolean | 按**接口签名精确对齐** |
| F4b | `FloatCleanHook` 盲挂同名重载 | 只接受引用返回 + 上限 3 条 |
| S1 | `REMOTE_STATUS` 死通道 | 标记 `@Deprecated` 并移除调用 |
| S2 | `apply()` 非原子，读者见中间态 | `hiddenTabs` 改 volatile 不可变集合整体替换 |
| S3 | `hit()` 与 `mounted()` 不同步，HIT 可能回退 | 同一把锁 |
| S4 | 日志锁外写文件，早期日志丢失 | 整段持有锁 |
| S5 | 未就绪期热路径反复读 SP | 无 Context 时按 TTL 跳过 |
| D4 | verbose 开关双真源 | 收敛到 `HostConfig`，命令通道下发 |

**本轮新增修复**

- 「清除适配缓存」在红果未运行时无效 → 双通道 + serial 去重
- 清除适配缓存后重复触发检测 → 弹窗**一显示就标记完成**
- 中文 UI 回落英文 → `resourceConfigurations` 必须写 `zh-rCN`（写 `zh` 不匹配 `values-zh-rCN`）
- 滑动卡顿 → 删除 `dispatchChildAttached` 热路径上的诊断探针
- 状态页未启用时误显示「已适配」→ 改为「模块未启用」
- 广告拦截范围文案错误（金币入口误写为不拦）→ 已更正

### 2.3 已知 Bug / 验证空白

| 项 | 状态 |
|---|---|
| **全选/全不选逻辑** | 已改为「统一覆盖所有开关（含 tab）+ 危险操作确认」，**未上机实测** |
| **清除适配缓存** | 逻辑已修（双通道），**未完整实测「红果未开时」的全链路** |
| **返回键问题** | 未定位（历史对话提及，尚未复现） |
| **滑动流畅度** | 已删探针，**未做帧率对比实测** |
| 会员权益深度 | 只验了 VIP 徽标，未实测付费章节/TTS/离线解锁 |
| 评价弹窗拦截 | 服务端不定时下发，本轮未出现，无法实测 |
| 长时间稳定性 | 未做压力测试 |
| 多宿主兼容 | 只测了红果 7.4.7.32 一台机 |

---

## 三、技术栈与工具链

| 项 | 值 |
|---|---|
| 语言 | Kotlin + Java |
| UI | Jetpack Compose + miuix 组件库 |
| **Xposed API** | **libxposed API 102**（LSPosed 2.x / Vector 2.2） |
| 构建 | Gradle 9.7.1 + AGP，`assembleRelease`（R8 minify + 资源瘦身） |
| JDK | 17 |
| minSdk / targetSdk | 29（Android 10）/ 36 |
| ABI | 仅 `arm64-v8a` |
| 语言资源 | `zh-rCN` / `zh-rTW` / `zh-rHK` / `en` |
| 反编译 | apktool（资源）、jadx / CFR（Java）、Frida（动态） |
| 自动化 | Python 3.12 + uiautomator2（UI 测试）、adb |
| 设备 | 小米 12S Pro（`2206122SC`），Android 12，Vector 2.2 |

**关于原 SukiSU 底座**

- UI 层整包移植自 [SukiSU Nova](https://github.com/SukiSU-Ultra/SukiSU-Ultra)（GPL-3.0），已掏空业务层（`ui/screen` 从 226 → 14 文件）。
- `Natives.kt` / `Kernels.kt` 为纯桩，只为让 UI 代码原样编译。
- **计划更换底座**：抽出 `:ui-base` 模块，定义 `ModuleHomeCard` / `ModuleSettingsPage` / `ModuleAboutExtra` 三个扩展点，把 `LocalGcleanPageOpener` 退化为 `LocalPageOpener` 由实现方注入。工作量约半天到一天。
- 包名建议从 `com.sukisu.nova`（已改 `dev.gclean.app`）继续向独立命名空间迁移，避免与真 SukiSU 管理器混淆。

---

## 四、GitHub 仓库信息

| 仓库 | 用途 | 分支 | 维护方式 |
|---|---|---|---|
| **[HarrySuta/gclean](https://github.com/HarrySuta/gclean)** | **主仓库**：源码 + 文档 | `main` | 手动推代码、维护 README/文档 |
| **[Xposed-Modules-Repo/io.github.harrysuta.gclean](https://github.com/Xposed-Modules-Repo/io.github.harrysuta.gclean)** | **收录仓库**：LSPosed 模块站唯一数据源 | `main` | **手动维护**（发 Release、同步 README/SUMMARY） |

> ⚠️ **模块站只读收录仓库。主仓库发多少次 Release 都不会同步过去。**

**曾经存在、已删除的**：`HarrySuta/gclean-releases`（多余的发布仓库）、`master` / `audit/converge` 分支、`1-1.0.0` / `pre-audit-20261205` 标签。

### 发布流程（每次发版都要做，共 4 步）

| # | 仓库 | 动作 |
|---|---|---|
| 1 | 主仓库 | 推 `main`（代码 + 文档） |
| 2 | 主仓库 | 建 Release（tag `VersionCode-VersionName`，如 `2-1.1.0`）+ APK —— 仅 GitHub 展示用 |
| 3 | **收录仓库** | **建同名 Release**（同 tag + APK）—— 模块站从这里读取 |
| 4 | **收录仓库** | **手动同步 `README.md` 与 `SUMMARY`**（不会自动），它们决定模块站展示的描述 |

**铁律**

- 仅编辑/替换 Release 附件，bot 感知不到 —— **必须新建 Release**。
- 仓库内**不要上传源代码**（官方明确不需要），只需 `README.md` / `SUMMARY` / Release + APK。
- 仓库不完整（incomplete）不会被展示。
- 官方文档：仓库更新自动触发构建，**约 3 个工作日内**上架展示（版本号刷新有延迟，README/SUMMARY 即时生效）。

---

## 五、开发流程

### 5.1 构建

```bash
cd module
./gradlew --console=plain assembleRelease
# 产物：module/app/build/outputs/apk/release/app-release.apk（约 4.5MB）
```

⚠️ Windows 提交的 `gradlew` 会丢可执行位。CI 里已 `chmod +x` 兜底；本地改脚本后记得 `git update-index --chmod=+x module/gradlew`。

### 5.2 安装（MIUI 注意）

`adb install` 会被 MIUI 会话式安装器拦截（`INSTALL_FAILED_USER_RESTRICTED`，且**不弹窗**）。改用：

```bash
adb push app-release.apk /data/local/tmp/gclean.apk
adb shell pm install -r -g /data/local/tmp/gclean.apk
```

### 5.3 测试

- `tools/audit/*.py` 为历史测试脚本（含设备序列号与本地路径，**不要入库**）。
- UI 自动化用 `uiautomator2`；**Compose 行的点击要用无障碍 `el.click()`，`input tap` 坐标常点不到**。
- 日志判定用 **ASCII 特征**（`install summary` / `switches=`），Python 读 logcat 中文会乱码。

### 5.4 配置文件

| 文件 | 位置 | 用途 |
|---|---|---|
| `gclean_conf` | 宿主 `shared_prefs/` | **唯一开关真源**（`<scope>.<key>`） |
| `gclean_meta` | 宿主 `shared_prefs/` | 一次性命令的 serial 去重标记 |
| `gclean_adapt` | 宿主 `shared_prefs/` | 适配检测标记（`done_<versionCode>` / `force_scan`） |
| `gclean_dex*.cache` | 宿主 `dataDir` | 位置层 / DexIndex 的 dex 扫描缓存 |
| remote prefs `gclean_commands` | 框架层 | 一次性命令通道（**App 写 / Hook 读**） |
| `signing.properties` | `module/keystore/` | 签名凭据（**禁止入库**，已在 `.gitignore`） |

**默认值口径**：`HookPrefs.DEFAULT_OFF` 决定「键缺失时是否默认关」（当前为空 = 全部默认开）。`isOn()` 是所有拦截体的统一入口，未就绪一律返回 false（不动作）。

### 5.5 清除适配缓存

1. 模块 App 点按钮 → `StatusStore.requestCommand(c, "clear")`
2. 双通道投递：定向广播（红果在跑则立即执行）+ remote prefs 暂存（红果没开则下次启动执行）
3. 注入侧 `executeCommand` 按 serial 去重后：`clearHostCaches(ai)` 删 `gclean_dex*.cache` + `AdaptDialog.requestRescan(ctx)` 置 `force_scan=true`
4. 下次宿主启动时重新扫描 dex 并重建缓存

### 5.6 恢复默认配置

走同一条命令通道（`reset`），注入侧执行 `HostConfig.clearAll(ctx)` + `HookPrefs.forceReload()`。

---

## 六、待办事项

### 6.1 待修 Bug

| 优先级 | 项 |
|---|---|
| P0 | 全选/全不选逻辑（已改代码，需上机实测） |
| P0 | 清除适配缓存在「红果未开」场景的全链路实测 |
| P1 | 返回键问题（未复现，需定位） |
| P1 | 滑动流畅度（已删探针，需帧率对比） |
| P1 | 会员权益深度实测（付费章节 / TTS / 离线） |
| P2 | 评价弹窗拦截实测（等服务端下发） |
| P2 | 长时间稳定性 / 压力测试 |
| P2 | 多宿主兼容（漫剧已移除，但可考虑其他宿主） |

### 6.2 计划中的新功能

> 以下为提出但**尚未开始**的功能，无现有代码、设计或挂点。若要实现，需要先在红果里定位对应的交互入口。

- 自定义剪刀石头布
- 自定义骰子
- 阻断已读上报

### 6.3 UI / 文档优化

- **真机截图**（2-3 张：设置面板、广告拦截前后、模块站封面）—— 对模块站点击率影响最大
- 按钮布局观感实拍验证（主按钮整行 + 两按钮并排弱化，已改未验）
- 底栏动态 tab 生成实测
- 日志框滚动 + 复制按钮实测
- UI 底座抽取（见 §3「关于原 SukiSU 底座」）

### 6.4 工程化

- CI 警告清理（Gradle deprecated API）
- `gclean-1.1.0-release.apk` 资产名（当前是 `app-release.apk`，`gh release upload` 的重命名参数未生效）

---

## 七、其他有用信息

### 7.1 模块作用域

- **静态声明**：`AndroidManifest` 里的 `<meta-data android:name="xposedscope">`，LSPosed 管理器里无需手动勾选。
- 目标包：`com.phoenix.read`（红果短剧）。
- 已移除：`com.kylin.read`（红果漫剧）—— 文档里相关记录仅作历史留档。

### 7.2 宿主适配

| 版本 | 状态 |
|---|---|
| 7.4.7.32（`74732`） | 全功能，已实测 |
| 7.2.5.32 | 可注入，设置入口为底部浮层 |

适配依据类 / 方法的存在性。主要挂点：
- `checkAdAvailable`（位置层广告判定）
- `com.dragon.read.pages.main.z`（首页弹窗）
- `PrivilegeManager`（会员权益链）
- `UpdateManager`（更新提示）
- `WindowManagerGlobal.addView`（浮层兜底，不依赖宿主类名）

### 7.3 LSPosed 收录标准

**硬性要求（缺一不可）**

| # | 要求 | 我们 |
|---|---|---|
| 1 | 仓库名 = 模块包名 | `io.github.harrysuta.gclean` |
| 2 | 描述非空（= 模块显示名） | 「净果 Gclean」 |
| 3 | ≥1 个有效 Release | `2-1.1.0` |
| 4 | Release 含 ≥1 APK | 有 |
| 5 | Tag = `[version code]-[version name]` | `2-1.1.0` |

**仓库内必须有的元数据文件**

| 文件 | 作用 | 我们 |
|---|---|---|
| `README.md` | 模块完整描述 | ✅ |
| `SUMMARY` | 摘要，**显示在首页** | ✅ |
| `SOURCE_URL` | 源码链接 | ✅ |

**Application ID 规则**：反向域名必须是自己拥有的域名（需 TXT 记录验证），或用 `io.github.{username}` 前缀。我们用后者。

**其他**

- 仓库内**不要上传源代码**。
- Repository Description **无法通过 API 更新**，必须在浏览器手动改。
- 来源：`github.com/Xposed-Modules-Repo` 组织页 + `Xposed-Modules-Repo/submission`。

### 7.4 架构铁律（踩过的坑，勿重复）

> **Injected Remote Preferences 是只读实现；调用 `edit()` 会抛 `UnsupportedOperationException`。写入应由模块 App 完成。**
> —— NPatch Remote API 文档 / libxposed 语义

由此推出三条：

1. **remote prefs 只能 App 写、Hook 读** —— Hook 侧写必崩。
2. **一次性命令的幂等靠 Hook 侧记 serial**（写宿主本地 `gclean_meta`），**不能靠清零 remote prefs**。
3. **不要引入第二条通道来绕第 1 条** —— 广播/ContentProvider 双通道必有竞态。当前的「广播 + remote prefs」是**并列**关系（一个即时、一个离线兜底），靠 serial 去重保证只执行一次。

**其他历史教训**

- `resourceConfigurations` 必须写完整 BCP-47（`zh-rCN`），写 `zh` 会把 `values-zh-rCN` 整个过滤掉。
- MIUI 的 `adb install` 走会话式安装器会被拦且**不弹窗**，用 `pm install`。
- Python 读 logcat 中文会乱码，判定用 ASCII 特征。
- Compose 行的点击用 u2 的无障碍 `el.click()`，`input tap` 坐标常点不到。
- 判断「是否模块致病」必须做**无模块对照实验**（卸载模块测一遍），只靠模块内开关 A/B 会误判。

### 7.5 目录结构

```
module/
  app/src/main/java/
    dev/gclean/app/      ← UI 层（Compose，源自 SukiSU Nova）
    dev/gclean/module/   ← 注入层（hook / 配置 / 命令）
  app/src/main/res/      ← 资源（含图标、4 种语言）
docs/                    ← 架构说明、功能清单、UI 规范、本文件
```

### 7.6 许可与署名

MIT。UI 基座及多个 hook 借鉴自 GPL-3.0 项目（SukiSU Nova、mytomato、readguo、hongguo、clear-tomato），**署名与许可声明依法保留**，详见 README 致谢与各源码文件注释。


---

*文档生成于 2026-12-10，最近更新：修正发布流程与 LSPosed 收录标准。*
