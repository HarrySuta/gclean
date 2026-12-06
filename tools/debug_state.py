# -*- coding: utf-8 -*-
"""一键全量调试快照：设备/框架/模块状态/宿主配置/日志/UI 树/截图。
用法: py -3.12 tools/debug_state.py [输出目录]
"""
import io
import os
import re
import subprocess
import sys
import time

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
DEV = os.environ.get("GCLEAN_ADB") or "e411b8e5"
OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join("docs", "audit", "evidence")
os.makedirs(OUT, exist_ok=True)
STAMP = time.strftime("%H%M%S")
HOSTS = ["com.phoenix.read", "com.kylin.read"]
MODULE = "io.github.harrysuta.gclean"


def adb(*args):
    return subprocess.run(["adb", "-s", DEV] + list(args), capture_output=True)


def su(cmd):
    return subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", cmd],
                          capture_output=True).stdout.decode("utf-8", "replace")


def section(title, body):
    print("=" * 8, title, "=" * 8)
    print(body.rstrip()[:4000] or "(空)")
    print()


section("设备", adb("shell", "getprop", "ro.product.model").stdout.decode("utf-8", "replace")
        + adb("shell", "getprop", "ro.build.version.release").stdout.decode("utf-8", "replace"))
section("Vector/框架", su("dumpsys package lspd | grep -E 'versionName' | head -1"))
for h in HOSTS:
    section(h + " 版本", su("dumpsys package %s | grep -E 'versionName' | head -1" % h))
    section(h + " 进程", su("pidof " + h) or "未运行")
section("模块 App 安装", su("pm path " + MODULE).strip() or "未安装")
section("宿主配置 gclean_conf.xml", "")
for h in HOSTS:
    print("---", h)
    print(su("cat /data/data/%s/shared_prefs/gclean_conf.xml" % h)[:2500])
section("gclean.log 尾部", "")
for h in HOSTS:
    print("---", h)
    print(su("tail -c 4000 /data/data/%s/files/gclean.log" % h))
# 当前界面
xml = adb("shell", "uiautomator", "dump", "/data/local/tmp/ui.xml")
adb("shell", "su", "-c", "cat /data/local/tmp/ui.xml")
texts = re.findall(r'text="([^"]{1,30})"', su("cat /data/local/tmp/ui.xml"))
section("当前界面可见文本", " | ".join(t for t in texts if t.strip())[:2000])
png = os.path.join(OUT, "dbg_%s.png" % STAMP)
adb("shell", "screencap", "-p", "/data/local/tmp/dbg.png")
adb("pull", "/data/local/tmp/dbg.png", png)
print("截图:", png)
