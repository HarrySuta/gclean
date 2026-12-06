# -*- coding: utf-8 -*-
"""历史清洗：
1) 提交信息里删除 Co-authored-by: Claude 尾注行
2) 从全部历史移除调试用系统 dump 文件
用法: py -3.12 tools/audit/fix_history.py
"""
import subprocess
import sys

MSG_EXPR = ('return message.replace(b"\\nCo-authored-by: Claude <noreply@anthropic.com>", b"")'
            '.replace(b"Co-authored-by: Claude <noreply@anthropic.com>\\n", b"")')
PATHS = ["docs/audit/evidence/lspd_pkg.txt", "docs/audit/evidence/noti.txt"]

cmd = [sys.executable, "-m", "git_filter_repo", "--force",
       "--message-callback", MSG_EXPR, "--invert-paths"]
for p in PATHS:
    cmd += ["--path", p]
r = subprocess.run(cmd, capture_output=True)
print((r.stdout + r.stderr).decode("utf-8", "ignore")[-500:])
print("exit:", r.returncode)
