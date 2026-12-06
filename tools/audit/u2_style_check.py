# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""验收：无独立诊断卡、总判断在、确认面板为自绘（非系统 Button）、面板一键关闭。
用法: py -3.12 tools/audit/u2_style_check.py
"""
import io
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect(DEV)


def adb(*args):
    return subprocess.run(["adb", "-s", DEV] + list(args), capture_output=True)


def custom_confirm(kind):
    """确认面板按钮应为 TextView（自绘），系统 AlertDialog 是 Button。"""
    pos = d(text=kind)
    if not pos.exists:
        return "missing"
    cls = pos.info.get("className", "")
    return cls


print("== 模块 App")
adb("shell", "am", "force-stop", "io.github.harrysuta.gclean")
adb("shell", "monkey", "-p", "io.github.harrysuta.gclean", "-c", "android.intent.category.LAUNCHER", "1")
d.sleep(3)
print("  无「诊断」卡(整词):", not d(text="诊断").exists)
print("  有「总判断」:", d(text="总判断").exists)
print("  有「运行状态」:", d(text="运行状态").exists)

d(text="兼容性检查").click()
d.sleep(1.5)
d(text="清除适配缓存").click()
d.sleep(1.2)
print("  确认面板·清除按钮类:", custom_confirm("清除"))
print("  确认面板·取消按钮类:", custom_confirm("取消"))
d.press("back")
d.press("back")
d.sleep(1)

print("== 宿主面板(短剧)")
adb("shell", "am", "force-stop", "com.phoenix.read")
adb("shell", "am", "start", "-n", "com.phoenix.read/com.dragon.read.pages.splash.SplashActivity")
d.sleep(10)
adb("shell", "su", "-c", "am start -n com.phoenix.read/com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity")
d.sleep(3)
el = d(textContains="净果设置")
if el.exists:
    b = el.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)
print("  一级有关闭按钮:", d(textContains="关闭应用").exists)
d(textContains="关闭应用").click()
d.sleep(1.2)
print("  确认面板·关闭类:", custom_confirm("关闭"))
print("  确认面板·取消类:", custom_confirm("取消"))
d.press("back")
d.sleep(0.8)
print("  取消后进程仍活:", bool(adb("shell", "pidof", "com.phoenix.read").stdout.strip()))

print("== 漫剧关闭应用真杀")
adb("shell", "am", "force-stop", "com.kylin.read")
adb("shell", "monkey", "-p", "com.kylin.read", "-c", "android.intent.category.LAUNCHER", "1")
d.sleep(10)
adb("shell", "su", "-c", "am start -n com.kylin.read/com.dragon.read.component.biz.impl.mine.settings.SettingsActivity")
d.sleep(3)
el = d(textContains="净果设置")
if el.exists:
    b = el.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)
d(textContains="关闭应用").click()
d.sleep(1.2)
if d(text="关闭").exists:
    d(text="关闭").click()
d.sleep(3)
alive = adb("shell", "pidof", "com.kylin.read").stdout.strip()
print("  进程存活:", bool(alive), "| pidof:", alive.decode() if alive else "none")
