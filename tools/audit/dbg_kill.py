# -*- coding: utf-8 -*-
"""调试漫剧关闭应用杀进程路径。"""
import io
import os
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

DEV = os.environ.get("GCLEAN_ADB") or "e411b8e5"
d = u2.connect(DEV)
SET_K = "com.kylin.read/com.dragon.read.component.biz.impl.mine.settings.SettingsActivity"


def su(cmd):
    return subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", cmd], capture_output=True)


def texts():
    import re
    xml = d.dump_hierarchy()
    return [t for t in re.findall(r'text="([^"]{1,28})"', xml) if t.strip()]


su("am force-stop com.kylin.read")
subprocess.run(["adb", "-s", DEV, "shell", "monkey", "-p", "com.kylin.read",
                "-c", "android.intent.category.LAUNCHER", "1"], capture_output=True)
d.sleep(12)
su("am start -n " + SET_K)
d.sleep(3)
print("设置页:", texts()[:12])

el = d(textContains="净果设置")
print("净果设置行存在:", el.exists)
if el.exists:
    b = el.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)
print("面板文本:", texts()[:20])

btn = d(textContains="关闭应用")
print("关闭应用按钮存在:", btn.exists)
if btn.exists:
    b = btn.info["bounds"]
    print("按钮 bounds:", b)
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)
print("确认面板文本:", texts()[:12])
for label in ["关闭", "取消"]:
    e = d(text=label)
    if e.exists:
        e.click()
        print("点了:", label)
        break
d.sleep(3)
alive = su("pidof com.kylin.read").stdout.decode().strip()
print("pidof:", alive or "none")
