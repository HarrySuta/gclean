# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""元素级验证：点某宿主状态行后，诊断弹窗里只出现该宿主段。
用法: py -3.12 tools/audit/u2_scan_scope.py
"""
import io
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect(DEV)
PKG = "io.github.harrysuta.gclean"


def open_app():
    d.app_start(PKG, wait=True)
    d.sleep(2)


def click_host(label):
    el = d(text=label)
    if not el.exists:
        print("!! 找不到行:", label)
        return False
    b = el.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)
    return True


def has(prefix):
    return d(textContains=prefix).exists


def close():
    if d(text="关闭").exists:
        d(text="关闭").click()
    d.press("back")
    d.sleep(1)


ok = True
open_app()

# 1) 点红果短剧 → 弹窗只应有短剧段
open_app()
click_host("红果短剧")
short_only = has("红果短剧：") and not has("红果漫剧：")
print("PHOENIX-ONLY:", short_only,
      "| 短剧段:", has("红果短剧："), "| 漫剧段:", has("红果漫剧："))
ok = ok and short_only
close()

# 2) 点红果漫剧 → 弹窗只应有漫剧段
open_app()
click_host("红果漫剧")
manju_only = has("红果漫剧：") and not has("红果短剧：")
print("MANJU-ONLY:", manju_only,
      "| 漫剧段:", has("红果漫剧："), "| 短剧段:", has("红果短剧："))
ok = ok and manju_only
close()

# 3) 诊断摘要入口 → 两段都在
if d(text="诊断").exists:
    d(text="诊断").click()
    d.sleep(1.5)
    both = has("红果短剧：") and has("红果漫剧：")
    print("BOTH-FROM-SUMMARY:", both)
    close()

print("RESULT:", "PASS" if ok else "FAIL")
