#!/usr/bin/env python3
"""Validate the Hören-üben question pool (7 Dec 2026).

Checks app/src/main/assets/c1_hoeren_practice_pool.json against
c1_hoeren_passages_wikipedia.json, the audio files and the verdict file
docs/instinct/2026-12-07-hoeren-uebung-questions-verdicts.json:

  schema, unique ids and n, answer in options, no duplicate options,
  evidence is a verbatim segment of the transcript, every question is flagged
  modelDrafted=true, known question types, passage + audio exist, labels carry
  "modellgeschätzt", verdict file matches the pool, answer-letter balance and
  length-cue ceiling.

Run:  python3 scripts/validate_hoeren_pool.py   (exit code 0 = ok)
Offline, no dependencies. Structural checks only: they do not establish German
correctness or pedagogical quality (see the review report).
"""
import json
import os
import re
import sys
from collections import Counter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
VERDICTS = os.path.join(ROOT, "docs", "instinct", "2026-12-07-hoeren-uebung-questions-verdicts.json")
TYPES = {"hauptaussage", "detail", "haltung", "schluss", "wortschatz", "jnn"}
JNN_OPTIONS = {"a": "Ja, das sagt der Text.", "b": "Nein, der Text sagt etwas anderes.", "c": "Das kommt im Text nicht vor."}
MIN_ITEMS = 250
MAX_LETTER_SHARE = 0.40
MIN_LETTER_SHARE = 0.27
MAX_LENGTH_CUE_SHARE = 0.20


def norm(s):
    return re.sub(r"\s+", " ", s).casefold().strip()


def validate():
    errors = []
    err = errors.append
    with open(os.path.join(ASSETS, "c1_hoeren_practice_pool.json"), encoding="utf-8") as f:
        pool = json.load(f)
    with open(os.path.join(ASSETS, "c1_hoeren_passages_wikipedia.json"), encoding="utf-8") as f:
        passages = {p["id"]: p for p in json.load(f)}
    with open(VERDICTS, encoding="utf-8") as f:
        verdicts = json.load(f)

    labels = pool.get("labels", {})
    if "modellgeschätzt" not in labels.get("items", ""):
        err("labels.items must contain 'modellgeschätzt'")
    if "nicht von Menschen geprüft" not in labels.get("items", ""):
        err("labels.items must keep the 'nicht von Menschen geprüft' note")

    ids, total, letters, cue, nonjnn = set(), 0, Counter(), 0, 0
    types = Counter()
    seen_pid = set()
    for p in pool["passages"]:
        pid = p["passage_id"]
        if pid in seen_pid:
            err("duplicate passage %s" % pid)
        seen_pid.add(pid)
        if pid not in passages:
            err("%s: no transcript in passages file" % pid)
            continue
        tr = norm(passages[pid]["transcriptDe"])
        audio = os.path.join(ASSETS, "hoeren_passages", p["audio_file_in_lane_S_bundle"])
        if not os.path.isfile(audio):
            err("%s: audio file missing (%s)" % (pid, audio))
        for k in ("source", "audio_source"):
            if not p.get(k, "").startswith("https://"):
                err("%s: %s must be https" % (pid, k))
        for k in ("text_licence", "audio_licence"):
            if not p.get(k, "").strip():
                err("%s: %s missing" % (pid, k))
        if not p["items"]:
            err("%s: no items" % pid)
        ns = set()
        for it in p["items"]:
            qid = it.get("id", "")
            where = "%s/%s" % (pid, qid or it.get("n"))
            total += 1
            if not qid or qid in ids:
                err("%s: id missing or duplicate" % where)
            ids.add(qid)
            if it["n"] in ns:
                err("%s: duplicate n" % where)
            ns.add(it["n"])
            if it.get("modelDrafted") is not True:
                err("%s: modelDrafted must be true" % where)
            if it.get("type") not in TYPES:
                err("%s: unknown type %r" % (where, it.get("type")))
            types[it.get("type")] += 1
            if it.get("revision") not in ("kept", "revised", "new"):
                err("%s: revision must be kept/revised/new" % where)
            opts = it["options"]
            if sorted(opts) != ["a", "b", "c"]:
                err("%s: options must be exactly a, b, c" % where)
            if it["answer"] not in opts:
                err("%s: answer not in options" % where)
                continue
            vals = [norm(v) for v in opts.values()]
            if len(set(vals)) != len(vals) or any(not v for v in vals):
                err("%s: duplicate or empty options" % where)
            if not it["question"].strip():
                err("%s: empty question" % where)
            if not it.get("evidence") or norm(it["evidence"]) not in tr:
                err("%s: evidence is not a verbatim segment of the transcript: %r" % (where, it.get("evidence")))
            if it.get("type") == "jnn":
                if opts != JNN_OPTIONS:
                    err("%s: jnn options must be the fixed Ja/Nein/nicht im Text triple" % where)
                if "Stimmt diese Aussage?" not in it["question"]:
                    err("%s: jnn question must start with 'Stimmt diese Aussage?'" % where)
            else:
                nonjnn += 1
                ln = sorted(((len(v), k) for k, v in opts.items()), reverse=True)
                if ln[0][1] == it["answer"] and ln[0][0] > 1.25 * ln[1][0] and ln[0][0] - ln[1][0] >= 8:
                    cue += 1
            letters[it["answer"]] += 1

    if total != pool.get("total_items"):
        err("total_items %s != counted %s" % (pool.get("total_items"), total))
    if total < MIN_ITEMS:
        err("only %d questions, expected at least %d" % (total, MIN_ITEMS))
    for letter in "abc":
        share = letters[letter] / max(total, 1)
        if not (MIN_LETTER_SHARE <= share <= MAX_LETTER_SHARE):
            err("answer letter %s share %.2f outside [%.2f, %.2f]" % (letter, share, MIN_LETTER_SHARE, MAX_LETTER_SHARE))
    if nonjnn and cue / nonjnn > MAX_LENGTH_CUE_SHARE:
        err("length cue (correct option clearly longest) in %.0f%% of multiple-choice items, max %.0f%%" % (100 * cue / nonjnn, 100 * MAX_LENGTH_CUE_SHARE))
    for t in TYPES:
        if types[t] < 15:
            err("question type %s has only %d items (need >= 15)" % (t, types[t]))

    # verdict file must match the pool
    items = verdicts["items"]
    originals = [v for v in items if v["verdict"] in ("keep", "revise", "drop")]
    if len(originals) != 156:
        err("verdict file covers %d original questions, expected 156" % len(originals))
    final_ids = {v["finalId"] for v in items if v["finalId"]}
    if final_ids != ids:
        err("verdict finalIds and pool ids differ: only in verdicts %s, only in pool %s" % (sorted(final_ids - ids)[:5], sorted(ids - final_ids)[:5]))
    for v in items:
        if v["verdict"] == "drop" and (v["finalId"] or not v["note"].strip()):
            err("%s: a dropped question needs a reason and no finalId" % v["id"])
        if v["verdict"] == "revise" and not v["fails"]:
            err("%s: a revised question must name the failed criteria" % v["id"])
    counts = Counter(v["verdict"] for v in items)
    return errors, dict(total=total, letters=dict(letters), types=dict(types), length_cue=cue, multiple_choice=nonjnn, verdicts=dict(counts), passages=len(seen_pid))


def main():
    errors, stats = validate()
    print(json.dumps(stats, ensure_ascii=False))
    if errors:
        print("%d problem(s):" % len(errors))
        for e in errors[:60]:
            print(" -", e)
        return 1
    print("OK")
    return 0


if __name__ == "__main__":
    sys.exit(main())
