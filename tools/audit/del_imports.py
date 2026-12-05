# -*- coding: utf-8 -*-
"""删除未使用 import（先读后写，避免截断文件）。
用法: py -3.12 tools/audit/del_imports.py <java文件...>
"""
import io
import os
import re
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

PAT = re.compile(r'^import\s+(?:static\s+)?([\w.]+)\s*;')

for path in sys.argv[1:]:
    if not os.path.isfile(path):
        continue
    text = open(path, encoding="utf-8", errors="ignore").read()
    lines = text.splitlines(keepends=True)
    body = "".join(l for l in lines if not l.startswith("import "))
    out = []
    removed = 0
    for l in lines:
        m = PAT.match(l.strip())
        if m:
            cls = m.group(1).split(".")[-1]
            if not re.search(r'\b' + re.escape(cls) + r'\b', body):
                removed += 1
                continue
        out.append(l)
    if removed:
        open(path, "w", encoding="utf-8").writelines(out)
        print("cleaned", removed, path)
