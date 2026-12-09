#!/usr/bin/env python3
"""Builds colloquial-German ("Umgangssprache") cloze batches from real, freely licensed text.

Owner rules (AGENTS.md / CLAUDE.md): no sentence is written, paraphrased or generated here. Every item is an
existing sentence from a named source, cut by rule; distractors come from word lists that are themselves taken
from a real source. The script only *selects* and *gaps*.

Sources (see docs/instinct/2026-12-09-umgangssprache-sources.md):
  * German Wiktionary dump (CC BY-SA 4.0): sense-level register labels (ugs., umgangssprachlich, salopp,
    jugendsprachlich), word classes, editor-written example sentences (examples that cite a book/web page via
    <ref> are NOT taken: those are quotations with their own rights), "Synonyme"/"Sinnverwandte Wörter".
  * de.wikipedia "Modalpartikel" (CC BY-SA 4.0): the main class of German modal particles.
  * Tatoeba German sentences (CC BY 2.0 FR): sentences that contain a colloquial contraction (or one of two
    particles) taken from the Wiktionary lists.

Usage:
  python3 scripts/build_colloquial_batches.py --wiktionary dewiktionary-latest-pages-articles.xml.bz2 \
      --tatoeba deu_sentences_detailed.tsv.bz2 --out-dir app/src/main/assets

Stdlib only. Deterministic for a given seed and given inputs.
"""
from __future__ import annotations

import argparse
import bz2
import gzip
import html
import json
import os
import random
import re
import sys
from collections import defaultdict
from urllib.parse import quote

SEED = 20261209
PROMPT = "Welches Wort stand im Originalsatz?"
PILLAR = "MODALPARTIKELN"
TOPIC_KONTRAKTION = "umgangssprache_kontraktion"
TOPIC_PARTIKEL = "umgangssprache_partikel"
TOPIC_WORT = "umgangssprache_wort"

# Size caps (items) so that the committed assets stay far below the 1.5 MB budget.
CAP_WIKT_KONTRAKTION = 200
CAP_WIKT_PARTIKEL = 260
CAP_WIKT_WORT = 600
CAP_TAT_KONTRAKTION = 160
CAP_TAT_PARTIKEL = 100
MAX_TOTAL_BYTES = 1_500_000

WIKT_LICENCE = "CC BY-SA 4.0"
WIKT_LICENCE_URL = "https://creativecommons.org/licenses/by-sa/4.0/deed.de"
TAT_LICENCE = "CC BY 2.0 FR"
TAT_LICENCE_URL = "https://creativecommons.org/licenses/by/2.0/fr/"

# Main class of German modal particles, copied from the sentence "Zu der Hauptklasse der Modalpartikeln [...]
# zählen aber, auch, bloß, denn, doch, eben, eigentlich, etwa, halt, ja, mal, nur, schon, vielleicht und wohl."
# in https://de.wikipedia.org/wiki/Modalpartikel (CC BY-SA 4.0), fetched 9 Dec 2026.
MODALPARTIKEL_SOURCE_URL = "https://de.wikipedia.org/wiki/Modalpartikel"
MODALPARTIKEL_MAIN = [
    "aber", "auch", "bloß", "denn", "doch", "eben", "eigentlich", "etwa", "halt", "ja", "mal", "nur", "schon",
    "vielleicht", "wohl",
]
# Tatoeba particles: only forms that are almost never anything else when lower case and not sentence-initial.
TATOEBA_PARTICLES = ["halt", "eh"]

# Vulgarity / offence filter. A *blocklist of stems*, documented in the research doc; it only removes items, it
# never creates text. Matched case-insensitively as substring of the whole sentence and of the answer.
BLOCK_STEMS = [
    "scheiß", "scheiss", "kack", "arsch", "fick", "wichs", "fotze", "schwanz", "pimmel", "titte", "möse", "hure",
    "nutte", "bumsen", "bumst", "pisse", "pissen", "kotz", "schlampe", "wixe", "schwuchtel", "tunte", "neger",
    "zigeuner", "spast", "mongo", "idiot", "depp", "trottel", "vollidiot", "dummkopf", "penner", "hurensohn",
    "bastard", "verdammt", "verfickt", "geil", "sau", "nazi", "hitler", "kanake", "itaker", "töle", "dreck",
    "vögeln", "votze", "sex", "porno", "bordell", "tod", "sterb", "leiche", "mord", "selbstmord", "krebs",
    "behindert", "krüppel", "fett", "verdamm", "herrgott", "jesus", "kruzi", "teufel", "hölle",
]
# Sense labels (as written by Wiktionary editors) that exclude a sense.
TABOO_LABELS = re.compile(
    r"(?<![\wäöüß])(derb|vulgär|abwertend|abw\.|beleidigend|Schimpfwort|Kraftausdruck|sexuell|Sexualität|"
    r"diskriminierend|rassistisch|verhüllend|euphemistisch|Jargon|Drogen|Drogenszene|Rotlicht|Prostitution)(?![\wäöüß])"
)
COLLOQUIAL_LABEL = re.compile(
    r"\{\{(?:ugs\.|salopp|jugendsprachlich|umgangssprachlich)(?![\wäöüß])"
    r"|\{\{K\|[^}]*?\b(?:ugs\.|umgangssprachlich|salopp|jugendsprachlich)"
    r"|''[^'\n]{0,60}?\b(?:umgangssprachlich|ugs\.|salopp|jugendsprachlich)"
)

# ----------------------------------------------------------------------------------------------------------------
# Wiktionary parsing
# ----------------------------------------------------------------------------------------------------------------


def open_text(path: str):
    if path.endswith(".bz2"):
        return bz2.open(path, "rt", encoding="utf8")
    if path.endswith(".gz"):
        return gzip.open(path, "rt", encoding="utf8")
    return open(path, "rt", encoding="utf8")


def iter_pages(lines):
    """Yields (title, wikitext) for main-namespace pages of a MediaWiki XML dump (line-based, no XML parser)."""
    buf: list[str] = []
    inpage = False
    for line in lines:
        if "<page>" in line:
            inpage = True
            buf = []
        if inpage:
            buf.append(line)
            if "</page>" in line:
                inpage = False
                t = "".join(buf)
                if "<ns>0</ns>" not in t:
                    continue
                m = re.search(r"<title>(.*?)</title>", t)
                x = re.search(r"<text[^>]*>(.*?)</text>", t, re.S)
                if m and x:
                    yield html.unescape(m.group(1)), html.unescape(x.group(1))


def german_section(text: str) -> str | None:
    i = text.find("({{Sprache|Deutsch}})")
    if i < 0:
        return None
    j = text.find("\n== ", i + 5)
    return text[i:j if j > 0 else None]


def split_pos_sections(sec: str):
    """Yields (wortart, body) for each `=== {{Wortart|X|Deutsch}} ===` block of the German section."""
    parts = re.split(r"\n=== \{\{Wortart\|([^|}]+)\|Deutsch[^}]*\}\}[^\n]*\n", "\n" + sec)
    for k in range(1, len(parts), 2):
        yield parts[k], parts[k + 1]


def block(body: str, name: str) -> str:
    m = re.search(r"\{\{" + re.escape(name) + r"\}\}\n(.*?)(?:\n\n|\n\{\{|\n=|\Z)", body, re.S)
    return m.group(1) if m else ""


def sense_numbers(tag: str) -> list[int]:
    """'1' -> [1]; '1, 2' -> [1, 2]; '1-3' / '1–3' -> [1, 2, 3]. Other tags ('*', '1a') -> []."""
    out: list[int] = []
    for part in tag.split(","):
        part = part.strip()
        m = re.fullmatch(r"(\d+)\s*[–-]\s*(\d+)", part)
        if m:
            a, b = int(m.group(1)), int(m.group(2))
            if 0 < a <= b <= 30:
                out.extend(range(a, b + 1))
        elif part.isdigit():
            out.append(int(part))
        else:
            return []
    return out


LINE = re.compile(r"^:\[([^\]]+)\]\s*(.*)$")


def label_region(line: str) -> str:
    """The register-label part of a Bedeutungen line: leading templates and a leading italic span."""
    m = re.match(r"^((?:\s*\{\{[^}]*\}\}|\s*''[^'\n]{0,80}'')*)", line)
    return m.group(1) if m else ""


def senses(bedeutungen: str) -> dict[int, str]:
    out: dict[int, str] = {}
    for ln in bedeutungen.split("\n"):
        m = LINE.match(ln)
        if not m:
            continue
        for n in sense_numbers(m.group(1)):
            out.setdefault(n, m.group(2))
    return out


def colloquial_sense_numbers(bedeutungen: str) -> dict[int, str]:
    """Senses labelled colloquial and carrying no taboo label. Returns {number: line text}."""
    res = {}
    for n, line in senses(bedeutungen).items():
        region = label_region(line)
        if COLLOQUIAL_LABEL.search(region) and not TABOO_LABELS.search(region):
            res[n] = line
    return res


def wikilink_words(text: str) -> set[str]:
    return {m.split("|")[0] for m in re.findall(r"\[\[([^\]]+)\]\]", text)}


def clean_example(raw: str) -> tuple[str, list[str]] | None:
    """Example line text -> (plain sentence, italic spans), or None if it is not a plain editor-written sentence."""
    if re.search(r"hochdeutsch|<|\{\{|\}\}|::|\[http|https?://|\*", raw):
        return None  # <ref> quotation, template, continuation line, external link
    t = re.sub(r"\[\[([^\]|]+)\|([^\]]+)\]\]", r"\2", raw)
    t = re.sub(r"\[\[([^\]]+)\]\]", r"\1", t)
    t = t.strip()
    spans = re.findall(r"''([^']+?)''", t)
    plain = re.sub(r"'''?", "", t).strip()
    if plain.count("„") != plain.count("“") or plain.count("(") != plain.count(")") or "''" in plain:
        return None  # dangling quotation / bracket: a fragment, not a whole sentence
    return plain, spans


def norm_apos(s: str) -> str:
    return s.replace("’", "'").replace("`", "'")


def strip_punct(s: str) -> str:
    return s.strip(" ,.;:!?…„“”\"»«()")


def is_blocked(*texts: str) -> bool:
    low = " ".join(texts).lower()
    return any(s in low for s in BLOCK_STEMS)


# ----------------------------------------------------------------------------------------------------------------
# Word lists and entries from the dump
# ----------------------------------------------------------------------------------------------------------------


class Entry:
    __slots__ = ("title", "pos", "colloquial", "examples", "synonyms", "gloss")

    def __init__(self, title, pos):
        self.title = title
        self.pos = pos
        self.colloquial: dict[int, str] = {}  # sense number -> Bedeutungen line
        self.examples: list[tuple[list[int], str]] = []  # (sense numbers, raw example text)
        self.synonyms: set[str] = set()
        self.gloss: dict[int, str] = {}


def collect_entries(pages, wanted_pos=None) -> list[Entry]:
    """All German POS sections that either have a colloquial sense or are a particle/contraction class."""
    out: list[Entry] = []
    for title, text in pages:
        if " " in title or len(title) < 2:
            continue
        sec = german_section(text)
        if sec is None:
            continue
        for pos, body in split_pos_sections(sec):
            bed = block(body, "Bedeutungen")
            colloq = colloquial_sense_numbers(bed)
            particle_class = pos in ("Modalpartikel", "Abtönungspartikel")
            if not colloq and not particle_class:
                continue
            e = Entry(title, pos)
            e.colloquial = colloq
            e.gloss = senses(bed)
            for ln in block(body, "Beispiele").split("\n"):
                m = LINE.match(ln)
                if m:
                    nums = sense_numbers(m.group(1))
                    if nums:
                        e.examples.append((nums, m.group(2)))
            for name in ("Synonyme", "Sinnverwandte Wörter"):
                e.synonyms |= wikilink_words(block(body, name))
            out.append(e)
    return out


def classify(e: Entry) -> str | None:
    """Class of an entry for the cloze batches, or None if it is not used."""
    t = norm_apos(e.title)
    if e.pos == "Kontraktion" and e.colloquial:
        return TOPIC_KONTRAKTION
    if e.pos in ("Modalpartikel", "Abtönungspartikel"):
        return TOPIC_PARTIKEL
    if e.pos in ("Partikel", "Antwortpartikel") and e.colloquial:
        return TOPIC_PARTIKEL
    if e.title.lower() in MODALPARTIKEL_MAIN and e.pos in ("Adverb", "Konjunktion", "Partikel"):
        return TOPIC_PARTIKEL
    if e.colloquial and e.pos in ("Adjektiv", "Adverb", "Substantiv", "Verb") and re.fullmatch(r"[\wäöüÄÖÜß-]+", t):
        return TOPIC_WORT
    return None


def kontraktion_group(word: str) -> str:
    w = norm_apos(word).lower().replace("'", "")
    if re.search(r"(ste|se|de)$", w):
        return "enklitikon_du_sie"
    if re.match(r"(auf|vor|über|unter|hinter|für|aus|durch|an|um|in|zu|bei)[mn]?$", w) or re.fullmatch(
        r"(aufm|vorm|ausm|aufn|übern|untern|fürn|hintern)", w
    ):
        return "praep_artikel"
    if w.endswith("s"):
        return "enklitikon_es"
    return "sonst"


# Listed as a contraction in Wiktionary but also an ordinary standard word (vorn = vorne, Hintern = noun).
KONTRAKTION_HOMOGRAPHS = {"vorn", "hintern", "sowas"}
STANDARD_WRITTEN_PREP_S = re.compile(r"^(durch|über|unter|hinter|vor|für|auf|aus|an|um|in)s$")


def kontraktion_usable(word: str) -> bool:
    """Prep + das ('durchs', 'übers', ...) is written standard German; keep spoken-only shapes."""
    w = norm_apos(word).lower().replace("'", "")
    return not STANDARD_WRITTEN_PREP_S.match(w) and len(w) >= 3 and w not in KONTRAKTION_HOMOGRAPHS


# ----------------------------------------------------------------------------------------------------------------
# Item building
# ----------------------------------------------------------------------------------------------------------------


def slug(s: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", s.lower().replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")).strip("-")


def make_options(answer: str, pool: list[str], synonyms: dict[str, set[str]], rnd: random.Random, group=None):
    """Answer + 3 distractors from `pool` (same real word list), never a listed synonym of the answer."""
    a_low = norm_apos(answer).lower()
    cand = []
    for d in pool:
        d_low = norm_apos(d).lower()
        if d_low == a_low or d_low.replace("'", "") == a_low.replace("'", ""):
            continue
        if d in synonyms.get(a_low, set()) or a_low in synonyms.get(d_low, set()):
            continue
        cand.append(d)
    if group:
        same = sorted({d for d in cand if group(d) == group(answer)})
        other = sorted({d for d in cand if group(d) != group(answer)})
        rnd.shuffle(same)
        rnd.shuffle(other)
        picked = (same + other)[:3]
    else:
        cand = sorted(set(cand))
        rnd.shuffle(cand)
        picked = cand[:3]
    if len(picked) < 3:
        return None
    # match capitalisation of the answer
    if answer[:1].isupper():
        picked = [p[:1].upper() + p[1:] for p in picked]
    opts = [answer] + picked
    if len(set(norm_apos(o) for o in opts)) != 4:
        return None
    rnd.shuffle(opts)
    return opts


def gap_sentence(sentence: str, answer: str) -> str | None:
    """Replace exactly one standalone occurrence of `answer`; None when it occurs more than once or not at all."""
    pat = re.compile(r"(?<![\wäöüÄÖÜß'’])" + re.escape(answer) + r"(?![\wäöüÄÖÜß'’])")
    ms = list(pat.finditer(sentence))
    if len(ms) != 1:
        return None
    m = ms[0]
    return sentence[: m.start()] + "____" + sentence[m.end():]


def wikt_provenance(title: str) -> dict:
    return {
        "source": "de.wiktionary.org",
        "source_title": title,
        "source_url": "https://de.wiktionary.org/wiki/" + quote(title.replace(" ", "_")),
        "author": "Wiktionary-Autoren (Versionsgeschichte: https://de.wiktionary.org/w/index.php?title="
        + quote(title.replace(" ", "_")) + "&action=history)",
        "licence": WIKT_LICENCE,
        "licence_url": WIKT_LICENCE_URL,
    }


def pos_pool_key(e: Entry, topic: str) -> str:
    if topic == TOPIC_WORT:
        return e.pos + ("-gross" if e.title[:1].isupper() else "-klein")
    return topic


def wiktionary_items(entries: list[Entry], seed: int = SEED, freq: dict | None = None, min_freq: int = 3):
    rnd = random.Random(seed)
    classes: dict[str, list[Entry]] = defaultdict(list)
    for e in entries:
        c = classify(e)
        if c:
            classes[c].append(e)

    # Real word lists = the classified headwords. Particle list = Wikipedia main class + Wiktionary entries.
    pools: dict[str, list[str]] = defaultdict(list)
    synonyms: dict[str, set[str]] = defaultdict(set)
    for topic, es in classes.items():
        for e in es:
            if topic == TOPIC_KONTRAKTION and not kontraktion_usable(e.title):
                continue
            if is_blocked(e.title):
                continue
            if topic == TOPIC_WORT and freq is not None and freq.get(e.title.lower(), 0) < min_freq:
                continue  # rare headword: not worth a C1 learner's time
            pools[pos_pool_key(e, topic)].append(e.title)
            synonyms[norm_apos(e.title).lower()] |= {norm_apos(s).lower() for s in e.synonyms}
    for w in MODALPARTIKEL_MAIN:
        pools[TOPIC_PARTIKEL].append(w)
    for k in pools:
        pools[k] = sorted(set(pools[k]))

    items: dict[str, list[dict]] = defaultdict(list)
    seen_gap: set[str] = set()
    id_counts: dict[str, int] = defaultdict(int)  # homonym sections of one page share title and word class
    for topic in (TOPIC_KONTRAKTION, TOPIC_PARTIKEL, TOPIC_WORT):
        for e in sorted(classes[topic], key=lambda x: (x.title, x.pos)):
            if topic == TOPIC_KONTRAKTION and not kontraktion_usable(e.title):
                continue
            if is_blocked(e.title):
                continue
            if topic == TOPIC_WORT and freq is not None and freq.get(e.title.lower(), 0) < min_freq:
                continue
            n_ex = 0
            for nums, raw in e.examples:
                # The example's sense must be a colloquial one (particle classes: any sense of that word class).
                if topic == TOPIC_WORT or topic == TOPIC_KONTRAKTION:
                    if not any(n in e.colloquial for n in nums):
                        continue
                elif e.pos in ("Partikel", "Antwortpartikel") and e.colloquial:
                    if not any(n in e.colloquial for n in nums):
                        continue
                cleaned = clean_example(raw)
                if not cleaned:
                    continue
                sentence, spans = cleaned
                target = None
                for sp in spans:
                    if norm_apos(strip_punct(sp)).lower() == norm_apos(e.title).lower():
                        target = strip_punct(sp)
                        break
                if not target:
                    continue
                if is_blocked(sentence):
                    continue
                words = re.findall(r"[\wäöüÄÖÜß'’]+", sentence)
                if not (4 <= len(words) <= 28):
                    continue
                gapped = gap_sentence(sentence, target)
                if not gapped or gapped in seen_gap:
                    continue
                key = pos_pool_key(e, topic)
                pool = pools[key]
                group = kontraktion_group if topic == TOPIC_KONTRAKTION else None
                opts = make_options(target, pool, synonyms, rnd, group)
                if not opts:
                    continue
                seen_gap.add(gapped)
                n_ex += 1
                prov = wikt_provenance(e.title)
                items[topic].append({
                    "id": next_id(id_counts, f"ugs-wikt-{slug(e.title)}-{slug(e.pos)}"),
                    "pillar": PILLAR,
                    "topic": topic,
                    "type": "cloze_mc",
                    "prompt": PROMPT,
                    "sentence_gap": gapped,
                    "answer": target,
                    "options": opts,
                    **prov,
                    "register_label": "umgangssprachlich (Wiktionary-Sinnangabe)" if e.colloquial else "Modalpartikel",
                    "processing": "deterministic: editor-written Wiktionary example (no <ref>), gap = the headword "
                    "marked in italics, distractors from the same real word list (Wiktionary entries / "
                    "de.wikipedia Modalpartikel), listed synonyms excluded, no text written",
                })
                if n_ex >= 3:
                    break
    caps = {TOPIC_KONTRAKTION: CAP_WIKT_KONTRAKTION, TOPIC_PARTIKEL: CAP_WIKT_PARTIKEL, TOPIC_WORT: CAP_WIKT_WORT}
    out: dict[str, list[dict]] = {}
    for topic, lst in items.items():
        lst = sorted(lst, key=lambda i: i["id"])
        rnd2 = random.Random(seed ^ hash_str(topic))
        rnd2.shuffle(lst)
        out[topic] = sorted(lst[: caps[topic]], key=lambda i: i["id"])
    return out, pools, synonyms


def next_id(counts: dict, base: str) -> str:
    counts[base] += 1
    return f"{base}-{counts[base]}"


def hash_str(s: str) -> int:
    h = 0
    for ch in s:
        h = (h * 131 + ord(ch)) & 0xFFFFFFFF
    return h


def pair_items(entries: list[Entry]) -> list[dict]:
    """'Umgangssprache vs Standard' pairs, ONLY where the source gloss itself spells the standard form:
    a Kontraktion whose colloquial sense reads e.g. '{{ugs.}} [[ist]] [[es]]'."""
    out = []
    for e in sorted(entries, key=lambda x: x.title):
        if e.pos != "Kontraktion" or not e.colloquial or is_blocked(e.title) or not kontraktion_usable(e.title):
            continue
        for n, line in sorted(e.colloquial.items()):
            rest = re.sub(r"\{\{[^}]*\}\}", "", line)
            rest = re.sub(r"''[^']*''", "", rest).strip()
            if re.search(r"[<,;(]|\{\{", rest):
                continue
            plain = re.sub(r"\[\[([^\]|]+)\|([^\]]+)\]\]", r"\2", rest)
            plain = re.sub(r"\[\[([^\]]+)\]\]", r"\1", plain).strip()
            toks = plain.split()
            if not (2 <= len(toks) <= 4) or not all(re.fullmatch(r"[\wäöüÄÖÜß]+", t) for t in toks):
                continue
            ex = None
            for nums, raw in e.examples:
                if n in nums:
                    c = clean_example(raw)
                    if c and not is_blocked(c[0]) and any(
                        norm_apos(strip_punct(s)).lower() == norm_apos(e.title).lower() for s in c[1]
                    ):
                        ex = c[0]
                        break
            if not ex:
                continue
            out.append({
                "id": f"ugs-paar-{slug(e.title)}-{n}",
                "umgangssprachlich": e.title,
                "standard": " ".join(toks),
                "beispiel": ex,
                **wikt_provenance(e.title),
                "processing": "pair = headword and the expansion written in the Wiktionary sense line itself; "
                "example = editor-written Wiktionary example; no text written",
            })
    return out


# ----------------------------------------------------------------------------------------------------------------
# Tatoeba
# ----------------------------------------------------------------------------------------------------------------

TOKEN = re.compile(r"[\wäöüÄÖÜß'’]+")


def tatoeba_items(rows, kontraktion_pool: list[str], synonyms, particle_pool: list[str], seed: int = SEED):
    """rows: iterable of (id, text, username). Contractions are matched as standalone tokens; the apostrophe is
    optional on either side (hab's == habs). Capitalised first tokens count only when they carry an apostrophe."""
    rnd = random.Random(seed)
    kmap = {}
    for k in kontraktion_pool:
        key = norm_apos(k).replace("'", "").lower()
        if len(key) >= 3:
            kmap[key] = k
    out: dict[str, list[dict]] = {TOPIC_KONTRAKTION: [], TOPIC_PARTIKEL: []}
    seen: set[str] = set()
    for sid, text, user in rows:
        text = norm_apos(text.strip())
        words = TOKEN.findall(text)
        if not (4 <= len(words) <= 20) or is_blocked(text) or not user:
            continue
        found = []
        for i, tok in enumerate(words):
            t = norm_apos(tok)
            key = t.replace("'", "").lower()
            if key in kmap and ("'" in t or t == t.lower() or i == 0 and "'" in t):
                found.append((tok, "k", kmap[key]))
            elif tok in TATOEBA_PARTICLES and i > 0 and "eh und je" not in text:
                found.append((tok, "p", tok))
        if len(found) != 1:
            continue
        tok, kind, base = found[0]
        gapped = gap_sentence(text, tok)
        if not gapped or gapped in seen:
            continue
        if kind == "k":
            # Distractors in the same written style as the answer (with / without apostrophe), taken as listed.
            has_apos = "'" in norm_apos(tok)
            pool = sorted({norm_apos(p) for p in kontraktion_pool if ("'" in norm_apos(p)) == has_apos})
            ans = norm_apos(tok)
            opts = make_options(ans, pool, synonyms, rnd, kontraktion_group)
            topic = TOPIC_KONTRAKTION
        else:
            opts = make_options(tok, particle_pool, synonyms, rnd, None)
            ans = tok
            topic = TOPIC_PARTIKEL
        if not opts:
            continue
        seen.add(gapped)
        out[topic].append({
            "id": f"ugs-tat-{sid}",
            "pillar": PILLAR,
            "topic": topic,
            "type": "cloze_mc",
            "prompt": PROMPT,
            "sentence_gap": gapped,
            "answer": ans,
            "options": opts,
            "source": "Tatoeba",
            "source_url": f"https://tatoeba.org/en/sentences/show/{sid}",
            "author": user,
            "licence": TAT_LICENCE,
            "licence_url": TAT_LICENCE_URL,
            "register_label": "enthält umgangssprachliche Form (Wortliste aus Wiktionary)",
            "processing": "deterministic token match against the Wiktionary contraction list (or halt/eh, not "
            "sentence-initial), distractors from the same real list, no text written",
        })
    caps = {TOPIC_KONTRAKTION: CAP_TAT_KONTRAKTION, TOPIC_PARTIKEL: CAP_TAT_PARTIKEL}
    res = {}
    for topic, lst in out.items():
        lst = sorted(lst, key=lambda i: i["id"])
        random.Random(seed ^ hash_str("tat" + topic)).shuffle(lst)
        res[topic] = sorted(lst[: caps[topic]], key=lambda i: i["id"])
    return res


def token_frequency(rows) -> dict:
    """Lower-cased token counts over the Tatoeba German sentences: a plain, source-based commonness signal."""
    from collections import Counter
    c: Counter = Counter()
    for _sid, text, _user in rows:
        c.update(t.lower() for t in TOKEN.findall(norm_apos(text)))
    return dict(c)


def read_tatoeba(path: str):
    with open_text(path) as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if len(p) >= 4 and p[1] == "deu":
                yield p[0], p[2], p[3]


# ----------------------------------------------------------------------------------------------------------------
# Output
# ----------------------------------------------------------------------------------------------------------------


def dumps(obj) -> str:
    return json.dumps(obj, ensure_ascii=False, indent=1) + "\n"


def build(wikt_path: str, tat_path: str | None, out_dir: str, seed: int = SEED, wordlist_out: str | None = None) -> dict:
    entries = collect_entries(iter_pages(open_text(wikt_path)))
    freq = token_frequency(read_tatoeba(tat_path)) if tat_path else None
    wikt, pools, syn = wiktionary_items(entries, seed, freq)
    pairs = pair_items(entries)
    kon_pool = [p for p in pools.get(TOPIC_KONTRAKTION, [])]
    tat = {TOPIC_KONTRAKTION: [], TOPIC_PARTIKEL: []}
    if tat_path:
        part_pool = [w for w in MODALPARTIKEL_MAIN]
        tat = tatoeba_items(read_tatoeba(tat_path), kon_pool, syn, part_pool, seed)
    wikt_all = [i for t in (TOPIC_KONTRAKTION, TOPIC_PARTIKEL, TOPIC_WORT) for i in wikt.get(t, [])]
    tat_all = [i for t in (TOPIC_KONTRAKTION, TOPIC_PARTIKEL) for i in tat.get(t, [])]
    files = {
        "c1_cloze_umgangssprache_010_wiktionary.json": wikt_all,
        "c1_cloze_umgangssprache_011_tatoeba.json": tat_all,
        "c1_umgangssprache_paare_010.json": pairs,
    }
    total = 0
    for name, data in files.items():
        s = dumps(data)
        total += len(s.encode("utf8"))
        if total > MAX_TOTAL_BYTES:
            raise SystemExit("size budget exceeded")
        with open(os.path.join(out_dir, name), "w", encoding="utf8") as f:
            f.write(s)
    wl = {
        "source": "German Wiktionary dump (CC BY-SA 4.0) + de.wikipedia Modalpartikel; derived by build_colloquial_batches.py",
        "modalpartikel_main_class": {"source_url": MODALPARTIKEL_SOURCE_URL, "words": MODALPARTIKEL_MAIN},
        "kontraktionen_ugs": pools.get(TOPIC_KONTRAKTION, []),
        "partikel_interjektionen": pools.get(TOPIC_PARTIKEL, []),
    }
    if wordlist_out:
        with open(wordlist_out, "w", encoding="utf8") as f:
            f.write(dumps(wl))
    return {"files": {k: len(v) for k, v in files.items()}, "bytes": total,
            "wikt": {k: len(v) for k, v in wikt.items()}, "tat": {k: len(v) for k, v in tat.items()}}


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("--wiktionary", required=True)
    ap.add_argument("--tatoeba")
    ap.add_argument("--out-dir", required=True)
    ap.add_argument("--seed", type=int, default=SEED)
    ap.add_argument("--wordlist-out", help="write the derived word lists (provenance snapshot) here")
    a = ap.parse_args(argv)
    print(json.dumps(build(a.wiktionary, a.tatoeba, a.out_dir, a.seed, a.wordlist_out), ensure_ascii=False, indent=1))


if __name__ == "__main__":
    main()
