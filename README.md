# 净果 Gclean

红果短剧的中插广告拦截模块，基于 LSPosed（libxposed API 102）。

拦截范围：切集插播、暂停位、片尾、角标、开屏、信息流等非用户触发的广告，以及红包、金币挂件等界面推广元素。激励视频是用户主动点击的，不拦截。

[下载 APK](https://github.com/HarrySuta/gclean/releases/latest) · [模块站](https://modules.lsposed.org/module/io.github.harrysuta.gclean) · [问题反馈](https://github.com/HarrySuta/gclean/issues)

## 特性

| | |
|---|---|
| **广告拦截** | 切集插播 · 暂停位 · 片尾 · 角标 · 阅读器 · 听书 · 信息流（配置层 + 位置层双保险） |
| **界面净化** | 红包金币挂件 · 继续看悬浮球 · 增长条 · 首页弹窗 · 我的页推广 |
| **会员权益** | 本地判定链（VIP 标识 / 付费章节 / TTS / 离线），仅本地，不代表真实权益 |
| **导航与显示** | 底栏 tab 逐项显隐 · 强制高刷 · 1080P |
| **系统与安全** | 禁下拉刷新 · 禁更新提示 · 禁评价弹窗 · 反环境检测 |

## 安装

要求 **Android 10+**、**LSPosed 2.x / Vector**。

1. [下载 APK](https://github.com/HarrySuta/gclean/releases/latest) 并安装
2. 在 LSPosed / Vector 中启用本模块
3. 强行停止红果短剧后重新打开

设置面板在宿主内：**我的 → 设置 → 净果设置**。

## 兼容性

| 项目 | 支持 |
|---|---|
| 系统 | Android 10+ |
| 框架 | LSPosed 2.x / Vector（libxposed API 102） |
| 目标应用 | 红果短剧 `com.phoenix.read` |
| 已实测 | 7.4.7.32 |

适配按**类 / 方法的存在性**判定，不锁版本号；版本超出适配范围时相关功能静默跳过，并在状态栏说明原因。

## 架构

```
模块 App ──写──► remote prefs（权威）──读──► 注入侧
                                            └──写──► 宿主本地 SP（记已处理 serial）
```

配置与命令的方向固定为「App 写 → Hook 读」（libxposed API 102 语义：注入侧的 remote prefs 只读）。
一次性命令由注入侧记录 serial 幂等，不引入第二条通道。

## 已知限制

- 评价弹窗由服务端下发，按文案识别，无法保证 100% 触发
- 会员权益是本地判定链，不改订单、票据与服务端校验
- 反检测仅覆盖 Java 层

## 致谢

借鉴了多个开源项目的实现与实测数据：[SukiSU Nova](https://github.com/SukiSU-Ultra/SukiSU-Ultra)（UI 基座）、mytomato（弹窗判定、浮层兜底、净化挂点）、FanqieHook（反检测、全屏与信息流广告）、readguo（防篡改）、ZEN（会员链、暂停位/片尾/角标挂点）、hongguo（净化挂点）、clear-tomato（悬浮球）、DOUX（适配检测流程）。

框架：[LSPosed](https://github.com/LSPosed/LSPosed) / [libxposed](https://github.com/libxposed/api)。

标注 GPL-3.0 的项目（SukiSU Nova、mytomato、readguo、hongguo、clear-tomato），其署名与许可声明依法保留；具体借鉴内容见各源码文件注释。

## 许可

[MIT](LICENSE) · 仅供技术研究与学习，请遵守目标应用的服务条款与当地法律法规。
