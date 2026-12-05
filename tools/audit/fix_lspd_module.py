# -*- coding: utf-8 -*-
"""恢复 LSPosed 模块启用与作用域（换签名后被自动禁用）。
用法: py -3.12 tools/audit/fix_lspd_module.py <db> <module_pkg> <scope_pkg...>
"""
import sqlite3
import sys

db, pkg = sys.argv[1], sys.argv[2]
scopes = sys.argv[3:]
c = sqlite3.connect(db)
mid = list(c.execute("select mid from modules where module_pkg_name=?", (pkg,)))[0][0]
c.execute("update modules set enabled=1 where module_pkg_name=?", (pkg,))
c.execute("delete from scope where mid=?", (mid,))
for s in scopes:
    c.execute("insert into scope (mid, app_pkg_name, user_id) values (?,?,0)", (mid, s))
c.commit()
print("module:", list(c.execute("select mid, enabled, apk_path from modules where module_pkg_name=?", (pkg,))))
print("scope:", list(c.execute("select * from scope where mid=?", (mid,))))
c.close()
