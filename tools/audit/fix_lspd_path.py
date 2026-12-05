# -*- coding: utf-8 -*-
"""修正 LSPosed modules_config.db 里的 apk_path（重装换路径后模块不加载）。
用法: py -3.12 tools/audit/fix_lspd_path.py <db> <pkg> <new-path>
"""
import sqlite3
import sys

db, pkg, path = sys.argv[1], sys.argv[2], sys.argv[3]
c = sqlite3.connect(db)
before = list(c.execute("select mid, apk_path from modules where module_pkg_name=?", (pkg,)))
print("before:", before)
c.execute("update modules set apk_path=? where module_pkg_name=?", (path, pkg))
c.commit()
after = list(c.execute("select mid, apk_path, enabled from modules where module_pkg_name=?", (pkg,)))
print("after:", after)
c.close()
