# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""元素级验证宿主内面板：摘要行「共 N 项 · 已开 M 项」+ 四组卡片 + 二级开关。
用法: py -3.12 tools/audit/u2_panel_check.py [phoenix|kylin]
"""
import io
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

PKG = {"phoenix": "com.phoenix.read", "kylin": "com.kylin.read"}
CLS = {
    "phoenix": "com.phoenix.read/com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity",
    "kylin": "com.kylin.read/com.dragon.read.component.biz.impl.mine.settings.SettingsActivity",
}
which = sys.argv[1] if len(sys.argv) > 1 else "phoenix"
pkg = PKG[which]
d = u2.connect(DEV)

subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", "am start -n " + CLS[which]],
               capture_output=True)
d.sleep(2.5)

row = d(text="净果设置")
print("入口行存在:", row.exists)
if row.exists:
    b = row.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)

sum_line = d(textContains="共 ")
print("摘要行:", sum_line.exists, "|", sum_line.info.get("text") if sum_line.exists else "")

for g in ["广告拦截", "界面净化", "底部导航", "显示"]:
    print("组卡片", g, ":", d(text=g).exists)

# 进「广告拦截」二级，验证开关行与边界文案
ad = d(text="广告拦截")
if ad.exists:
    b = ad.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)
    print("二级·拦截短剧广告:", d(text="拦截短剧广告").exists)
    print("二级·边界文案:", d(textContains="不影响激励视频").exists)
    print("二级·全选按钮:", d(textContains="全选").exists)

d.screenshot(r"d:\Ai\Gclean\docs\audit\evidence\e65_panel_doux_style.png")
print("shot saved")
