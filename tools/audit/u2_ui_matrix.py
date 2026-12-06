# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""UI 全量验证矩阵（元素级）。
覆盖：模块 App 结构 / 兼容性检查 / 分宿主诊断 / 自绘确认面板 / 面板尺寸与入口 / 关闭应用。
用法: py -3.12 tools/audit/u2_ui_matrix.py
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


def adb(*args):
    return subprocess.run(["adb", "-s", DEV] + list(args), capture_output=True)


def check(name, ok):
    results.append((name, bool(ok)))
    print(("  PASS " if ok else "  FAIL ") + name)


def click(text, contains=False):
    el = d(textContains=text) if contains else d(text=text)
    if not el.exists:
        return False
    b = el.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.3)
    return True


def panel_win(xml):
    w, _ = d.window_size()
    best = None
    for line in xml.splitlines():
        m = re.match(r'<node[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', line.strip())
        if not m:
            continue
        if (len(line) - len(line.lstrip(" "))) // 2 > 1:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        bw, bh = x2 - x1, y2 - y1
        if bw <= 0 or bh <= 0 or bw >= w:
            continue
        if best is None or bw * bh > best[0]:
            best = (bw * bh, (bw, bh))
    return best[1] if best else None


def cold(pkg, act=None, wait=10):
    adb("shell", "am", "force-stop", pkg)
    if act:
        subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", "am start -n " + act],
                       capture_output=True)
    else:
        adb("shell", "monkey", "-p", pkg, "-c", "android.intent.category.LAUNCHER", "1")
    d.sleep(wait)


print("== 1 模块 App 结构")
cold(MODULE, wait=3)
check("无「总判断」", not d(text="总判断").exists)
check("无独立「诊断」卡", not d(text="诊断").exists)
check("无「共 N 项」摘要", not d(textContains="共 ").exists)
check("运行状态在", d(text="运行状态").exists)
check("红果短剧行", d(text="红果短剧").exists)
check("红果漫剧行", d(text="红果漫剧").exists)
check("管理·兼容性检查", d(text="兼容性检查").exists)
check("指路行", d(textContains="开关在宿主内").exists)
check("关于·隐藏桌面图标", d(text="隐藏桌面图标").exists)
check("模块版本行", d(text="模块版本").exists)

print("== 2 兼容性检查页")
click("兼容性检查")
for it in ["清除适配缓存", "本地适配缓存", "适配日志", "运行日志", "LSPosed日志", "详细调试日志", "复制环境摘要"]:
    check("  项:" + it, d(text=it).exists)
d.press("back")
d.sleep(1)

print("== 3 分宿主诊断")
cold(MODULE, wait=3)
click("红果短剧")
check("PHOENIX-ONLY", d(textContains="红果短剧：").exists and not d(textContains="红果漫剧：").exists)
d.press("back")
d.sleep(0.8)
click("红果漫剧")
check("MANJU-ONLY", d(textContains="红果漫剧：").exists and not d(textContains="红果短剧：").exists)
d.press("back")

print("== 4 自绘确认面板")
cold(MODULE, wait=3)
click("兼容性检查")
click("清除适配缓存")
cls = d(text="清除").info.get("className", "") if d(text="清除").exists else "missing"
check("确认面板自绘(TextView)", str(cls).endswith("TextView"))
d.press("back")
d.press("back")

print("== 5 面板（短剧）")
SET_P = "com.phoenix.read/com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity"
cold("com.phoenix.read", SET_P, wait=12)
click("净果设置", contains=True)
check("无面板摘要行", not d(textContains="共 ").exists)
for g in ["广告拦截", "界面净化", "底部导航", "显示"]:
    check("  组:" + g, d(text=g).exists)
check("关闭应用按钮", d(textContains="关闭应用").exists)
l1 = panel_win(d.dump_hierarchy())
click("广告拦截")
l2 = panel_win(d.dump_hierarchy())
check("一级/二级尺寸一致 %s=%s" % (l1, l2), bool(l1 and l2 and l1 == l2))
check("二级·拦截短剧广告", d(text="拦截短剧广告").exists)
check("二级·边界文案", d(textContains="不影响激励视频").exists)
check("二级·全选按钮", d(textContains="全选").exists or d(textContains="全不选").exists)

print("== 6 关闭应用（漫剧真杀）")
SET_K = "com.kylin.read/com.dragon.read.component.biz.impl.mine.settings.SettingsActivity"
cold("com.kylin.read", SET_K, wait=12)
click("净果设置", contains=True)
click("关闭应用", contains=True)
if d(text="关闭").exists:
    d(text="关闭").click()
d.sleep(3)
alive = adb("shell", "pidof", "com.kylin.read").stdout.strip()
check("进程被杀(pidof none)", not bool(alive))

print()
passed = sum(1 for _, ok in results if ok)
print("RESULT: %d/%d PASS" % (passed, len(results)),
      "ALL-PASS" if passed == len(results) else "HAS-FAIL")
