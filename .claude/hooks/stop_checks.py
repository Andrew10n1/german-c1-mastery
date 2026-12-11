#!/usr/bin/env python3
"""Stop hook: two honest end-of-turn checks. Never blocks (always exit 0); it only adds a system message.

1. Unpushed work, done correctly for shallow clones: compare HEAD with `git ls-remote origin <branch>`.
   (Counting commits against a remote-tracking ref is wrong in a shallow cloud clone: it reports
   "unpushed commits, no remote branch" even when the branch is fully pushed.)
2. rc_walk.py drift: CLAUDE.md says any UI string change must update tools/emulator/rc_walk.py in the same
   slice, or the emulator smoke goes red. Warn when dock/tile/button labels changed and rc_walk.py did not."""
import json, re, subprocess, sys

def git(*a):
    r = subprocess.run(["git", *a], capture_output=True, text=True)
    return r.stdout.strip() if r.returncode == 0 else ""

msgs = []
if git("rev-parse", "--is-inside-work-tree") == "true":
    branch = git("rev-parse", "--abbrev-ref", "HEAD")
    head = git("rev-parse", "HEAD")
    if branch and branch != "HEAD":
        remote = git("ls-remote", "--heads", "origin", branch).split()
        if not remote:
            msgs.append(f"Branch {branch} is not on origin yet: push it.")
        elif remote[0] != head:
            msgs.append(f"Branch {branch} differs from origin ({remote[0][:7]} vs local {head[:7]}): push or pull.")
    base = "origin/main" if git("rev-parse", "--verify", "origin/main") else "HEAD~1"
    changed = set(git("diff", "--name-only", base).splitlines()) | set(git("diff", "--name-only").splitlines())
    ui = [f for f in changed if f.endswith(".kt") and ("/ui/" in f or f.endswith("MainActivity.kt"))]
    if ui and "tools/emulator/rc_walk.py" not in changed:
        diff = git("diff", "-U0", base, "--", *ui)
        labels = r'"(Heute|Entdecken|Studio|Bibliothek|Weiter|Prüfung starten|Jetzt eintauchen[^"]*)"'
        if any(l[:1] in "+-" and re.search(labels, l) for l in diff.splitlines() if not l.startswith(("+++", "---"))):
            msgs.append("UI labels used by tools/emulator/rc_walk.py changed but rc_walk.py did not: update it in the same slice.")
if msgs:
    print(json.dumps({"systemMessage": " | ".join(msgs)}))
sys.exit(0)
