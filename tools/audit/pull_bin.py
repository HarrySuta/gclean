# -*- coding: utf-8 -*-
"""用 adb exec-out su -c cat 拉任意 root 文件（二进制安全）。
用法: py -3.12 tools/audit/pull_bin.py <device-file> <local-file>
"""
import subprocess
import sys

src, dst = sys.argv[1], sys.argv[2]
r = subprocess.run(["adb", "-s", "e411b8e5", "exec-out", "su", "-c", "cat " + src],
                   capture_output=True)
open(dst, "wb").write(r.stdout)
print("wrote", dst, len(r.stdout), "bytes; sqlite:", r.stdout[:15] == b"SQLite format 3")
