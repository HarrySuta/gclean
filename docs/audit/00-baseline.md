# 阶段 0 · 冻结基线

- **基线点**：tag `pre-audit-20261205`（= `9c9a963`，master 顶端）
- **工作分支**：`audit/converge`（每个关注点一次提交）
- **回滚**：`git reset --hard pre-audit-20261205`
- **基线 APK**：`module/app/build/outputs/apk/release/app-release.apk`（编译通过，lint 0 error / 8 warning）
- **真机**：小米 2206122SC / Android 12 / KernelSU / Vector 2.2（adb `e411b8e5`）
  - 红果短剧 `com.phoenix.read` 7.4.7.32；红果漫剧 `com.kylin.read` 7.4.7.32

## 已知能工作的行为清单（基线口径）

来源：`docs/交接文档.md`、`docs/Gclean-设计与实现.md` 真机记录、项目记忆。
标注「⚠ 未实测」= 文档声称但缺最终证据，阶段 3 逐项重验。

### 入口链路

| # | 行为 | 证据 |
|---|---|---|
| E1 | 红果：Compose 设置页插「净果设置」原生行→弹宿主内面板 | 交接 §3.1；日志「原生入口: 已在设置页插入」 |
| E2 | 漫剧：设置页顶部兄弟位插行（路线 E）→同一面板 | 交接 §3.1；8eeb1a0 |
| E3 | 漫剧安装期失败退回浮层行（SettingsEntryHook） | GcleanModule 代码；⚠ 运行期失败不退回（仅日志） |
| E4 | 面板分级：4 分组卡片→二级开关，返回键回退，「×」关闭 | 交接 §3.2 |
| E5 | 面板深浅色随系统夜间模式 | 设计文档 §五之四 |

### 广告拦截

| # | 行为 | 证据 |
|---|---|---|
| A1 | 位置层 checkAdAvailable 按分类拦；21 个用户主动位永远放行 | 设计 §6：landscape_short_series_ad 每切集 3 次全拦 |
| A2 | 配置层 3 字段置 false + adAvailableConfig 替换/删键 | 设计 §6：4 字段+关 4 位 |
| A3 | 补充闸门 5 条（banner/sdk/joinRevert/听书×2）按开关置 false | ⚠ 未逐条实测 |
| A4 | 开屏/全屏（canShowScreenAd 等 7 条 + manager 反查） | ⚠ 拦截事件未逐一观察 |
| A5 | 网络层广告域名 DNS 置空（ad.net） | ⚠ 从未见「拒绝解析」日志，效果存疑 |
| A6 | 细粒度：关「竖屏中插」后 adAvailableConfig 4↔3 | 设计 §13.7 |
| A7 | 未知位置→ad.unknown 兜底 | e16bae6 |

### 界面净化

| # | 行为 | 证据 |
|---|---|---|
| P1 | 金币/红包挂件（红果 PendantController 返 null；漫剧 GoldCoinBox 置 GONE/triggerEvent/面板返 null） | purify=6/3；abda70a |
| P2 | 一键领挂件 tryShowFloatTips 返 null | 第四轮 |
| P3 | 首页悬浮窗 pages.main.z#h（红果）；漫剧 8 候选全未命中 | 交接 §四 |
| P4 | 继续观看悬浮球 FloatViewShowManager 返 null | 第四轮 |
| P5 | 增长条 l#m / qQgGq / tryShowLowTakeCashFloatingView | d07befd |
| P6 | 我的页推广格 isCellTypeShowable→false、hideMiniGame→true | fe988ea |
| P7 | 红包卡片 VideoRedPacketHolder 置 GONE（purify.pendant） | 636a69a |
| P8 | 金币宝盒 tryAttach no-op（**无开关恒拦**） | 636a69a |
| P9 | 首页推荐浮窗 p1#f 源头短路（⚠ 7.4.7.32 无此类，死分支） | 7d327cd；交接 §5.2 |
| P10 | Dialog.show 拦推广弹窗（purify.mainFloat）+控制层白名单 | 37231f8；⚠ 签到弹窗未实测 |
| P11 | 浮层兜底 WindowManagerGlobal.addView 700/1600/3200ms 扫文案移除 | f46d7be；⚠ 文案判据未校验（交接 §6E） |

### 底部导航与显示

| # | 行为 | 证据 |
|---|---|---|
| T1 | 隐藏底栏 tab（文案匹配 6 个），隐藏「福利」5→4 均分 | 设计 §11.1 |
| D1 | 强制高刷：清 preferredDisplayModeId | 设计 §7.1 |
| D2 | 强制 1080P：configResolution+档位表 | 44496c4；⚠ 菜单未截图 |
| D3 | 默认 1.5x 倍速三层 | ea15a1c；**⚠ 交接 §5.1：体感仍 1.0，未确认** |

### 配置与模块 App

| # | 行为 | 证据 |
|---|---|---|
| C1 | 配置=宿主 SP gclean_conf（shared.<key>），双宿主隔离，forceReload 即时 | 六轮真机 |
| C2 | remote file 旧配置自动迁移 | HookPrefs.readNow |
| C3 | 「重启应用生效」文案；写失败回滚 | d0fcf9e |
| C4 | 模块 App 纯状态页，唯一开关=隐藏图标（组件级） | SettingsActivity |
| C5 | 能力探测（APK 扫描 / Class.forName / INSTALL_RESULT），不支持自动隐藏 | 45df0a8 |
| C6 | 诊断含 unregisteredKeys 自检 | diagText |

### 基线即带病（阶段 3 重点）

1. 倍速体感 1.0（交接 §5.1）
2. p1.f 无目标类（§5.2）；签到弹窗未实测（§5.3）
3. NetAdBlock 效果未知（§6F）
4. 漫剧 UpdateManager.h() 未匹配（§6G）
5. 漫剧置顶运行期失败无浮层退回（代码证据）
6. AdConfigRewriter 字段→分类映射含猜（§6B）
