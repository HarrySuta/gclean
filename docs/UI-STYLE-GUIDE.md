# 净果 UI 标准（对齐 上游 UI 基座原生）

> 唯一基准。UI 改动前先读本档；改完按「验收」一节截图比对，不比对不算完成。
>
> 取证来源：
> 1. 上游 UI 基座源码（`上游参考/repo/上游-Nova-main/`）——色值/字号/间距/圆角的权威数字
> 2. 真机基准图（设备上装有原生 UI 基座 App，实拍）：
>    `docs/audit/evidence/ref_suki_home.png`（首页）、`ref_suki_about.png`（二级页/关于）、
>    `ref_suki_settings.png`（设置）、`ref_suki_superuser.png`（列表页）

## 1. 主题（全局）

| 项 | 标准值 | 出处 |
|---|---|---|
| 主色种子 keyColor | `#36D167`（净果绿；原版 上游 用 `#3482FF` 蓝，角色等同） | MainActivity ThemeController |
| 调色板 | `TonalSpot` / `Spec2025`（materialkolor） | 同上 |
| 深浅色 | 跟随系统 | 同上 |
| Shapes 圆角 | extraSmall **8dp** / small **12dp** / medium **18dp** / large **24dp** / extraLarge **32dp** | `ui/theme/Shape.kt` |
| Typography | Material3 默认字阶；仅 bodyLarge 覆盖为 16sp/24sp/字距 0.5sp | `ui/theme/Type.kt` |
| 页面背景 | surface（浅灰）；卡片白/分段卡独立圆角 | 基准图 |
| **凡 Material3 组件（二级页/关于页）必须包 `MiuixSkinMaterialTheme`** | 否则落入 Material 默认紫、默认圆角、默认字阶 = 「别扭」 | 本轮踩坑实证 |

## 2. 首页结构（基准：ref_suki_home.png）

自上而下：

1. **顶栏**：左 36dp 圆角方形小图标；右电源图标（`RebootListPopupMiuix`，UI 占位无动作，不伪造重启菜单）。顶栏内**无标题**。
2. **大标题**：内容顶部，左对齐拉丁文品牌名（原版 "上游 UI 基座" → 净果用 **"Gclean"**）。字体约 32-36sp，上留白约 24dp。**不用中文方块字**。
3. **英雄状态卡**：主题色浅色底（浅绿/浅蓝）大圆角卡；`heightIn(min=188.dp)`，内边距 22dp。
   - 左上状态胶囊 chip：全圆角小胶囊（`StatusTag`），字 12sp，主题深色底/白字（原版 "LKM" → 净果 "Xposed"+"本地层"）。
   - 大字状态 36sp Bold（"工作中"）；下版本行 14sp mono（原版 "版本：35000-6" → 净果 "已挂载：17 / 19"）。
   - 右下 150dp 大勾圈装饰（主题色）。
4. **统计双卡**：两张等宽白卡并排（间距 12dp）；大数字（约 34sp Bold）上、标签（约 14sp）下（"超级用户"/"模块"，原版同名保留）。
5. **信息卡**：白卡单卡多行；行 = 标签左（16sp）+ 值右（13sp mono，次要色），行高 min 48dp，行间细分割线。
6. **链接卡**：`ArrowPreference` 行（图标 + 标题 + 副文 + 箭头）。
7. **底栏**：`NavigationBar`，图标+文字。

## 3. 二级页结构（基准：ref_suki_about.png）

1. **返回钮**：圆形灰底（约 40dp）+ ← 箭头，距边水平 10dp（`TopBarBackButton`）。
2. **大标题**：返回钮下方，左对齐，约 32sp（`LargeFlexibleTopAppBar` 展开态，如"关于"）。
3. **英雄卡（可选，信息首页用）**：主题色 `Surface`，`shapes.extraLarge`（32dp），外边距 水平16/垂直8，内边距 24dp，min 高 240dp。
   - 白色圆角 20dp 图标框 64dp × 64dp；名称 `displaySmall` Black；版本 `bodyMedium` mono。
4. **分段行（`SegmentedColumn` / `SegmentedListItem`，唯一列表组件）**：
   - 每行一张独立圆角分段卡；组外边距 水平 16dp / 垂直 8dp。
   - 行内排版：可选 leading 图标（24dp，圆角色块衬底）→ 标题（bodyLarge 16sp）→ 副文（约 13sp 次要色，可选）→ 可选 trailing（开关等）。
   - 纯跳转/链接行 = 单行标题，无副文无图标。
   - 小节标签（可选）：`titleSmallEmphasized` 约 13sp，**主题色**，左缩进 16dp、下 8dp（如"主要贡献者 22"）。
5. **底部**：系统导航栏高度 spacer 收尾。

## 4. 禁用项

- **弹窗（Dialog/OverlayDialog/showConfirm）一律禁用**：详情/跳转全部走二级整页。
- 首页大标题不用中文方块字（用 "Gclean"）。
- 设置页不放宿主功能的重复入口（功能在红果面板内可见）。

## 4.1 已知结构差异（功能层，UI 层不动）

- 底栏页签：原版 4 个（主页/超级用户/模块/设置，带角标），净果 2 个（主页/设置）——超级用户/模块两**页**属功能层，未复刻；两页对应的首页**双卡**已保留。
- 统计双卡计数为占位 0/0（功能层接线后填真实值）。

## 5. 验收（截图对比）

改动前/后各截图，与基准图**并排拼图**存 `docs/audit/evidence/cmp_*.png`：
- 首页 ↔ `ref_suki_home.png`
- 二级页 ↔ `ref_suki_about.png`

逐项核对：颜色（主题色非紫）、圆角、字阶、留白、标题栏规格。一致才算完成。
