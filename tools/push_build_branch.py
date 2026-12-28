#!/usr/bin/env python3
"""Push a project to a GitHub repo's build branch so the PyDopamine cloud compiler builds it.

  GITHUB_TOKEN=... python3 tools/push_build_branch.py --repo me/mygame --project ./mygame \\
      --name MyGame --targets windows,linux,macos,android [--tool nuitka] [--mode folder] [--wait]

Token needs: repo contents (write), workflows (write), actions (read). This is the same flow the app uses.
"""
import argparse
import base64
import json
import os
import sys
import time
import urllib.error
import urllib.request

API = "https://api.github.com"
HERE = os.path.dirname(os.path.abspath(__file__))
WORKFLOW = os.path.join(HERE, "..", "app", "src", "main", "assets", "pydopamine-build.yml")


def call(token, method, path, body=None):
    req = urllib.request.Request(API + path, method=method, data=json.dumps(body).encode() if body is not None else None)
    req.add_header("Authorization", "Bearer " + token)
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("User-Agent", "pydopamine")
    if body is not None:
        req.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            data = r.read()
            return r.status, (json.loads(data) if data else {})
    except urllib.error.HTTPError as e:
        data = e.read()
        try:
            return e.code, json.loads(data)
        except Exception:
            return e.code, {"message": data.decode(errors="replace")}


def project_files(root):
    for r, dirs, files in os.walk(root):
        dirs[:] = [d for d in dirs if d not in ("__pycache__", ".git", "build", "dist")]
        for f in files:
            full = os.path.join(r, f)
            yield "project/" + os.path.relpath(full, root).replace(os.sep, "/"), full


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--repo", required=True)
    ap.add_argument("--project", required=True)
    ap.add_argument("--name", default="Game")
    ap.add_argument("--targets", default="windows,linux,macos")
    ap.add_argument("--tool", default="pyinstaller", choices=["pyinstaller", "nuitka"])
    ap.add_argument("--mode", default="onefile", choices=["onefile", "folder"])
    ap.add_argument("--branch", default="pydopamine-build")
    ap.add_argument("--orientation", default="landscape")
    ap.add_argument("--wait", action="store_true")
    a = ap.parse_args()
    token = os.environ["GITHUB_TOKEN"]
    repo = a.repo

    st, r = call(token, "GET", f"/repos/{repo}")
    if st != 200:
        sys.exit(f"repo lookup failed: {st} {r.get('message')}")
    default = r["default_branch"]
    st, ref = call(token, "GET", f"/repos/{repo}/git/ref/heads/{a.branch}")
    exists = st == 200
    if not exists:
        st, ref = call(token, "GET", f"/repos/{repo}/git/ref/heads/{default}")
        if st != 200:
            sys.exit(f"cannot read default branch {default}: {st} {ref.get('message')} (empty repo? create it with a README)")
    parent = ref["object"]["sha"]

    cfg = {"name": a.name, "projectDir": "project", "entry": "main.py", "targets": a.targets.split(","),
           "tool": a.tool, "mode": a.mode, "windowed": "auto", "orientation": a.orientation}
    files = {".github/workflows/pydopamine-build.yml": open(WORKFLOW, "rb").read(),
             "pydopamine-build.json": json.dumps(cfg, indent=2).encode()}
    for rel, full in project_files(a.project):
        files[rel] = open(full, "rb").read()
    print(f"{len(files)} files")

    entries = []
    for path, data in files.items():
        st, b = call(token, "POST", f"/repos/{repo}/git/blobs", {"content": base64.b64encode(data).decode(), "encoding": "base64"})
        if st != 201:
            sys.exit(f"blob failed for {path}: {st} {b.get('message')}")
        entries.append({"path": path, "mode": "100644", "type": "blob", "sha": b["sha"]})
    st, tree = call(token, "POST", f"/repos/{repo}/git/trees", {"tree": entries})
    if st != 201:
        sys.exit(f"tree failed: {st} {tree.get('message')}")
    st, commit = call(token, "POST", f"/repos/{repo}/git/commits",
                      {"message": f"PyDopamine build: {a.name}", "tree": tree["sha"], "parents": [parent]})
    if st != 201:
        sys.exit(f"commit failed: {st} {commit.get('message')}")
    sha = commit["sha"]
    if exists:
        st, u = call(token, "PATCH", f"/repos/{repo}/git/refs/heads/{a.branch}", {"sha": sha, "force": True})
    else:
        st, u = call(token, "POST", f"/repos/{repo}/git/refs", {"ref": f"refs/heads/{a.branch}", "sha": sha})
    if st not in (200, 201):
        sys.exit(f"ref update failed: {st} {u.get('message')}")
    print("pushed", sha[:7], "to", a.branch)
    if not a.wait:
        return

    run = None
    for _ in range(30):
        st, rs = call(token, "GET", f"/repos/{repo}/actions/runs?head_sha={sha}")
        if st == 200 and rs.get("workflow_runs"):
            run = rs["workflow_runs"][0]
            break
        time.sleep(5)
    if not run:
        sys.exit("no workflow run appeared (are Actions enabled? does the token have the workflow scope?)")
    print("run:", run["html_url"])
    while True:
        st, jobs = call(token, "GET", f"/repos/{repo}/actions/runs/{run['id']}/jobs")
        line = " | ".join(f"{j['name']}: {j['status']}{'/' + j['conclusion'] if j['conclusion'] else ''}" for j in jobs.get("jobs", []))
        st, run = call(token, "GET", f"/repos/{repo}/actions/runs/{run['id']}")
        print(time.strftime("%H:%M:%S"), run["status"], line, flush=True)
        if run["status"] == "completed":
            break
        time.sleep(20)
    st, arts = call(token, "GET", f"/repos/{repo}/actions/runs/{run['id']}/artifacts")
    for x in arts.get("artifacts", []):
        print("artifact:", x["name"], round(x["size_in_bytes"] / 1e6, 2), "MB")
    print("conclusion:", run["conclusion"])
    sys.exit(0 if run["conclusion"] == "success" else 1)


if __name__ == "__main__":
    main()
