# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""最终判定：一级/二级窗口尺寸一致 + 应用设置页（关闭宿主）可达。
用法: py -3.12 tools/audit/u2_panel_size.py [phoenix|kylin] [kill]
"""
import io
import re
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

which = sys.argv[1] if len(sys.argv) > 1 else "phoenix"
do_kill = len(sys.argv) > 2 and sys.argv[2] == "kill"
PKG = {"phoenix": "com.phoenix.read", "kylin": "com.kylin.read"}[which]
SET = {
    "phoenix": PKG + "/com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity",
    "kylin": PKG + "/com.dragon.read.component.biz.impl.mine.settings.SettingsActivity",
}[which]

d = u2.connect(DEV)


def adb(*args):
    return subprocess.run(["adb", "-s", DEV] + list(args), capture_output=True)


def panel_win(xml):
    """面板窗口 = depth<=1 里宽度小于全屏、面积最大的节点。"""
    w, h = d.window_size()
    best = None
    for line in xml.splitlines():
        s = line.strip()
        m = re.match(r'<node[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', s)
        if not m:
            continue
        depth = (len(line) - len(line.lstrip(" "))) // 2
        if depth > 1:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        bw, bh = x2 - x1, y2 - y1
        if bw <= 0 or bh <= 0 or bw >= w:
            continue
        if best is None or bw * bh > best[0]:
            best = (bw * bh, (bw, bh))
    return best[1] if best else None


def click(text):
    el = d(textContains=text)
    if not el.exists:
        return False
    b = el.info["bounds"]
    d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
    d.sleep(1.5)
    return True


adb("shell", "am", "force-stop", PKG)
adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
d.sleep(10)
subprocess.run(["adb", "-s", DEV, "shell", "su", "-c", "am start -n " + SET],
               capture_output=True)
d.sleep(3)
click("净果设置")
d.sleep(1)

l1 = panel_win(d.dump_hierarchy())
click("广告拦截")
l2 = panel_win(d.dump_hierarchy())
print("L1:", l1, "| L2:", l2, "| 一致:", bool(l1 and l2 and l1 == l2))

d.press("back")
d.sleep(1)
print("应用设置入口:", d(text="应用设置").exists)
click("应用设置")
print("  关闭应用:", d(text="关闭应用").exists, "| 立即关闭:", d(text="立即关闭").exists)

if do_kill:
    click("立即关闭")
    if d(text="关闭").exists:
        d(text="关闭").click()
    d.sleep(3)
    alive = adb("shell", "pidof", PKG).stdout.strip()
    print("  进程存活:", bool(alive), "| pidof:", alive.decode() if alive else "none")

d.press("back")
d.sleep(1)
print("返回一级(广告拦截在):", d(text="广告拦截").exists)
