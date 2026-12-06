#!/usr/bin/env python3
"""Fetch real German reading excerpts with provenance.

Input : scripts/real_readings_map.json   {unitId: {"kind": "wikipedia|wikisource|gutenberg|cc_video", "title": ...}}
Output: app/src/main/assets/c1_real_readings.json

Python stdlib only. Nothing is invented: an entry is written only when real text was
fetched, the licence was read from the live wiki (siteinfo rightsinfo) and the licence is on
the allowlist. See docs/instinct/track-a2-pipeline.md.
"""
import argparse
import datetime
import json
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

USER_AGENT = "SonareReadingsPipeline/1.0 (German C1 learning app; contact: Andrew10n1/german-c1-mastery on GitHub)"
ALLOWED_LICENSES = ("CC BY-SA 4.0", "CC BY 4.0", "public domain", "section-5-UrhG")
MIN_WORDS = 600
MAX_WORDS = 1200
WIKIS = {
    "wikipedia": {"host": "de.wikipedia.org", "publisher": "Wikipedia (de)", "label": "Wikipedia-Autoren"},
    "wikisource": {"host": "de.wikisource.org", "publisher": "Wikisource (de)", "label": "Wikisource-Autoren"},
}
# Sections that never belong in a reading text.
SKIP_SECTIONS = {
    "literatur", "weblinks", "einzelnachweise", "anmerkungen", "siehe auch", "quellen",
    "fußnoten", "belege", "nachweise", "externe links", "film", "filme", "diskografie",
}
HEADING = re.compile(r"^\s*=+\s*(.*?)\s*=+\s*$")
SENTENCE_END = re.compile(r"(?<=[.!?])[\"“”»«’']?\s+(?=[A-ZÄÖÜ„»\"])")


class FetchError(Exception):
    pass


def http_json(host, params, retries=3):
    url = "https://%s/w/api.php?%s" % (host, urllib.parse.urlencode(params))
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": "application/json"})
    last = None
    for attempt in range(retries):
        try:
            with urllib.request.urlopen(req, timeout=30) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except (urllib.error.URLError, TimeoutError, json.JSONDecodeError) as exc:
            last = exc
            time.sleep(1.5 * (attempt + 1))
    raise FetchError("request failed: %s" % last)


def normalize_license(rights_text, rights_url):
    """Map the wiki's own rights statement to an allowlist label, or return None."""
    blob = ("%s %s" % (rights_text or "", rights_url or "")).lower()
    if "creativecommons.org/licenses/by-sa/4.0" in blob or "attribution-sharealike 4.0" in blob or "attribution-share alike 4.0" in blob:
        return "CC BY-SA 4.0"
    if "creativecommons.org/licenses/by/4.0" in blob:
        return "CC BY 4.0"
    return None


def license_allowed(label):
    return label in ALLOWED_LICENSES


def word_count(text):
    return len(text.split())


def split_sections(plain):
    """Yield (heading_or_None, [paragraphs]) in document order."""
    sections = []
    heading, paras, buf = None, [], []

    def flush_para():
        if buf:
            paras.append(" ".join(buf).strip())
            buf.clear()

    for line in plain.splitlines():
        m = HEADING.match(line)
        if m:
            flush_para()
            sections.append((heading, paras))
            heading, paras = m.group(1), []
        elif not line.strip():
            flush_para()
        else:
            buf.append(line.strip())
    flush_para()
    sections.append((heading, paras))
    return sections


def cut_at_sentence(paragraph, limit):
    """Longest run of whole sentences of paragraph within limit words, or ''."""
    sentences = SENTENCE_END.split(paragraph)
    out, n = [], 0
    for s in sentences:
        w = word_count(s)
        if n + w > limit:
            break
        out.append(s)
        n += w
    return " ".join(out)


def build_excerpt(plain, min_words=MIN_WORDS, max_words=MAX_WORDS):
    """Contiguous excerpt from the start of the article, whole paragraphs, no mid-sentence cut.

    Returns the text, or None when the article has fewer than min_words usable words
    (we never pad)."""
    chosen, n = [], 0
    for heading, paras in split_sections(plain):
        if heading is not None and heading.strip().lower() in SKIP_SECTIONS:
            break  # reference sections end the usable body
        for p in paras:
            if word_count(p) < 8:  # list stubs, captions, table debris
                continue
            w = word_count(p)
            if n + w <= max_words:
                chosen.append(p)
                n += w
            else:
                room = max_words - n
                part = cut_at_sentence(p, room) if room >= 40 else ""
                if part:
                    chosen.append(part)
                    n += word_count(part)
                return ("\n\n".join(chosen), n) if n >= min_words else (None, n)
            if n >= max_words:
                return "\n\n".join(chosen), n
    return ("\n\n".join(chosen), n) if n >= min_words else (None, n)


def fetch_wiki(kind, title, retrieved_at):
    wiki = WIKIS[kind]
    host = wiki["host"]
    rights = http_json(host, {
        "action": "query", "meta": "siteinfo", "siprop": "rightsinfo", "format": "json", "formatversion": "2",
    })
    info = rights.get("query", {}).get("rightsinfo", {})
    license_label = normalize_license(info.get("text"), info.get("url"))
    if license_label is None or not license_allowed(license_label):
        raise FetchError("licence %r not recognised or not on the allowlist" % (info.get("text"),))
    data = http_json(host, {
        "action": "query", "prop": "extracts|info|revisions", "explaintext": "1", "redirects": "1",
        "inprop": "url", "rvprop": "ids|timestamp", "titles": title, "format": "json", "formatversion": "2",
    })
    pages = data.get("query", {}).get("pages", [])
    if not pages or pages[0].get("missing") or not pages[0].get("extract"):
        raise FetchError("page %r not found or empty" % title)
    page = pages[0]
    excerpt, words = build_excerpt(page["extract"])
    if excerpt is None:
        raise FetchError("only %d usable words (need %d); not padding" % (words, MIN_WORDS))
    rev = (page.get("revisions") or [{}])[0]
    url = page.get("canonicalurl") or page.get("fullurl")
    if not url:
        raise FetchError("no canonical URL returned")
    rev_note = (", Version %s vom %s" % (rev.get("revid"), rev.get("timestamp"))) if rev.get("revid") else ""
    return {
        "title": page["title"],
        "source": {
            "publisher": wiki["publisher"],
            "url": url,
            "license": license_label,
            "attribution": "%s, \u201e%s\u201c, %s%s, %s" % (wiki["label"], page["title"], url, rev_note, license_label),
            "retrievedAt": retrieved_at,
        },
        "wordCount": words,
        "text": excerpt,
    }


def process(mapping, retrieved_at, only=None):
    entries, failures = [], []
    for unit_id in sorted(mapping):
        if only and unit_id not in only:
            continue
        spec = mapping[unit_id]
        kind = spec.get("kind")
        try:
            if kind in WIKIS:
                title = spec.get("title")
                if not title:
                    raise FetchError("map entry needs a title")
                result = fetch_wiki(kind, title, retrieved_at)
                if not license_allowed(result["source"]["license"]):
                    raise FetchError("licence not allowed")
                entries.append(dict(unitId=unit_id, **result))
            elif kind in ("gutenberg", "cc_video"):
                raise FetchError("kind %r is not implemented: no verifiable licence/transcript source yet" % kind)
            else:
                raise FetchError("unknown kind %r" % kind)
        except FetchError as exc:
            failures.append((unit_id, str(exc)))
            print("SKIP %s: %s" % (unit_id, exc), file=sys.stderr)
        time.sleep(1.5)  # polite: shared CI IPs hit Wikipedia 429 at 0.3s
    return entries, failures


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--map", default="scripts/real_readings_map.json")
    ap.add_argument("--out", default="app/src/main/assets/c1_real_readings.json")
    ap.add_argument("--retrieved-at", default=datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d"),
                    help="YYYY-MM-DD; pass a fixed value for reproducible output")
    ap.add_argument("--only", action="append", help="limit to a unitId (repeatable)")
    ap.add_argument("--allow-partial", action="store_true", help="write the entries that succeeded even if some failed")
    args = ap.parse_args(argv)
    with open(args.map, encoding="utf-8") as fh:
        mapping = json.load(fh)
    entries, failures = process(mapping, args.retrieved_at, set(args.only) if args.only else None)
    if failures and not args.allow_partial:
        print("%d entries failed; nothing written (use --allow-partial)." % len(failures), file=sys.stderr)
        return 1
    with open(args.out, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(entries, fh, ensure_ascii=False, indent=2, sort_keys=True)
        fh.write("\n")
    print("wrote %d entries to %s (%d skipped)" % (len(entries), args.out, len(failures)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
