#!/usr/bin/env python3
"""Check that relative Markdown links in the repository resolve.

Run from the repository root: python3 scripts/docs_link_check.py
Exits 1 and lists the offenders when a link target is missing.
"""
from __future__ import annotations

import glob
import os
import re
import sys

ROOTS = ["docs/**/*.md", "README.md", "RELEASE_NOTES.md", "ARCHITECTURE_UPDATE.md"]
LINK = re.compile(r"\[[^\]]*\]\(([^)\s]+)\)")
SKIP_PREFIXES = ("http://", "https://", "mailto:", "tel:")


def markdown_files() -> list[str]:
    files: list[str] = []
    for pattern in ROOTS:
        files.extend(glob.glob(pattern, recursive=True))
    return sorted(set(files))


def broken_links() -> tuple[int, list[str]]:
    checked = 0
    broken: list[str] = []
    for path in markdown_files():
        with open(path, encoding="utf-8", errors="replace") as handle:
            text = handle.read()
        for match in LINK.finditer(text):
            target = match.group(1).split("#")[0]
            if not target or target.startswith(SKIP_PREFIXES):
                continue
            checked += 1
            if target.startswith("/"):
                resolved = target.lstrip("/")
            else:
                resolved = os.path.normpath(os.path.join(os.path.dirname(path), target))
            if not os.path.exists(resolved):
                broken.append(f"{path}: {target}")
    return checked, broken


def main() -> int:
    checked, broken = broken_links()
    for entry in broken:
        print(f"broken link {entry}")
    print(f"{checked} relative links checked, {len(broken)} broken")
    return 1 if broken else 0


if __name__ == "__main__":
    sys.exit(main())
