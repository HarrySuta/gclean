# -*- coding: utf-8 -*-
"""以指定 author 向 GitHub 仓库提交文件（Git Data API）。
用法: GCLEAN_GH_TOKEN=xxx py git_author_commit.py <repo> <remote_path> <local_file> <author_name> <author_email> <message> [branch] [proxy]
"""
import base64
import json
import os
import sys
import urllib.request

sys.stdout = __import__("io").TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
TOKEN = os.environ["GCLEAN_GH_TOKEN"]
repo, remote_path, local_file, name, email, msg = sys.argv[1:7]
proxy = sys.argv[8] if len(sys.argv) > 8 else None

opener = urllib.request.build_opener(
    urllib.request.ProxyHandler({"https": proxy, "http": proxy} if proxy else {}))
API = "https://api.github.com/repos/" + repo


def call(path, data=None, method=None):
    req = urllib.request.Request(API + path,
                                 data=json.dumps(data).encode() if data is not None else None,
                                 method=method or ("POST" if data is not None else "GET"))
    req.add_header("Authorization", "token " + TOKEN)
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("User-Agent", "gclean-author")
    if data is not None:
        req.add_header("Content-Type", "application/json; charset=utf-8")
    with opener.open(req) as r:
        return json.loads(r.read() or b"{}")


branch = sys.argv[7] if len(sys.argv) > 7 else "main"
ref = call("/git/refs/heads/" + branch)
head = ref["object"]["sha"]
parent = call("/git/commits/" + head)
content = base64.b64encode(open(local_file, "rb").read()).decode()
blob = call("/git/blobs", {"content": content, "encoding": "base64"})
tree = call("/git/trees", {"base_tree": parent["tree"]["sha"],
                           "tree": [{"path": remote_path, "mode": "100644",
                                     "type": "blob", "sha": blob["sha"]}]})
commit = call("/git/commits", {"message": msg, "tree": tree["sha"], "parents": [head],
                               "author": {"name": name, "email": email,
                                          "date": __import__("datetime").datetime.utcnow()
                                          .strftime("%Y-%m-%dT%H:%M:%SZ")}})
call("/git/refs/heads/main", {"sha": commit["sha"]}, method="PATCH")
print("commit", commit["sha"][:7], "author=", commit["author"]["name"], "<" + commit["author"]["email"] + ">")
