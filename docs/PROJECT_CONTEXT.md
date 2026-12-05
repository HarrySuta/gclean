# 设计因果（为什么这里是这样）

> 只写「不能从代码直接看出来的 why」。改代码前先读这页。
> 硬约束与历史证据见 `docs/audit/00-baseline.md` 与 `06-audit-report.md`。

## 1. 两宿主入口为什么是刻意双实现（禁止一刀切合并）

| 宿主 | 入口形态 | 因果 |
|---|---|---|
| 红果短剧 | **Compose 数据源插行**（`NativeSettingsEntry` 改 KmpSettingsPageKt 返回的行列表） | 设置页是 ComposeView，没有原生 View 容器可插；只能在数据源层加一行，行的样式由宿主自己渲染 |
| 红果漫剧 | **RecyclerView 顶部插行**（`KylinSettingsEntry`，路线 E） | 设置页是原生 RecyclerView；用户亲手调好的置顶形态，**不许改回浮层**。硬约束：不碰 Adapter（会崩），只在首个 ViewHolder 绑定时插兄弟位 |

二者都失败时统一回落 `SettingsEntryHook` 底部浮层（R1/R2）。
合并成一个抽象会误伤已验证行为——这是审计 M3 的明确结论。

## 2. 为什么「浮层兜底」永远不能删

漫剧置顶行依赖宿主 RecyclerView 的资源 id（`dwn` 等），宿主改版就会失效（实验 B 实证：
运行期找不到 RecyclerView 时若无兜底=入口彻底消失）。浮层是「有功能没入口」这条
硬约束的最后防线；默认路径不出现，只在失败分支出现。

## 3. 为什么门控在拦截体而不是安装期（F15/F2）

- 安装期读开关会被冷启竞态架空（Application 未挂、配置未读 → isOn 全默认开）。
- 判据必须是 `HookPrefs.isConfigReady()`（readNow 真跑过），**不是**「Application 存在」——
  Application 比配置读取先就绪，用它判窗口会失真（实测踩过）。
- 配置未就绪时**放行**（fail-open）：宁可窗口内漏拦一次，不可把用户关掉的开关架空。

## 4. 为什么状态必须是单一 owner

「功能是否可用」的唯一真源是注入侧 `HookRegistry`（每个 hook 安装时登记）。
曾经模块 App 自己扫宿主 dex 猜能力（CapabilityProbe）→ 两套口径打架（漫剧类都在
但 hook 挂不上）；已删。面板显隐、扫描弹窗、诊断文本三处只准读台账。

配置的唯一真源是宿主 `gclean_conf.xml`（面板直接写）。模块 App **不写配置**，
只读注入侧推送的状态快照——防止出现第二个 owner。

## 5. 为什么日志写文件

MIUI 会吞 logcat（连 `adb shell log` 都不进，实测 e19）；Vector 2.2 的 `x.log`
也不透传。`files/gclean.log` 是唯一稳定取证通道，**不要回退成 logcat-only**。

## 6. 为什么 NetAdBlock 被删

TTNet 自研 DNS 栈不走 `InetAddress.getAllByName`；e39 实证广告请求放行发出但拦截
零命中。「理论兜底」保留会误导用户以为有一层防护——按证据删（R8）。

## 7. 保留的"带病"项（别顺手删）

| 项 | 为什么留 |
|---|---|
| `gclean.test.failInstall/failFind`（setprop 诊断开关） | 验证矩阵复跑依赖；默认关、fail-safe、零开销 |
| `AntiTamper` 恒拦无开关 | 自保护设计，不给用户关 |
| ExtraPurify 的 dormant p1 分支 | 版本自适应，宿主升级可能复活 |
| 裸键回落（`refresh` 等无前缀键） | 迁移需要；风险已记审计，迁移完成后可清 |

## 8. 签名与发布

`module/keystore/` 不入库。旧钥口令曾泄露于早期提交历史（不可洗白），已换新钥；
fork 者必须自行轮换。设备上旧签名 APK 需先卸载再装（签名变了）。

**换签名后 LSPosed/Vector 的后遗症**（2026-12-06 实测踩坑）：
签名变化会让 lspd ① 自动 `enabled=0` ② 清空 scope ③ 缓存的 `apk_path` 失效。
表现为宿主零日志（模块静默不加载）。恢复：`tools/audit/fix_lspd_path.py` +
`fix_lspd_module.py` 改 `/data/adb/lspd/config/modules_config.db`（su cp 可写，
rm/wal 操作被 SELinux 拒），然后**重启设备**让 lspd 重载。

## 9. 调试纪律（踩坑记录）

- 验证用元素级断言（uiautomator2）+ SP/文件直读，截图只做辅证。
- 任何测试前 **force-stop 冷启宿主**：旧进程会加载旧模块（实测误判过窗口尺寸）。
- 降级宿主版本会废掉登录态/缓存——先备份 `/data/data`，测完立刻升回。
- PowerShell 内联 Python 必咬转义：一律落成 `tools/audit/*.py` 再跑。
- hook 超时（PreToolUse 3s）是环境抖动，重试同一操作，不绕道。
