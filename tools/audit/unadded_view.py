# -*- coding: utf-8 -*-
"""检测「建了 View 但没 addView」的游离控件（copy 按钮那类失误）。
用法: py -3.12 tools/audit/unadded_view.py
"""
import io
import os
import re
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
JAVA = os.path.join(ROOT, "module", "app", "src", "main", "java")

pat_assign = re.compile(r'^\s*(?:final\s+)?(?:TextView|LinearLayout|Switch|ScrollView|View|ImageView|Button)\s+(\w+)\s*=', re.M)

for r, _, fs in os.walk(JAVA):
    for f in fs:
        if not f.endswith(".java"):
            continue
        p = os.path.join(r, f)
        txt = open(p, encoding="utf-8", errors="ignore").read()
        for m in pat_assign.finditer(txt, re.M):
            name = m.group(1)
            if name in ("root", "box", "row", "list", "sv", "t", "d", "v"):
                continue
            body_after = txt[m.end():]
            used = re.search(r'addView\(\s*' + name + r'\b', body_after) or \
                   re.search(r'addRule[\w.]*\(\s*' + name + r'\b', body_after) or \
                   re.search(r'setContentView\(\s*' + name + r'\b', body_after) or \
                   re.search(r'addView\([^)]*' + name + r'\b', body_after) or \
                   re.search(r'return\s+' + name + r'\s*;', body_after) or \
                   re.search(r'params\(\s*' + name + r'\b', body_after)
            if not used:
                line = txt[:m.start()].count("\n") + 1
                print("UNADDED %s:%d %s" % (f, line, name))
print("done")
