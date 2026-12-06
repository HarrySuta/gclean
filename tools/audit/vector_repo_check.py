# -*- coding: utf-8 -*-
"""Vector 管理器仓库页实测（经通知入口打开管理器）。
用法: py -3.12 tools/audit/vector_repo_check.py
"""
import io
import re
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
import uiautomator2 as u2

DEV = __import__("os").environ.get("GCLEAN_ADB", "e411b8e5")
d = u2.connect(DEV)
EV = r"d:\Ai\Gclean\docs\audit\evidence"


def texts():
    xml = d.dump_hierarchy()
    return [t for t in re.findall(r'text="([^"]{1,24})"', xml) if t.strip()]


def shot(name):
    d.screenshot(EV + "\\" + name)


# 回桌面
d.press("home")
d.sleep(1)
# 下拉通知
d.open_notification()
d.sleep(2)
print("通知文本:", texts()[:20])
# 点「打开管理器」通知
opened = False
for label in ["点按通知以打开管理器", "Vector 已加载", "模块已更新"]:
    if d(textContains=label).exists:
        d(textContains=label).click()
        d.sleep(4)
        opened = True
        print("已点通知:", label)
        break
print("当前文本:", texts()[:25])
shot("e80_vector_mgr.png")

# 找仓库入口
for label in ["仓库", "Repo", "模块仓库"]:
    el = d(text=label) if d(text=label).exists else d(textContains=label)
    if el.exists:
        el.click()
        d.sleep(4)
        print("已点:", label)
        break
print("仓库页文本:", texts()[:30])
shot("e81_vector_repo.png")

found = d(textContains="净果").exists or d(textContains="Gclean").exists
print("列表直接可见 净果:", found)
if not found and (d(text="搜索").exists or d(descriptionContains="搜索").exists):
    (d(descriptionContains="搜索") if d(descriptionContains="搜索").exists else d(text="搜索")).click()
    d.sleep(1.5)
    d.send_keys("gclean")
    d.sleep(4)
    print("搜索后:", texts()[:30])
    found = d(textContains="净果").exists or d(textContains="Gclean").exists
    shot("e82_vector_search.png")
print("RESULT: Vector 仓库含净果 =", found)
