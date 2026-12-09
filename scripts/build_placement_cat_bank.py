#!/usr/bin/env python3
"""Build app/src/main/assets/c1_placement_bank.json (v2, adaptive placement bank).

Reuses items that are already in the repo instead of writing new learner content:

  seed        the 19 original placement items (kept verbatim, now labelled model-drafted)
  draft       a few VERB_ADVERB items (that pillar had no source at all); model-drafted, labelled
  grammar     c1_grammar_bank.json items (model-drafted, "KI-generiert, pending human German review")
  year-probe  MODALPARTIKELN quiz probes from c1_year_chunks_probes.json (model-drafted)
  cloze       real sentences (Tatoeba / Wikipedia, CC licences) with a gap; NOT model-written

Difficulty:
  grammar / seed / draft / year-probe items carry their authored tier (1..4); the engine maps a tier
  to a logit through the practice engine's own defaults. These are priors, not measurements.
  cloze items get a heuristic difficulty (answer-word rarity from de_frequency_ranks.json plus
  sentence length), spread over b in [-1.0, 1.2] and a flat discrimination of 0.9. Also a prior.
  Nothing here is empirically calibrated; see docs/design/placement-cat.md.

Deterministic: selection uses sha1 of the item id, never random. Re-running gives identical output.
Run from the repo root:  python3 scripts/build_placement_cat_bank.py
"""
import hashlib
import json
import math
import os
import re
import sys
from collections import defaultdict

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
OUT = os.path.join(ASSETS, "c1_placement_bank.json")

TIER_BETA = {1: -1.15, 2: -0.25, 3: 0.60, 4: 1.40}  # PsychometricMathEngine.defaultBeta
MODEL_NOTE = "Modellentwurf, nicht von Menschen geprüft"

# Pillar -> {origin: {tier: count}} for grammar-bank picks, and cloze counts.
GRAMMAR_PICKS = {
    "SATZGEFUEGE": {2: 4, 3: 6, 4: 4},
    "KONJUNKTIV": {3: 5, 4: 5},
    "NOMINALISIERUNG": {2: 4, 3: 4, 4: 3},
    "NOMEN_VERB": {2: 4, 3: 5, 4: 3},
    "RHETORIK": {2: 8, 3: 8},
}
# Grammar topics that are not what the pillar's title says (numbers/dates, punctuation).
GRAMMAR_SKIP_TOPICS = {"zahlwoerter-datum", "kommaregeln"}
CLOZE_PICKS = {  # (pillar, file group) -> count
    ("SATZGEFUEGE", "tatoeba"): 10,
    ("KONJUNKTIV", "tatoeba"): 10,
    ("NOMINALISIERUNG", "wikipedia"): 12,
    ("NOMEN_VERB", "wikipedia"): 12,
    ("ADJEKTIV_NOMEN", "wikipedia"): 20,
}
CLOZE_FILES = {
    "tatoeba": ["c1_cloze_tatoeba_002.json"],
    "wikipedia": [
        "c1_cloze_wikipedia_004_nomen_verb.json", "c1_cloze_wikipedia_005_nominalisierung.json",
        "c1_cloze_wikipedia_006_adjektiv_nomen.json", "c1_cloze_wikipedia_007_nomen_verb.json",
        "c1_cloze_wikipedia_008_nominalisierung.json", "c1_cloze_wikipedia_009_adjektiv_nomen.json",
    ],
}
MODAL_PROBE_IDS = (
    [f"pack_modalpartikeln_q{n:02d}" for n in range(1, 13)] + [f"vis_q_{n}" for n in range(25, 29)]
)

# VERB_ADVERB had no source anywhere in the repo besides two placement items. These are model-drafted
# (owner rule 1) and shown with the "modellgeschätzt" label. Each has one idiomatic answer; the
# distractors are real adverbs that do not collocate with the verb. Unreviewed German: needs a read.
VERB_ADVERB_DRAFTS = [
    (1, "Bei dem Unfall wurden zwei Radfahrer ___ verletzt.", ["schwer", "fest", "dick", "lang"], 0,
     "schwer verletzt ist die feste Verbindung für ernste Verletzungen."),
    (2, "Wir haben uns ___ bei allen Helfern bedankt.", ["herzlich", "reichlich", "kräftig", "schwer"], 0,
     "sich herzlich bedanken ist die gebräuchliche Verbindung."),
    (2, "Die Klinik benötigt ___ neue Geräte.", ["dringend", "eilig", "schnell", "heftig"], 0,
     "dringend benötigen: das Adverb dringend verstärkt das Verb."),
    (2, "Diese Annahme ist in der Bevölkerung ___ verbreitet.", ["weit", "lang", "hoch", "tief"], 0,
     "weit verbreitet ist die feste Verbindung."),
    (2, "Die beiden Institute arbeiten seit Jahren ___ zusammen.", ["eng", "kurz", "schmal", "klein"], 0,
     "eng zusammenarbeiten: intensive Kooperation."),
    (2, "Sie hat sich ___ gegen den Umzug entschieden.", ["bewusst", "gewusst", "bewusstlos", "wissend"], 0,
     "sich bewusst entscheiden: eine überlegte Entscheidung."),
    (3, "Sie lehnte die Einladung ___ ab.", ["dankend", "dankbar", "dankenswert", "gedankt"], 0,
     "dankend ablehnen ist eine feste höfliche Wendung."),
    (3, "Die Anwohner haben den Lärm lange ___ hingenommen.", ["stillschweigend", "schweigsam", "wortkarg", "lautlos"], 0,
     "stillschweigend hinnehmen: ohne Widerspruch akzeptieren."),
    (3, "Bitte informieren Sie uns ___ über Änderungen.", ["unverzüglich", "unvergleichlich", "unverzeihlich", "unverhofft"], 0,
     "unverzüglich informieren: ohne schuldhaftes Zögern."),
    (3, "Die Mannschaft hat den Aufstieg nur ___ verfehlt.", ["knapp", "eng", "kurz", "schmal"], 0,
     "knapp verfehlen: um Haaresbreite nicht erreichen."),
    (3, "Die Behörde hat ___ auf die Frist hingewiesen.", ["ausdrücklich", "ausdruckslos", "ausgedrückt", "ausweichend"], 0,
     "ausdrücklich hinweisen: deutlich und unmissverständlich."),
    (4, "Die Gewerkschaft fordert ___ eine Erhöhung der Löhne.", ["nachdrücklich", "nachlässig", "nachtragend", "nachsichtig"], 0,
     "nachdrücklich fordern: mit Nachdruck, entschieden."),
    (4, "Den Fehler in der Bilanz hat der Prüfer ___ übersehen.", ["geflissentlich", "gewissenhaft", "gebührend", "gefällig"], 0,
     "geflissentlich übersehen: absichtlich nicht beachten."),
    (4, "Verspätungen sollte man ___ vermeiden.", ["tunlichst", "tüchtig", "tätlich", "tauglich"], 0,
     "tunlichst vermeiden: unbedingt, nach Möglichkeit."),
    (1, "Nach der Niederlage war die Mannschaft ___ enttäuscht.", ["sauer", "bitter", "süß", "salzig"], 1,
     "bitter enttäuscht ist die feste Verbindung für sehr große Enttäuschung."),
    (1, "Am Sonntagmorgen schlenderte das Paar ___ durch den Park.", ["heftig", "stolz", "gemütlich", "bitter"], 2,
     "gemütlich schlendern beschreibt ein ruhiges, behagliches Gehen."),
    (3, "Der Verein hat das Turnier wegen des Sturms ___ abgesagt.", ["tief", "kurzfristig", "voll", "heftig"], 1,
     "kurzfristig absagen: auf sehr kurze Frist, kurz vor dem Termin."),
    (4, "Der Patient hat den langen Eingriff ___ überstanden.", ["unbedacht", "unbeirrt", "unbeschadet", "unbeschwert"], 2,
     "unbeschadet überstehen: ohne bleibenden Schaden durchstehen."),
    (4, "Die bestellten Geräte wurden ___ geliefert.", ["formlos", "zeitlos", "planlos", "termingerecht"], 3,
     "termingerecht liefern: zum vereinbarten Termin."),
]


def h(s):
    return hashlib.sha1(s.encode("utf-8")).hexdigest()


def load(name):
    with open(os.path.join(ASSETS, name), encoding="utf-8") as f:
        return json.load(f)


def tier_for_beta(b):
    return min(TIER_BETA, key=lambda t: abs(TIER_BETA[t] - b))


def spread(items, key, n):
    """Pick n items round-robin over key groups, each group in sha1 order (deterministic)."""
    groups = defaultdict(list)
    for it in sorted(items, key=lambda x: h(x["id"])):
        groups[key(it)].append(it)
    out, names = [], sorted(groups)
    while len(out) < n and any(groups.values()):
        for g in names:
            if groups[g] and len(out) < n:
                out.append(groups[g].pop(0))
    return out


def safe_id(i):
    assert not re.search(r"[;,:\s]", i), f"unsafe item id {i}"
    return i


def seed_items(existing):
    out = []
    for it in existing:
        if it.get("origin", "seed") != "seed":
            continue
        out.append({
            "id": safe_id(it["id"]), "pillar": it["pillar"], "difficultyTier": it["difficultyTier"],
            "origin": "seed", "modelDrafted": True, "provenance": MODEL_NOTE,
            "calibration": "tier-prior",
            "promptDe": it["promptDe"], "options": it["options"], "correctIndex": it["correctIndex"],
            "explanationDe": it["explanationDe"],
        })
    return out


# MODALPARTIKELN had no tier-1 item and RHETORIK only tiers 2 and 3, so both pillars could not
# place very weak or very strong learners. Model-drafted (owner rule 1), same labelling as above.
GENERAL_DRAFTS = [
    ("MODALPARTIKELN", 1, "„Komm doch mit ins Kino!“ — Was drückt „doch“ in dieser Aufforderung aus?",
     ["eine freundliche Aufforderung", "einen Zweifel an der Einladung", "eine Frage nach dem Film", "eine Absage"], 0,
     "Unbetontes „doch“ im Imperativ macht die Aufforderung freundlich und unkompliziert."),
    ("MODALPARTIKELN", 1, "„Das Geschenk ist ja wunderbar!“ — Was drückt „ja“ in diesem Ausruf aus?",
     ["Überraschung und Freude", "eine Verneinung", "eine Frage", "Gleichgültigkeit"], 0,
     "Unbetontes „ja“ im Ausrufsatz drückt hier positive Überraschung aus."),
    ("RHETORIK", 1, "„Es regnet in Strömen.“ — Welches Stilmittel steckt in dieser Übertreibung?",
     ["Hyperbel", "Litotes", "Ironie", "Euphemismus"], 0,
     "Die Hyperbel ist eine starke Übertreibung; „in Strömen“ regnet es nicht wörtlich."),
    ("RHETORIK", 4, "„Er redet viel und sagt wenig.“ — Welche stilistische Figur liegt vor?",
     ["Tautologie", "Pleonasmus", "Antithese", "Anapher"], 2,
     "Die Antithese stellt zwei gegensätzliche Gedanken (viel reden / wenig sagen) einander gegenüber."),
    ("RHETORIK", 4, "„Das Ergebnis ist nicht schlecht.“ (gemeint: Es ist gut.) — Welche Figur ist das?",
     ["Hyperbel", "Litotes", "Metapher", "Ironie"], 1,
     "Die Litotes drückt eine Bejahung durch die Verneinung des Gegenteils aus."),
    ("RHETORIK", 1, "„Er kämpft wie ein Löwe.“ — Welches Stilmittel wird hier verwendet?",
     ["Vergleich", "Metapher", "Personifikation", "Oxymoron"], 0,
     "Der Vergleich verknüpft zwei Bereiche mit dem Wort „wie“; eine Metapher käme ohne Vergleichswort aus."),
    ("KONJUNKTIV", 1, "Welcher Satz steht im Konjunktiv II?",
     ["„Ich hätte gern einen Kaffee.“", "„Ich trinke gern Kaffee.“", "„Trinkst du gern Kaffee?“", "„Der Kaffee schmeckt gut.“"], 0,
     "„hätte gern“ ist die höfliche Wunschform des Konjunktivs II."),
    ("NOMEN_VERB", 1, "Wir haben lange diskutiert und sind endlich zu einem Ergebnis ___.",
     ["gekommen", "gegangen", "gelaufen", "gefahren"], 0,
     "zu einem Ergebnis kommen ist die feste Verbindung."),
    ("ADJEKTIV_NOMEN", 4, "Nach dem Streit herrschte ___ Stille im Saal.",
     ["eisige", "eiskalte", "kalte", "kühle"], 0,
     "eisige Stille ist die feste Verbindung für angespanntes, unfreundliches Schweigen; eiskalt beschreibt Temperatur oder Berechnung."),
    ("RHETORIK", 4, "„Das ist ein offenes Geheimnis.“ — Welche Figur liegt vor?",
     ["Oxymoron", "Hyperbel", "Metonymie", "Euphemismus"], 0,
     "Das Oxymoron verbindet zwei widersprüchliche Begriffe (offen und Geheimnis) in einer Wendung."),
]


def draft_items():
    out = []
    for n, (tier, prompt, options, correct, expl) in enumerate(VERB_ADVERB_DRAFTS, 1):
        out.append({
            "id": f"plc-va-d{n:02d}", "pillar": "VERB_ADVERB", "difficultyTier": tier,
            "origin": "draft", "modelDrafted": True, "provenance": MODEL_NOTE,
            "calibration": "tier-prior",
            "promptDe": prompt, "options": options, "correctIndex": correct, "explanationDe": expl,
        })
    for n, (pillar, tier, prompt, options, correct, expl) in enumerate(GENERAL_DRAFTS, 1):
        out.append({
            "id": f"plc-gen-d{n:02d}", "pillar": pillar, "difficultyTier": tier,
            "origin": "draft", "modelDrafted": True, "provenance": MODEL_NOTE,
            "calibration": "tier-prior",
            "promptDe": prompt, "options": options, "correctIndex": correct, "explanationDe": expl,
        })
    return out


def grammar_items():
    g = load("c1_grammar_bank.json")
    out = []
    for pillar, tiers in GRAMMAR_PICKS.items():
        pool = []
        for t in g["topics"]:
            if t["pillar"] != pillar or t["id"] in GRAMMAR_SKIP_TOPICS:
                continue
            for it in t["items"]:
                pool.append({**it, "_topic": t["id"]})
        for tier, n in tiers.items():
            picked = spread([p for p in pool if p["difficulty"] == tier], lambda x: x["_topic"], n)
            for it in picked:
                assert len(it["options"]) == 4 and len(set(it["options"])) == 4
                out.append({
                    "id": safe_id(it["id"]), "pillar": pillar, "difficultyTier": tier,
                    "origin": "grammar-bank", "modelDrafted": True, "provenance": MODEL_NOTE,
                    "calibration": "tier-prior",
                    "promptDe": it["promptDe"], "options": it["options"], "correctIndex": it["correctIndex"],
                    "explanationDe": it["explanationDe"],
                })
    return out


def probe_items():
    probes = {p["id"]: p for p in load("c1_year_chunks_probes.json")["quizProbes"]}
    out = []
    for pid in MODAL_PROBE_IDS:
        p = probes[pid]
        assert p["pillar"] == "MODALPARTIKELN" and len(set(p["options"])) == len(p["options"])
        out.append({
            "id": safe_id(pid), "pillar": "MODALPARTIKELN", "difficultyTier": p["difficulty"],
            "origin": "year-probe", "modelDrafted": True, "provenance": MODEL_NOTE,
            "calibration": "tier-prior",
            "promptDe": (p["contextSnippet"].strip() + "\n\n" + p["promptDe"].strip()),
            "options": p["options"], "correctIndex": p["correctIndex"], "explanationDe": p["explanationDe"],
        })
    return out


def z_scores(values):
    mean = sum(values) / len(values)
    sd = math.sqrt(sum((v - mean) ** 2 for v in values) / len(values)) or 1.0
    return [(v - mean) / sd for v in values]


def cloze_items():
    ranks = load("de_frequency_ranks.json")["ranks"]
    out = []
    for (pillar, group), n in CLOZE_PICKS.items():
        pool, seen_title = [], set()
        for fname in CLOZE_FILES[group]:
            for it in load(fname):
                if it["pillar"] != pillar:
                    continue
                gap = it["sentence_gap"]
                words = len(gap.split())
                if gap.count("____") != 1 or not 8 <= words <= 38 or any(ch in gap for ch in "[]{}()"):
                    continue
                if len(it["options"]) != 4 or it["answer"] not in it["options"]:
                    continue
                pool.append({**it, "_words": words})
        # one pick per source article / author per pillar keeps the bank varied
        pool.sort(key=lambda x: h(x["id"]))
        uniq, answers = [], defaultdict(int)
        for it in pool:
            key = it.get("source_title") or it["author"] + it["id"]
            if key in seen_title or answers[it["answer"]] >= 2:
                continue
            seen_title.add(key)
            answers[it["answer"]] += 1
            uniq.append(it)
        uniq = uniq[:max(n * 6, 60)]
        rare = [math.log(ranks.get(it["answer"].lower(), 12000)) for it in uniq]
        longw = [it["_words"] for it in uniq]
        score = [0.5 * a + 0.5 * b for a, b in zip(z_scores(rare), z_scores(longw))]
        order = sorted(range(len(uniq)), key=lambda i: (score[i], uniq[i]["id"]))
        quantile = {uniq[i]["id"]: k / max(len(order) - 1, 1) for k, i in enumerate(order)}
        # take n items spread evenly over the difficulty range
        step = len(order) / n
        chosen = [uniq[order[min(int(step * k + step / 2), len(order) - 1)]] for k in range(n)]
        for it in chosen:
            b = round(-1.0 + 2.2 * quantile[it["id"]], 2)
            title = it.get("source_title")
            src = f"{it['source']}" + (f", „{title}“" if title else "") + f" ({it['licence']}, {it['author']})"
            out.append({
                "id": safe_id(it["id"]), "pillar": pillar, "difficultyTier": tier_for_beta(b),
                "b": b, "a": 0.9, "calibration": "heuristic",
                "origin": "cloze", "modelDrafted": False,
                "instructionDe": it["prompt"],
                "promptDe": it["sentence_gap"],
                "options": it["options"], "correctIndex": it["options"].index(it["answer"]),
                "explanationDe": f"Im Originalsatz steht „{it['answer']}“.",
                "sourceLabel": src, "sourceUrl": it["source_url"],
            })
    return out


def main():
    with open(OUT, encoding="utf-8") as f:
        existing = json.load(f)["placementItems"]
    items = seed_items(existing) + draft_items() + grammar_items() + probe_items() + cloze_items()
    ids = [i["id"] for i in items]
    assert len(ids) == len(set(ids)), "duplicate ids"
    order = {p: n for n, p in enumerate(
        ["NOMINALISIERUNG", "KONJUNKTIV", "SATZGEFUEGE", "NOMEN_VERB", "ADJEKTIV_NOMEN", "VERB_ADVERB",
         "MODALPARTIKELN", "RHETORIK"])}
    items.sort(key=lambda i: (order[i["pillar"]], i.get("b", TIER_BETA[i["difficultyTier"]]), i["id"]))
    doc = {
        "provenance": {
            "version": 2,
            "created": "2026-12-08",
            "purpose": "Adaptive placement bank (PlacementCat). Reuses items already in the repo; see the origin field.",
            "origins": {
                "seed": "19 original placement items, authored by the Instinct model, not human-reviewed.",
                "draft": "Items drafted by a model where a pillar had no or thin source coverage (VERB_ADVERB, MODALPARTIKELN and RHETORIK tier edges); labelled modellgeschätzt.",
                "grammar-bank": "c1_grammar_bank.json: KI-generiert, pending human German review; labelled modellgeschätzt.",
                "year-probe": "c1_year_chunks_probes.json MODALPARTIKELN probes: model-drafted; labelled modellgeschätzt.",
                "cloze": "Real sentences from Tatoeba / Wikipedia with a gap. Text not written by a model; per-item source and licence.",
            },
            "calibration": "No item is empirically calibrated. Tier items use the practice engine's tier defaults; cloze items "
                           "carry a heuristic b (word rarity + sentence length) and a=0.9. Results are estimates, not a certificate.",
            "buildScript": "scripts/build_placement_cat_bank.py",
        },
        "placementItems": items,
    }
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=1)
        f.write("\n")
    counts = defaultdict(int)
    for i in items:
        counts[(i["pillar"], i["difficultyTier"])] += 1
    print(len(items), "items")
    for p in order:
        print(f"{p:16s}", [counts[(p, t)] for t in (1, 2, 3, 4)])


if __name__ == "__main__":
    sys.exit(main())
