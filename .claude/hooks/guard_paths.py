#!/usr/bin/env python3
"""PreToolUse hook (Edit/Write/MultiEdit): protect files the owner rules put off limits.

- c1_exam_mocks.json / c1_exam_model_answers.json: untracked on purpose; never create or add them.
- keystores and secrets: never written.
- edits that introduce signing config into Gradle files (owner rule 5: never touch signing).
Exit 2 blocks the edit and tells Claude why."""
import json, os, sys

try:
    ti = json.load(sys.stdin).get("tool_input") or {}
except Exception:
    sys.exit(0)
path = ti.get("file_path", "")
base = os.path.basename(path)

def block(why):
    sys.stderr.write("Blocked by .claude/hooks/guard_paths.py: " + why + "\n")
    sys.exit(2)

if base in ("c1_exam_mocks.json", "c1_exam_model_answers.json"):
    block(base + " is kept out of git by design (CLAUDE.md). Do not create or edit it.")
if base in (".env", "keystore.properties") or base.endswith((".jks", ".keystore", ".p12", ".pem")):
    block("secret/signing file; never write it (owner rule 5, and no secrets in the repo).")
if base.endswith((".gradle", ".gradle.kts", ".properties")):
    text = (ti.get("new_string") or ti.get("content") or "") + " ".join(
        (e.get("new_string") or "") for e in (ti.get("edits") or []))
    if any(t in text for t in ("signingConfig", "storePassword", "keyPassword", "storeFile")):
        block("this edit touches signing config; only the owner changes signing (owner rule 5).")
sys.exit(0)
