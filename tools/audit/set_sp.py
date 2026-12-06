# -*- coding: utf-8 -*-
DEV = __import__("os").environ.get("GCLEAN_ADB")
if not DEV:
    raise SystemExit("请设置环境变量 GCLEAN_ADB（adb 设备序列号）")
"""改宿主 SP（root 写盘 + 修属主），供验证矩阵快速构造配置。
用法:
  py -3.12 tools/audit/set_sp.py <pkg> get
  py -3.12 tools/audit/set_sp.py <pkg> set <key> <value>
  py -3.12 tools/audit/set_sp.py <pkg> del <key>
写盘后必须 force-stop 重启宿主才生效。
"""
import base64
import io
import re
import subprocess
import sys

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
ADB = ["adb", "-s", DEV]
SP = "/data/data/{p}/shared_prefs/gclean_conf.xml"


def sh(cmd):
    return subprocess.run(ADB + ["shell", "su", "-c", cmd],
                          capture_output=True).stdout.decode("utf-8", "replace")


def read_sp(pkg):
    return sh("cat " + SP.format(p=pkg))


def write_sp(pkg, xml):
    tmp = "/data/local/tmp/sp.xml"
    b64 = base64.b64encode(xml.encode("utf-8")).decode()
    sh("echo " + b64 + " | base64 -d > " + tmp)
    uid = sh("stat -c %u:%g " + SP.format(p=pkg)).strip() or "10217:10217"
    sh("cp " + tmp + " " + SP.format(p=pkg) + " && chown " + uid + " "
       + SP.format(p=pkg) + " && chmod 660 " + SP.format(p=pkg))


def set_key(pkg, key, value):
    xml = read_sp(pkg)
    esc = key.replace("&", "&amp;").replace("<", "&lt;")
    pat = re.compile(r'<string name="%s">[^<]*</string>' % re.escape(esc))
    line = '<string name="%s">%s</string>' % (esc, value)
    if pat.search(xml):
        xml = pat.sub(line, xml)
    else:
        xml = xml.replace("</map>", "    " + line + "\n\n</map>")
    write_sp(pkg, xml)


def del_key(pkg, key):
    xml = read_sp(pkg)
    esc = key.replace("&", "&amp;").replace("<", "&lt;")
    xml = re.sub(r'\s*<string name="%s">[^<]*</string>' % re.escape(esc), "", xml)
    write_sp(pkg, xml)


if __name__ == "__main__":
    pkg, op = sys.argv[1], sys.argv[2]
    if op == "get":
        print(read_sp(pkg))
    elif op == "set":
        set_key(pkg, sys.argv[3], sys.argv[4])
        print("set", sys.argv[3], "=", sys.argv[4])
    elif op == "del":
        del_key(pkg, sys.argv[3])
        print("del", sys.argv[3])
    else:
        print(__doc__)
