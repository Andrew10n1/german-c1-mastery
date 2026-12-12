#!/usr/bin/env python3
"""Build the "Schwäbisch verstehen" item bank from the German Wiktionary dump (12 Dec 2026).

Owner request (12 Dec 2026, lives in Stuttgart): Swabian expressions first among regional German. No word or meaning is
written here: every pair is taken from Wiktionary (CC BY-SA 4.0), where editors record it in two places:

  * dialect tables ("Dialekttabelle") of a standard-German entry: a line "*Schwäbisch: <forms>" under the entry
    <title>. Pair = (Swabian form, standard headword).
  * entries whose sense carries the regional label {{K|...schwäbisch...}}: the headword is Swabian; the standard word
    is the first synonym listed for that sense.

Each item asks which standard word a Swabian word means; distractors are standard headwords of OTHER pairs with the
same capitalisation (noun vs. other), so every option is a real word from the same bank.

Usage:
  python3 scripts/build_schwaebisch_bank.py --wiktionary dewiktionary-latest-pages-articles.xml.bz2 \
      --ranks app/src/main/assets/de_frequency_ranks.json --out app/src/main/assets/c1_schwaebisch_010_wiktionary.json
Stdlib only, deterministic.
"""
import argparse
import bz2
import json
import random
import re
import sys
from urllib.parse import quote
from xml.etree.ElementTree import iterparse

SEED = 20261212
PROMPT = "Schwäbisch: Welches hochdeutsche Wort ist gemeint?"
LICENCE = "CC BY-SA 4.0"
LICENCE_URL = "https://creativecommons.org/licenses/by-sa/4.0/deed.de"
FORM = re.compile(r"^[A-Za-zÄÖÜäöüß][A-Za-zÄÖÜäöüß'’-]{1,24}$")
# A Swabian form that is also a common standard word (e.g. "spucken" for "brechen") would teach a false equivalence
# out of context, so such forms are skipped.
COMMON_RANK = 5000
# Sexual and slur vocabulary stays out of a daily drill (it is in Wiktionary, but not useful here).
EXCLUDE = {"fotze", "fotz", "penis", "hure", "schwanz", "sex", "arsch", "arschloch", "scheiße", "pimmel", "vagina",
           "ficken", "nutte", "schlampe", "hoden", "brust", "busen", "harnen", "urin", "furz", "furzen", "kacke",
           "fut", "fötzle", "pissen", "scheißen", "kacken", "klabusterbeere"}


def clean_forms(raw):
    s = re.sub(r"<[^>]+>.*?</[^>]+>", " ", raw)
    s = re.sub(r"''[^']*''", " ", s)           # italic notes: Plural:, auch:, Verkleinerungsform: ...
    s = re.sub(r"\([^)]*\)", " ", s)
    s = re.sub(r"\{\{[^}]*\}\}", " ", s)
    s = re.sub(r"\[\d+[^\]]*\]|\[\?\]", " ", s)  # sense markers [1], [1, 2], [?]
    s = re.sub(r"\[\[(?:[^|\]]*\|)?([^\]]+)\]\]", r"\1", s)
    forms = []
    for part in re.split(r"[,;/]", s):
        f = part.strip().strip(".:")
        if FORM.match(f):
            forms.append(f)
    return forms


def dialect_pairs(title, text):
    pairs = []
    for m in re.finditer(r"^\*Schwäbisch:(.*)$", text, re.M):
        for f in clean_forms(m.group(1))[:3]:
            pairs.append((f, title, "dialekttabelle"))
    return pairs


def label_pairs(title, text):
    """Swabian-labelled senses: standard word = first synonym of that sense."""
    pairs = []
    senses = {}
    for m in re.finditer(r"^:\[(\d+)\]\s*\{\{K\|([^}]*)\}\}", text, re.M):
        if re.search(r"schwäb", m.group(2), re.I):
            senses[m.group(1)] = True
    if not senses:
        return pairs
    syn = re.search(r"\{\{Synonyme\}\}\n((?::.*\n?)+)", text)
    if not syn:
        return pairs
    for line in syn.group(1).splitlines():
        m = re.match(r"^:\[([\d,\s–-]+)\]\s*(.*)$", line)
        if not m:
            continue
        nums = set(re.findall(r"\d+", m.group(1)))
        if not nums & set(senses):
            continue
        first = re.search(r"\[\[(?:[^|\]]*\|)?([^\]]+)\]\]", m.group(2))
        if first and FORM.match(first.group(1)):
            pairs.append((title, first.group(1), "regionalmarkierung"))
            break
    return pairs


def read_pages(path):
    for _, el in iterparse(bz2.open(path) if path.endswith(".bz2") else open(path, "rb"), events=("end",)):
        if el.tag.endswith("page"):
            title = ns = text = None
            for t in el.iter():
                if t.tag.endswith("title"):
                    title = t.text
                elif t.tag.endswith("ns"):
                    ns = t.text
                elif t.tag.endswith("text"):
                    text = t.text or ""
            if ns == "0" and text and "chwäb" in text:
                yield title, text
            el.clear()


def build(pages, ranks):
    seen, pairs = set(), []
    for title, text in pages:
        if not title or len(title.split()) > 3:
            continue
        for swab, std, kind in dialect_pairs(title, text) + label_pairs(title, text):
            key = (swab.lower(), std.lower())
            if key in seen or swab.lower() == std.lower():
                continue
            if kind == "dialekttabelle" and ranks.get(swab.lower(), 10 ** 9) <= COMMON_RANK:
                continue
            seen.add(key)
            pairs.append({"swabian": swab, "standard": std, "kind": kind, "page": title})
    return pairs


def items(pairs, ranks):
    rng = random.Random(SEED)
    out = []
    swabian_forms = {p["swabian"].lower() for p in pairs}
    # The answer must be a standard word, not another Swabian form of the bank, and nothing excluded.
    pairs = [p for p in pairs if p["standard"].lower() not in swabian_forms
             and p["standard"].lower() not in EXCLUDE and p["swabian"].lower() not in EXCLUDE]
    # Distractors: common standard words only (frequency list), so no option is itself dialect or obscure.
    common = [p["standard"] for p in pairs if p["standard"].lower() in ranks]
    std_by_class = {True: sorted({s for s in common if s[0].isupper()}),
                    False: sorted({s for s in common if not s[0].isupper()})}
    for i, p in enumerate(sorted(pairs, key=lambda p: (p["standard"].lower(), p["swabian"].lower()))):
        pool = [s for s in std_by_class[p["standard"][0].isupper()] if s.lower() != p["standard"].lower()]
        # A distractor must not itself be a meaning of this Swabian form.
        own = {q["standard"].lower() for q in pairs if q["swabian"].lower() == p["swabian"].lower()}
        pool = [s for s in pool if s.lower() not in own]
        if len(pool) < 3:
            continue
        r = random.Random("%s|%s|%s" % (SEED, p["swabian"], p["standard"]))
        opts = r.sample(pool, 3) + [p["standard"]]
        r.shuffle(opts)
        out.append({
            "id": "schwaeb-%03d" % i,
            "pillar": "MODALPARTIKELN",
            "topic": "schwaebisch_wort",
            "type": "cloze_mc",
            "prompt": PROMPT,
            "sentence_gap": "„%s“ (schwäbisch) = ____" % p["swabian"],
            "answer": p["standard"],
            "options": opts,
            "source": "de.wiktionary.org",
            "source_title": p["page"],
            "source_url": "https://de.wiktionary.org/wiki/" + quote(p["page"].replace(" ", "_")),
            "author": "Wiktionary-Autorinnen und -Autoren",
            "licence": LICENCE,
            "licence_url": LICENCE_URL,
            "processing": "Paar aus der Wiktionary-%s, unverändert; Ablenker = Stichwörter anderer Paare; no text written"
                          % ("Dialekttabelle" if p["kind"] == "dialekttabelle" else "Regionalmarkierung + Synonym"),
        })
    rng.shuffle(out)
    return out


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--wiktionary", required=True)
    ap.add_argument("--ranks", required=True, help="de_frequency_ranks.json ({ranks: word -> rank})")
    ap.add_argument("--out", required=True)
    a = ap.parse_args(argv)
    raw = json.load(open(a.ranks, encoding="utf-8"))
    ranks = {k.lower(): v for k, v in raw.get("ranks", raw).items() if isinstance(v, int)}
    pairs = build(read_pages(a.wiktionary), ranks)
    out = items(pairs, ranks)
    with open(a.out, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
        f.write("\n")
    print("%d pairs -> %d items -> %s" % (len(pairs), len(out), a.out), file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
