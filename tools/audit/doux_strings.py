# -*- coding: utf-8 -*-
"""提取 smali 里的中文 UI 文案（apktool 用 \\uXXXX 转义）。
用法: py -3.12 tools/audit/doux_strings.py <smali文件|目录>
"""
import os
import re
import sys
import io

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")

KWS = ["适配", "诊断", "连接", "激活", "状态", "可用", "清除", "刷新",
       "探测", "失败", "异常", "扫描", "检测", "缓存", "版本", "注入", "重启",
       "前台", "不可跳过", "重新打开", "关闭", "完成", "生效"]

TARGETS = sys.argv[1:]


def unesc(s):
    try:
        return s.encode("utf-8").decode("unicode_escape")
    except Exception:
        return s


def scan_file(path):
    txt = open(path, encoding="utf-8", errors="ignore").read()
    out = []
    for m in re.finditer(r'const-string [vp]\d+, "((?:\\u[0-9a-fA-F]{4}|[^"\\])*)"', txt):
        v = unesc(m.group(1))
        if any(k in v for k in KWS):
            out.append(v)
    return out


files = []
for t in TARGETS:
    if os.path.isdir(t):
        for r, _, fs in os.walk(t):
            files += [os.path.join(r, f) for f in fs if f.endswith(".smali")]
    else:
        files.append(t)

for f in files:
    vals = scan_file(f)
    if vals:
        print("==", f, "(%d)" % len(vals))
        for v in vals:
            print("   ", v)
