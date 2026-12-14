#!/usr/bin/env python3
"""Build real-sentence cloze batches for two recurring weaknesses (14 Dec 2026): adjective endings and noun capitalisation.

Offline, stdlib only, deterministic. NO sentence is written or changed: every item is an original sentence that is
already bundled in the repo (the c1_cloze_* batches built from UD German-GSD, Tatoeba, Wikipedia, Wikinews, Wiktionary,
and the Wikipedia readings in c1_real_readings.json), with one span masked. Provenance fields are copied from the
source item; each item says in `processing` how the gap was made.

  adjektivendung   determiner + adjective + capitalised noun ("ein neu__ Auto"). Gap = the ending, answer = the
                   original ending, options = e / en / er / em / es. An adjective counts only if its stem also occurs
                   in the corpus with -em or -es (verbs never take those), which filters "die machen Fehler".
  grossschreibung  determiner (+ adjective) + noun in running text. The noun becomes ____, the prompt names the word in
                   lower case, options = original and lower-case spelling.

Word order (verb position) is NOT built here: a mask-based cloze cannot test it and no sentence-order exercise can be
made without writing text. Usage:  python3 scripts/build_weakness_cloze.py --assets app/src/main/assets
"""
import argparse
import hashlib
import json
import os
import re

SEED_SALT = "weakness-20261214"
CAP = 300
ENDINGS = ["e", "en", "er", "em", "es"]
CLOZE_FILES = [
    "c1_cloze_tatoeba_002.json", "c1_cloze_wikinews_003.json",
    "c1_cloze_wikipedia_004_nomen_verb.json", "c1_cloze_wikipedia_005_nominalisierung.json",
    "c1_cloze_wikipedia_006_adjektiv_nomen.json", "c1_cloze_wikipedia_007_nomen_verb.json",
    "c1_cloze_wikipedia_008_nominalisierung.json", "c1_cloze_wikipedia_009_adjektiv_nomen.json",
    "c1_cloze_gram_010_passiv_vorgang.json", "c1_cloze_gram_011_passiv_modal.json",
    "c1_cloze_gram_012_praep_dativ.json", "c1_cloze_gram_013_verb_adverb.json",
    "c1_cloze_gram_014_rhetorik_konnektor.json",
]
PROMPT_ORIG = "Welches Wort stand im Originalsatz?"
DETS = {
    "der", "die", "das", "dem", "den", "des", "ein", "eine", "einen", "einem", "einer", "eines",
    "kein", "keine", "keinen", "keinem", "keiner", "keines", "mein", "meine", "meinen", "meinem", "meiner", "meines",
    "dein", "deine", "deinen", "deinem", "deiner", "sein", "seine", "seinen", "seinem", "seiner", "seines",
    "ihre", "ihren", "ihrem", "ihrer", "ihres", "unser", "unsere", "unseren", "unserem", "unserer",
    "dieser", "diese", "diesen", "diesem", "dieses", "jeder", "jede", "jeden", "jedem", "jedes",
}
# stems that are determiners/pronouns, not adjectives, even though they take -em/-es
NOT_ADJ_STEMS = {"all", "dies", "jen", "welch", "ein", "kein", "mein", "dein", "sein", "ihr", "unser", "euer", "jed",
                 "manch", "solch", "irgend", "d", "w", "ander"}
TOKEN = re.compile(r"[A-Za-zÄÖÜäöüß]+")
SENT_SPLIT = re.compile(r"(?<=[.!?])\s+(?=[A-ZÄÖÜ])")
BAD_CHARS = re.compile(r"[^A-Za-zÄÖÜäöüß .,;:!?'’\-–]")


def sha(s):
    return hashlib.sha1((SEED_SALT + s).encode("utf-8")).hexdigest()


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def prov_from_cloze(it):
    keep = {k: it[k] for k in ("source", "source_url", "author", "licence", "licence_url") if it.get(k)}
    if it.get("source_title"):
        keep["source_title"] = it["source_title"]
    return keep


def sentences(assets):
    """(sentence, provenance) pairs from bundled real material, unique by sentence text, file order."""
    out, seen = [], set()

    def add(s, prov):
        s = s.strip()
        if s and s not in seen and not BAD_CHARS.search(s) and 5 <= len(s.split()) <= 35:
            seen.add(s)
            out.append((s, prov))

    for name in CLOZE_FILES:
        p = os.path.join(assets, name)
        if not os.path.exists(p):
            continue
        for it in load(p):
            if it.get("prompt") != PROMPT_ORIG or it.get("answer") not in it.get("options", []):
                continue
            add(it["sentence_gap"].replace("____", it["answer"]), prov_from_cloze(it))
    p = os.path.join(assets, "c1_real_readings.json")
    if os.path.exists(p):
        for r in load(p):
            src = r.get("source") or {}
            if not (src.get("url", "").startswith("https://") and src.get("license")):
                continue
            prov = {"source": src.get("publisher", "Wikipedia (de)"), "source_url": src["url"],
                    "author": "Wikipedia-Autoren (Versionsgeschichte unter source_url)", "licence": src["license"],
                    "source_title": r.get("title", "")}
            if "CC BY-SA 4.0" in src["license"]:
                prov["licence_url"] = "https://creativecommons.org/licenses/by-sa/4.0/"
            for s in SENT_SPLIT.split(r.get("text", "")):
                add(s, prov)
    return out


def adjective_stems(sents):
    """Stems seen with -em or -es: adjectives only (verbs do not take these), minus determiner stems."""
    stems = set()
    for s, _ in sents:
        for m in TOKEN.finditer(s):
            w = m.group()
            if w.islower() and len(w) >= 6 and w[-2:] in ("em", "es") and w[:-2] not in NOT_ADJ_STEMS:
                stems.add(w[:-2])
    return stems


def split_ending(word):
    for e in ("em", "en", "er", "es", "e"):  # longest first
        if word.endswith(e):
            return word[: -len(e)], e
    return None


def is_noun(w):
    return len(w) >= 4 and w[0].isupper() and any(c.islower() for c in w[1:])


def tokens(s):
    return [(m.group(), m.start(), m.end()) for m in TOKEN.finditer(s)]


def adjective_item(s, stems):
    """First 'determiner adjective Noun' in s, as (gap sentence, ending), or None."""
    t = tokens(s)
    for i in range(len(t) - 2):
        det, adj, noun = t[i][0], t[i + 1], t[i + 2][0]
        if det.lower() not in DETS or not adj[0].islower() or not is_noun(noun):
            continue
        sp = split_ending(adj[0])
        # directly adjacent tokens only (a comma or other punctuation between them means no attributive adjective)
        if not sp or len(sp[0]) < 3 or sp[0] not in stems or s[t[i][2]:adj[1]] != " " or s[adj[2]:t[i + 2][1]] != " ":
            continue
        stem, end = sp
        return s[: adj[1]] + stem + "____" + s[adj[2]:], end
    return None


def caps_item(s, stems):
    """First 'determiner (adjective) Noun' with the noun not sentence-initial: (gap sentence, noun)."""
    t = tokens(s)
    for i in range(len(t) - 1):
        if t[i][0].lower() not in DETS or s[t[i][2]:t[i + 1][1]] != " ":
            continue
        j = i + 1
        if t[j][0][0].islower():
            sp = split_ending(t[j][0])
            if not sp or sp[0] not in stems or j + 1 >= len(t) or s[t[j][2]:t[j + 1][1]] != " ":
                continue
            j += 1
        n = t[j]
        if is_noun(n[0]) and n[1] > 0:
            return s[: n[1]] + "____" + s[n[2]:], n[0]
    return None


def make(prefix, topic, sents, stems, kind):
    items = []
    for s, prov in sents:
        if kind == "adj":
            r = adjective_item(s, stems)
            if not r:
                continue
            gap, answer = r
            options, prompt = list(ENDINGS), "Welche Endung hatte das Adjektiv im Originalsatz?"
            proc = "deterministic mask of the adjective ending (determiner + adjective + noun), no text written"
        else:
            r = caps_item(s, stems)
            if not r:
                continue
            gap, answer = r
            options = [answer, answer.lower()]
            prompt = "Wie schreibt man „%s“ im Originalsatz: groß oder klein?" % answer.lower()
            proc = "deterministic mask of a noun after its determiner (capitalisation kept as answer), no text written"
        it = {"id": "%s-%s" % (prefix, sha(s)[:10]), "pillar": "ADJEKTIV_NOMEN", "topic": topic, "type": "cloze_mc",
              "prompt": prompt, "sentence_gap": gap, "answer": answer, "options": options}
        it.update(prov)
        it["processing"] = proc
        items.append(it)
    items.sort(key=lambda x: sha(x["id"]))
    return items[:CAP]


def build(assets):
    sents = sentences(assets)
    stems = adjective_stems(sents)
    return {
        "c1_cloze_gram_015_adjektivendung.json": make("adj", "adjektivendung", sents, stems, "adj"),
        "c1_cloze_gram_016_grossschreibung.json": make("caps", "grossschreibung", sents, stems, "caps"),
    }


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--assets", default="app/src/main/assets")
    a = ap.parse_args()
    for name, items in build(a.assets).items():
        with open(os.path.join(a.assets, name), "w", encoding="utf-8") as f:
            json.dump(items, f, ensure_ascii=False, indent=1)
            f.write("\n")
        print(name, len(items))


if __name__ == "__main__":
    main()
