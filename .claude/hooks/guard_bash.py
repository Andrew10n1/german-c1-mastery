#!/usr/bin/env python3
"""PreToolUse hook (Bash): enforce the owner rules from CLAUDE.md.

Blocks: force-pushing main/master, deleting tags or remote refs (rollback tags are the safety net),
and rewriting signing config from the shell. A normal push to main is allowed: the merge gate
fast-forwards main by push. Exit 2 blocks the call and tells Claude why."""
import json, re, sys

try:
    cmd = (json.load(sys.stdin).get("tool_input") or {}).get("command", "")
except Exception:
    sys.exit(0)

def block(why):
    sys.stderr.write("Blocked by .claude/hooks/guard_bash.py: " + why + "\n")
    sys.exit(2)

for part in re.split(r"&&|\|\||;|\n", cmd):
    p = " ".join(part.split())
    if re.search(r"\bgit\b.*\bpush\b", p):
        force = re.search(r"(\s|^)(-f|--force|--force-with-lease(=\S+)?|--force-if-includes)(\s|$)", p) or re.search(r"\s\+\S+", p)
        if force and re.search(r"(^|[\s:/+])(main|master)(\s|$)", p + " "):
            block("never force-push main (owner rule 5).")
        if re.search(r"\s--delete\b|\s-d\s|\s:\S+", p) and re.search(r"\bgit push\b", p):
            block("deleting remote refs or tags is irreversible; rollback tags must stay (owner rule 5).")
    if re.search(r"\bgit\b\s+tag\b.*\s(-d|--delete)\b", p):
        block("do not delete tags: rollback-pre-* tags are the rollback path.")
    if re.search(r"(keystore|signingConfig|storePassword|keystore\.properties)", p) and re.search(r"\b(sed|awk|tee|rm|mv|cp|truncate)\b|>>?", p) \
            and "debug.keystore" not in p and "keytool" not in p:
        block("do not touch signing config (owner rule 5).")
sys.exit(0)
