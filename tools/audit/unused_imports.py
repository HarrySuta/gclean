# -*- coding: utf-8 -*-
"""未使用 import 检查：import 的类名在文件其余部分零出现即候选。
用法: py -3.12 tools/audit/unused_imports.py <java文件...>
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
    lines = open(path, encoding="utf-8", errors="ignore").read().splitlines()
    body = "\n".join(l for l in lines if not l.startswith("import "))
    for l in lines:
        m = PAT.match(l.strip())
        if not m:
            continue
        cls = m.group(1).split(".")[-1]
        if not re.search(r'\b' + re.escape(cls) + r'\b', body):
            print("UNUSED", path, l.strip())
