# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""探测：面板一级/二级窗口尺寸 + 应用设置可见性（先冷启宿主，避免旧进程旧模块）。
用法: py -3.12 tools/audit/u2_dump_probe.py
"""
import io
import re
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect(DEV)
PKG = "com.phoenix.read"
SET = (PKG + "/com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity")


def adb(*args):
    subprocess.run(["adb", "-s", DEV] + list(args), capture_output=True)


def top_nodes(xml):
    out = []
    for line in xml.splitlines():
        s = line.strip()
        m = re.match(r'<node[^>]*class="([^"]*)"[^>]*bounds="(\[[^\]]+\]\[[^\]]+\])"', s)
        if m:
            depth = (len(line) - len(line.lstrip(" "))) // 2
            if depth <= 2:
                out.append((depth, m.group(1), m.group(2)))
    return out


def click(text):
    el = d(textContains=text)
    if el.exists:
        b = el.info["bounds"]
        d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
        d.sleep(1.5)
        return True
    return False


adb("shell", "am", "force-stop", PKG)
adb("shell", "am", "start", "-n", PKG + "/com.dragon.read.pages.splash.SplashActivity")
d.sleep(10)
subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", "am start -n " + SET],
               capture_output=True)
d.sleep(3)
click("净果设置")
d.sleep(1)

print("== L1")
for t in top_nodes(d.dump_hierarchy()):
    print("  ", t)
print("应用设置:", d(text="应用设置").exists)
print("摘要行:", d(textContains="共 ").exists)

click("广告拦截")
print("== L2")
for t in top_nodes(d.dump_hierarchy()):
    print("  ", t)
