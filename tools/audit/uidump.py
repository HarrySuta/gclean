# -*- coding: utf-8 -*-
"""从 uiautomator dump 的 xml 提取文本与 bounds。
用法: py -3.12 tools/audit/uidump.py <xml文件> [关键词...]
"""
import re
import sys
import io

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
path = sys.argv[1]
kws = sys.argv[2:] or ["净果", "全不选", "全选"]
txt = open(path, encoding="utf-8", errors="ignore").read()
pat = re.compile(r'text="([^"]*)"[^>]*?bounds="(\[[^"]*?\]\[[^"]*?\])"')
for m in pat.finditer(txt):
    if any(k in m.group(1) for k in kws):
        print(m.group(1), m.group(2))
