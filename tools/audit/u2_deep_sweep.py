# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""深度排查（矩阵未覆盖项）：
1) 面板开关拨动→SP 写回→拨回（真实读写闭环）
2) tabs 语义（隐藏→tabs_hidden 写入）
3) 详细调试日志开关→remote prefs
4) 复制诊断信息不崩
5) 视觉截图收集（人工看重叠/裁切）
用法: py -3.12 tools/audit/u2_deep_sweep.py
"""
import io
import re
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect(DEV)
MODULE = "io.github.harrysuta.gclean"
results = []
EV = r"d:\Ai\Gclean\docs\audit\evidence"


def adb(*args):
    return subprocess.run(["adb", "-s", DEV] + list(args), capture_output=True)


def su(cmd):
    return subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", cmd],
                          capture_output=True)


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


def sp_get(key):
    out = su("cat /data/data/com.phoenix.read/shared_prefs/gclean_conf.xml").stdout.decode("utf-8", "ignore")
    m = re.search('name="%s">(.*?)<' % re.escape(key), out)
    return m.group(1) if m else None


def open_panel():
    su("am force-stop com.phoenix.read")
    adb("shell", "monkey", "-p", "com.phoenix.read", "-c", "android.intent.category.LAUNCHER", "1")
    d.sleep(10)
    su("am start -n com.phoenix.read/com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity")
    d.sleep(3)
    click("净果设置", contains=True)
    d.sleep(1.5)


print("== 1 开关写回闭环（强制高刷）")
open_panel()
click("显示")
d.sleep(1.2)
if d(text="强制高刷").exists:
    sws = d(className="android.widget.Switch")
    before = sp_get("shared.refresh")
    if sws.count > 0:
        sws[0].click()
        d.sleep(1.2)
        after = sp_get("shared.refresh")
        check("写回变化(%s->%s)" % (before, after), before != after)
        sws2 = d(className="android.widget.Switch")
        sws2[0].click()
        d.sleep(1.2)
        restored = sp_get("shared.refresh")
        check("拨回还原(%s)" % restored, restored == before)
    else:
        check("显示组有开关", False)
else:
    check("显示组有「强制高刷」", False)

print("== 2 tabs 语义")
d.press("back")
d.sleep(1.0)
click("底部导航")
d.sleep(1.2)
before = sp_get("shared.tabs_hidden") or ""
sws = d(className="android.widget.Switch")
if sws.count > 0:
    sws[0].click()
    d.sleep(1.2)
    after = sp_get("shared.tabs_hidden") or ""
    check("tabs_hidden 变化('%s'->'%s')" % (before[:20], after[:20]), before != after)
    sws2 = d(className="android.widget.Switch")
    sws2[0].click()
    d.sleep(1.2)
    restored = sp_get("shared.tabs_hidden") or ""
    check("tabs 拨回还原", restored == before)
else:
    check("tabs 组有开关", False)

print("== 3 详细调试日志开关")
su("am start -n %s/dev.gclean.module.ui.SettingsActivity" % MODULE)
d.sleep(2.5)
click("兼容性检查")
d.sleep(1.5)
if d(text="详细调试日志").exists:
    sw = d(className="android.widget.Switch")
    if sw.exists:
        b4 = bool(sw.info.get("checked"))
        sw.click()
        d.sleep(1.2)
        af = bool(d(className="android.widget.Switch").info.get("checked"))
        check("详细日志开关切换(%s->%s)" % (b4, af), b4 != af)
        d(className="android.widget.Switch").click()
        d.sleep(0.8)
    else:
        check("详细日志有开关", False)
else:
    check("兼容性检查页打开", False)

print("== 4 复制诊断信息")
d.press("back")
d.sleep(1.0)
if not d(text="复制诊断信息").exists:
    d.swipe(0.5, 0.8, 0.5, 0.3, 0.25)
    d.sleep(0.8)
if d(text="复制诊断信息").exists:
    d(text="复制诊断信息").click()
    d.sleep(1.5)
    check("复制诊断不崩(页面仍在)", d(text="运行状态").exists or d(text="模块版本").exists)
else:
    check("有复制诊断入口", False)

print("== 5 视觉截图收集")
su("am start -n %s/dev.gclean.module.ui.SettingsActivity" % MODULE)
d.sleep(2)
d.screenshot(EV + r"\e75_home_light.png")
open_panel()
d.screenshot(EV + r"\e76_panel_l1.png")
click("广告拦截")
d.screenshot(EV + r"\e77_panel_l2.png")
print("  shots saved")

print()
print("RESULT:", "PASS" if all(results) else "FAIL", "(%d/%d)" % (sum(results), len(results)))
