# 风格与引用全量审计（本轮 UI 收敛的依据）

扫描范围：`module/app/src/main/java` 全量。四档：保留 / 合并 / 删除 / 待验证。

## 1. 弹窗体系

| 项 | 发现 | 决策 | 状态 |
|---|---|---|---|
| `android.app.AlertDialog` ×5 | 老式系统弹窗，风格断裂 | 全换 `UiKit.confirm`（圆角卡片+双按钮+同一色板） | **已修**（现 0 处） |
| `UiKit.confirm` | 新增统一确认面板 | 保留（模块 App 与宿主面板共用） | 已落地 |

## 2. 模块 App 信息架构

| 项 | 发现 | 决策 | 状态 |
|---|---|---|---|
| 「诊断」独立卡 | 与「运行状态」内容 100% 重复（=状态总和） | **删除**；摘要并入状态卡底部「总判断」行 | **已修** |
| 「应用设置」二级页 | 要进二级再点「立即关闭」，流程冗长 | **删除**；一级底部直接「关闭应用（使设置生效）」按钮 | **已修** |
| 顶栏颜色 | `Theme.DeviceDefault.Light.NoActionBar` 状态栏粉/紫色 | 换 `Theme.Gclean`（values + values-night，状态栏透明） | **已修** |

## 3. 重复实现（机械扫描）

| 项 | 发现 | 决策 | 状态 |
|---|---|---|---|
| `TextView` 工厂 ×2 | InHostPanel 版带自身 Palette | 保留（色板类型不同） | 保留 |
| `dp()` ×6 | 各 2 行纯函数 | 保留（hook 侧不依赖 UI 包） | 保留 |
| 硬编码色值（InHostPanel 2 / AdaptDialog 5 / KylinSettingsEntry 3 / SettingsEntryHook 3 / RecyclerViewEntryHook 2 / UiKit 4） | 浮层/入口卡片浅色硬编码，深色不跟手 | 统一到 `UiKit.palette`（卡片/标题/副文/强调色），深浅色跟手 | **已修**（InHostPanel 关闭按钮白字 1 处保留=语义白字；UiKit 4 处=色板本体） |
| `mStatusLines/mVersionLines` | 早期草稿残留、零引用 | **删除** | **已修** |

## 4. 其它

- `Toast` 5+1 处：风格一致，保留。
- `AlertDialog` 全量扫描只剩注释字样，无真实调用。
- 审计脚本统一在 `tools/audit/`。

## 5. 本轮二次收敛（用户反馈后）

| 项 | 决策 | 状态 |
|---|---|---|
| 模块 App「总判断」行 | 删除（=状态总和，用户判定无意义） | **已删** |
| 面板「共 N 项·已开 M 项」摘要 | 删除（跨宿主语义混淆=干扰项） | **已删** |
| 字号 token 统一 | 弹窗/页面标题 17sp bold；组卡标题 15；行标题 14；描述 11；按钮 13 bold | **已统一**（ScanDialog/兼容性检查页/确认面板/AdaptDialog/面板标题） |
| 卡片圆角 | 统一 18dp（模块 App 卡 14→18） | **已统一** |

UI 全量矩阵 `u2_ui_matrix.py`：31/31 PASS（结构/兼容性检查 7 项/分宿主诊断/自绘确认/面板尺寸与入口/关闭杀进程）。

## 6. 下一轮建议（未做）

1. 入口/浮层卡片色值统一到 UiKit 色板（触碰 hook 形态，需单独验证矩阵）。
2. `InHostPanel.text` 与 `UiKit.text` 待引入统一 token 后再合并。
