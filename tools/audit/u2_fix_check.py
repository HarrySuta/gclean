# -*- coding: utf-8 -*-
"""本轮修复验证：运行日志免root / LSPosed行已删 / 清除缓存状态 / 生效率口径。
用法: GCLEAN_ADB=... py -3.12 tools/audit/u2_fix_check.py
"""
import io
import os
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

DEV = os.environ.get("GCLEAN_ADB") or "e411b8e5"
d = u2.connect(DEV)
MODULE = "io.github.harrysuta.gclean"
PHOENIX_SET = ("com.phoenix.read/"
               "com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity")
res = []


def su(cmd):
    return subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", cmd], capture_output=True)


def check(name, ok):
    res.append(bool(ok))
    print(("  PASS " if ok else "  FAIL ") + name)


def click(text, contains=False):
    el = d(textContains=text) if contains else d(text=text)
    if not el.exists:
        return False
    b = el.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.4)
    return True


print("== 0 冷启短剧（触发新版上报）")
su("am force-stop com.phoenix.read")
subprocess.run(["adb", "-s", DEV, "shell", "monkey", "-p", "com.phoenix.read",
                "-c", "android.intent.category.LAUNCHER", "1"], capture_output=True)
d.sleep(10)

print("== 1 兼容性检查页")
su("am start -n %s/dev.gclean.module.ui.SettingsActivity" % MODULE)
d.sleep(2.5)
click("兼容性检查")
d.sleep(1.2)
check("LSPosed日志行已删除", not d(text="LSPosed日志").exists)
check("清除缓存行有状态文案", d(textContains="从未清除").exists or d(textContains="上次清除").exists)

print("== 2 运行日志（免 root）")
click("运行日志")
d.sleep(1.5)
body = ""
if d(text="复制日志").exists:
    xml = d.dump_hierarchy()
    body = xml
check("查看弹框出现", d(text="复制日志").exists)
check("日志有真实内容（Gclean 行）", "Gclean" in body and "读取失败" not in body)
check("无 root 提示", "需要 root" not in body)
d.press("back")
d.sleep(0.8)

print("== 3 清除缓存状态更新")
click("清除适配缓存")
d.sleep(1.0)
if d(text="清除").exists:
    click("清除")
    d.sleep(1.5)
check("清除后显示上次清除时间", d(textContains="上次清除").exists)
d.press("back")
d.sleep(0.8)

print("== 4 宿主内面板生效率")
su("am force-stop com.phoenix.read")
subprocess.run(["adb", "-s", DEV, "shell", "monkey", "-p", "com.phoenix.read",
                "-c", "android.intent.category.LAUNCHER", "1"], capture_output=True)
d.sleep(10)
su("am start -n " + PHOENIX_SET)
d.sleep(3)
click("净果设置", contains=True)
d.sleep(1.2)
eff = d(textContains="功能生效")
txt = eff.info.get("text") if eff.exists else ""
print("     生效率文本:", txt)
check("生效率行存在", eff.exists)
check("生效率=100% 或注明宿主无此功能",
      ("100%" in str(txt)) or d(textContains="宿主无此功能").exists)

print()
print("RESULT:", "PASS" if all(res) else "FAIL", "(%d/%d)" % (sum(res), len(res)))
