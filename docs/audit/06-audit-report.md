# 阶段 4 · 全量审计报告与决策清单

输入：`00-baseline.md`（基线行为）、`01-mech-gate.md`（机械门）、`02/03/04`（三张清单）、
`05-verification-matrix.md`（真机矩阵 e01-e48）、`docs/交接文档.md`、git 全史（17aa8fe…67d351d，35 提交）。
本报告只汇总**结论与决策**；明细以上五份为准。所有「删除」授权都来自运行时证据，
代码引用只算候选（brief 纪律：引用是证据不是授权）。

---

## 一、审计总结（一句话版）

模块功能主体**真实有效**（两宿主注入、配置层 21 位联动、净化、tab、画质、倍速参数层、面板全链），
但审计确认 **6 个真缺陷**（2 个违反硬约束/README 口径、1 个功能坏死、1 个门控失效、1 个时序竞态、1 个不生效层），
**1 组死代码/垃圾**，**1 个安全遗留**（git 历史口令）。
无一处需要「两套写法强行合并」——短剧 Compose 数据源 vs 漫剧路线 E 是**刻意双实现**。

### 与基线/旧文档的差异修正（重要）

| 旧记载 | 实测结论 | 证据 |
|---|---|---|
| adAvailableConfig 关 4 位 | **关 21 位**（黑名单放行改造后） | e20/e21 |
| UpdateManager.h 仅漫剧未匹配 | **两宿主都未匹配** | e20/e33 |
| 「漫剧安装失败退回浮层」 | 仅**安装期**成立；**运行期失败无退回**（文案失实） | e45/e46 |
| README 兼容表含 7.2.5.32 | 7.2.5.32 **无任何设置入口**（entry=0） | e40/e41 |
| A5 网络层「效果存疑」 | **已验证不生效**（TTNet 不走 InetAddress） | e39 |
| 倍速体感 1.0 疑云 | 参数层三层全通（读回 1.5+重贴）；渲染层体感未能自动化定量 | e24/e25 |
| 「每次切集询问 3 次全拦」 | 开态下配置层已在请求层掐死（零询问）；关态放行 ×6 | e36/e38 |

### 六个真缺陷（F 编号与矩阵一致）

1. **F6 违反硬约束**：漫剧置顶路线**运行期**失败无浮层退回（e45）。「插入失败，退回浮层」日志只说不做。
2. **F5 README 失实**：短剧 7.2.5.32 在兼容表内却 entry=0、无浮层分支（短剧路径根本没接兜底），面板不可达（e40）。
3. **F8 功能坏死**：隐藏桌面图标「切换失败」——组件名构造错（`getPackageName()+".LauncherAlias"` vs 实名 `dev.gclean.module.LauncherAlias`），异常被吞（e48）。
4. **F15 门控失效**：SplashAdHook install 期 `isOn("ad.splash")` 被 F2 竞态架空恒真——关「拦截开屏广告」对该支线无效（ad.splash=0 照装 7 条）。
5. **F2 时序竞态**：冷启 300ms 窗口内（attachContext 前）所有 isOn 默认全开快照——首波配置改写/门控判断与用户配置无关（e20/e21）。
6. **F9 无效层**：NetAdBlockHook 对真实广告流量零命中（TTNet 自研 DNS）——保留或删除见决策清单。

### 安全遗留

- `module/keystore/signing.properties` 已 gitignore，但 **git 历史含明文口令 `gclean2026`**（fa4709b 前的两个提交），仓库若公开必须**吊销换钥**（历史改写不能洗掉已泄露事实）。

---

## 二、四档决策清单

档位：**保留**（验证生效/必要）/ **合并**（收敛）/ **删除**（有运行时证据）/ **待验证**（不许动）。

### 删除（一次一个关注点，删完全局搜幽灵引用）

| # | 对象 | 证据 | 建议 commit |
|---|---|---|---|
| D1 | `EntryGestureHook.java` 整文件 | 表 A：无任何调用点，自创建未接线 | del: entry gesture 死代码 |
| D2 | `RecyclerViewEntryHook.java` 整文件 + GcleanModule 注释块（167-173） | a72f31a 停用（会崩 ClassCastException）；机械门 §3 | del: 停用的 RecyclerView 插桩 |
| D3 | `ConfigProvider.java` + manifest `<provider>` 注册 | 死代码，**且 exported=true 是攻击面** | del: 死 provider（顺手关攻击面） |
| D4 | `SettingsStore` 开关读写 API（保留 init/connected/frameworkInfo） | 表 A：旧架构遗骸无人调用 | del: SettingsStore 死 API |
| D5 | `HookPrefs.readFromProvider`、`UiSchema.byId`、`HookUtil.hookFalse`、`AdPositionHook.stats` | 机械门 §2：无调用点 | del: 死方法 4 个 |
| D6 | `FloatCleanHook.CLS_MAIN_FLOAT/GROWTH_ENTRIES`、`BottomTabHook.attachLongPress`、`PlaySpeedHook.ORIGINAL`、`KylinSettingsEntry.ID_SUB`、`AdConfigRewriter.CONFIG_PKG_PREFIX` | 机械门 §2：未引用 | del: 死常量/字段 |
| D7 | 未使用 import ×9 | 机械门 §1（9 处） | chore: 清 import |
| D8 | 仓库垃圾：根 `0`、`0]`、`1.5。…`、`setGroup(a`、`log.txt`、`log_ky.txt`、`ui.xml`、`conf.xml` | 表 A：命令行误输出+调试产物，**已被 git 跟踪** | del: 仓库垃圾文件 |
| D9 | `ad.shortVideoAdEnable/ad.landscapeInsertAdEnable/ad.enableMultiSeriesFlowAd` 三个孤儿键（SWITCH_KEYS 条目+面板附写） | e44 实证写而不读；表 B #1 | del: 孤儿配置键（顺带删 SP 残值写点） |
| D10 | `separate`/`hideIcon` HookPrefs 字段 + `readSeparate/readHideIcon` | 表 B：只解析不消费 | del: 配置字段遗骸 |

### 合并（谨慎，按热区优先）

| # | 对象 | 理由 | 备注 |
|---|---|---|---|
| M1 | `load()` ×2（BottomTabHook/FloatCleanHook）→ HookUtil | 机械门 §6 复制块 | 低风险 |
| M2 | 行构造重复（KylinSettingsEntry/SettingsEntryHook/RecyclerViewEntryHook→随 D2 消失） | buildRow 样式构造块近似复制 | 下沉 `RowBuilder`；**保留各自样式策略**（漫剧借宿主样式 vs 浮层硬编码） |
| M3 | ~~两宿主入口写法~~ **不合并** | Compose 数据源（短剧）vs 兄弟位插行（漫剧）是刻意双实现：宿主容器技术不同（ComposeView 无原生容器可插 vs 原生 RecyclerView 不碰 Adapter 是硬约束）。**在 PROJECT_CONTEXT.md 落盘此因果** | brief 明确禁止一刀切 |

### 保留（含带病保留）

| # | 对象 | 理由 |
|---|---|---|
| K1 | 全部 Live hook（表 B 19 个 Live 键对应实现） | 矩阵已验证生效 |
| K2 | GcleanLog 文件日志通道（R0） | MIUI 吞 logcat（F1），这是唯一稳定取证通道；终态保留并写进 ARCHITECTURE |
| K3 | 诊断开关 `gclean.test.failInstall/failFind`（KylinSettingsEntry.testFlag） | 验证矩阵复跑依赖（实验 A/B）；默认关、fail-safe、setprop 不设=0 开销 |
| K4 | AntiTamper/tryAttach 无开关恒拦 | 自保护设计（表 C 已注明），不给用户关 |
| K5 | 位置层兜底（即使配置层已掐死） | 层次防御设计；A1b 拦截路径未自然触发但放行路径已验证、逻辑同源 |
| K6 | `dormant` p1.f 分支（ExtraPurify） | 随宿主版本回归可能复活（版本自适应设计），标 dormant 不删——**改注释说明** |

### 待验证（不许删不许动，写明卡点）

| # | 项 | 卡点 | 复验路径 |
|---|---|---|---|
| U1 | A1b 位置层拦截自然流量 | 配置层前置掐死，无自然触发 | 构造配置层漏网位（改写白名单）或等未知位 |
| U2 | A3 补充闸门 5 条行为 | 触发不可控+无运行期日志 | R3 运行期探针后复跑 |
| U3 | A4c 开屏行为拦截 | 频控不可控 | 清宿主广告缓存+多次冷启；或 R3 探针 |
| U4 | A7 未知位兜底 | 无未登记位流量 | dex 枚举 PASSIVE 外位置构造 |
| U5 | P5 签到弹窗 | 出现时机不可控 | 挂机到签到时段 |
| U6 | D3b 倍速渲染层体感 | 自动化读进度不可靠（dump 缓存/自绘控件） | 人工双机对照（模块开/关各看 60s 同一集） |
| U7 | E7 重登入口持久 | 涉真实账号操作 | 人工登出登入一次 |
| U8 | V4 越界版本静默跳过 | 无越界版本 APK，不走第三方渠道 | 用户提供 APK 即可补测（机制已由 7.2.5.32 覆盖） |
| U9 | C6 unregisteredKeys 自检 | 未构造场景 | 构造孤儿键后读诊断文本 |
| U10 | P4 漫剧净化行为事件 | hookNull 静默无日志 | R3 探针后复跑 |

### 修复清单（收敛期执行，一缺陷一提交）

| # | 缺陷 | 修复路径 | 优先级 |
|---|---|---|---|
| R1 | F6 漫剧运行期失败无退回（**硬约束**） | `insert()` catch 里触发 `SettingsEntryHook.attach(activity)`（或失败计数后装浮层）；并修正「退回浮层」文案→真退回 | P0 |
| R2 | F5 短剧 7.2.5.32 无入口 | `NativeSettingsEntry.install()==0` 时同样回落 `SettingsEntryHook.install`（与漫剧分支对齐）；README 兼容表同步修正 | P0 |
| R3 | 观测缺口（U2/U3/U5/U10 的前置） | ~~hookReturnFalse/hookNoOp/hookNull 加 logOnce 探针~~ **已完成**（`HookUtil.probeOnce`，每 id 一行「首次拦截」；e73/e74） | P1 ✓ |
| R4 | F8 隐藏图标组件名 | `ComponentName(this, "dev.gclean.module.LauncherAlias")`（常量化）；异常打日志不再裸吞 | P1 |
| R5 | F15 SplashAdHook 门控 | ~~删 install 期判断，改运行时读开关~~ **已完成**（hookReturnFalseIf/hookNoOpIf；A=0 零拦截 e73、B=1 双探针 e74） | P1 ✓ |
| R6 | F2 冷启竞态 | **已完成**：tryAttachContext 0/50/100/200/400ms 重试 + 「配置就绪」真实快照；拦截体 fail-open（`isConfigReady()` 未就绪放行，窗口内不再把用户关掉的开关架空——实测 A 组零拦截） | P2 ✓ |
| R7 | F7 浮层样式深色 | buildRow 读 uiMode（同 KylinSettingsEntry 兜底样式） | P2 |
| R8 | F9 NetAdBlock 无效层 | **方案 A**：删除（证据充分）；**方案 B**：保留但 UI 标注「无效，仅理论兜底」。建议 A（删除），防误导 | P2 |
| R9 | README/交接文档过期表述 | 兼容表、日志口径、4 位→21 位、UpdateManager 两宿主 | P2 |
| R10 | keystore 口令泄露 | 换钥+吊销旧钥（历史改写不能洗白）；README 提醒 | P0（安全） |

---

## 三、对照某 Honor 模块终态形态的差距（阶段 5 方向）

| 目标形态 | 现状 | 收敛动作 |
|---|---|---|
| 唯一 Prefs 读取器 | HookPrefs 已是单一读取器 ✓ | 删 D10 遗骸后达成 |
| 键前缀命名空间防污染 | `shared.` 前缀 ✓ 但裸键回落会读旧值（D1 风险实锤） | 回落链保留（迁移需要）但文档写明风险+迁移完成后显式清旧键（R11 可选） |
| 按包名分流唯一入口 | GcleanModule 183-190 已分流 ✓ | R1/R2 补齐兜底后达成 |
| 逐项参数验证结论表 | 05 矩阵 ✓ | 随 R 系列修复重跑受影响行 |
| 基线 tag 回滚 | `pre-audit-20261205` ✓ | — |
| 三张表+验证表 | 02-05 ✓ | 本报告 |

## 四、硬约束遵守自查

- ✅ `a72f31a` 不崩优先：实验 A/B 全程零崩溃（e45 无行不崩、e46 兜底不崩）。
- ✅ 矩阵确认「漫剧置顶失败退回浮层」当前**只在安装期成立**（R1 修复前违反，修复后达标）。
- ✅ 未碰服务端、未碰激励入口、未改宿主签名。
- ✅ 全链路 try/catch、单 hook 失败只打日志、版本不在适配表静默跳过（e40 实证）。
- ✅ 备用机：全程无 pm clear、无刷机、降级前未备份是唯一流程失误（已入记忆+复盘）。
