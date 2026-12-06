#!/usr/bin/env python3
"""Draft exam-style reading items from the real texts in c1_real_readings.json.

Template extraction only (no model, no network, stdlib only, deterministic). Every item is
a machine draft: provenance.authorship = "machine-draft-from-real-text", review = "pending".
An item is dropped, never padded, when no sentence of the unit supports it.

    python3 scripts/generate_reading_items.py --qa --qa-report docs/instinct/track-a2-item-qa.md
"""
import argparse
import json
import random
import re
import sys
import zlib

TYPES = ("DETAIL", "INFERENCE", "VOCABULARY")
LETTER = r"A-Za-zÄÖÜäöüß"
WORD = re.compile("[%s][%s-]*" % (LETTER, LETTER))
NUMBER = re.compile(r"(?<![\d.,])\d{1,4}(?:[.,]\d+)?(?![\d\w])")
ABBR = {"z", "d", "h", "u", "a", "bzw", "ca", "usw", "vgl", "dr", "prof", "nr", "abb", "st", "mio", "mrd", "etc",
        "ggf", "evtl", "sog", "inkl", "bsp", "ebd", "vs", "ff", "jh", "jhd", "geb", "gest", "hrsg", "o", "s", "v", "b", "e", "t"}
DET_GROUPS = [
    {"die", "eine", "diese", "seine", "ihre", "keine", "jede", "unsere", "beide"},
    {"der", "ein", "dieser", "jeder", "kein", "unser"},
    {"das", "ein", "dieses", "kein", "jedes", "unser"},
    {"dem", "einem", "diesem", "seinem", "ihrem", "jedem", "keinem"},
    {"der", "einer", "dieser", "seiner", "ihrer", "jeder", "keiner"},
    {"des", "eines", "dieses", "seines", "ihres", "jedes", "keines"},
    {"den", "einen", "diesen", "seinen", "ihren", "jeden", "keinen"},
]
FUNCTION_WORDS = {
    "zwischen", "während", "dadurch", "deshalb", "allerdings", "jedoch", "zudem", "außerdem", "ferner", "überdies", "demgegenüber", "trotzdem", "dagegen", "außerdem", "dennoch",
    "obwohl", "wodurch", "gegenüber", "innerhalb", "außerhalb", "sodass", "hingegen", "beziehungsweise",
    "gleichzeitig", "ebenfalls", "bereits", "insbesondere", "dagegen", "folglich", "weshalb", "womit",
    "wonach", "weiterhin", "nämlich", "deswegen", "trotzdem", "überhaupt", "mehrere", "verschiedene",
}
# Sentence-initial connectors with an unambiguous relation to the previous sentence.
RELATIONS = {
    "folge": ("Er nennt eine Folge des vorher Gesagten.",
              ("daher", "deshalb", "folglich", "somit", "infolgedessen", "deswegen")),
    "kontrast": ("Er setzt dem vorher Gesagten einen Einwand oder Gegensatz entgegen.",
                 ("dagegen", "hingegen", "demgegenüber", "allerdings", "jedoch", "dennoch", "trotzdem")),
    "zusatz": ("Er fügt eine weitere, gleichrangige Information hinzu.",
               ("außerdem", "zudem", "ferner", "überdies")),
    "beispiel": ("Er nennt ein Beispiel für das vorher Gesagte.", ("beispielsweise",)),
    "ursache": ("Er nennt die Ursache des vorher Gesagten.", ()),
}
REL_ORDER = ("folge", "kontrast", "zusatz", "beispiel", "ursache")
BAD_OPTION = re.compile(r"\b(alle|keine) (der|diese)|alle oben|keine der", re.I)


def norm_ws(s):
    return re.sub(r"\s+", " ", s).strip()


def split_sentences(text):
    """Return [(start, end, sentence)] with sentence == text[start:end] (verbatim)."""
    out = []
    pos = 0
    for para in re.finditer(r"[^\n]+", text):
        p, base = para.group(0), para.start()
        start = 0
        for m in re.finditer(r"[.!?][\"“”»«’']?(\s+)(?=[A-ZÄÖÜ„»\"(])", p):
            before = p[start:m.start() + 1]
            last = re.findall(r"[%s0-9]+" % LETTER, before)
            tok = last[-1] if last else ""
            if m.group(0)[0] == "." and (tok.lower() in ABBR or tok.isdigit() or (len(tok) == 1 and tok.isupper())):
                continue
            end = m.start() + len(m.group(0).rstrip())
            out.append((base + start, base + end, p[start:end]))
            start = m.end()
        if start < len(p):
            tail = p[start:].rstrip()
            if tail:
                out.append((base + start, base + start + len(tail), tail))
    for s, e, sent in out:
        assert text[s:e] == sent
    return out


def usable_key(sentence):
    n = len(sentence.split())
    return 9 <= n <= 38 and "\n" not in sentence and "=" not in sentence and sentence.count("(") <= 1 \
        and sentence[-1] in ".!?" and sentence[0].isupper()


def det_groups(token):
    return [i for i, g in enumerate(DET_GROUPS) if token.lower() in g]


def tokens_with_spans(sentence):
    return [(m.group(0), m.start(), m.end()) for m in WORD.finditer(sentence)]


def mask(sentence, start, end):
    return sentence[:start] + "____" + sentence[end:]


def stem(w):
    return w.lower()[:5]


def pick_options(rng, uid, idx, answer, distractors):
    opts = [answer] + list(distractors)
    rng2 = random.Random(zlib.crc32(("%s|%d" % (uid, idx)).encode()))
    rng2.shuffle(opts)
    return opts, opts.index(answer)


def text_facts(text):
    """Word statistics of the whole unit text."""
    lower_only, capital_seen = {}, set()
    noun_pairs = []  # (det, noun)
    for _, _, sent in split_sentences(text):
        toks = tokens_with_spans(sent)
        for i, (w, _, _) in enumerate(toks):
            if w[0].islower():
                lower_only[w] = lower_only.get(w, 0) + 1
            else:
                capital_seen.add(w.lower())
            if i > 0 and w[0].isupper() and det_groups(toks[i - 1][0]):
                noun_pairs.append((toks[i - 1][0].lower(), w))
    return lower_only, capital_seen, noun_pairs


def number_class(tok):
    if re.fullmatch(r"1[0-9]{3}|20[0-9]{2}", tok):
        return "year"
    if re.fullmatch(r"\d{1,3}\.\d{3}", tok):
        return "thousands"
    return "decimal" if re.search(r"[.,]", tok) else "int"


def perturb(tok, kind, text_numbers):
    cands = []
    if kind == "year":
        y = int(tok)
        cands = [y - 10, y + 10, y - 20, y + 5, y - 5, y + 20, y - 30]
        cands = [str(c) for c in cands if c <= 2026]
    elif kind == "thousands":
        v = int(tok.replace(".", ""))
        cands = [v * 2, v // 2, v + v // 4, v * 10 if v < 100000 else v + 100000]
        cands = ["{:,}".format(c).replace(",", ".") for c in cands if 1000 <= c < 1000000]
    elif kind == "int":
        v = int(tok)
        cands = [v * 2, v + max(1, v // 4), max(1, v - max(1, v // 3)), v * 10 if v < 100 else v + 100, v + 1]
        cands = [str(c) for c in cands if c > 0]
    else:
        sep = "," if "," in tok else "."
        a, b = re.split(r"[.,]", tok)
        v = float("%s.%s" % (a, b))
        cands = [v * 2, v / 2, v + 1, v * 1.5]
        cands = [("%.*f" % (len(b), c)).replace(".", sep) for c in cands]
    return [c for c in cands if c not in text_numbers and c != tok]


def gen_number(unit_id, text, sentences, rng):
    nums_text = set(NUMBER.findall(text))
    out = []
    for si, (_, _, sent) in enumerate(sentences):
        if not usable_key(sent):
            continue
        found = list(NUMBER.finditer(sent))
        if len(found) != 1 or sent[:found[0].start()].strip() == "":
            continue
        m = found[0]
        ans = m.group(0)
        kind = number_class(ans)
        same = sorted({n for n in nums_text if number_class(n) == kind and n != ans})
        rng.shuffle(same)
        dis = same[:3]
        src = "text"
        if len(dis) < 3:
            extra = [x for x in perturb(ans, kind, nums_text) if x not in dis]
            dis = (dis + extra)[:3]
            src = "text+perturbed" if same else "perturbed"
        if len(dis) < 3:
            continue
        out.append({"si": si, "type": "DETAIL", "key": sent, "answer": ans, "distractors": dis, "dsrc": src,
                    "question": "Welche Angabe passt laut Text in die Lücke? \u00ab%s\u00bb" % mask(sent, m.start(), m.end())})
    return out


def gen_noun(unit_id, text, sentences, facts, rng):
    _, _, pairs = facts
    out = []
    for si, (_, _, sent) in enumerate(sentences):
        if not usable_key(sent):
            continue
        toks = tokens_with_spans(sent)
        low_sent = {t[0].lower() for t in toks}
        for i in range(1, len(toks)):
            w, s, e = toks[i]
            if not (w[0].isupper() and 5 <= len(w) <= 14 and det_groups(toks[i - 1][0])):
                continue
            if sum(1 for t in toks if t[0] == w) != 1:
                continue
            groups = set(det_groups(toks[i - 1][0]))
            pool = sorted({n for d, n in pairs if set(det_groups(d)) & groups and n != w
                           and stem(n) != stem(w) and abs(len(n) - len(w)) <= 3 and n.lower() not in low_sent})
            if len(pool) < 3:
                continue
            rng.shuffle(pool)
            out.append({"si": si, "type": "DETAIL", "key": sent, "answer": w, "distractors": pool[:3], "dsrc": "text",
                        "question": "Welches Wort passt laut Text in die Lücke? \u00ab%s\u00bb" % mask(sent, s, e)})
            break
    return out


def gen_vocab(unit_id, text, sentences, facts, rng):
    lower_only, capital_seen, _ = facts
    out = []
    for si, (_, _, sent) in enumerate(sentences):
        if not usable_key(sent):
            continue
        toks = tokens_with_spans(sent)
        low_sent = {t[0].lower() for t in toks}
        for i in range(1, len(toks)):
            w, s, e = toks[i]
            if not (w[0].islower() and len(w) >= 8 and w not in FUNCTION_WORDS and w.lower() not in capital_seen):
                continue
            if sum(1 for t in toks if t[0] == w) != 1 or "-" in w:
                continue
            pool = sorted(x for x in lower_only if x != w and x[-3:] == w[-3:] and abs(len(x) - len(w)) <= 2
                          and stem(x) != stem(w) and x not in FUNCTION_WORDS and x.lower() not in capital_seen
                          and x not in low_sent and len(x) >= 6 and "-" not in x)
            if len(pool) < 3:
                continue
            rng.shuffle(pool)
            out.append({"si": si, "type": "VOCABULARY", "key": sent, "answer": w, "distractors": pool[:3],
                        "dsrc": "text",
                        "question": "Welches Wort passt in diesem Zusammenhang in die Lücke? \u00ab%s\u00bb" % mask(sent, s, e)})
            break
    return out


def gen_inference(unit_id, text, sentences, rng):
    conn_rel = {c: r for r, (_, cs) in RELATIONS.items() for c in cs}
    out = []
    for si in range(1, len(sentences)):
        prev, sent = sentences[si - 1][2], sentences[si][2]
        if not (usable_key(sent) and 8 <= len(prev.split()) <= 40 and "\n" not in prev):
            continue
        # no paragraph break between the two sentences
        if "\n" in text[sentences[si - 1][1]:sentences[si][0]]:
            continue
        toks = [t[0] for t in tokens_with_spans(sent)[:6]]
        conn = next((t for t in toks if t.lower() in conn_rel), None)
        if conn is None or sent.lower().startswith(("so ", "dies ")) and False:
            continue
        rel = conn_rel[conn.lower()]
        wrong = [r for r in REL_ORDER if r != rel]
        rng.shuffle(wrong)
        correct = RELATIONS[rel][0]
        out.append({"si": si, "type": "INFERENCE", "key": sent, "answer": correct,
                    "distractors": [RELATIONS[r][0] for r in wrong[:3]], "dsrc": "fixed-relation-set",
                    "connector": conn,
                    "question": "Wie verhält sich der zweite Satz zum ersten? \u00ab%s\u00bb \u00ab%s\u00bb" % (prev, sent)})
    return out


def explanation(c):
    if c["type"] == "INFERENCE":
        return "Der Satz \u201e%s\u201c beginnt mit \u201e%s\u201c. %s" % (c["key"], c["connector"], c["answer"])
    return "Im Text heißt es: \u201e%s\u201c Passend ist \u201e%s\u201c." % (c["key"], c["answer"])


def build_unit(entry, max_items=5):
    uid, text = entry["unitId"], entry["text"]
    rng = random.Random(zlib.crc32(uid.encode()))
    sentences = split_sentences(text)
    facts = text_facts(text)
    by = {
        "INFERENCE": gen_inference(uid, text, sentences, rng),
        "VOCABULARY": gen_vocab(uid, text, sentences, facts, rng),
        "NOUN": gen_noun(uid, text, sentences, facts, rng),
        "NUMBER": gen_number(uid, text, sentences, rng),
    }
    for v in by.values():
        rng.shuffle(v)
    chosen, used = [], set()

    def take(kind, n):
        for c in by[kind]:
            if n == 0:
                break
            if c["si"] in used or any(abs(c["si"] - u) < 2 for u in used):
                continue
            chosen.append(c)
            used.add(c["si"])
            n -= 1

    take("INFERENCE", 1)
    take("VOCABULARY", 1)
    take("NOUN", 1)
    take("NUMBER", 2)
    take("NOUN", 1)
    take("VOCABULARY", 1)
    take("INFERENCE", 1)
    chosen = chosen[:max_items]
    chosen.sort(key=lambda c: c["si"])
    items = []
    for i, c in enumerate(chosen):
        opts, ci = pick_options(rng, uid, i, c["answer"], c["distractors"])
        items.append({
            "type": c["type"], "question": c["question"], "options": opts, "correctIndex": ci,
            "explanation": explanation(c), "keySentence": c["key"],
            "provenance": {
                "derivedFrom": "c1_real_readings.json:%s (%s)" % (uid, entry["source"]["url"]),
                "authorship": "machine-draft-from-real-text", "review": "pending",
                "distractorSource": c["dsrc"],
            },
        })
    return {"unitId": uid, "items": items}


def content_words(s):
    return {w.lower() for w in WORD.findall(s) if len(w) >= 5}


def qa_item(item, text):
    """Return a list of failure strings (empty = pass)."""
    f = []
    key, opts, ci = item.get("keySentence", ""), item.get("options", []), item.get("correctIndex", -1)
    if not key or key not in text:
        f.append("keySentence not a verbatim substring of the unit text")
    if len(opts) != 4:
        f.append("needs exactly 4 options")
    if len({norm_ws(o).lower() for o in opts}) != len(opts):
        f.append("options not distinct")
    if not (isinstance(ci, int) and 0 <= ci < len(opts)):
        f.append("correctIndex out of range")
        return f
    ans = opts[ci]
    if sum(1 for o in opts if norm_ws(o).lower() == norm_ws(ans).lower()) != 1:
        f.append("not exactly one correct option")
    if any(BAD_OPTION.search(o) for o in opts):
        f.append("all/none-of-the-above style option")
    lens = [len(o) for o in opts]
    if min(lens) * 2 < max(lens) and max(lens) > 12:
        f.append("option lengths too uneven")
    q = item.get("question", "")
    if len(content_words(q) & content_words(key)) < 3:
        f.append("question shares fewer than 3 content words with the key sentence")
    if item.get("type") != "INFERENCE" and ans.lower() in {w.lower() for w in WORD.findall(q)} | set(NUMBER.findall(q)):
        f.append("correct answer appears in the question")
    if key and key not in item.get("explanation", ""):
        f.append("explanation does not reference the key sentence")
    if item.get("type") != "INFERENCE":
        if "____" not in q:
            f.append("cloze question has no gap")
        else:
            # every distractor filled into the gap must not recreate a sentence of the text
            gap = re.search(r"\u00ab(.*____.*)\u00bb", q)
            for j, o in enumerate(opts):
                if j != ci and gap and gap.group(1).replace("____", o) in text:
                    f.append("a distractor also forms a sentence of the text")
    pv = item.get("provenance", {})
    if pv.get("authorship") != "machine-draft-from-real-text" or pv.get("review") != "pending":
        f.append("provenance labels missing")
    if item.get("type") not in TYPES:
        f.append("unknown type")
    return f


def qa_unit(unit, text):
    kept, report = [], []
    for i, it in enumerate(unit["items"]):
        fails = qa_item(it, text)
        report.append({"i": i, "type": it["type"], "fails": fails})
        if not fails:
            kept.append(it)
    types = {it["type"] for it in kept}
    missing = [t for t in TYPES if t not in types]
    status = "PASS" if len(kept) >= 4 and not missing else "INCOMPLETE"
    return {"unitId": unit["unitId"], "items": kept}, {
        "unitId": unit["unitId"], "generated": len(unit["items"]), "kept": len(kept), "dropped": report,
        "missingTypes": missing, "status": status}


def render_report(reports):
    n = len(reports)
    ok = sum(1 for r in reports if r["status"] == "PASS")
    items = sum(r["kept"] for r in reports)
    dropped = sum(1 for r in reports for d in r["dropped"] if d["fails"])
    lines = ["# Track A2 item QA report", "",
             "All items are machine drafts (`authorship: machine-draft-from-real-text`, `review: pending`).", "",
             "Known weak spot: VOCABULARY items use same-ending words from the same text as distractors, so a distractor can also fit the gap. Every item needs the human review that `review: pending` says.", "",
             "Units: %d. Complete (4-5 items incl. INFERENCE, DETAIL, VOCABULARY): %d. Incomplete: %d." % (n, ok, n - ok),
             "Items kept: %d. Items dropped by QA: %d." % (items, dropped), "",
             "| unitId | kept | types missing | status | dropped (reason) |", "|---|---|---|---|---|"]
    for r in reports:
        d = "; ".join("#%d %s: %s" % (x["i"], x["type"], ", ".join(x["fails"])) for x in r["dropped"] if x["fails"])
        lines.append("| %s | %d/%d | %s | %s | %s |" % (r["unitId"], r["kept"], r["generated"],
                                                     ", ".join(r["missingTypes"]) or "-", r["status"], d or "-"))
    return "\n".join(lines) + "\n"


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--in", dest="src", default="app/src/main/assets/c1_real_readings.json")
    ap.add_argument("--out", default="app/src/main/assets/c1_real_reading_items.json")
    ap.add_argument("--qa", action="store_true", help="run QA, drop failing items, write the report")
    ap.add_argument("--qa-report", default="docs/instinct/track-a2-item-qa.md")
    args = ap.parse_args(argv)
    with open(args.src, encoding="utf-8") as fh:
        readings = json.load(fh)
    units, reports = [], []
    for entry in sorted(readings, key=lambda e: e["unitId"]):
        unit = build_unit(entry)
        if args.qa:
            unit, rep = qa_unit(unit, entry["text"])
            reports.append(rep)
        units.append(unit)
    with open(args.out, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(units, fh, ensure_ascii=False, indent=2, sort_keys=True)
        fh.write("\n")
    print("wrote %d units, %d items to %s" % (len(units), sum(len(u["items"]) for u in units), args.out))
    if args.qa:
        with open(args.qa_report, "w", encoding="utf-8", newline="\n") as fh:
            fh.write(render_report(reports))
        bad = sum(1 for r in reports if r["status"] != "PASS")
        print("QA: %d/%d units complete; report %s" % (len(reports) - bad, len(reports), args.qa_report))
    return 0


if __name__ == "__main__":
    sys.exit(main())
