# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""uiautomator2 连接与登录态检查。
用法: py -3.12 tools/audit/u2_check.py [截图名]
"""
import io
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect(DEV)
print("device:", d.info.get("productName"), "display:", d.info.get("displaySizeDpX"), "x", d.info.get("displaySizeDpY"))

# 底栏「我的」元素级点击
mine = d(text="我的", className="android.widget.TextView")
if mine.exists:
    mine.click()
    d.sleep(2)
    print("clicked 我的")
else:
    print("no 我的 tab; current=", d.app_current())

shot = sys.argv[1] if len(sys.argv) > 1 else None
if shot:
    d.screenshot(shot)
    print("shot:", shot)

# 登录态：「我的」页顶部昵称/登录提示
for kw in ["登录", "立即登录", "点击登录", "用户名", "红果号", "编辑资料"]:
    el = d(textContains=kw)
    if el.exists:
        print("ui-hit:", kw, "->", el.info.get("text"))
