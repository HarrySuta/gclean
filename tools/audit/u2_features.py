# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""验证本轮四项：副标题框架信息 / 日志查看弹框 / 生效率行+明细 / 顶栏截图。
用法: py -3.12 tools/audit/u2_features.py
"""
import io
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

d = u2.connect(DEV)
MODULE = "io.github.harrysuta.gclean"
PHOENIX_SET = ("com.phoenix.read/"
               "com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity")
EV = r"d:\Ai\Gclean\docs\audit\evidence"
results = []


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
    d.sleep(1.5)
    return True


print("== 1 副标题=框架连接信息")
su("am force-stop " + MODULE)
su("monkey -p " + MODULE + " -c android.intent.category.LAUNCHER 1")
d.sleep(3)
sub = d(textContains="已连接")
alt = d(textContains="框架未连接")
check("副标题为框架信息(已连接/未连接)", sub.exists or alt.exists)
print("     文本:", (sub.info.get("text") if sub.exists else
                  (alt.info.get("text") if alt.exists else "?")))
d.screenshot(EV + r"\e78_home_topbar.png")

print("== 2 日志查看弹框（适配/运行/LSPosed）")
click("兼容性检查")
for name in ["适配日志", "运行日志", "LSPosed日志"]:
    click(name)
    ok_viewer = d(text="复制日志").exists and d(text="关闭").exists
    body_ok = d(textContains="已挂载").exists or d(textContains="Gclean").exists \
        or d(textContains="读取失败").exists or d(textContains="已命中").exists
    check("%s 弹框可看+可复制" % name, ok_viewer and body_ok)
    d.press("back")
    d.sleep(0.8)
d.press("back")
d.sleep(0.8)

print("== 3 生效率行 + 明细（宿主内）")
su("am force-stop com.phoenix.read")
subprocess.run(["adb", "-s", DEV, "shell", "monkey", "-p", "com.phoenix.read",
                "-c", "android.intent.category.LAUNCHER", "1"], capture_output=True)
d.sleep(10)
su("am start -n " + PHOENIX_SET)
d.sleep(3)
click("净果设置", contains=True)
d.sleep(1.2)
eff = d(textContains="功能生效")
check("生效率行存在", eff.exists)
print("     文本:", eff.info.get("text") if eff.exists else "?")
if eff.exists:
    b = eff.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)
    detail = (d(textContains="已挂载").exists or d(textContains="已命中").exists
              or d(textContains="未适配").exists)
    check("明细弹框含三档条目", detail and d(text="复制").exists)
    d.screenshot(EV + r"\e79_eff_detail.png")
    d.press("back")

print()
print("RESULT:", "PASS" if all(results) else "FAIL",
      "(%d/%d)" % (sum(results), len(results)))
