# -*- coding: utf-8 -*-
"""LSPosed 换包名迁移：旧模块条目→新模块条目（含作用域）。
用法: py lspd_swap_module.py <db> <old_pkg> <new_pkg> <new_apk_path> <scope...>
"""
import sqlite3
import sys

db, old, new, path = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
scopes = sys.argv[5:]
c = sqlite3.connect(db)
rows = list(c.execute("select mid from modules where module_pkg_name=?", (old,)))
for (mid,) in rows:
    c.execute("delete from scope where mid=?", (mid,))
    c.execute("delete from modules where mid=?", (mid,))
    print("removed old", old, mid)
rows = list(c.execute("select mid from modules where module_pkg_name=?", (new,)))
if rows:
    mid = rows[0][0]
    c.execute("update modules set apk_path=?, enabled=1 where mid=?", (path, mid))
    print("updated existing", new, mid)
else:
    cur = c.execute("insert into modules (module_pkg_name, apk_path, enabled, auto_include) values (?,?,1,0)", (new, path))
    mid = cur.lastrowid
    print("inserted new", new, mid)
c.execute("delete from scope where mid=?", (mid,))
for s in scopes:
    c.execute("insert into scope (mid, app_pkg_name, user_id) values (?,?,0)", (mid, s))
c.commit()
print("scope:", list(c.execute("select * from scope where mid=?", (mid,))))
c.close()
