# -*- coding: utf-8 -*-
"""GitHub 用户名迁移：ilhmtfmlt2 -> HarrySuta（只改展示引用，不动包名）。"""
import os
import sys

sys.stdout = __import__("io").TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

REPL = [
    ("https://github.com/ilhmtfmlt2/gclean", "https://github.com/HarrySuta/gclean"),
    ("github.com/ilhmtfmlt2/gclean", "github.com/HarrySuta/gclean"),
    ("github.com/ilhmtfmlt2", "github.com/HarrySuta"),
    ("(GitHub: ilhmtfmlt2)", "(GitHub: HarrySuta)"),
    ('href="https://github.com/ilhmtfmlt2">ilhmtfmlt2</a>', 'href="https://github.com/HarrySuta">HarrySuta</a>'),
]

changed = 0
for base in ("module", "docs", "README.md"):
    p = os.path.join(ROOT, base)
    paths = [p] if os.path.isfile(p) else [os.path.join(r, f) for r, _, fs in os.walk(p) for f in fs]
    for path in paths:
        if not path.endswith((".java", ".md", ".kts", ".xml", ".txt")):
            continue
        try:
            t = open(path, encoding="utf-8").read()
        except Exception:
            continue
        new = t
        for a, b in REPL:
            new = new.replace(a, b)
        if new != t:
            open(path, "w", encoding="utf-8").write(new)
            changed += 1
            print("updated", os.path.relpath(path, ROOT))
print("files changed:", changed)
