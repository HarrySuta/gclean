# -*- coding: utf-8 -*-
"""机械门：静态扫描候选问题（阶段 1）。

产出 docs/audit/01-mech-gate.md：
  1. 未使用 import / 未使用 private 方法与字段
  2. 注释掉的代码块 / TODO / 迭代残留标记
  3. 配置键交叉引用（定义/读/写）
  4. 跨文件近似重复代码块
  5. git 逐文件首末提交（表 A 素材）

静态结果只算候选，是否真删以阶段 3 运行时证据为准。
用法：py -3.12 tools/audit/mech_gate.py
"""
import os
import re
import subprocess
import sys
from collections import defaultdict

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC = os.path.join(ROOT, "module", "app", "src", "main", "java")
OUT = os.path.join(ROOT, "docs", "audit", "01-mech-gate.md")


def java_files():
    for dirpath, _dirs, files in os.walk(SRC):
        for f in files:
            if f.endswith(".java"):
                yield os.path.join(dirpath, f)


def rel(p):
    return os.path.relpath(p, ROOT).replace("\\", "/")


def read(p):
    with open(p, encoding="utf-8", errors="replace") as fh:
        return fh.read()


def strip_comments(src):
    """去掉块注释与行注释，保留字符串字面量（简化版）。"""
    out = []
    i, n = 0, len(src)
    in_str = False
    in_line = False
    in_block = False
    while i < n:
        c = src[i]
        nxt = src[i + 1] if i + 1 < n else ""
        if in_line:
            if c == "\n":
                in_line = False
                out.append(c)
            else:
                out.append(" ")
            i += 1
            continue
        if in_block:
            if c == "*" and nxt == "/":
                in_block = False
                out.append("  ")
                i += 2
                continue
            out.append("\n" if c == "\n" else " ")
            i += 1
            continue
        if in_str:
            out.append(c)
            if c == "\\" and nxt:
                out.append(nxt)
                i += 2
                continue
            if c == '"':
                in_str = False
            i += 1
            continue
        if c == '"':
            in_str = True
            out.append(c)
            i += 1
            continue
        if c == "/" and nxt == "/":
            in_line = True
            i += 2
            continue
        if c == "/" and nxt == "*":
            in_block = True
            i += 2
            continue
        out.append(c)
        i += 1
    return "".join(out)


def scan_unused_imports(path, src, code):
    issues = []
    for m in re.finditer(r"^import\s+(static\s+)?([\w.]+)\s*;", code, re.M):
        fqn = m.group(2)
        simple = fqn.split(".")[-1]
        if simple == "*":
            continue
        body = code[: m.start()] + code[m.end():]
        if not re.search(r"\b" + re.escape(simple) + r"\b", body):
            issues.append((rel(path), m.group(0).strip()))
    return issues


def scan_unused_members(path, src, code):
    issues = []
    for m in re.finditer(
        r"^\s*private\s+(?:static\s+)?(?:final\s+)?[\w.<>,\[\]\s]+?\s+(\w+)\s*[(=;]",
        code, re.M):
        name = m.group(1)
        if name in ("if", "for", "while", "switch", "return", "new", "catch"):
            continue
        # 定义处之外的引用次数
        uses = len(re.findall(r"\b" + re.escape(name) + r"\b", code))
        if uses <= 1:
            line = code[: m.start()].count("\n") + 1
            issues.append((rel(path), line, name))
    return issues


def scan_commented_code(path, src):
    issues = []
    for i, line in enumerate(src.splitlines(), 1):
        s = line.strip()
        if not (s.startswith("//") or s.startswith("*") or s.startswith("/*")):
            continue
        body = s.lstrip("/*").strip()
        # 形似被注释掉的 Java 语句
        if re.search(r"\b\w+\s*\(.*\)\s*;?\s*$", body) and re.search(
                r"(install\(|hook|return |new |\.put\(|\.add\()", body):
            issues.append((rel(path), i, s[:110]))
    return issues


def scan_markers(path, src):
    issues = []
    pat = re.compile(r"TODO|FIXME|XXX|暂时|暫时|已停用|废弃|别重|不要启用|旧实现|死代码")
    for i, line in enumerate(src.splitlines(), 1):
        if pat.search(line):
            issues.append((rel(path), i, line.strip()[:110]))
    return issues


KEY_PAT = re.compile(r'"((?:ad|purify|play)\.[\w.]+|separate|tabs_hidden|refresh|hide_icon|midroll|pause|purify)"')


def scan_keys():
    defined, read_at, written_at = set(), defaultdict(list), defaultdict(list)
    for p in java_files():
        code = strip_comments(read(p))
        for m in re.finditer(r"SWITCH_KEYS\s*=\s*\{(.*?)\};", code, re.S):
            for k in re.findall(r'"([\w.]+)"', m.group(1)):
                defined.add(k)
        for m in re.finditer(r'isOn\(\s*"([\w.]+)"', code):
            read_at[m.group(1)].append(rel(p))
        for m in re.finditer(r'isOn\(\s*([A-Z_]+)\s*\)', code):
            read_at["<" + m.group(1) + ">"].append(rel(p))
        for m in re.finditer(r'put\(\s*[^,]+,\s*[^,]*"([\w.]+)"', code):
            written_at[m.group(1)].append(rel(p))
        for m in re.finditer(r'HOST_KEY|"shared\."\s*\+\s*[\w.]*key|SCOPE_SHARED\s*\+\s*"\."\s*\+\s*k', code):
            written_at["<dynamic shared.*>"].append(rel(p))
    return defined, read_at, written_at


def scan_duplicates():
    """跨文件 6 行窗口重复（忽略空白差异），只报不同文件之间的重复。"""
    windows = defaultdict(list)
    for p in java_files():
        lines = [l.strip() for l in read(p).splitlines() if l.strip()]
        for i in range(len(lines) - 5):
            chunk = " ".join(lines[i:i + 6])
            if len(chunk) < 120:
                continue
            windows[chunk].append((rel(p), i + 1))
    out = []
    for chunk, locs in windows.items():
        files = {f for f, _ in locs}
        if len(files) > 1:
            out.append((chunk[:90], locs[:6]))
    return out[:40]


def git_timeline():
    rows = []
    for p in java_files():
        r = rel(p)
        try:
            first = subprocess.run(
                ["git", "log", "--follow", "--diff-filter=A", "--format=%h %ad %s",
                 "--date=short", "--", r],
                cwd=ROOT, capture_output=True, text=True,
                encoding="utf-8", errors="replace").stdout.strip().splitlines()
            last = subprocess.run(
                ["git", "log", "-1", "--format=%h %ad %s", "--date=short", "--", r],
                cwd=ROOT, capture_output=True, text=True,
                encoding="utf-8", errors="replace").stdout.strip()
            rows.append((r, first[-1] if first else "?", last))
        except Exception as e:  # noqa: BLE001
            rows.append((r, "err", str(e)))
    return rows


def main():
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    parts = ["# 机械门扫描报告（阶段 1）\n",
             "> 自动生成：`tools/audit/mech_gate.py`。全部条目只算**候选**，",
             "> 是否删除/合并以阶段 3 运行时证据为准。\n"]

    imports, members = [], []
    commented, markers = [], []
    for p in java_files():
        src = read(p)
        code = strip_comments(src)
        imports += scan_unused_imports(p, src, code)
        members += scan_unused_members(p, src, code)
        commented += scan_commented_code(p, src)
        markers += scan_markers(p, src)

    parts.append("\n## 1. 未使用 import（候选）\n")
    for f, imp in imports:
        parts.append(f"- `{f}` `{imp}`")

    parts.append("\n## 2. 未使用 private 成员（候选）\n")
    for f, ln, name in members:
        parts.append(f"- `{f}:{ln}` `{name}`")

    parts.append("\n## 3. 注释掉的代码（候选）\n")
    for f, ln, s in commented:
        parts.append(f"- `{f}:{ln}` {s}")

    parts.append("\n## 4. 迭代残留标记（TODO/停用/暂时…）\n")
    for f, ln, s in markers:
        parts.append(f"- `{f}:{ln}` {s}")

    parts.append("\n## 5. 配置键交叉引用\n")
    defined, read_at, written_at = scan_keys()
    all_keys = sorted(set(defined) | set(read_at) | set(written_at))
    parts.append("| key | 定义于 SWITCH_KEYS | 读点 | 写点 |")
    parts.append("|---|---|---|---|")
    for k in all_keys:
        parts.append("| `%s` | %s | %s | %s |" % (
            k,
            "Y" if k in defined else "",
            ", ".join(sorted(set(read_at.get(k, [])))) or "-",
            ", ".join(sorted(set(written_at.get(k, [])))) or "-",
        ))

    parts.append("\n## 6. 跨文件重复代码块（6 行窗口，候选）\n")
    for chunk, locs in scan_duplicates():
        parts.append(f"- `{chunk}…`")
        for f, ln in locs:
            parts.append(f"  - `{f}:{ln}`")

    parts.append("\n## 7. 逐文件 git 首末提交（表 A 素材）\n")
    parts.append("| 文件 | 首次 | 最后 |")
    parts.append("|---|---|---|")
    for r, first, last in git_timeline():
        parts.append(f"| `{r}` | {first} | {last} |")

    with open(OUT, "w", encoding="utf-8") as fh:
        fh.write("\n".join(parts) + "\n")
    print("written:", OUT)
    print("imports=%d members=%d commented=%d markers=%d" % (
        len(imports), len(members), len(commented), len(markers)))


if __name__ == "__main__":
    sys.exit(main())
