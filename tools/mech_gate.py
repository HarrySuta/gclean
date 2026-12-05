# -*- coding: utf-8 -*-
"""机械门：机器能判的检查，提交前跑一次。
用法: py -3.12 tools/mech_gate.py
退出码 0=干净；1=有新违规。
"""
import io
import os
import re
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, "module", "app", "src", "main", "java")

fails = []


def java_files():
    out = []
    for r, _, fs in os.walk(JAVA):
        out += [os.path.join(r, f) for f in fs if f.endswith(".java")]
    return out


def check_unused_imports():
    pat = re.compile(r'^import\s+(?:static\s+)?([\w.]+)\s*;')
    for path in java_files():
        lines = open(path, encoding="utf-8", errors="ignore").read().splitlines()
        body = "\n".join(l for l in lines if not l.startswith("import "))
        for l in lines:
            m = pat.match(l.strip())
            if m:
                cls = m.group(1).split(".")[-1]
                if not re.search(r'\b' + re.escape(cls) + r'\b', body):
                    fails.append("未使用 import: %s: %s" % (os.path.basename(path), l.strip()))


def check_ghost_refs():
    banned = ["ConfigProvider", "EntryGestureHook", "RecyclerViewEntryHook",
              "INSTALL_RESULT", "CapabilityProbe", "NetAdBlockHook", "readFromProvider"]
    for path in java_files():
        txt = open(path, encoding="utf-8", errors="ignore").read()
        for b in banned:
            # 允许出现在「已删/历史」注释里
            for i, line in enumerate(txt.splitlines(), 1):
                s = line.strip()
                is_comment = s.startswith("//") or s.startswith("*") or s.startswith("/*")
                if b in line and not is_comment and "已删" not in line and "不再" not in line:
                    fails.append("幽灵引用 %s: %s:%d" % (b, os.path.basename(path), i))


def check_dead_symbols():
    # 定义即终点的死方法（零调用）
    suspects = {
        r'(?<![A-Za-z0-9_.])byId\(': "UiSchema.byId",
        r'static int hookFalse\(': "HookUtil.hookFalse",
        r'String stats\(\)': "AdPositionHook.stats",
    }
    for path in java_files():
        txt = open(path, encoding="utf-8", errors="ignore").read()
        for needle, label in suspects.items():
            cnt = len(re.findall(needle, txt))
            if 0 < cnt <= 1:
                fails.append("死方法: %s (%s)" % (label, os.path.basename(path)))


def check_junk():
    junk = ["0", "0]", "conf.xml", "log.txt", "log_ky.txt", "ui.xml"]
    r = subprocess.run(["git", "-C", ROOT, "ls-files"], capture_output=True)
    tracked = r.stdout.decode("utf-8", "ignore").splitlines()
    for j in junk:
        if j in tracked:
            fails.append("仓库垃圾被跟踪: " + j)


def check_compile():
    try:
        r = subprocess.run(["cmd", "/c", "gradlew.bat", "--console=plain",
                            "compileReleaseJavaWithJavac"],
                           cwd=os.path.join(ROOT, "module"), capture_output=True)
        out = r.stdout.decode("utf-8", "ignore") + r.stderr.decode("utf-8", "ignore")
        if "BUILD SUCCESSFUL" not in out:
            fails.append("编译失败（见 module 输出）")
    except Exception as e:  # noqa: BLE001
        fails.append("编译检查无法执行: %s" % e)


check_unused_imports()
check_ghost_refs()
check_dead_symbols()
check_junk()
check_compile()

if fails:
    print("MECH GATE FAIL (%d)" % len(fails))
    for f in fails:
        print("  -", f)
    sys.exit(1)
print("MECH GATE PASS")
