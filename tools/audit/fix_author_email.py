# -*- coding: utf-8 -*-
"""批量改写历史作者/提交者邮箱（旧用户名 noreply -> 新 ID 关联 noreply）。
用法: py -3.12 tools/audit/fix_author_email.py
"""
import subprocess
import sys

EXPR = ('return b"83404297+HarrySuta@users.noreply.github.com" '
        'if email == b"ilhmtfmlt2@users.noreply.github.com" else email')
r = subprocess.run([sys.executable, "-m", "git_filter_repo", "--force",
                    "--email-callback", EXPR],
                   capture_output=True)
out = (r.stdout + r.stderr).decode("utf-8", "ignore")
print(out[-600:])
print("exit:", r.returncode)
