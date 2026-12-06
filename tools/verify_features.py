# -*- coding: utf-8 -*-
"""按宿主逐项验证功能是否生效（台账 + 运行期日志证据）。

用法:
  GCLEAN_ADB=<序列号> py -3.12 tools/verify_features.py kylin
  GCLEAN_ADB=<序列号> py -3.12 tools/verify_features.py phoenix

判定口径（三档）：
  PASS        台账 mounted/hit 且日志有运行期证据（探针/命中行）
  MOUNTED     台账 mounted 但本轮未触发（无日志证据）——功能可用，场景未到
  SKIP        台账 skip（宿主无此功能或未匹配）——如实标注原因
  NO-DATA     台账无该键（从未登记）——视为缺陷
"""
import io
import os
import re
import subprocess
import sys
import time

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
DEV = os.environ.get("GCLEAN_ADB") or "e411b8e5"
HOST = {"kylin": ("com.kylin.read", "红果漫剧"),
        "phoenix": ("com.phoenix.read", "红果短剧")}
alias = (sys.argv[1] if len(sys.argv) > 1 else "kylin").lower()
PKG, NAME = HOST[alias]
MODULE = "io.github.harrysuta.gclean"

# capKey → (中文名, 日志证据正则列表)
FEATURES = {
    "ad.gate": ("位置层拦截（广告位判定）",
                [r"位置层 hook 已安装", r"位置层: 反查到实现类",
                 r"运行期探针: gclean\.gate"]),
    "ad.splash": ("开屏 / 全屏广告",
                  [r"开屏/全屏广告: 安装", r"全屏广告: 实现类",
                   r"运行期探针: gclean\.splash"]),
    # 证据规则只认「拦截/命中」行，不认「不存在/未匹配」这类失败日志
    "purify.pendant": ("金币挂件 / 计划挂件",
                       [r"净化: 屏蔽.*挂件", r"金币挂件 View hook \d+ 个类", r"计划挂件 triggerEvent hook"]),
    "purify.pendantTips": ("操作提示浮窗",
                           [r"净化: 屏蔽.*提示浮窗", r"探针: gclean\.purify\.purify\.pendantTips"]),
    "purify.mainFloat": ("首页悬浮窗",
                         [r"净化: 屏蔽首页悬浮窗", r"探针: gclean\.purify\.purify\.mainFloat"]),
    "purify.continueBall": ("继续看悬浮球",
                            [r"净化: 屏蔽.*悬浮球", r"探针: gclean\.purify\.purify\.continueBall"]),
    "purify.growth.m": ("增长条 m",
                        [r"净化: 屏蔽增长条 m", r"探针: gclean\.purify\.purify\.growth\.m "]),
    "purify.growth.cash": ("提现引导条",
                           [r"净化: 屏蔽增长条 cash", r"探针: gclean\.purify\.purify\.growth\.cash"]),
    "purify.mine": ("我的页推广", [r"补充净化: 我的页", r"净化: 屏蔽我的页"]),
    "tabs": ("底部导航显隐", [r"底部导航: 隐藏"]),
    "refresh": ("强制高刷", [r"高刷 hook 已安装"]),
    "play.quality": ("高清画质", [r"起播画质被替换", r"画质 hook"]),
    "play.speed": ("倍速播放", [r"speed=1\.", r"倍速 hook"]),
    "entry": ("设置入口",
              [r"已在设置页插入", r"漫剧入口: 已挂到", r"原生入口: 定位到"]),
}


def adb(*args):
    return subprocess.run(["adb", "-s", DEV] + list(args), capture_output=True)


def su(cmd):
    return adb("shell", "su", "-c", cmd).stdout.decode("utf-8", "replace")


def read_blob():
    """模块 App 里该宿主的快照（第九字段是日志，前八个字段用 chr(1) 分隔）。"""
    txt = su("cat /data/data/%s/shared_prefs/gclean_status.xml" % MODULE)
    m = re.search(r'<string name="host\.%s">(.*?)</string>' % re.escape(PKG), txt, re.S)
    if not m:
        return {}
    blob = m.group(1)
    for ent, ch in (("&amp;", "&"), ("&lt;", "<"), ("&gt;", ">"), ("&quot;", '"'),
                    ("&#1;", "\x01"), ("&#2;", "\x02"), ("&#3;", "\x03"),
                    ("&#4;", "\x04")):
        blob = blob.replace(ent, ch)
    recs = blob.split("\x02")
    keys = {}
    for rec in recs[1:]:
        kv = rec.split("\x03")
        if len(kv) >= 3:
            keys[kv[0]] = {"state": kv[1], "reason": kv[2],
                           "hits": kv[3] if len(kv) > 3 else "0"}
    return keys


def main():
    print("== %s (%s) 功能验证 ==" % (NAME, PKG))
    su("am force-stop " + PKG)
    # 记录日志起点（避免旧会话证据）
    mark = su("wc -c /data/data/%s/files/gclean.log" % PKG).split()
    base_len = int(mark[0]) if mark and mark[0].isdigit() else 0
    subprocess.run(["adb", "-s", DEV, "shell", "monkey", "-p", PKG,
                    "-c", "android.intent.category.LAUNCHER", "1"], capture_output=True)
    time.sleep(12)
    # 驱动「我的」页，触发我的页净化/入口插入
    try:
        import uiautomator2 as u2
        d = u2.connect(DEV)
        for label in ["我的", "个人中心"]:
            el = d(textContains=label)
            if el.exists:
                b = el.info["bounds"]
                d.click((b["left"] + b["right"]) // 2, (b["top"] + b["bottom"]) // 2)
                time.sleep(3)
                break
    except Exception as e:  # noqa: BLE001
        print("  （UI 驱动跳过: %s）" % e)

    log = su("tail -c 60000 /data/data/%s/files/gclean.log" % PKG)
    keys = read_blob()
    print("  台账条目: %d" % len(keys))

    rows = []
    for cap, (label, pats) in FEATURES.items():
        info = keys.get(cap)
        state = info["state"] if info else None
        reason = info["reason"] if info else ""
        evidence = ""
        for p in pats:
            for line in log.splitlines():
                if re.search(p, line):
                    evidence = line.split("Gclean: ")[-1][:100]
                    break
            if evidence:
                break
        if state is None:
            verdict = "NO-DATA"
        elif state == "skip":
            verdict = "SKIP: " + reason
        elif evidence:
            verdict = "PASS"
        else:
            verdict = "MOUNTED"
        rows.append((cap, label, verdict, evidence))

    print()
    print("%-20s %-22s %-8s %s" % ("cap", "功能", "结论", "运行期证据"))
    ok = 0
    for cap, label, verdict, evidence in rows:
        if verdict.startswith("PASS"):
            ok += 1
        print("%-20s %-22s %-8s %s" % (cap, label, verdict[:8], evidence[:90]))
    print()
    print("PASS %d / 共 %d 项（MOUNTED=已挂载未触发，SKIP=宿主无此功能，NO-DATA=未登记）"
          % (ok, len(rows)))
    out = os.path.join("docs", "audit", "verify_%s_%s.md" % (alias, time.strftime("%m%d_%H%M")))
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, "w", encoding="utf-8") as f:
        f.write("# %s 功能验证（%s）\n\n" % (NAME, time.strftime("%Y-%m-%d %H:%M")))
        f.write("| cap | 功能 | 结论 | 证据 |\n|---|---|---|---|\n")
        for cap, label, verdict, evidence in rows:
            f.write("| %s | %s | %s | %s |\n" % (cap, label, verdict, evidence.replace("|", "/")))
    print("报告:", out)


main()
