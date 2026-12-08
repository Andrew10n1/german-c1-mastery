#!/usr/bin/env python3
"""Monthly feed health check for Sonare podcast/video feeds (stdlib only).

Reads every PodcastFeedSpec in PodcastFeedCatalog.kt, PodcastFeedLibrary.kt and
VideoFeedLibrary.kt (id + rssUrl), fetches each feed politely (timeout, retries,
<= 4 workers, per-host delay) and reports HTTP status, RSS validity, https
enclosures, newest item age and host. Flags: dead, stale (> 90 days), http-only.

Usage: python3 scripts/check_feed_health.py [--out-dir DIR] [--date YYYY-MM-DD]
Writes <out-dir>/<date>.md and <date>.json. Exit code is 0 even when feeds are
dead (a health report must not fail the schedule); 2 only if no feeds parse.
"""
import argparse
import json
import re
import sys
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from email.utils import parsedate_to_datetime
from pathlib import Path

AUDIO_DIR = Path("domain-engine/src/main/java/com/example/audio")
SOURCES = [
    ("podcast-catalog", "PodcastFeedCatalog.kt"),
    ("podcast-library", "PodcastFeedLibrary.kt"),
    ("video", "VideoFeedLibrary.kt"),
]
STALE_DAYS = 90
MAX_WORKERS = 4
TIMEOUT = 20
RETRIES = 2
HOST_DELAY = 1.0
MAX_BYTES = 40 * 1024 * 1024  # some publisher feeds carry thousands of episodes (13 MB+)
UA = "SonareFeedHealth/1.0 (monthly link check)"

SPEC_RE = re.compile(r'\bid\s*=\s*"([^"]+)".*?\brssUrl\s*=\s*"([^"]+)"', re.S)


def parse_specs(text):
    """Return [(id, rssUrl)] for each PodcastFeedSpec( ... ) block in Kotlin source."""
    out = []
    for block in text.split("PodcastFeedSpec(")[1:]:
        # Stop at the next spec's start so a missing rssUrl cannot borrow a later one.
        m = SPEC_RE.search(block[:2000])
        if m:
            out.append((m.group(1), m.group(2)))
    return out


def _local(tag):
    return tag.rsplit("}", 1)[-1] if isinstance(tag, str) else ""


def _parse_date(s):
    try:
        d = parsedate_to_datetime(s.strip())
    except Exception:
        try:
            d = datetime.fromisoformat(s.strip().replace("Z", "+00:00"))
        except Exception:
            return None
    if d is None:
        return None
    if d.tzinfo is None:
        d = d.replace(tzinfo=timezone.utc)
    return d


def analyze_rss(body, now):
    """Parse feed bytes. Returns dict: valid_rss, items, https_enclosure, http_only,
    newest (iso str|None), newest_age_days (int|None)."""
    res = {"valid_rss": False, "items": 0, "https_enclosure": False,
           "http_only": False, "newest": None, "newest_age_days": None}
    try:
        root = ET.fromstring(body)
    except ET.ParseError:
        # Salvage a feed truncated by the size cap: cut after the last complete item.
        cut = body.rfind(b"</item>")
        if cut < 0 or not body.lstrip().startswith(b"<?xml") and not body.lstrip().startswith(b"<rss"):
            return res
        try:
            root = ET.fromstring(body[:cut + 7] + b"</channel></rss>")
        except ET.ParseError:
            return res
    if _local(root.tag) not in ("rss", "feed", "RDF"):
        return res
    res["valid_rss"] = True
    https_n = http_n = 0
    newest = None
    for el in root.iter():
        if _local(el.tag) not in ("item", "entry"):
            continue
        res["items"] += 1
        for ch in el.iter():
            cl = _local(ch.tag)
            if cl == "enclosure" or (cl == "link" and ch.get("rel") == "enclosure") \
                    or (cl == "content" and ch.get("url") and ch.get("medium") in ("audio", "video")):
                url = ch.get("url") or ch.get("href") or ""
                if url.startswith("https://"):
                    https_n += 1
                elif url.startswith("http://"):
                    http_n += 1
            elif cl in ("pubDate", "published", "updated", "date") and ch.text:
                d = _parse_date(ch.text)
                if d is None:
                    continue
                # prefer the newest non-future date; future-dated only as a fallback
                if newest is None or (d <= now and (newest > now or d > newest)):
                    newest = d
    res["https_enclosure"] = https_n > 0
    res["http_only"] = http_n > 0 and https_n == 0
    if newest:
        res["newest"] = newest.isoformat()
        res["newest_age_days"] = max(0, (now - newest).days)
    return res


def classify(status, analysis):
    flags = []
    if status is None or status >= 400 or not analysis["valid_rss"]:
        return ["dead"]
    if analysis["items"] == 0:
        flags.append("empty")
    age = analysis["newest_age_days"]
    if age is not None and age > STALE_DAYS:
        flags.append("stale")
    if age is None and analysis["items"] > 0:
        flags.append("no-dates")
    if analysis["http_only"]:
        flags.append("http-only")
    return flags


_host_lock = threading.Lock()
_host_next = {}


def _polite(host):
    with _host_lock:
        t = max(time.monotonic(), _host_next.get(host, 0.0))
        _host_next[host] = t + HOST_DELAY
    wait = t - time.monotonic()
    if wait > 0:
        time.sleep(wait)


def fetch(url):
    """Returns (status|None, body|None, error|None). Retries on network errors / 429 / 5xx."""
    host = urllib.parse.urlparse(url).netloc
    last = (None, None, "no attempt")
    for attempt in range(RETRIES + 1):
        _polite(host)
        req = urllib.request.Request(url, headers={
            "User-Agent": UA,
            "Accept": "application/rss+xml, application/xml, text/xml, */*"})
        try:
            with urllib.request.urlopen(req, timeout=TIMEOUT) as r:
                return r.status, r.read(MAX_BYTES), None
        except urllib.error.HTTPError as e:
            last = (e.code, None, f"HTTP {e.code}")
            if e.code not in (429, 500, 502, 503, 504):
                return last
        except Exception as e:  # timeouts, DNS, TLS
            last = (None, None, f"{type(e).__name__}: {e}"[:200])
        if attempt < RETRIES:
            time.sleep(2 * (attempt + 1))
    return last


def check_one(entry, now):
    kind, fid, url = entry
    status, body, err = fetch(url)
    analysis = analyze_rss(body or b"", now)
    return {
        "kind": kind, "id": fid, "url": url, "host": urllib.parse.urlparse(url).netloc,
        "status": status, "error": err, "flags": classify(status, analysis),
        "valid_rss": analysis["valid_rss"], "items": analysis["items"],
        "https_enclosure": analysis["https_enclosure"],
        "newest": analysis["newest"], "newest_age_days": analysis["newest_age_days"],
        "feed_https": url.startswith("https://"),
    }


def load_entries(root):
    entries, seen = [], set()
    for kind, fname in SOURCES:
        text = (Path(root) / AUDIO_DIR / fname).read_text(encoding="utf-8")
        for fid, url in parse_specs(text):
            if (fid, url) in seen:
                continue
            seen.add((fid, url))
            entries.append((kind, fid, url))
    return entries


def render_md(date, results):
    dead = [r for r in results if "dead" in r["flags"]]
    stale = [r for r in results if "stale" in r["flags"]]
    http_only = [r for r in results if "http-only" in r["flags"] or not r["feed_https"]]
    ok = [r for r in results if not r["flags"]]
    L = [f"# Feed health {date}", "",
         f"Feeds checked: {len(results)}. OK: {len(ok)}. Dead: {len(dead)}. "
         f"Stale (> {STALE_DAYS} days): {len(stale)}. http-only: {len(http_only)}.", ""]

    def section(title, rows):
        L.append(f"## {title} ({len(rows)})")
        L.append("")
        if not rows:
            L.append("None.")
        else:
            L.append("| id | kind | status | newest age (days) | host | detail |")
            L.append("|---|---|---|---|---|---|")
            for r in rows:
                L.append(f"| {r['id']} | {r['kind']} | {r['status']} | {r['newest_age_days']} | "
                         f"{r['host']} | {r['error'] or ','.join(r['flags'])} |")
        L.append("")

    section("Dead", dead)
    section("Stale", stale)
    section("http-only", http_only)
    L += ["## All feeds", "",
          "| id | kind | HTTP | valid RSS | https enclosure | newest age (days) | host | flags |",
          "|---|---|---|---|---|---|---|---|"]
    for r in sorted(results, key=lambda r: (r["kind"], r["id"])):
        L.append(f"| {r['id']} | {r['kind']} | {r['status']} | {r['valid_rss']} | {r['https_enclosure']} | "
                 f"{r['newest_age_days']} | {r['host']} | {','.join(r['flags']) or 'ok'} |")
    return "\n".join(L) + "\n"


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("--root", default=".")
    ap.add_argument("--out-dir", default="docs/instinct/feed-health")
    ap.add_argument("--date", default=datetime.now(timezone.utc).strftime("%Y-%m-%d"))
    a = ap.parse_args(argv)
    entries = load_entries(a.root)
    if not entries:
        print("no feeds parsed", file=sys.stderr)
        return 2
    now = datetime.now(timezone.utc)
    with ThreadPoolExecutor(max_workers=MAX_WORKERS) as ex:
        results = list(ex.map(lambda e: check_one(e, now), entries))
    out = Path(a.out_dir)
    out.mkdir(parents=True, exist_ok=True)
    (out / f"{a.date}.json").write_text(
        json.dumps({"date": a.date, "stale_days": STALE_DAYS, "feeds": results}, indent=2, ensure_ascii=False),
        encoding="utf-8")
    md = render_md(a.date, results)
    (out / f"{a.date}.md").write_text(md, encoding="utf-8")
    print(md.split("## ")[0])
    return 0


if __name__ == "__main__":
    sys.exit(main())
