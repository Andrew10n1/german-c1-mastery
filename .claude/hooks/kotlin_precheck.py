#!/usr/bin/env python3
"""PostToolUse hook: after an edit to a .kt file, run scripts/precheck_kotlin.py on it.

Cloud sessions have no Android SDK, so a bracket slip otherwise surfaces only in a 5-minute CI compile.
Exit 2 feeds the message back to Claude so it fixes the file at once. Silent on success."""
import json, os, subprocess, sys

try:
    data = json.load(sys.stdin)
except Exception:
    sys.exit(0)
path = (data.get("tool_input") or {}).get("file_path", "")
if not path.endswith(".kt") or not os.path.isfile(path):
    sys.exit(0)
root = os.environ.get("CLAUDE_PROJECT_DIR") or os.getcwd()
script = os.path.join(root, "scripts", "precheck_kotlin.py")
if not os.path.isfile(script):
    sys.exit(0)
r = subprocess.run([sys.executable, script, path], capture_output=True, text=True, cwd=root)
if r.returncode != 0:
    sys.stderr.write("Kotlin bracket check failed (scripts/precheck_kotlin.py):\n" + (r.stdout + r.stderr).strip() + "\n")
    sys.exit(2)
