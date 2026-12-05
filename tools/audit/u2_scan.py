# -*- coding: utf-8 -*-
"""打开扫描诊断弹窗并截图。用法: py -3.12 tools/audit/u2_scan.py <out.png>"""
import io
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect("e411b8e5")
d.app_start("io.github.ilhmtfmlt2.gclean", wait=True)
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
