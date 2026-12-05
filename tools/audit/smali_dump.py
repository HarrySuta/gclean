# -*- coding: utf-8 -*-
"""导出单个 smali 文件里所有 const-string（解码 \\uXXXX）。
用法: py -3.12 tools/audit/smali_dump.py <file.smali>
"""
import io
import re
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
ESC = re.compile(r"\\u([0-9a-fA-F]{4})")
path = sys.argv[1]
lines = open(path, encoding="utf-8", errors="ignore").read().splitlines()
for i, line in enumerate(lines):
    if "const-string" in line:
        text = ESC.sub(lambda m: chr(int(m.group(1), 16)), line)
        # 只打印含中文或明显 UI 文案的
        if any("\u4e00" <= c <= "\u9fff" for c in text) or re.search(r'"[A-Za-z][A-Za-z0-9 _/.:\-]{6,}"', text):
            print("%d  %s" % (i + 1, text.strip()[:200]))
