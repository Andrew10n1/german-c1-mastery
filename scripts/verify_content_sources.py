#!/usr/bin/env python3
"""Check that every url / audioUrl in the bundled content JSON still resolves.

Reads three asset files, walks them recursively, collects every "url" and
"audioUrl" string, probes each unique http(s) URL once, and flags any
"verifiedAt" date older than --max-age-days. Standard library only.
Exit code 1 if any URL is unreachable (unless --warn-only) or any date is stale.
"""
import argparse
import json
import sys
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import date, datetime
from pathlib import Path

ASSETS = Path("app/src/main/assets")
FILES = ["c1_repo_bundle.json", "c1_authentic_readings.json", "c1_content_sources.json"]
URL_KEYS = {"url", "audioUrl"}
UA = {"User-Agent": "Mozilla/5.0 (compatible; sonare-source-check/1.0)"}


def walk(node, path, urls, dates):
    if isinstance(node, dict):
        for k, v in node.items():
            p = f"{path}.{k}" if path else k
            if k in URL_KEYS and isinstance(v, str) and v.strip():
                urls.append((p, v.strip()))
            elif k == "verifiedAt" and isinstance(v, str):
                dates.append((p, v))
            else:
                walk(v, p, urls, dates)
    elif isinstance(node, list):
        for i, v in enumerate(node):
            walk(v, f"{path}[{i}]", urls, dates)


def probe(url, timeout):
    if not url.startswith(("http://", "https://")):
        return None  # relative or local resource, not checked
    last = "unknown"
    for method in ("HEAD", "GET"):
        req = urllib.request.Request(url, method=method, headers=UA)
        try:
            with urllib.request.urlopen(req, timeout=timeout) as r:
                return "" if r.status < 400 else f"HTTP {r.status}"
        except urllib.error.HTTPError as e:
            last = f"HTTP {e.code}"
            # some hosts reject HEAD or bots; retry with GET, then accept 401/403/429 as alive
            if method == "GET" and e.code in (401, 403, 429):
                return ""
        except Exception as e:  # noqa: BLE001
            last = type(e).__name__
    return last


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--assets", default=str(ASSETS))
    ap.add_argument("--max-age-days", type=int, default=90)
    ap.add_argument("--timeout", type=int, default=15)
    ap.add_argument("--workers", type=int, default=8)
    ap.add_argument("--warn-only", action="store_true", help="never fail on unreachable URLs")
    a = ap.parse_args()

    entries, dates = [], []
    for name in FILES:
        f = Path(a.assets) / name
        if not f.exists():
            print(f"MISSING FILE {f}")
            return 1
        urls, ds = [], []
        walk(json.loads(f.read_text(encoding="utf-8")), "", urls, ds)
        entries += [(name, p, u) for p, u in urls]
        dates += [(name, p, d) for p, d in ds]

    unique = sorted({u for _, _, u in entries})
    with ThreadPoolExecutor(a.workers) as ex:
        results = dict(zip(unique, ex.map(lambda u: probe(u, a.timeout), unique)))

    bad = [(n, p, u, results[u]) for n, p, u in entries if results[u]]
    for n, p, u, why in bad:
        print(f"UNREACHABLE {n}:{p} {u} ({why})")

    stale = []
    today = date.today()
    for n, p, d in dates:
        try:
            age = (today - datetime.strptime(d, "%Y-%m-%d").date()).days
        except ValueError:
            stale.append((n, p, d, "bad date"))
            continue
        if age > a.max_age_days:
            stale.append((n, p, d, f"{age} days old"))
    for n, p, d, why in stale:
        print(f"STALE {n}:{p} verifiedAt={d} ({why})")

    print(f"checked {len(unique)} unique URLs ({len(entries)} refs): "
          f"{len(bad)} unreachable refs, {len(stale)} stale verifiedAt, {len(dates)} dated")
    if stale or (bad and not a.warn_only):
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
