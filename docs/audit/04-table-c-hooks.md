# 表 C · hook 与版本分流（阶段 2）

**全局事实：代码里没有任何 versionName/versionCode 门控。** 适配靠「类/方法存在性」（找不到跳过+日志），
能力探测把不可用项从 UI 隐藏。"适配表"只在 README 兼容性一节。
`scope.list`=com.phoenix.read+com.kylin.read 与 TARGET_PACKAGES 一致（LF 已核）。
注册点唯一：GcleanModule.onPackageReady（仅主进程）。

| hook | 目标 | 宿主分流 | 开关门控 | 兜底链 | 探活日志 |
|---|---|---|---|---|---|
| AdConfigHook | Gson#fromJson ×4 | 无 | rewriter 按分类键 | 位置层 | config=N |
| AdConfigRewriter | 改写器 | 无 | enabledForField | — | 配置改写:/慢改写 |
| AdPositionHook | NsAdImpl+反查#checkAdAvailable | 实现类随版本自动 | shouldBlock | 配置层 | gate=/gate-discovered= |
| ExtraAdHook | banner×2/NsAdImpl×2/HongguoBanner | HongguoBanner 仅短剧 | hookFalseIf 运行时 | 位置层 | extra=N |
| SplashAdHook | 开屏 7 条+反查 manager | 类缺失即跳 | ⚠ **install 期 isOn("ad.splash")** | canShowScreenAd 公共闸 | splash=/splash-manager= |
| FloatCleanHook | 挂件/悬浮球/增长条/漫剧金币系 | 漫剧块共用流程 | hookNull 运行时 | 浮层兜底(仅 mainFloat) | purify=/INSTALL_RESULT |
| ExtraPurifyHook | 红包卡/tryAttach/mine/p1.f | p1 无目标=死分支 | 红包=pendant；mine；p1=mainFloat；**tryAttach 恒拦** | 浮层兜底 | 补充净化:N |
| FloatWindowPurifyHook | WindowManagerGlobal#addView | 无 | mainFloat | 兜底层本身 | 浮层兜底:/已移除 |
| DialogPurifyHook | Dialog#show | 无 | mainFloat | 浮层兜底 | 弹窗净化:已拦截 |
| NetAdBlockHook | getAllByName | 无 | ad.net | — | 拒绝解析（⚠从未出现） |
| AntiTamperHook | Reparo×2/UpdateManager#h | 漫剧 h() 未匹配 | **无开关恒拦** | — | 防反制:N |
| PlayQualityHook | configResolution/getSupportResolutions | 无 | play.quality 运行时 | 档位补 1080P | 画质 hook N |
| PlaySpeedHook | setSpeed/setPlaybackParams/play 重贴 | 无 | play.speed 运行时 | 三层互兜 | 倍速 arm N |
| BottomTabHook | BottomTabBarLayout#r3 | 无 | hiddenTabs 运行时 | 取不到文案放行 | 隐藏/保留 |
| RefreshRateHook | Window#setAttributes | 无 | refresh 运行时 | — | 解除锁定 |
| NativeSettingsEntry | KmpSettingsPageKt 行列表 | **仅短剧**（包名双检） | 无 | **无**（失败保留原列表） | 原生入口: |
| KylinSettingsEntry | 漫剧 SettingsActivity#onResume→插行 | **仅漫剧** | 无 | 仅 install()==0→浮层；**运行期失败无退回** | 漫剧入口: |
| SettingsEntryHook | 两 SettingsActivity#onResume→贴底行 | 漫剧兜底装 | 无 | 兜底层本身 | 设置入口: |
| RecyclerViewEntryHook | 停用未注册 | — | — | — | — |
| EntryGestureHook | 死代码未注册 | — | — | — | — |

## 兜底链

- 广告：配置层→位置层→补充闸门→网络层（四层独立）。
- 首页弹窗：p1.f（无类）→ z#h（仅短剧）→ Dialog.show → WindowManagerGlobal。
- 漫剧入口：置顶行→（仅安装期失败）底部浮层行。

## 已知问题

1. 无版本门控（设计使然）；「装上但无目标」：p1.f、漫剧 UpdateManager.h、MainFloat 7 候选。
2. 无重复注册（目标不重叠）。
3. 门控不一致：SplashAdHook install 期判断（违反踩坑 #7）；AntiTamper/tryAttach 恒拦无开关。
4. INSTALL_RESULT 对 growth.m 仅 growthCash>0 才登记 TRUE，两键全失败回落 Class.forName=假阳性风险。
5. 孤儿锚点：CAP_AD_CONFIG/CAP_PURIFY_PENDANT_TIPS/CAP_PURIFY_GROWTH_CASH（仅诊断统计）。
