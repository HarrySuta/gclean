# 红果漫剧 功能验证（2026-12-06 23:14）

| cap | 功能 | 结论 | 证据 |
|---|---|---|---|
| ad.gate | 位置层拦截（广告位判定） | PASS | 位置层 hook 已安装: com.dragon.read.component.biz.impl.NsAdImpl#checkAdAvailable |
| ad.splash | 开屏 / 全屏广告 | PASS | 开屏/全屏广告: 安装 6 条 hook |
| purify.pendant | 金币挂件 / 计划挂件 | PASS | 净化: 屏蔽计划挂件 |
| purify.pendantTips | 操作提示浮窗 | PASS | 运行期探针: gclean.purify.purify.pendantTips 首次拦截 |
| purify.mainFloat | 首页悬浮窗 | PASS | 净化: com.dragon.read.pages.main.g6#h 不存在（首页悬浮窗） |
| purify.continueBall | 继续看悬浮球 | PASS | 净化 hook 已安装: 继续看悬浮球 |
| purify.growth.m | 增长条 m | PASS | 净化: 屏蔽增长条 cash |
| purify.growth.cash | 提现引导条 | PASS | 净化: 屏蔽增长条 cash |
| purify.mine | 我的页推广 | PASS | 补充净化: 我的页推广格 → 隐藏 |
| tabs | 底部导航显隐 | PASS | 底部导航: 保留 首页 |
| refresh | 强制高刷 | PASS | 高刷 hook 已安装: Window#setAttributes |
| play.quality | 高清画质 | PASS | 播放调优: 起播画质被替换 1080p -> ExtremelyHigh |
| play.speed | 倍速播放 | PASS | 播放调优: 应用参数 com.ss.ttvideoengine.TTVideoEngine speed=1.5（目标 1.5） |
| entry | 设置入口 | MOUNTED |  |
