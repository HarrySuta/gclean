"""在本地参考源码 + Hgzen 反编译里搜「首页悬浮窗」实现。"""
import glob
import io
import os
import re
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')

ROOTS = [
    r'd:\Ai\Gclean\refs\src',
    r'd:\Ai\Gclean\refs\decoded\hgzen\sources',
]
PATTERNS = [
    re.compile(r'pages[./]main[./][A-Za-z0-9_]{1,3}\b'),
    re.compile(r'MainFloatWindow', re.I),
    re.compile(r'HomeFloat', re.I),
    re.compile(r'mainFloat', re.I),
    re.compile(r'首页悬浮'),
    re.compile(r'悬浮窗'),
]

seen = set()
for root in ROOTS:
    if not os.path.isdir(root):
        continue
    for f in glob.glob(os.path.join(root, '**', '*.java'), recursive=True) + \
             glob.glob(os.path.join(root, '**', '*.kt'), recursive=True):
        try:
            s = open(f, encoding='utf-8', errors='ignore').read()
        except Exception:
            continue
        hits = []
        for i, line in enumerate(s.splitlines(), 1):
            for p in PATTERNS:
                if p.search(line):
                    hits.append((i, line.strip()[:150]))
                    break
        if not hits:
            continue
        rel = os.path.relpath(f, root)
        key = (rel, tuple(h[1][:50] for h in hits[:2]))
        if key in seen:
            continue
        seen.add(key)
        print(f'--- {rel}')
        for i, line in hits[:6]:
            print(f'   {i}: {line}')
