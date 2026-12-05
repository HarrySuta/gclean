# -*- coding: utf-8 -*-
"""扫描 apktool 解码的 smali，解码 \\uXXXX 转义，定位 UI 文案。
用法: py -3.12 tools/audit/smali_str.py <smali根目录> [关键词...]
"""
import io
import os
import re
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

KW = sys.argv[2:] or ["连接", "激活", "扫描", "诊断", "适配", "状态", "版本", "作用域", "已注入"]
ESC = re.compile(r"\\u([0-9a-fA-F]{4})")


def decode(s):
    return ESC.sub(lambda m: chr(int(m.group(1), 16)), s)


root = sys.argv[1]
hits = 0
for dirpath, _, files in os.walk(root):
    for fn in files:
        if not fn.endswith(".smali"):
            continue
        path = os.path.join(dirpath, fn)
        try:
            lines = open(path, encoding="utf-8", errors="ignore").read().splitlines()
        except Exception:
            continue
        for i, line in enumerate(lines):
            if "const-string" not in line:
                continue
            text = decode(line)
            if any(k in text for k in KW):
                rel = os.path.relpath(path, root)
                print("%s:%d  %s" % (rel, i + 1, text.strip()[:160]))
                hits += 1
print("---\n共 %d 条" % hits)
