# -*- coding: utf-8 -*-
"""全量静态扫描：
1) 配置键三方对照：UiSchema.keys vs HookPrefs.SWITCH_KEYS vs HostConfig/HookPrefs 读写
2) UI 文案假话检测（绝对化承诺词）
3) 数字/文案一致性（N 项、x/12 残留）
用法: py -3.12 tools/audit/static_sweep.py
"""
import io
import os
import re
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
JAVA = os.path.join(ROOT, "module", "app", "src", "main", "java")


def read(p):
    return open(p, encoding="utf-8", errors="ignore").read()


def java_files():
    out = []
    for r, _, fs in os.walk(JAVA):
        out += [os.path.join(r, f) for f in fs if f.endswith(".java")]
    return out


issues = []

# ---- 1. 配置键三方对照 ----
ui = read(os.path.join(JAVA, "dev/gclean/module/UiSchema.java"))
prefs = read(os.path.join(JAVA, "dev/gclean/module/HookPrefs.java"))

schema_keys = set(re.findall(r'sw\("[^"]+",\s*"[^"]*",\s*[^,]+,\s*([^)]+)\)', ui, re.S))
# sw(...) 最后可变参数是 keys，逐项解析
item_keys = set()
for m in re.finditer(r'sw\((.*?)\)\s*,?\s*\n', ui, re.S):
    args = m.group(1)
    strs = re.findall(r'"([^"]+)"', args)
    # 前两个是 title/desc，其余含 cap 字符串与 keys；keys 形如 ad.xxx / purify.xxx / tabs
    for s in strs[2:]:
        if "." in s or s == "tabs":
            item_keys.add(s)

switch_keys = set(re.findall(r'"(ad\.[^"]+|purify\.[^"]+|tabs|refresh|play\.[^"]+)"', prefs))

print("== UiSchema 项键 ==")
print(sorted(item_keys))
print("== SWITCH_KEYS ==")
print(sorted(switch_keys))

only_schema = item_keys - switch_keys - {"tabs"}
only_switch = switch_keys - item_keys
if only_schema:
    issues.append("UiSchema 有键但 SWITCH_KEYS 没有（面板写了但台账不认）: %s" % sorted(only_schema))
if only_switch:
    issues.append("SWITCH_KEYS 有键但 UiSchema 没有（孤儿键/无 UI）: %s" % sorted(only_switch))

# tabs 语义特殊：keys[0] 是 tab 名不是配置键
if "tabs" not in prefs:
    issues.append("SWITCH_KEYS 缺 tabs")

# ---- 2. UI 文案假话检测 ----
claims = [
    (r"仍可从\s*LSPosed", "假话：LSPosed 跳转按钮隐藏后消失"),
    (r"\d+\s*/\s*12\s*项", "残留 x/12 文案"),
    (r"功能可用数|项功能可用", "残留功能可用数文案"),
    (r"去\s*LSPosed.*勾选", "误导：作用域静态声明，无需勾选"),
]
for path in java_files():
    txt = read(path)
    for i, line in enumerate(txt.splitlines(), 1):
        for pat, why in claims:
            if re.search(pat, line) and not line.strip().startswith("//") and not line.strip().startswith("*"):
                issues.append("%s:%d %s | %s" % (os.path.basename(path), i, why, line.strip()[:60]))

# ---- 3. Toast/文案中的数字一致性 ----
for path in java_files():
    txt = read(path)
    for i, line in enumerate(txt.splitlines(), 1):
        if re.search(r"共\s*\d+\s*项|已挂载\s*\d+|14 项|23 项", line) and not line.strip().startswith(("//", "*")):
            issues.append("%s:%d 硬编码数字文案 | %s" % (os.path.basename(path), i, line.strip()[:70]))

# ---- 4. 常量包名 ----
const = read(os.path.join(JAVA, "dev/gclean/module/Constants.java"))
pkg = re.search(r'MODULE_PKG = "([^"]+)"', const)
print("== MODULE_PKG ==", pkg.group(1) if pkg else "?")
gradle = read(os.path.join(ROOT, "module", "app", "build.gradle.kts"))
apid = re.search(r'applicationId = "([^"]+)"', gradle)
print("== applicationId ==", apid.group(1) if apid else "?")
if pkg and apid and pkg.group(1) != apid.group(1):
    issues.append("MODULE_PKG(%s) != applicationId(%s)" % (pkg.group(1), apid.group(1)))

print()
if issues:
    print("ISSUES (%d)" % len(issues))
    for x in issues:
        print(" -", x)
else:
    print("STATIC SWEEP CLEAN")
