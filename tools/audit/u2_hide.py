# -*- coding: utf-8 -*-
"""隐藏图标开关验证：点 Switch → 校验 LauncherAlias 组件状态。
用法: py -3.12 tools/audit/u2_hide.py <on|off|toggle>
"""
import io
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

PKG = "io.github.ilhmtfmlt2.gclean"
ALIAS = PKG + "/dev.gclean.module.LauncherAlias"


def resolve():
    out = subprocess.run(
        ["adb", "-s", "e411b8e5", "shell", "cmd", "package", "resolve-activity",
         "--brief", "-c", "android.intent.category.LAUNCHER", PKG],
        capture_output=True).stdout.decode("utf-8", "replace")
    return out.strip().splitlines()[-1] if out.strip() else "(none)"


d = u2.connect("e411b8e5")
d.app_start(PKG, wait=True)
d.sleep(2)
sw = d(className="android.widget.Switch")
print("switch exists:", sw.exists)
print("resolve BEFORE:", resolve())
action = sys.argv[1] if len(sys.argv) > 1 else "toggle"
cur = bool(sw.info.get("checked")) if sw.exists else None
print("checked now:", cur)
want = {"on": True, "off": False}.get(action)
if want is not None and cur != want:
    sw.click()
    d.sleep(2)
elif want is None:
    sw.click()
    d.sleep(2)
print("checked after:", bool(sw.info.get("checked")))
print("resolve AFTER:", resolve())
d.screenshot(r"d:\Ai\Gclean\docs\audit\evidence\e48_hide_icon_state.png")
