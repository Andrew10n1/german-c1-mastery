#!/usr/bin/env python3
"""Build real-sentence grammar cloze batches for Passiv and Praeposition + Dativ (9 Dec 2026).

Stdlib only. NO sentence is written, paraphrased or normalised by this script: every item is an
original sentence of a real corpus with exactly one token replaced by the gap marker. Selection is
by RULE (see docs/instinct/2026-12-09-grammar-sources.md):

  passiv_vorgang  Vorgangspassiv: finite werden (wird/wurde/werden/wurden), UD deprel aux:pass,
                  head = participle. Gap = the werden form; distractors = the other werden forms.
  passiv_modal    Passiv mit Modalverb: infinitive werden (aux:pass) + finite indicative modal.
                  Gap = "werden"; distractors = worden / sein / geworden.
  praep_dativ     mit/nach/bei/seit/von/zu/aus + dative article (der/ein family) directly after the
                  preposition, gold Case=Dat in UD. Gap = the article; distractors = the other
                  forms of that article paradigm (dem/der/den/des or einem/einer/einen/eines).

Skipped on purpose (doc: unsafe by rule): Zustandspassiv (sein + participle) and
Wechselpraepositionen (in/an/auf/... with dem/den). Noise filtered: spacing before punctuation,
quotes/brackets/" - ", Konjunktiv modals, contracted forms (zur/im/vom: the surface text has no
article), determiner/noun disagreement ("zur den ..."), truncated abbreviation endings.

Sources (all passed as path or https URL):
  --gsd    UD German-GSD CoNLL-U, CC BY-SA 4.0
  --hdt    UD German-HDT CoNLL-U (repeatable): annotations CC BY-SA 4.0, text from heise.de
           distributed "for academic use". HDT text is tokenised with a space before punctuation,
           which the noise filter rejects; with the no-text-modification rule HDT yields nothing
           and is therefore normally not shipped. Items are credited if it ever does.
  --tatoeba deu_sentences_detailed.tsv(.bz2), CC BY 2.0 FR, contributor username kept per item.
           No grammar tags exist, so selection is regex, cross-checked against a participle /
           infinitive / dative-noun lexicon taken from the UD files.

Usage:
  python3 scripts/build_grammar_cloze_ud.py --gsd de_gsd-ud-train.conllu \
      --tatoeba deu_sentences_detailed.tsv.bz2 --out-dir app/src/main/assets
"""
import argparse
import bz2
import collections
import io
import json
import os
import random
import re
import sys
import urllib.request

PROMPT = "Welches Wort stand im Originalsatz?"
SEED = 20261209
DEFAULT_CAP = 150

# --- pattern definitions -------------------------------------------------------------------------
PASSIV_FORMS = ["wird", "wurde", "werden", "wurden"]
MODAL_OPTIONS = ["werden", "worden", "sein", "geworden"]
DAT_PREPS = {"mit", "nach", "bei", "seit", "von", "zu", "aus"}
DEF_FORMS = ["dem", "der", "den", "des"]
INDEF_FORMS = ["einem", "einer", "einen", "eines"]
DAT_ARTICLES = {"dem", "der", "den", "einem", "einer"}
# Tatoeba has no Mood tag, so only modal forms that are unambiguously Indikativ count as modal-Passiv markers.
# sollte(n)/wollte(n) are identical in Indikativ Praeteritum and Konjunktiv II and are therefore left out.
MODALS_FIN = {
    "kann", "kannst", "können", "konnte", "konnten", "muss", "musst", "müssen", "musste", "mussten",
    "soll", "sollst", "sollen", "darf", "dürfen", "durfte", "durften", "will", "wollen", "mag", "mögen",
    "mochte", "mochten",
}
# Any modal form, Konjunktiv included: a sentence with one of these is never a plain Vorgangspassiv item.
MODALS_ANY = MODALS_FIN | {
    "sollte", "sollten", "wollte", "wollten", "könnte", "könnten", "müsste", "müssten", "dürfte", "dürften",
    "möchte", "möchten", "möchtest",
}
# Konjunktiv auxiliaries ("hätte verhindert werden können"): such sentences are noise for both Passiv patterns.
KONJ_AUX = {"hätte", "hätten", "hättest", "wäre", "wären", "wärst", "würde", "würden", "würdest"}
MODAL_LEMMAS = {"können", "müssen", "sollen", "dürfen", "wollen", "mögen"}
WERDEN_ALL = {
    "werden", "wird", "wurde", "wurden", "worden", "geworden", "werde", "würde", "würden", "wirst",
    "wurdest", "werdet", "wurdet", "würdest", "würdet",
}
ABBREV = {"geb", "bzw", "usw", "vgl", "ca", "nr", "dr", "prof", "mio", "mrd", "ggf", "evtl", "inkl",
          "zzgl", "bspw", "etc", "ebd", "bes", "str", "St", "Jh", "Hrsg", "ff", "sog", "ehem", "ev",
          "kath", "geschr", "gest", "verh", "u", "a", "z", "d", "o", "s", "e"}

PATTERNS = {
    "passiv_vorgang": {"file": "c1_cloze_gram_010_passiv_vorgang.json", "pillar": "SATZGEFUEGE",
                       "quota": {"gsd": 110, "hdt": 0, "tatoeba": 40}},
    "passiv_modal": {"file": "c1_cloze_gram_011_passiv_modal.json", "pillar": "SATZGEFUEGE",
                     "quota": {"gsd": 110, "hdt": 0, "tatoeba": 40}},
    "praep_dativ": {"file": "c1_cloze_gram_012_praep_dativ.json", "pillar": "NOMINALISIERUNG",
                    "quota": {"gsd": 75, "hdt": 0, "tatoeba": 75}},
    # 12 Dec 2026 (engine wave 2): the two pillars that had no real-sentence items.
    "adverbial_endungslos": {"file": "c1_cloze_gram_013_verb_adverb.json", "pillar": "VERB_ADVERB",
                             "quota": {"gsd": 150, "hdt": 0, "tatoeba": 0}},
    "konnektor_subjunktion": {"file": "c1_cloze_gram_014_rhetorik_konnektor.json", "pillar": "RHETORIK",
                              "quota": {"gsd": 150, "hdt": 0, "tatoeba": 0}},
}

# --- Verb + Adverb (12 Dec 2026) -----------------------------------------------------------------
# An adjective that modifies a verb (UD ADJ, deprel advmod, head VERB, positive degree) takes no ending in German.
# Gap = the endingless form; distractors = the same lemma with -e / -em / -en, none of which can stand adverbially.
# (-er is left out on purpose: "deutlicher" is also the comparative adverb.) Lemmas ending in -e/-el/-er/-en are
# skipped because their inflected forms drop or keep the e irregularly (leise, dunkel, sicher, offen).
ADV_ENDINGS = ("e", "em", "en")
ADV_SKIP_SUFFIX = ("e", "el", "er", "en")

# --- Rhetorik: subordinating connector by logical relation (12 Dec 2026) -------------------------
# Gap = the subordinating conjunction (UD SCONJ, deprel mark). Distractors come from relations that cannot replace the
# answer without changing the logic of the sentence. Pairs that often both fit were removed by hand: kausal vs modal
# (weil / indem), konsekutiv vs kausal (sodass / weil). Konditional, final and temporal connectors are not used at all:
# they overlap with kausal and konzessiv too often for a rule to tell.
KONNEKTOR_CLASS = {
    "obwohl": "konzessiv", "obgleich": "konzessiv", "wenngleich": "konzessiv", "obschon": "konzessiv",
    "weil": "kausal", "da": "kausal", "zumal": "kausal",
    "sodass": "konsekutiv",
    "indem": "modal",
}
# The same sentence can serve several patterns; the 9 Dec patterns keep their ids, newer ones get a suffix.
ID_SUFFIX = {"adverbial_endungslos": "-va", "konnektor_subjunktion": "-rk"}
KONNEKTOR_DISTRACTORS = {
    "konzessiv": ["weil", "sodass", "indem"],
    "kausal": ["obwohl", "sodass", "wohingegen"],
    "konsekutiv": ["obwohl", "indem", "wohingegen"],
    "modal": ["obwohl", "sodass", "wohingegen"],
}

SOURCES = {
    "gsd": {"source": "Universal Dependencies German-GSD", "url": "https://github.com/UniversalDependencies/UD_German-GSD",
            "author": "UD German-GSD contributors", "licence": "CC BY-SA 4.0",
            "licence_url": "https://creativecommons.org/licenses/by-sa/4.0/",
            "id": "ud-gsd-", "processing": "deterministic UD-dependency cloze ({rule}), original sentence, no text written"},
    "hdt": {"source": "Universal Dependencies German-HDT", "url": "https://github.com/UniversalDependencies/UD_German-HDT",
            "author": "UD German-HDT contributors (text: heise.de)",
            "licence": "CC BY-SA 4.0 (Annotationen); Text heise.de, Nutzung fuer akademische Zwecke freigegeben",
            "licence_url": "https://creativecommons.org/licenses/by-sa/4.0/",
            "id": "ud-hdt-", "processing": "deterministic UD-dependency cloze ({rule}), original sentence, no text written"},
}
TATOEBA = {"source": "Tatoeba", "licence": "CC BY 2.0 FR", "licence_url": "https://creativecommons.org/licenses/by/2.0/fr/",
           "processing": "deterministic regex cloze ({rule}), cross-checked against a UD participle/noun lexicon, no text written"}

RULE_TEXT = {
    "passiv_vorgang": "Vorgangspassiv: werden + Partizip, Luecke = werden-Form",
    "passiv_modal": "Passiv mit Modalverb: Partizip + werden + Modalverb, Luecke = werden",
    "praep_dativ": "Praeposition + Dativ-Artikel, Luecke = Artikel",
    "adverbial_endungslos": "Adjektiv als Adverb beim Verb (endungslos), Luecke = Adjektivform",
    "konnektor_subjunktion": "Subjunktion nach logischer Beziehung, Luecke = Subjunktion",
}


# --- IO ------------------------------------------------------------------------------------------
def open_text(path_or_url):
    """Open a local path or http(s) URL as a UTF-8 text stream; .bz2 is decompressed."""
    if re.match(r"https?://", path_or_url):
        raw = urllib.request.urlopen(path_or_url, timeout=300)
    else:
        raw = open(path_or_url, "rb")
    if path_or_url.endswith(".bz2"):
        raw = bz2.BZ2File(raw)
    return io.TextIOWrapper(raw, encoding="utf-8", newline="\n")


# --- CoNLL-U -------------------------------------------------------------------------------------
def parse_feats(s):
    if s == "_":
        return {}
    return dict(p.split("=", 1) for p in s.split("|") if "=" in p)


def parse_conllu(stream):
    """Yield dicts {sent_id, text, tokens:[...], mwt:{start_id:(end_id, surface)}}."""
    sent_id = text = None
    tokens, mwt = [], {}
    for line in stream:
        line = line.rstrip("\n")
        if line.startswith("# sent_id"):
            sent_id = line.split("=", 1)[1].strip()
        elif line.startswith("# text"):
            text = line.split("=", 1)[1].strip()
        elif line.startswith("#"):
            continue
        elif not line.strip():
            if tokens and sent_id and text:
                yield {"sent_id": sent_id, "text": text, "tokens": tokens, "mwt": mwt}
            sent_id = text = None
            tokens, mwt = [], {}
        else:
            c = line.split("\t")
            if len(c) < 10:
                continue
            if "-" in c[0]:
                a, b = c[0].split("-")
                mwt[int(a)] = (int(b), c[1])
            elif "." in c[0]:
                continue
            else:
                tokens.append({"id": int(c[0]), "form": c[1], "lemma": c[2], "upos": c[3], "xpos": c[4],
                               "feats": parse_feats(c[5]), "head": int(c[6]) if c[6].isdigit() else 0,
                               "deprel": c[7]})
    if tokens and sent_id and text:
        yield {"sent_id": sent_id, "text": text, "tokens": tokens, "mwt": mwt}


def align(sent):
    """Map token id -> (start, end) in sent['text']; contraction parts map to None. None if misaligned."""
    text, spans, pos = sent["text"], {}, 0
    skip_until = 0
    for t in sent["tokens"]:
        tid = t["id"]
        if tid <= skip_until:
            spans[tid] = None
            continue
        if tid in sent["mwt"]:
            end_id, surface = sent["mwt"][tid]
            skip_until = end_id
            form = surface
            spans[tid] = None  # parts of a contraction are not separable in the surface text
        else:
            form = t["form"]
        while pos < len(text) and text[pos].isspace():
            pos += 1
        if not text.startswith(form, pos):
            return None
        if tid not in sent["mwt"]:
            spans[tid] = (pos, pos + len(form))
        pos += len(form)
    return spans


# --- text quality filter -------------------------------------------------------------------------
BAD_CHARS = re.compile(r"[\"„“”‚‘’'«»()\[\]{}<>/\\|*_@#=+~^\t]|\s[-–—]\s|[–—]|https?:|www\.")
SPACE_BEFORE_PUNCT = re.compile(r"\s[.,;:!?)]")


def text_ok(text, lo=45, hi=140):
    if not (lo <= len(text) <= hi) or not text.endswith("."):
        return False
    if BAD_CHARS.search(text) or SPACE_BEFORE_PUNCT.search(text) or "  " in text:
        return False
    if not text[0].isalpha() or not text[0].isupper():
        return False
    if re.search(r"[.!?]\s+[A-ZÄÖÜ]", text):  # two sentences in one item
        return False
    letters = [c for c in text if c.isalpha()]
    if not letters or sum(c.isupper() for c in letters) / len(letters) > 0.35:
        return False
    words = text.split()
    if len(words) < 6:
        return False
    last = re.sub(r"[^\wÄÖÜäöüß]", "", words[-1])
    if len(last) <= 1 or last.lower() in {a.lower() for a in ABBREV}:
        return False
    return True


def make_gap(sent, tid, spans):
    sp = spans.get(tid)
    if not sp:
        return None
    s, e = sp
    gap = sent["text"][:s] + "____" + sent["text"][e:]
    return gap if gap.count("____") == 1 else None


# --- UD rules ------------------------------------------------------------------------------------
def ud_passiv(sent):
    """Return list of (pattern, gap_token_id, answer, options) for a sentence (usually 0 or 1)."""
    toks = {t["id"]: t for t in sent["tokens"]}
    werden = [t for t in sent["tokens"] if t["lemma"] == "werden" or t["form"].lower() in WERDEN_ALL]
    if len(werden) != 1:
        return []
    w = werden[0]
    if w["deprel"] != "aux:pass" or w["form"] != w["form"].lower():
        return []
    head = toks.get(w["head"])
    if not head or head["feats"].get("VerbForm") != "Part" or head["xpos"] != "VVPP":
        return []
    vf, mood = w["feats"].get("VerbForm"), w["feats"].get("Mood")
    if vf == "Fin" and mood == "Ind" and w["form"] in PASSIV_FORMS:
        return [("passiv_vorgang", w["id"], w["form"], list(PASSIV_FORMS))]
    if vf == "Inf" and w["form"] == "werden":
        for m in sent["tokens"]:
            if (m["lemma"] in MODAL_LEMMAS and m["feats"].get("VerbForm") == "Fin" and m["feats"].get("Mood") == "Ind"
                    and (m["head"] == head["id"] or head["head"] == m["id"] or m["head"] == w["id"] or m["id"] == head["head"])):
                return [("passiv_modal", w["id"], "werden", list(MODAL_OPTIONS))]
    return []


def det_agrees(det_form, noun):
    g, n = noun["feats"].get("Gender"), noun["feats"].get("Number")
    if det_form in ("dem", "einem"):
        return n == "Sing" and g in ("Masc", "Neut")
    if det_form in ("der", "einer"):
        return n == "Sing" and g == "Fem"
    if det_form == "den":
        return n == "Plur"
    return False


def article_options(form):
    return list(DEF_FORMS if form in DEF_FORMS else INDEF_FORMS)


def ud_dativ(sent, spans):
    out = []
    toks = {t["id"]: t for t in sent["tokens"]}
    for p in sent["tokens"]:
        if p["deprel"] != "case" or p["upos"] != "ADP" or p["form"].lower() not in DAT_PREPS:
            continue
        if spans.get(p["id"]) is None:  # contraction part
            continue
        noun = toks.get(p["head"])
        det = toks.get(p["id"] + 1)
        if not noun or not det or noun["feats"].get("Case") != "Dat" or noun["upos"] not in ("NOUN", "PROPN"):
            continue
        if det["head"] != noun["id"] or det["deprel"] != "det" or det["form"] not in DAT_ARTICLES:
            continue
        if det["feats"].get("Case") != "Dat" or spans.get(det["id"]) is None or not det_agrees(det["form"], noun):
            continue
        out.append(("praep_dativ", det["id"], det["form"], article_options(det["form"])))
    return out if len(out) == 1 else []  # one clean preposition phrase per sentence


def ud_adverbial(sent, spans, known=None):
    """Verb + adverbially used adjective (endingless). One clean candidate per sentence.

    [known]: adjective lemmas seen at least twice in the corpus; rarer ones (typos, hapax compounds) are skipped."""
    toks = {t["id"]: t for t in sent["tokens"]}
    out = []
    for t in sent["tokens"]:
        head = toks.get(t["head"])
        if t["upos"] != "ADJ" or t["deprel"] != "advmod" or not head or head["upos"] != "VERB":
            continue
        form, lemma = t["form"], t["lemma"]
        if form != lemma or form != form.lower() or not form.isalpha() or len(form) < 4:
            continue
        if t["feats"].get("Degree", "Pos") != "Pos" or form.endswith(ADV_SKIP_SUFFIX):
            continue
        if known is not None and lemma not in known:
            continue
        if spans.get(t["id"]) is None:
            continue
        nxt = toks.get(t["id"] + 1)
        if nxt and nxt["upos"] in ("NOUN", "PROPN", "ADJ", "NUM", "DET"):
            continue  # "____ Ergebnisse": an inflected attributive form would also fit
        out.append(("adverbial_endungslos", t["id"], form, [form] + [form + e for e in ADV_ENDINGS]))
    return out if len(out) == 1 else []


def ud_konnektor(sent, spans):
    """Subordinating connector chosen by logical relation. Exactly one candidate per sentence."""
    toks = {t["id"]: t for t in sent["tokens"]}
    out = []
    for t in sent["tokens"]:
        if t["deprel"] != "mark" or t["upos"] != "SCONJ":
            continue
        clause = toks.get(t["head"])
        if not clause or clause["deprel"] != "advcl":
            continue  # "zu der Zeit, da ...": relative/temporal use, not an adverbial clause
        low = t["form"].lower()
        if low not in KONNEKTOR_CLASS or spans.get(t["id"]) is None:
            continue
        opts = [low] + KONNEKTOR_DISTRACTORS[KONNEKTOR_CLASS[low]]
        if t["form"][0].isupper():
            opts = [o[0].upper() + o[1:] for o in opts]
        out.append(("konnektor_subjunktion", t["id"], t["form"], opts))
    return out if len(out) == 1 else []


# --- Tatoeba rules (regex + UD lexicon) ----------------------------------------------------------
TOKEN = re.compile(r"[A-Za-zÄÖÜäöüß]+|[^\sA-Za-zÄÖÜäöüß]")


def build_lexicon(ud_sentences):
    part, inf, dat_nouns = set(), set(), collections.defaultdict(set)
    for s in ud_sentences:
        for t in s["tokens"]:
            vf = t["feats"].get("VerbForm")
            if t["xpos"] == "VVPP" and vf == "Part":
                part.add(t["form"])
            if vf == "Inf":
                inf.add(t["form"])
            if t["upos"] == "NOUN" and t["feats"].get("Case") == "Dat" and t["feats"].get("Number"):
                dat_nouns[t["form"]].add((t["feats"].get("Gender"), t["feats"]["Number"]))
    return {"part": part, "inf": inf, "dat_nouns": dat_nouns}


def tatoeba_matches(text, lex):
    """Return list of (pattern, answer, gap_sentence, options) for one Tatoeba sentence."""
    toks = [m for m in TOKEN.finditer(text)]
    words = [m.group() for m in toks]
    low = [w.lower() for w in words]
    res = []
    werd_idx = [i for i, w in enumerate(low) if w in WERDEN_ALL]

    def gap_at(i):
        m = toks[i]
        g = text[:m.start()] + "____" + text[m.end():]
        return g if g.count("____") == 1 else None

    def is_part(w):
        return w in lex["part"] and w not in lex["inf"]

    last_word_i = max((i for i, w in enumerate(words) if w[0].isalpha()), default=-1)
    if len(werd_idx) == 1 and not any(t in KONJ_AUX for t in low):
        i = werd_idx[0]
        w = words[i]
        before = words[i - 1] if i else ""
        if w in PASSIV_FORMS and not any(t in MODALS_ANY for t in low):
            ok_main = is_part(words[last_word_i]) and last_word_i > i
            ok_sub = i == last_word_i and is_part(before)
            if ok_main or ok_sub:
                g = gap_at(i)
                if g:
                    res.append(("passiv_vorgang", w, g, list(PASSIV_FORMS)))
        if w == "werden" and is_part(before):
            nxt = low[i + 1] if i + 1 < len(low) else ""
            seg_start = max((j for j in range(i) if words[j] == ","), default=-1) + 1
            seg_modal = any(low[j] in MODALS_FIN for j in range(seg_start, i))
            if (nxt in MODALS_FIN or (i == last_word_i and seg_modal)):
                g = gap_at(i)
                if g:
                    res.append(("passiv_modal", w, g, list(MODAL_OPTIONS)))
    # Praeposition + Dativ: exactly one phrase, noun must be a known dative noun of matching gender/number
    cand = []
    for i in range(len(low) - 2):
        if low[i] in DAT_PREPS and low[i + 1] in DAT_ARTICLES and words[i + 1] == low[i + 1]:
            noun = words[i + 2]
            if not noun[0].isupper():
                continue
            gn = lex["dat_nouns"].get(noun)
            if not gn:
                continue
            a = low[i + 1]
            if a == "den":
                good = all(n == "Plur" for _, n in gn)
            elif a == "dem":
                good = all(n == "Sing" and g in ("Masc", "Neut") for g, n in gn)
            elif a == "der":
                good = all(n == "Sing" and g == "Fem" for g, n in gn)
            else:
                continue
            if good:
                cand.append(i + 1)
    if len(cand) == 1:
        g = gap_at(cand[0])
        if g:
            res.append(("praep_dativ", words[cand[0]], g, article_options(words[cand[0]])))
    return res


def load_tatoeba(stream):
    rows = []
    freq = collections.Counter()
    for line in stream:
        c = line.rstrip("\n").split("\t")
        if len(c) < 4 or c[1] != "deu":
            continue
        rows.append((c[0], c[2], c[3]))
        for w in TOKEN.findall(c[2]):
            if w[0].islower():
                freq[w] += 1
    return rows, freq


# --- assembly ------------------------------------------------------------------------------------
def make_item(pattern, src_key, sid, source_title, gap, answer, options, author=None, url=None):
    rng = random.Random("%s|%s|%s" % (SEED, pattern, sid))
    opts = sorted(options)
    rng.shuffle(opts)
    assert answer in opts and len(set(opts)) == len(opts) and gap.count("____") == 1
    if src_key == "tatoeba":
        meta, item_id = TATOEBA, "tat-%s" % sid
        src_url = "https://tatoeba.org/en/sentences/show/%s" % sid
        auth = author
    else:
        meta = SOURCES[src_key]
        item_id, src_url, auth = "%s%s%s" % (meta["id"], sid, ID_SUFFIX.get(pattern, "")), meta["url"], meta["author"]
    item = {"id": item_id,
            "pillar": PATTERNS[pattern]["pillar"], "topic": pattern, "type": "cloze_mc", "prompt": PROMPT,
            "sentence_gap": gap, "answer": answer, "options": opts, "source": meta["source"]}
    if source_title:
        item["source_title"] = source_title
    item.update({"source_url": src_url, "author": auth, "licence": meta["licence"],
                 "licence_url": meta["licence_url"],
                 "processing": meta["processing"].format(rule=RULE_TEXT[pattern])})
    return item


def balance(cands, n, rng):
    """Round-robin over answer forms (seeded shuffle inside each) so one form does not dominate."""
    groups = collections.defaultdict(list)
    for c in cands:
        groups[c["answer"]].append(c)
    for k in sorted(groups):
        rng.shuffle(groups[k])
    out, keys = [], sorted(groups)
    while len(out) < n and any(groups[k] for k in keys):
        for k in keys:
            if groups[k] and len(out) < n:
                out.append(groups[k].pop())
    return out


def select(pools, cap, quota):
    """pools: {src: [item]}; fill per-source quota first, then top up in source order up to cap."""
    rng = random.Random(SEED)
    chosen, seen_gaps, used = [], set(), collections.Counter()

    def take(src, n):
        for it in balance([c for c in pools.get(src, []) if c["sentence_gap"] not in seen_gaps], n, rng):
            if len(chosen) >= cap:
                return
            seen_gaps.add(it["sentence_gap"])
            chosen.append(it)
            used[src] += 1

    for src in ("gsd", "hdt", "tatoeba"):
        take(src, min(quota.get(src, 0), cap - len(chosen)))
    for src in ("gsd", "hdt", "tatoeba"):
        take(src, cap - len(chosen))
    rng.shuffle(chosen)
    return chosen


def collect_ud(path, key, lo=45, hi=140):
    pools = collections.defaultdict(list)
    with open_text(path) as f:
        sents = list(parse_conllu(f))
    adj_freq = collections.Counter(t["lemma"] for s in sents for t in s["tokens"] if t["upos"] == "ADJ")
    known = {k for k, v in adj_freq.items() if v >= 2}
    for s in sents:
        if not text_ok(s["text"], lo, hi):
            continue
        spans = align(s)
        if spans is None:
            continue
        for pat, tid, ans, opts in ud_passiv(s) + ud_dativ(s, spans) + ud_adverbial(s, spans, known) + ud_konnektor(s, spans):
            gap = make_gap(s, tid, spans)
            if gap:
                pools[pat].append(make_item(pat, key, s["sent_id"], "Satz-ID " + s["sent_id"], gap, ans, opts))
    return pools, sents


def collect_tatoeba(path, lex):
    pools = collections.defaultdict(list)
    with open_text(path) as f:
        rows, freq = load_tatoeba(f)
    for sid, text, user in rows:
        if not user or user == "\\N" or not text_ok(text, 30, 110):
            continue
        if any(w[0].islower() and freq[w] == 1 for w in TOKEN.findall(text)):
            continue  # unique lowercase word: typo / nonsense filter
        for pat, ans, gap, opts in tatoeba_matches(text, lex):
            pools[pat].append(make_item(pat, "tatoeba", sid, None, gap, ans, opts, author=user))
    return pools


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--gsd", help="UD German-GSD CoNLL-U path/URL")
    ap.add_argument("--hdt", action="append", default=[], help="UD German-HDT CoNLL-U path/URL (repeatable)")
    ap.add_argument("--tatoeba", help="deu_sentences_detailed.tsv(.bz2) path/URL")
    ap.add_argument("--out-dir", default="app/src/main/assets")
    ap.add_argument("--cap", type=int, default=DEFAULT_CAP)
    ap.add_argument("--only", action="append", default=[], help="write only these patterns (repeatable)")
    a = ap.parse_args(argv)
    if not (a.gsd or a.hdt or a.tatoeba):
        ap.error("give at least one source")
    pools = {p: collections.defaultdict(list) for p in PATTERNS}
    all_ud = []
    for key, paths in (("gsd", [a.gsd] if a.gsd else []), ("hdt", a.hdt)):
        for path in paths:
            got, sents = collect_ud(path, key)
            all_ud += sents
            for p, items in got.items():
                pools[p][key] += items
                print("%s %s: %d candidates" % (key, p, len(items)), file=sys.stderr)
    if a.tatoeba:
        if not all_ud:
            ap.error("--tatoeba needs a UD file (participle/noun lexicon)")
        for p, items in collect_tatoeba(a.tatoeba, build_lexicon(all_ud)).items():
            pools[p]["tatoeba"] += items
            print("tatoeba %s: %d candidates" % (p, len(items)), file=sys.stderr)
    os.makedirs(a.out_dir, exist_ok=True)
    for p, cfg in PATTERNS.items():
        if a.only and p not in a.only:
            continue
        items = select(pools[p], a.cap, cfg["quota"])
        ids = [i["id"] for i in items]
        assert len(ids) == len(set(ids))
        path = os.path.join(a.out_dir, cfg["file"])
        with open(path, "w", encoding="utf-8") as f:
            json.dump(items, f, ensure_ascii=False, indent=1)
            f.write("\n")
        by_src = collections.Counter(i["source"] for i in items)
        print("%s: %d items -> %s %s" % (p, len(items), path, dict(by_src)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
