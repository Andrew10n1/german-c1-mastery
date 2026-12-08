#!/usr/bin/env python3
"""APK size / dex method count recorder and comparer (stdlib only).

Usage:
  python3 scripts/perf_gate.py APK [--baselines docs/qa/perf-baselines.json] [--summary FILE] [--out FILE]

Measures APK bytes and total dex method count (sum of method_ids_size in each
classes*.dex header, no Android tooling needed) and compares with the baselines.
Enforced: exit 1 only when apk_bytes grows > 10% over a NON-NULL baseline.
Report-only: null baselines, dex methods, startup and memory metrics.
"""
import argparse
import json
import struct
import sys
import zipfile
from pathlib import Path

APK_GROWTH_LIMIT = 0.10


def measure(apk):
    p = Path(apk)
    methods = 0
    dex_files = 0
    with zipfile.ZipFile(p) as z:
        for n in z.namelist():
            if n.startswith("classes") and n.endswith(".dex") and "/" not in n:
                with z.open(n) as f:
                    head = f.read(0x70)
                if head[:4] == b"dex\n" and len(head) >= 0x5C:
                    methods += struct.unpack_from("<I", head, 0x58)[0]
                    dex_files += 1
    return {"apk_bytes": p.stat().st_size, "dex_method_count": methods, "dex_files": dex_files}


def compare(measured, baselines):
    """Returns (rows, failed). rows: (metric, measured, baseline, delta|None, status)."""
    rows, failed = [], False
    for key, enforced in (("apk_bytes", True), ("dex_method_count", False)):
        m = measured[key]
        b = baselines.get(key)
        if b is None:
            rows.append((key, m, None, None, "report-only (no baseline)"))
            continue
        delta = (m - b) / b if b else None
        if not enforced:
            status = "report-only"
        elif delta is not None and delta > APK_GROWTH_LIMIT:
            status = f"FAIL (> {int(APK_GROWTH_LIMIT * 100)}% growth)"
            failed = True
        else:
            status = "ok (enforced)"
        rows.append((key, m, b, delta, status))
    for key in ("startup_ms", "memory_mb"):
        rows.append((key, None, baselines.get(key), None,
                     "report-only (macrobenchmark job produces no numbers in CI)"))
    return rows, failed


def render(rows, measured):
    L = ["### APK size and dex gate", "",
         "| metric | measured | baseline | delta | status |", "|---|---|---|---|---|"]
    for k, m, b, d, s in rows:
        delta = f"{d * 100:+.1f}%" if d is not None else "-"
        L.append(f"| {k} | {m if m is not None else '-'} | {b if b is not None else 'null'} | {delta} | {s} |")
    L += ["", f"dex files: {measured['dex_files']}"]
    return "\n".join(L) + "\n"


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("apk")
    ap.add_argument("--baselines", default="docs/qa/perf-baselines.json")
    ap.add_argument("--summary")
    ap.add_argument("--out")
    a = ap.parse_args(argv)
    measured = measure(a.apk)
    bp = Path(a.baselines)
    baselines = json.loads(bp.read_text(encoding="utf-8")).get("baselines", {}) if bp.exists() else {}
    rows, failed = compare(measured, baselines)
    text = render(rows, measured)
    print(text)
    if a.summary:
        with open(a.summary, "a", encoding="utf-8") as f:
            f.write(text)
    if a.out:
        Path(a.out).write_text(json.dumps({"measured": measured, "failed": failed}, indent=2), encoding="utf-8")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
