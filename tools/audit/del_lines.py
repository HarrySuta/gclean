# -*- coding: utf-8 -*-
"""按行号删除文件中的区间（含起止）。用法: py del_lines.py <file> <start> <end>"""
import sys

p, s, e = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
lines = open(p, encoding="utf-8").read().splitlines(keepends=True)
open(p, "w", encoding="utf-8").writelines(lines[: s - 1] + lines[e:])
print("deleted", s, "-", e, "of", len(lines))
