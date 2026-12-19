#!/usr/bin/env python3
"""Advisory handoff checks; never ask a session to push, pull, or rewrite a candidate."""

import json
import re
import subprocess


def git(*args, timeout=8):
    try:
        return subprocess.run(["git", *args], capture_output=True, text=True, timeout=timeout)
    except (OSError, subprocess.TimeoutExpired):
        return None


def value(*args):
    result = git(*args)
    return result.stdout.strip() if result is not None and result.returncode == 0 else ""


def ref_note(branch, head):
    if not branch or branch == "HEAD":
        return None  # Intentional detached candidates are not remote branches.
    result = git("ls-remote", "--exit-code", "--heads", "origin", f"refs/heads/{branch}")
    if result is None or result.returncode not in (0, 2):
        return f"Remote state for {branch} could not be verified."
    if result.returncode == 2:
        return f"{branch} is local only; no remote ref was verified."
    refs = result.stdout.split()
    if not refs:
        return f"Remote state for {branch} could not be verified."
    if refs[0] != head:
        return f"{branch} differs from the remote ({refs[0][:7]} vs {head[:7]}); preserve both pending reconciliation."
    return None


def messages():
    if value("rev-parse", "--is-inside-work-tree") != "true":
        return []
    notes = []
    note = ref_note(value("rev-parse", "--abbrev-ref", "HEAD"), value("rev-parse", "HEAD"))
    if note:
        notes.append(note)
    base = "origin/main" if value("rev-parse", "--verify", "origin/main") else "HEAD~1"
    changed = set(value("diff", "--name-only", base).splitlines()) | set(value("diff", "--name-only").splitlines())
    ui = [path for path in changed if path.endswith(".kt") and ("/ui/" in path or path.endswith("MainActivity.kt"))]
    witness = "tools/emulator/rc_walk.py"
    if ui and witness not in changed:
        diff = value("diff", "-U0", base, "--", *ui)
        known_labels = r'"(Heute|Entdecken|Studio|Bibliothek|Weiter|Prüfung starten|Jetzt eintauchen[^\"]*)"'
        if any(line[:1] in "+-" and re.search(known_labels, line) for line in diff.splitlines() if not line.startswith(("+++", "---"))):
            notes.append("Check whether the changed label is actually exercised by the emulator walk. Update its selector or expected state only if affected.")
    return notes


if __name__ == "__main__":
    notes = messages()
    if notes:
        print(json.dumps({"systemMessage": " | ".join(notes)}))
