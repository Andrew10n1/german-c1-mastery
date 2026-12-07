#!/usr/bin/env python3
"""Lesetexte: real, non-Wikipedia German reading texts (7 Dec 2026).

Fetches whole prose passages from Wikisource (de) and Project Gutenberg and writes
app/src/main/assets/lesen/lesetexte.json. Nothing is written by us: the text is the author's
own, public domain (author died more than 70 years ago), with the source and the transcription
credit kept. Only paragraph selection and cleaning happen here. Python 3 standard library only.

    python3 scripts/build_lesetexte.py --out app/src/main/assets/lesen          # all works
    python3 scripts/build_lesetexte.py --only tucholsky_wendriner               # one work
    python3 scripts/test_build_lesetexte.py                                     # offline tests

A work that cannot be fetched or cleaned to at least MIN_WORDS words is reported and skipped,
never padded. Wikimedia rate-limits shared IPs hard: requests are spaced and retried.
"""
import argparse
import html
import json
import re
import sys
import time
import urllib.parse
import urllib.request
from html.parser import HTMLParser

UA = "SonareBuild/1.0 (private German learning app; reading-text builder)"
MIN_WORDS = 450
MAX_WORDS = 950
WS_API = "https://de.wikisource.org/w/api.php"
PG_TXT = "https://www.gutenberg.org/cache/epub/%d/pg%d.txt"


class FetchError(Exception):
    pass


def http_get(url, retries=5, pause=4.0):
    last = None
    for i in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.read().decode("utf-8", "replace")
        except Exception as e:  # noqa: BLE001
            last = e
            time.sleep(pause * (i + 1))
    raise FetchError("%s: %s" % (url, last))


def ws_api(params):
    q = dict(params)
    q["format"] = "json"
    q["formatversion"] = "2"
    return json.loads(http_get(WS_API + "?" + urllib.parse.urlencode(q)))


# ---------- cleaning (pure, tested offline) ----------

class _TextExtractor(HTMLParser):
    """HTML to paragraphs. Drops tables (Textdaten header), edit links, references, page marks."""
    SKIP_TAGS = {"table", "script", "style", "sup", "noscript", "figure"}
    SKIP_CLASSES = ("mw-editsection", "noprint", "reference", "pagenum", "ws-pagenum", "ws-noexport",
                    "mw-empty-elt", "toc", "hauptseite", "ws-header", "wst-header", "metadata")
    BLOCK = {"p", "div", "br", "li", "h1", "h2", "h3", "h4", "blockquote", "dd", "dt", "tr"}

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.out = []
        self.cur = []
        self.stack = []  # (tag, skip)
        self.skip_depth = 0

    def _flush(self):
        t = re.sub(r"\s+", " ", "".join(self.cur)).strip()
        if t:
            self.out.append(t)
        self.cur = []

    def handle_starttag(self, tag, attrs):
        cls = dict(attrs).get("class", "") or ""
        skip = tag in self.SKIP_TAGS or any(c in cls.split() or c in cls for c in self.SKIP_CLASSES)
        if tag in ("br", "img", "hr"):
            if tag == "br" and not self.skip_depth:
                self.cur.append(" ")
            return
        self.stack.append((tag, skip))
        if skip:
            self.skip_depth += 1
        elif tag in self.BLOCK and not self.skip_depth:
            self._flush()

    def handle_endtag(self, tag):
        for i in range(len(self.stack) - 1, -1, -1):
            if self.stack[i][0] == tag:
                skipped = self.stack[i][1]
                del self.stack[i:]
                if skipped:
                    self.skip_depth = max(0, self.skip_depth - 1)
                break
        if tag in self.BLOCK and not self.skip_depth:
            self._flush()

    def handle_data(self, data):
        if not self.skip_depth:
            self.cur.append(data)

    def close(self):
        super().close()
        self._flush()


def html_to_paragraphs(markup):
    p = _TextExtractor()
    p.feed(markup)
    p.close()
    return p.out


PAGE_MARK = re.compile(r"\[\s*\d{1,4}\s*\]")
FOOTNOTE = re.compile(r"\[\s*(?:\d{1,3}|[a-z])\s*\]")


def clean_paragraph(t):
    t = PAGE_MARK.sub("", t)
    t = FOOTNOTE.sub("", t)
    t = t.replace("­", "").replace("​", "")
    t = re.sub(r"\s+([,.;:!?])", r"\1", t)
    return re.sub(r"\s+", " ", t).strip()


def words(t):
    return len(re.findall(r"[A-Za-zÄÖÜäöüß][A-Za-zÄÖÜäöüß'-]*", t))


def looks_like_prose(t):
    n = words(t)
    if n < 14:
        return False
    letters = sum(c.isalpha() for c in t)
    if letters < 0.7 * len(t):
        return False
    return bool(re.search(r"[.!?:»«\"“”)]\s*$", t)) or n >= 40


def strip_gutenberg(text):
    m = re.search(r"\*\*\* ?START OF (?:THE|THIS) PROJECT GUTENBERG EBOOK[^\n]*\n", text)
    if m:
        text = text[m.end():]
    e = re.search(r"\*\*\* ?END OF (?:THE|THIS) PROJECT GUTENBERG EBOOK", text)
    if e:
        text = text[:e.start()]
    return text


def gutenberg_paragraphs(text):
    text = strip_gutenberg(text.replace("\r\n", "\n"))
    out = []
    for block in re.split(r"\n\s*\n", text):
        t = re.sub(r"\s*\n\s*", " ", block).strip()
        t = re.sub(r"\[Illustration[^\]]*\]", "", t)
        t = re.sub(r"=([^=]+)=", r"\1", t)      # =bold=
        t = re.sub(r"\+([^+]+)\+", r"\1", t)    # +gesperrt+
        t = re.sub(r"_([^_]+)_", r"\1", t)      # _italic_
        t = re.sub(r"(?<![\w/:])/([^/\s][^/]{0,60}?)/(?![\w/])", r"\1", t)  # /italic/ (older Gutenberg markup)
        t = t.replace("[", "").replace("]", "") if re.fullmatch(r"\[[^\]]*\]", t) else t
        out.append(clean_paragraph(t))
    return out


def cut_at_sentence(paragraph, limit):
    if words(paragraph) <= limit:
        return paragraph
    parts = re.split(r"(?<=[.!?])\s+", paragraph)
    acc, n = [], 0
    for s in parts:
        w = words(s)
        if n + w > limit:
            break
        acc.append(s)
        n += w
    return " ".join(acc)


def select_excerpt(paragraphs, skip_words=0, min_words=MIN_WORDS, max_words=MAX_WORDS, start_with=""):
    """Whole prose paragraphs, starting at the paragraph that begins with start_with (else after
    skip_words of body text); stops once >= min_words."""
    prose = [p for p in (clean_paragraph(x) for x in paragraphs) if looks_like_prose(p)]
    if start_with:
        for k, p in enumerate(prose):
            if p.startswith(start_with):
                prose = prose[k:]
                break
        else:
            return [], 0
    skipped, i = 0, 0
    while i < len(prose) and skipped < skip_words:
        skipped += words(prose[i])
        i += 1
    chosen, total = [], 0
    for p in prose[i:]:
        w = words(p)
        if total + w > max_words:
            room = max_words - total
            if room >= 60:
                cut = cut_at_sentence(p, room)
                if cut and words(cut) >= 30:
                    chosen.append(cut)
                    total += words(cut)
            break
        chosen.append(p)
        total += w
        if total >= min_words and p.rstrip().endswith((".", "!", "?", "“", "«")) and total >= max_words * 0.8:
            break
    if total < min_words:
        return [], total
    return chosen, total


# ---------- sources ----------

def ws_find_title(spec):
    if spec.get("title"):
        return spec["title"]
    res = ws_api({"action": "query", "list": "search", "srsearch": spec["search"], "srnamespace": "0", "srlimit": "5"})
    hits = [h["title"] for h in res.get("query", {}).get("search", [])]
    need = spec.get("titleContains", "").lower()
    for h in hits:
        if need in h.lower():
            return h
    raise FetchError("no Wikisource page for %r (hits: %s)" % (spec.get("search"), hits))


def fetch_wikisource(spec, retrieved_at):
    title = ws_find_title(spec)
    time.sleep(3)
    res = ws_api({"action": "parse", "page": title, "prop": "text|revid", "disableeditsection": "1", "redirects": "1"})
    parsed = res.get("parse")
    if not parsed:
        raise FetchError("parse failed for %s" % title)
    paragraphs = html_to_paragraphs(parsed["text"])
    time.sleep(3)
    rights = ws_api({"action": "query", "meta": "siteinfo", "siprop": "rightsinfo"})["query"]["rightsinfo"]
    url = "https://de.wikisource.org/wiki/" + urllib.parse.quote(parsed["title"].replace(" ", "_"))
    return {
        "title": parsed["title"],
        "paragraphs": paragraphs,
        "publisher": "Wikisource (de)",
        "url": url,
        "license": "public domain (Autor gestorben %s); Transkription Wikisource: %s" % (spec["authorDied"], rights.get("text", "CC BY-SA 4.0")),
        "attribution": "%s: %s. Wikisource (de), %s, Version %s, abgerufen %s." % (spec["author"], parsed["title"], url, parsed.get("revid", "?"), retrieved_at),
    }


def fetch_gutenberg(spec, retrieved_at, local_dir=None):
    pgid = int(spec["pgId"])
    text = None
    if local_dir:
        try:
            with open("%s/pg%d.txt" % (local_dir, pgid), encoding="utf-8") as f:
                text = f.read()
        except OSError:
            text = None
    if text is None:
        text = http_get(PG_TXT % (pgid, pgid))
    paragraphs = gutenberg_paragraphs(text)
    url = "https://www.gutenberg.org/ebooks/%d" % pgid
    return {
        "title": spec["title"],
        "paragraphs": paragraphs,
        "publisher": "Projekt Gutenberg (gutenberg.org)",
        "url": url,
        "license": "public domain (Autor gestorben %s)" % spec["authorDied"],
        "attribution": "%s: %s. Project Gutenberg eBook #%d, %s, abgerufen %s." % (spec["author"], spec["title"], pgid, url, retrieved_at),
    }


def build_one(spec, retrieved_at, local_dir):
    src = fetch_wikisource(spec, retrieved_at) if spec["kind"] == "wikisource" else fetch_gutenberg(spec, retrieved_at, local_dir)
    chosen, total = select_excerpt(src["paragraphs"], spec.get("skipWords", 0), start_with=spec.get("startWith", ""))
    if not chosen:
        raise FetchError("only %d usable words" % total)
    return {
        "id": spec["id"],
        "title": spec["displayTitle"] if spec.get("displayTitle") else src["title"],
        "author": spec["author"],
        "year": spec.get("year", 0),
        "genre": spec["genre"],
        "register": spec.get("register", ""),
        "note": spec.get("note", ""),
        "source": {
            "publisher": src["publisher"], "url": src["url"], "license": src["license"],
            "attribution": src["attribution"], "retrievedAt": retrieved_at,
        },
        "wordCount": total,
        "paragraphs": chosen,
    }


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("--works", default="scripts/lesetexte_works.json")
    ap.add_argument("--out", default="app/src/main/assets/lesen")
    ap.add_argument("--only", default="")
    ap.add_argument("--retrieved-at", default=time.strftime("%Y-%m-%d", time.gmtime()))
    ap.add_argument("--local-texts", default="scripts/hoerbuch_texts")
    a = ap.parse_args(argv)
    cfg = json.load(open(a.works, encoding="utf-8"))
    only = {x for x in a.only.split(",") if x}
    texts, report = [], []
    for spec in cfg["works"]:
        if only and spec["id"] not in only:
            continue
        try:
            texts.append(build_one(spec, a.retrieved_at, a.local_texts))
            report.append({"id": spec["id"], "ok": True, "words": texts[-1]["wordCount"]})
        except Exception as e:  # noqa: BLE001
            report.append({"id": spec["id"], "ok": False, "error": str(e)[:300]})
            print("SKIP %s: %s" % (spec["id"], e), file=sys.stderr)
        time.sleep(3)
    import os
    os.makedirs(a.out, exist_ok=True)
    doc = {
        "format": "lesetexte-v1",
        "labels": cfg["labels"],
        "texts": texts,
    }
    with open(os.path.join(a.out, "lesetexte.json"), "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=1, sort_keys=True)
        f.write("\n")
    with open(os.path.join(a.out, "build_report.json"), "w", encoding="utf-8") as f:
        json.dump(report, f, ensure_ascii=False, indent=1)
        f.write("\n")
    print(json.dumps(report, ensure_ascii=False))
    return 0 if texts else 1


if __name__ == "__main__":
    sys.exit(main())
