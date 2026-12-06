# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""元素级验证：兼容性检查二级页 7 项 + 返回 + 详细日志开关。
用法: py -3.12 tools/audit/u2_diag_page.py
"""
import io
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect(DEV)
PKG = "io.github.harrysuta.gclean"
ITEMS = ["清除适配缓存", "本地适配缓存", "适配日志", "运行日志",
         "LSPosed日志", "详细调试日志", "复制环境摘要"]

d.app_start(PKG, wait=True)
d.sleep(2)

entry = d(text="兼容性检查")
print("入口存在:", entry.exists)
if entry.exists:
    b = entry.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)

found = {}
for it in ITEMS:
    found[it] = bool(d(text=it).exists)
    print("  项", it, ":", found[it])
ok = all(found.values())

sw = d(className="android.widget.Switch")
print("详细日志开关存在:", sw.exists, "| 当前:", sw.info.get("checked") if sw.exists else None)
if sw.exists:
    cur = bool(sw.info.get("checked"))
    sw.click()
    d.sleep(1.2)
    print("  点击后:", bool(d(className="android.widget.Switch").info.get("checked")))
    # 切回原状态
    d(className="android.widget.Switch").click()
    d.sleep(0.8)

d.press("back")
d.sleep(1)
print("返回主页:", d(textContains="运行状态").exists)

print("ok=", ok)
print("RESULT:", "PASS" if ok else "FAIL")
