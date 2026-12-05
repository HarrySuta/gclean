# -*- coding: utf-8 -*-
"""从 CFR 反编译的 Java 里提取中文字符串（含 \\uXXXX 转义）。
用法: py -3.12 tools/audit/java_strings.py <java文件>...
"""
import io
import os
import re
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

PAT = re.compile(r'"((?:\\u[0-9a-fA-F]{4}|[^"\\])*)"')


def decode(s):
    try:
        return s.encode("utf-8").decode("unicode_escape")
    except Exception:
        return s


def scan(path):
    txt = open(path, encoding="utf-8", errors="ignore").read()
    out = []
    for m in PAT.finditer(txt):
        v = decode(m.group(1))
        if any("\u4e00" <= ch <= "\u9fff" for ch in v):
            out.append(v)
    return out


for p in sys.argv[1:]:
    if not os.path.isfile(p):
        continue
    vals = scan(p)
    print("==", p, "(%d)" % len(vals))
    seen = set()
    for v in vals:
        if v not in seen:
            seen.add(v)
            print("   ", v)
