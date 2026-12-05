# 表 B · 配置键全集（阶段 2）

四档：`Live` 真驱动行为 / `Dead-on` 恒真名存实亡 / `Dead-off` 恒假分支死 / `Unknown` 隐式消费者待查。
存储现状：**宿主 SP `gclean_conf`**（每宿主一份，写 `shared.<key>`，值 "1"/"0"）。历史存储（remote file / 模块 App SP）只剩迁移与死代码。

## 开关键（HookPrefs.SWITCH_KEYS，22 个）

| key | 档 | 读方（行为） | 写方 | 迁移来源/备注 |
|---|---|---|---|---|
| `ad.series` | Live | shouldBlock(series 类位置) + enabledForField(3 字段) + hookFalseIf×3 | 面板「拦截短剧广告」 | 取代旧 `midroll` |
| `ad.feed` | Live | shouldBlock(recommend_video) + enabledForField(feed*) | 面板「拦截推荐流广告」 | |
| `ad.splash` | Live | shouldBlock(splash_ad)+enabledForField+**SplashAdHook.install 期判断** | 面板「拦截开屏广告」 | ⚠ install 期读一次 |
| `ad.comment` | Live | shouldBlock(2 位置)+enabledForField | 面板 | |
| `ad.content` | Live | shouldBlock(3 位置)+enabledForField | 面板 | |
| `ad.audio` | Live | shouldBlock(2 位置)+enabledForField+hookFalseIf×2 | 面板 | |
| `ad.reader` | Live | shouldBlock(8 位置)+enabledForField | 面板 | |
| `ad.unknown` | Live | shouldBlock(未登记位置)+enabledForField 兜底 | 面板 | |
| `ad.net` | Live | NetAdBlockHook | 面板 | |
| `ad.shortVideoAdEnable` | **Dead（写而不读）** | 无（enabledForField 改读 ad.series） | 面板随「拦截短剧广告」附写 | 旧「每字段一键」设计残留 |
| `ad.landscapeInsertAdEnable` | **Dead（写而不读）** | 同上 | 同上 | 同上 |
| `ad.enableMultiSeriesFlowAd` | **Dead（写而不读）** | 同上 | 同上 | 同上 |
| `purify.pendant` | Live | FloatCleanHook（挂件/漫剧金币/计划挂件/面板）+ExtraPurifyHook(红包卡) | 面板「屏蔽金币红包挂件」 | |
| `purify.pendantTips` | Live | FloatCleanHook.hookNull | 面板（与上同项） | |
| `purify.mainFloat` | Live | DialogPurify/ExtraPurify(p1.f)/FloatWindowPurify | 面板「屏蔽首页弹窗」 | |
| `purify.continueBall` | Live | FloatCleanHook.hookNull | 面板 | |
| `purify.growth.m` | Live | FloatCleanHook.hookNull("m") | 面板「屏蔽提现引导条」 | |
| `purify.growth.cash` | Live | FloatCleanHook.hookNull("tryShow…") | 同上（同项两键） | |
| `purify.mine` | Live | ExtraPurifyHook(mine cells×2) | 面板「精简我的页」 | |
| `refresh` | Live | HookPrefs.refresh→RefreshRateHook | 面板「强制高刷」 | 裸字段非 switches |
| `play.quality` | Live | PlayQualityHook×2 | 面板 | |
| `play.speed` | Live | PlaySpeedHook×3 | 面板 | |

## 非 SWITCH_KEYS 键

| key | 档 | 读方 | 写方 | 备注 |
|---|---|---|---|---|
| `tabs_hidden` | Live | HookPrefs.hiddenTabs→BottomTabHook；面板读写 | 面板 tab 行（逗号串） | |
| `separate` | **Dead-off** | apply() 解析进 `separate` 字段，**字段无人读**（scope() 恒 shared）；SettingsStore.readSeparate 系死代码 | 旧 UI 写；现无人写 | 分应用配置（六轮）废弃后的残留；**旧配置里残留 separate=1 已无害**（scope() 忽略） |
| `hide_icon` | **Dead（写而不读）** | HookPrefs.hideIcon 字段无人读；SettingsStore.readHideIcon 死代码 | 旧 UI 写 | 现状：SettingsActivity 直接读组件启用状态，不落配置 |
| 裸键 `midroll`/`pause`/`purify` 等旧前缀 | Unknown-历史残留 | HookPrefs.value() 第三级回落会读裸键（兼容迁移） | 无人再写 | 迁移只在宿主 SP 为空时从 remote file 搬；搬进来的旧键值（如 conf.xml dump 里的 `shared.midroll`）**不驱动任何行为但也不清理** |
| `<包名>.<key>`（com.phoenix.read.*） | Dead-off | value() 回落链还支持 scope 前缀，但 scope() 恒 shared 故**永不命中** | 旧分应用 UI 曾写 | 残留无害，属于「旧前缀残值」 |

## 孤儿键与漂移汇总

1. **写而不读**：`ad.shortVideoAdEnable`、`ad.landscapeInsertAdEnable`、`ad.enableMultiSeriesFlowAd`——面板多键写入设计的遗留（配置层实际按 `ad.series` 等分类键判定）。用户关「拦截短剧广告」时它们一起写 0，但**没有任何代码读它们**。
2. **只解析不消费**：`separate`、`hide_icon`。
3. **旧键残值污染**：`shared.midroll`、`shared.purify`、`shared.ad.landscape_short_series_pause_ad`（按位置命名的旧细粒度键，§13.2 时代）等存在于真实配置文件（根 `conf.xml` dump 实证），无清理逻辑。读取端回落链会**读到**裸键/旧键值但仅当新键缺失——由于 value() 先查 `shared.<key>`，旧值只在新键缺失时参与，而新键缺失时默认 true，旧值"1"无变化、"0"会被误读为关闭！**残值 `shared.<裸键>=0` 可以隐性关掉同名新键的功能**（如裸 `refresh=0`）。这是真实风险，阶段 3 验证 B-S3。
4. **类型漂移**：未发现（全部 "1"/"0" 字符串）。
5. **远程偏好 / XSharedPreferences**：本项目未使用 XSharedPreferences；remote file（gclean.conf）现仅作**迁移源**（HookPrefs.readNow）与 SettingsStore 死代码的同步目标。
