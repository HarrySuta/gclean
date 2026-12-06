# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""打开扫描诊断弹窗并截图。用法: py -3.12 tools/audit/u2_scan.py <out.png>"""
import io
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect(DEV)
d.app_start("io.github.harrysuta.gclean", wait=True)
d.sleep(2.5)
row = d(textContains="已连接")
if row.exists:
    row.click()
    d.sleep(1.5)
    print("clicked connected row")
else:
    print("no connected row; headless dump:")
    for t in d(textContains="未连接"):
        print("unconnected:", t.info.get("text"))
out = sys.argv[1] if len(sys.argv) > 1 else r"d:\Ai\Gclean\docs\audit\evidence\e52_scan_dialog.png"
d.screenshot(out)
print("shot:", out)
