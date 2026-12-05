# DOUX 设计语言对照（本实现搬了什么、没搬什么）

反编译链路：`apktool`（smali/资源）+ `dex2jar 2.4`（dex→jar）+ `CFR 0.152`（Java，476 个类）。
jadx 已删除（GUI 壳 + 本机无产出）。产物不入库（.gitignore）。

## 1. 清缓存的位置（用户问「DOUX 没有这个吧」）

**DOUX 有，在「设置 → 兼容性检查」页里，不在主页。** CFR 出的
`settings/f1.java` 里该页分组定义（原文）：

```java
new d1("page.diagnostics", "system", "diagnostics", "兼容性检查", null,
  I(new String[]{"清除适配缓存","本地适配缓存","适配日志","运行日志",
                 "LSPosed日志","详细调试日志","复制环境摘要"}), ...)
```

→ 含 7 个条目的一页。**已按 DOUX 照搬**：Gclean 「管理 → 兼容性检查」二级页
（7 项：清除适配缓存 / 本地适配缓存 / 适配日志 / 运行日志 / LSPosed日志 /
详细调试日志 / 复制环境摘要），元素级断言 `u2_diag_page.py` PASS。

## 2. 宿主内首次检测（已搬）

DOUX：宿主里弹「正在适配抖音 / 正在扫描功能接口，请稍候。」→ 完成显示结果 →
按钮「重启抖音」→ `Process.killProcess(myPid())`（`compatibility/p.smali` 实证）。
Gclean：`hooks/AdaptDialog.java` 同流程，文案改宿主名；真机 e62/e63/e64 闭环。

## 3. 面板（宿主内功能面板）

| DOUX 特征 | 来源 | Gclean 现状 |
|---|---|---|
| 一级分组卡片（标题+组描述+右箭头） | `settings/f1.java` 分组定义 | 已有（4 组） |
| 二级开关列表（标题+描述+Switch+分割线） | `settings/f1.java` | 已有 |
| 右上「全选/全不选」批量 | 面板一级/二级 | 已有（二级右上） |
| 顶部摘要行 | 「N 项异常 · 通过 M」 | 新增「共 23 项 · 已开 18 项」（分母=实际注册） |
| 卡片圆角 18dp、间距 14dp、内边距 18dp | 观感对齐 | 已调 |
| 玻璃模糊（glasmio） | `settings/glasmio/*` | **未搬**（需 RenderEffect/Compose，纯 View 无等价物） |
| 分组图标 | 资源 | **未搬**（需图标资源；当前无） |
| 模块 App「兼容性检查」独立页 | `page.diagnostics` | **已搬**（7 项，返回键回主页） |

## 4. 诊断/状态数据口径

| DOUX | Gclean |
|---|---|
| 注入侧 publish（provider call）+ 模块侧 observer | 注入侧广播/ provider（被可见性拦）+ 模块 App onResume 拉取 |
| 三档：已适配 / 已接入（动态扫描；行为待触发）/ 未适配：原因 | 已对齐（已适配/已接入/未适配+原因） |
| 摘要：N 项异常 · 通过 M / 打开抖音后同步摘要 / N 项全部就绪 | 已对齐三态文案 |
| 每项一行、问题优先排序 | 已对齐 |

## 5. 分宿主展示（Gclean 修正）

用户要求：点「红果短剧」状态只显示短剧段。已改 `ScanDialog.show(a, focusPkg)`，
元素级断言 `tools/audit/u2_scan_scope.py` PASS：
`PHOENIX-ONLY: True | 短剧段: True | 漫剧段: False` / `MANJU-ONLY: True`。
诊断摘要入口仍展示两段（与 DOUX 一个宿主不同，我们两宿主并列）。

## 6. 本轮补充（按用户要求）

| 项 | DOUX 对应 | Gclean 实现 |
|---|---|---|
| 一级/二级窗口尺寸不变 | Compose 页固定尺寸 | pageLp 固定 0.92 屏宽 × 0.68 屏高（clamp 470-620dp）+ 内部滚动 |
| 「应用设置」→ 关闭应用 | 「重启抖音」按钮 + killProcess(myPid) | 一级置顶「应用设置」→ 「关闭应用 / 立即关闭」→ 确认 → finishAffinity + killProcess |

## 7. 未搬清单（需决策）

1. 玻璃模糊卡片（glasmio）——需换 Compose 或 RenderEffect，改动面大。
2. 分组图标——需美术资源。
3. 「兼容性检查」二级页（7 项）——替换当前主页「管理」两行。
4. 模块 App 改为 DOUX 的 Tab 结构（诊断 Tab）。
