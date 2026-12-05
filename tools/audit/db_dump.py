# -*- coding: utf-8 -*-
"""dump SQLite 表结构与内容（LSPosed 配置库排查）。用法: py db_dump.py <db> [table]"""
import io
import sqlite3
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
db = sys.argv[1]
c = sqlite3.connect(db)
tables = [r[0] for r in c.execute("select name from sqlite_master where type='table'")]
print("tables:", tables)
want = sys.argv[2] if len(sys.argv) > 2 else None
for t in tables:
    if want and t != want:
        continue
    print("==", t)
    cols = [d[1] for d in c.execute("pragma table_info(%s)" % t)]
    print("  cols:", cols)
    for row in c.execute("select * from %s" % t):
        print("  ", row)
