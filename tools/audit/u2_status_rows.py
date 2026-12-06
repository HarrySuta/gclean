# -*- coding: utf-8 -*-
"""读模块 App 状态行的关键文本（验证注入时间/未接入判据）。"""
import io
import os
import re
import subprocess
import sys
import time

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

DEV = os.environ.get("GCLEAN_ADB") or "e411b8e5"
MODULE = "io.github.harrysuta.gclean"
d = u2.connect(DEV)

subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", "am force-stop " + MODULE],
               capture_output=True)
subprocess.run(["adb", "-s", DEV, "shell", "monkey", "-p", MODULE,
                "-c", "android.intent.category.LAUNCHER", "1"], capture_output=True)
time.sleep(3)
xml = d.dump_hierarchy()
ts = [t for t in re.findall(r'text="([^"]{1,80})"', xml) if t.strip()]
rows = [t for t in ts if ("已适配" in t or "未适配" in t or "作用域" in t)]
print("状态行:")
for r in rows:
    print(" ", r)
