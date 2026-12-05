# 机械门扫描报告（阶段 1）

> 自动生成：`tools/audit/mech_gate.py`。全部条目只算**候选**，
> 是否删除/合并以阶段 3 运行时证据为准。


## 1. 未使用 import（候选）

- `module/app/src/main/java/dev/gclean/module/GcleanModule.java` `import dev.gclean.module.hooks.RecyclerViewEntryHook;`
- `module/app/src/main/java/dev/gclean/module/InHostPanel.java` `import android.widget.CompoundButton;`
- `module/app/src/main/java/dev/gclean/module/InHostPanel.java` `import java.util.LinkedHashMap;`
- `module/app/src/main/java/dev/gclean/module/hooks/EntryGestureHook.java` `import dev.gclean.module.HookPrefs;`
- `module/app/src/main/java/dev/gclean/module/hooks/ExtraAdHook.java` `import dev.gclean.module.HookPrefs;`
- `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java` `import android.content.Intent;`
- `module/app/src/main/java/dev/gclean/module/ui/SettingsActivity.java` `import android.widget.CompoundButton;`
- `module/app/src/main/java/dev/gclean/module/ui/SettingsActivity.java` `import dev.gclean.module.GcleanLog;`
- `module/app/src/main/java/dev/gclean/module/ui/SettingsActivity.java` `import dev.gclean.module.HookPrefs;`

## 2. 未使用 private 成员（候选）

- `module/app/src/main/java/dev/gclean/module/HookPrefs.java:216` `readFromProvider`
- `module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java:46` `CONFIG_PKG_PREFIX`
- `module/app/src/main/java/dev/gclean/module/hooks/BottomTabHook.java:112` `attachLongPress`
- `module/app/src/main/java/dev/gclean/module/hooks/FloatCleanHook.java:36` `CLS_MAIN_FLOAT`
- `module/app/src/main/java/dev/gclean/module/hooks/FloatCleanHook.java:63` `GROWTH_ENTRIES`
- `module/app/src/main/java/dev/gclean/module/hooks/KylinSettingsEntry.java:47` `ID_SUB`
- `module/app/src/main/java/dev/gclean/module/hooks/PlaySpeedHook.java:35` `ORIGINAL`

## 3. 注释掉的代码（候选）

- `module/app/src/main/java/dev/gclean/module/GcleanModule.java:169` // RecyclerViewEntryHook.install(this, cl);

## 4. 迭代残留标记（TODO/停用/暂时…）

- `module/app/src/main/java/dev/gclean/module/GcleanModule.java:167` // 暫时停用：往宿主的 RecyclerView 里插项，ViewHolder 类型不匹配会把设置页搞崩。
- `module/app/src/main/java/dev/gclean/module/HookPrefs.java:123` * <p>分应用配置已经废弃（配置改成每个宿主各存一份，天然隔离）。
- `module/app/src/main/java/dev/gclean/module/hooks/FloatCleanHook.java:36` /** 首页悬浮窗（继续看旧实现）。 */
- `module/app/src/main/java/dev/gclean/module/hooks/NativeSettingsEntry.java:159` // 暫时只在红果短剧插：漫剧虽然也有 KmpSettingsPageKt，但它的设置页是

## 5. 配置键交叉引用

| key | 定义于 SWITCH_KEYS | 读点 | 写点 |
|---|---|---|---|
| `.` |  | - | module/app/src/main/java/dev/gclean/module/InHostPanel.java, module/app/src/main/java/dev/gclean/module/ui/SettingsStore.java |
| `0` |  | - | module/app/src/main/java/dev/gclean/module/ui/SettingsStore.java |
| `1` |  | - | module/app/src/main/java/dev/gclean/module/ui/SettingsStore.java |
| `<dynamic shared.*>` |  | - | module/app/src/main/java/dev/gclean/module/InHostPanel.java, module/app/src/main/java/dev/gclean/module/ui/SettingsStore.java |
| `L` |  | - | module/app/src/main/java/dev/gclean/module/dex/DexIndex.java |
| `ad.` |  | module/app/src/main/java/dev/gclean/module/Constants.java | - |
| `ad.audio` | Y | module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java | - |
| `ad.comment` | Y | module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java | - |
| `ad.content` | Y | module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java | - |
| `ad.enableMultiSeriesFlowAd` | Y | - | - |
| `ad.feed` | Y | module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java | - |
| `ad.landscapeInsertAdEnable` | Y | - | - |
| `ad.net` | Y | module/app/src/main/java/dev/gclean/module/hooks/NetAdBlockHook.java | - |
| `ad.reader` | Y | module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java | - |
| `ad.series` | Y | module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java | - |
| `ad.shortVideoAdEnable` | Y | - | - |
| `ad.splash` | Y | module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java, module/app/src/main/java/dev/gclean/module/hooks/SplashAdHook.java | - |
| `ad.unknown` | Y | module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java | - |
| `audio_info_flow_ad` |  | - | module/app/src/main/java/dev/gclean/module/Constants.java |
| `comment_list_ad` |  | - | module/app/src/main/java/dev/gclean/module/Constants.java |
| `page_front_ad` |  | - | module/app/src/main/java/dev/gclean/module/Constants.java |
| `play.quality` | Y | module/app/src/main/java/dev/gclean/module/hooks/PlayQualityHook.java | - |
| `play.speed` | Y | module/app/src/main/java/dev/gclean/module/hooks/PlaySpeedHook.java | - |
| `purify.continueBall` | Y | - | - |
| `purify.growth.cash` | Y | - | - |
| `purify.growth.m` | Y | - | - |
| `purify.mainFloat` | Y | module/app/src/main/java/dev/gclean/module/hooks/DialogPurifyHook.java, module/app/src/main/java/dev/gclean/module/hooks/ExtraPurifyHook.java, module/app/src/main/java/dev/gclean/module/hooks/FloatWindowPurifyHook.java | - |
| `purify.mine` | Y | module/app/src/main/java/dev/gclean/module/hooks/ExtraPurifyHook.java | - |
| `purify.pendant` | Y | module/app/src/main/java/dev/gclean/module/hooks/ExtraPurifyHook.java, module/app/src/main/java/dev/gclean/module/hooks/FloatCleanHook.java | - |
| `purify.pendantTips` | Y | - | - |
| `reader_gold_coin_popup` |  | - | module/app/src/main/java/dev/gclean/module/Constants.java |
| `recommend_video` |  | - | module/app/src/main/java/dev/gclean/module/Constants.java |
| `story_ad` |  | - | module/app/src/main/java/dev/gclean/module/Constants.java |

## 6. 跨文件重复代码块（6 行窗口，候选）

- `import android.widget.CompoundButton; import android.widget.LinearLayout; import android.w…`
  - `module/app/src/main/java/dev/gclean/module/InHostPanel.java:12`
  - `module/app/src/main/java/dev/gclean/module/ui/SettingsActivity.java:17`
- `} private static Class<?> load(ClassLoader cl, String name) { try { return Class.forName(n…`
  - `module/app/src/main/java/dev/gclean/module/hooks/BottomTabHook.java:180`
  - `module/app/src/main/java/dev/gclean/module/hooks/FloatCleanHook.java:285`
- `private static Class<?> load(ClassLoader cl, String name) { try { return Class.forName(nam…`
  - `module/app/src/main/java/dev/gclean/module/hooks/BottomTabHook.java:181`
  - `module/app/src/main/java/dev/gclean/module/hooks/FloatCleanHook.java:286`
- `import java.lang.reflect.Method; import java.lang.reflect.Modifier; import dev.gclean.modu…`
  - `module/app/src/main/java/dev/gclean/module/hooks/ExtraPurifyHook.java:5`
  - `module/app/src/main/java/dev/gclean/module/hooks/FloatCleanHook.java:6`
- `import android.widget.LinearLayout; import android.widget.TextView; import java.lang.refle…`
  - `module/app/src/main/java/dev/gclean/module/hooks/KylinSettingsEntry.java:7`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:11`
- `import android.widget.TextView; import java.lang.reflect.Method; import dev.gclean.module.…`
  - `module/app/src/main/java/dev/gclean/module/hooks/KylinSettingsEntry.java:8`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:12`
- `import java.lang.reflect.Method; import dev.gclean.module.Constants; import dev.gclean.mod…`
  - `module/app/src/main/java/dev/gclean/module/hooks/KylinSettingsEntry.java:9`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:13`
- `Method onResume = HookUtil.methodOf(activity, "onResume"); if (onResume == null) { return …`
  - `module/app/src/main/java/dev/gclean/module/hooks/KylinSettingsEntry.java:53`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:55`
- `.setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE) .intercept(chain -> { Object r…`
  - `module/app/src/main/java/dev/gclean/module/hooks/KylinSettingsEntry.java:65`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:67`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:65`
- `package dev.gclean.module.hooks; import java.lang.reflect.Method; import dev.gclean.module…`
  - `module/app/src/main/java/dev/gclean/module/hooks/PlayQualityHook.java:1`
  - `module/app/src/main/java/dev/gclean/module/hooks/PlaySpeedHook.java:1`
- `TextView title = new TextView(ctx); title.setText("净果设置"); title.setTextSize(15); title.se…`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:213`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:123`
- `title.setText("净果设置"); title.setTextSize(15); title.setTextColor(0xFF141414); title.setTyp…`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:214`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:124`
- `title.setTextSize(15); title.setTextColor(0xFF141414); title.setTypeface(Typeface.DEFAULT_…`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:215`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:125`
- `title.setTextColor(0xFF141414); title.setTypeface(Typeface.DEFAULT_BOLD); title.setLayoutP…`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:216`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:126`
- `title.setTypeface(Typeface.DEFAULT_BOLD); title.setLayoutParams(new LinearLayout.LayoutPar…`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:217`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:127`
- `title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT…`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:218`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:128`
- `ViewGroup.LayoutParams.WRAP_CONTENT, 1f)); row.addView(title); TextView arrow = new TextVi…`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:219`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:129`
- `row.addView(title); TextView arrow = new TextView(ctx); arrow.setText("›"); arrow.setTextS…`
  - `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java:220`
  - `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java:130`

## 7. 逐文件 git 首末提交（表 A 素材）

| 文件 | 首次 | 最后 |
|---|---|---|
| `module/app/src/main/java/dev/gclean/module/CapabilityProbe.java` | 45df0a8 2026-12-04 能力探测 + 细粒度配置 + 分级 UI | 6e6a338 2026-12-05 能力探测补全新增功能，倍速改无条件替换 |
| `module/app/src/main/java/dev/gclean/module/ConfigProvider.java` | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 |
| `module/app/src/main/java/dev/gclean/module/Constants.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 |
| `module/app/src/main/java/dev/gclean/module/GcleanLog.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 |
| `module/app/src/main/java/dev/gclean/module/GcleanModule.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | f46d7be 2026-12-05 add floating promo window purifier (mytomato approach, no host class dependency) |
| `module/app/src/main/java/dev/gclean/module/HookPrefs.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 1a271d2 2026-12-05 播放调优：解锁 1080P 画质 + 默认 1.5x 倍速（mytomato 挂点） |
| `module/app/src/main/java/dev/gclean/module/HostConfig.java` | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 |
| `module/app/src/main/java/dev/gclean/module/InHostPanel.java` | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 | 6e6a338 2026-12-05 能力探测补全新增功能，倍速改无条件替换 |
| `module/app/src/main/java/dev/gclean/module/PerfStats.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 |
| `module/app/src/main/java/dev/gclean/module/UiSchema.java` | 76e6678 2026-12-05 宿主弹窗改分级结构，与 App 内一致 | 6e6a338 2026-12-05 能力探测补全新增功能，倍速改无条件替换 |
| `module/app/src/main/java/dev/gclean/module/dex/DexIndex.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 5f0a6fe 2026-12-05 Phase2: 开屏与全屏广告 hook + dex 扫描改文件缓存 |
| `module/app/src/main/java/dev/gclean/module/hooks/AdConfigHook.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 |
| `module/app/src/main/java/dev/gclean/module/hooks/AdConfigRewriter.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 18a5f8b 2026-12-05 fix: config layer and extra gate now honor switches |
| `module/app/src/main/java/dev/gclean/module/hooks/AdPositionHook.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | e16bae6 2026-12-05 位置过滤改为黑名单放行 + 搬入 21 个被动广告位清单 |
| `module/app/src/main/java/dev/gclean/module/hooks/AntiTamperHook.java` | 636a69a 2026-12-05 新增防反制与补充净化（来自参考项目） | 636a69a 2026-12-05 新增防反制与补充净化（来自参考项目） |
| `module/app/src/main/java/dev/gclean/module/hooks/BottomTabHook.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 |
| `module/app/src/main/java/dev/gclean/module/hooks/DialogPurifyHook.java` | 37231f8 2026-12-05 通用弹窗净化：hook Dialog.show 拦推广类弹窗 | 44496c4 2026-12-05 画质与倍速改用实测挂点（configResolution + PlaybackParams.setSpeed） |
| `module/app/src/main/java/dev/gclean/module/hooks/EntryGestureHook.java` | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 |
| `module/app/src/main/java/dev/gclean/module/hooks/ExtraAdHook.java` | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 | b656348 2026-12-05 自查修复：倍速改应用层兜底 + 补充闸门改动态开关 |
| `module/app/src/main/java/dev/gclean/module/hooks/ExtraPurifyHook.java` | 636a69a 2026-12-05 新增防反制与补充净化（来自参考项目） | 7d327cd 2026-12-05 add upstream block for main recommend float (p1.f TOAST_*) |
| `module/app/src/main/java/dev/gclean/module/hooks/FloatCleanHook.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | b656348 2026-12-05 自查修复：倍速改应用层兜底 + 补充闸门改动态开关 |
| `module/app/src/main/java/dev/gclean/module/hooks/FloatWindowPurifyHook.java` | f46d7be 2026-12-05 add floating promo window purifier (mytomato approach, no host class dependency) | f46d7be 2026-12-05 add floating promo window purifier (mytomato approach, no host class dependency) |
| `module/app/src/main/java/dev/gclean/module/hooks/HookUtil.java` | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 | b656348 2026-12-05 自查修复：倍速改应用层兜底 + 补充闸门改动态开关 |
| `module/app/src/main/java/dev/gclean/module/hooks/KylinSettingsEntry.java` | 8eeb1a0 2026-12-05 漫剧设置页置顶原生观感的行（路线 E） | 6ea44d5 2026-12-05 UI 优化：全选按钮挪到右上角 + 修 4 个逻辑问题 |
| `module/app/src/main/java/dev/gclean/module/hooks/NativeSettingsEntry.java` | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 | 5b4b37f 2026-12-05 修漫剧设置页崩溃：原生入口只在红果短剧插 |
| `module/app/src/main/java/dev/gclean/module/hooks/NetAdBlockHook.java` | 836a059 2026-12-05 网络层广告拦截：广告 SDK 域名 DNS 拒绝解析 | 836a059 2026-12-05 网络层广告拦截：广告 SDK 域名 DNS 拒绝解析 |
| `module/app/src/main/java/dev/gclean/module/hooks/PlayQualityHook.java` | 1a271d2 2026-12-05 播放调优：解锁 1080P 画质 + 默认 1.5x 倍速（mytomato 挂点） | 44496c4 2026-12-05 画质与倍速改用实测挂点（configResolution + PlaybackParams.setSpeed） |
| `module/app/src/main/java/dev/gclean/module/hooks/PlaySpeedHook.java` | 1a271d2 2026-12-05 播放调优：解锁 1080P 画质 + 默认 1.5x 倍速（mytomato 挂点） | ea15a1c 2026-12-05 speed: reapply after play start as third safety net |
| `module/app/src/main/java/dev/gclean/module/hooks/RecyclerViewEntryHook.java` | 9c414be 2026-12-05 修三处导致漫剧无入口/模块卡顿的问题 | a72f31a 2026-12-05 停用 RecyclerView 插桩（会崩），入口按包名分流 |
| `module/app/src/main/java/dev/gclean/module/hooks/RefreshRateHook.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 |
| `module/app/src/main/java/dev/gclean/module/hooks/SettingsEntryHook.java` | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 |
| `module/app/src/main/java/dev/gclean/module/hooks/SplashAdHook.java` | 5f0a6fe 2026-12-05 Phase2: 开屏与全屏广告 hook + dex 扫描改文件缓存 | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 |
| `module/app/src/main/java/dev/gclean/module/ui/SettingsActivity.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 9c414be 2026-12-05 修三处导致漫剧无入口/模块卡顿的问题 |
| `module/app/src/main/java/dev/gclean/module/ui/SettingsStore.java` | 17aa8fe 2026-12-04 净果 Gclean v1.0.0：红果短剧中插广告拦截 | 10ca1e1 2026-12-05 设置页入口：宿主原生行 + 面板样式对齐参考项目 |
