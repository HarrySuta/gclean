# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""隐藏图标锁死回归：
1) 隐藏 ON → alias 禁用
2) 模拟"没有桌面图标"→ 只能从宿主内面板「打开净果管理」进（显式 intent）
3) 恢复 ON → alias 启用
用法: py -3.12 tools/audit/u2_hide_lockout.py
"""
import io
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect(DEV)
MODULE = "io.github.harrysuta.gclean"
CLS = "dev.gclean.module.ui.SettingsActivity"
PHOENIX_SET = ("com.phoenix.read/"
               "com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity")
results = []


def adb(*args):
    return subprocess.run(["adb", "-s", DEV] + list(args), capture_output=True)


def su(cmd):
    return subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", cmd],
                          capture_output=True)


def alias_enabled():
    out = su("pm dump " + MODULE).stdout.decode("utf-8", "ignore")
    return "disabledComponents" not in out or "dev.gclean.module.LauncherAlias" not in \
        out.split("disabledComponents:")[-1][:200]


def check(name, ok):
    results.append(bool(ok))
    print(("  PASS " if ok else "  FAIL ") + name)


def click(text, contains=False):
    el = d(textContains=text) if contains else d(text=text)
    if not el.exists:
        return False
    b = el.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.3)
    return True


def open_module_ui():
    su("am start -n %s/%s" % (MODULE, CLS))
    d.sleep(2.5)


print("== 0 起点：恢复图标可见")
open_module_ui()
if d(text="隐藏桌面图标").exists and alias_enabled() is False:
    sw = d(className="android.widget.Switch")
    if sw.exists:
        sw.click()
        d.sleep(1.5)
check("图标已恢复(alias enabled)", alias_enabled())

print("== 1 隐藏 ON")
open_module_ui()
sw = d(className="android.widget.Switch")
check("开关存在", sw.exists)
if sw.exists:
    sw.click()
    d.sleep(1.5)
check("alias 已禁用", not alias_enabled())
check("副文案写明恢复路径", d(textContains="净果设置 → 打开净果管理").exists)

print("== 2 锁死场景：宿主内打开净果管理")
su("am force-stop com.phoenix.read")
adb("shell", "monkey", "-p", "com.phoenix.read", "-c", "android.intent.category.LAUNCHER", "1")
d.sleep(10)
su("am start -n " + PHOENIX_SET)
d.sleep(3)
click("净果设置", contains=True)
check("面板有「打开净果管理」", d(text="打开净果管理").exists)
click("打开净果管理")
d.sleep(2.5)
check("模块 App 被打开(隐藏状态可进)",
      d(text="隐藏桌面图标").exists or d(text="运行状态").exists)

print("== 3 恢复 ON")
sw = d(className="android.widget.Switch")
if sw.exists:
    sw.click()
    d.sleep(1.5)
check("alias 恢复启用", alias_enabled())

print()
print("RESULT:", "PASS" if all(results) else "FAIL", "(%d/%d)" % (sum(results), len(results)))
