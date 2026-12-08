#!/usr/bin/env python3
"""Structural audit of the Hören-üben question pool (c1_hoeren_practice_pool.json).

Checks per question: answer key in options, 3-4 distinct non-empty options, non-empty fields, modelDrafted label,
duplicate questions, evidence quote found in the passage transcript (c1_hoeren_passages_wikipedia.json).
Checks over the pool: how often the correct option is the longest (bias, flag above 50 percent), answer position
distribution, per-type breakdown. Also prints a reproducible random sample (default 40, seed 7) as markdown-ish text
for manual reading against the transcript.

Usage: python3 scripts/audit_hoeren_questions.py [--sample 40] [--seed 7] [--sample-out FILE]
Exit code 1 when a structural error is found (warnings do not fail).
"""
import argparse
import json
import random
import re
import sys
import unicodedata
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
POOL = ROOT / "app/src/main/assets/c1_hoeren_practice_pool.json"
PASSAGES = ROOT / "app/src/main/assets/c1_hoeren_passages_wikipedia.json"


def norm(s):
    s = unicodedata.normalize("NFKC", s).lower()
    s = re.sub(r"[‐-―−]", "-", s)
    s = re.sub(r"[^\w\s]", " ", s)
    return re.sub(r"\s+", " ", s).strip()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--sample", type=int, default=40)
    ap.add_argument("--seed", type=int, default=7)
    ap.add_argument("--sample-out")
    args = ap.parse_args()

    pool = json.loads(POOL.read_text(encoding="utf-8"))
    transcripts = {p["id"]: p["transcriptDe"] for p in json.loads(PASSAGES.read_text(encoding="utf-8"))}
    errors, warns = [], []
    flat = []
    for p in pool["passages"]:
        if p["passage_id"] not in transcripts:
            errors.append(f"{p['passage_id']}: no transcript in {PASSAGES.name}")
        for it in p["items"]:
            flat.append((p, it))

    if pool.get("total_items") not in (None, len(flat)) and int(pool["total_items"]) != len(flat):
        errors.append(f"total_items {pool['total_items']} != actual {len(flat)}")

    seen_id = Counter(it["id"] for _, it in flat)
    for i, c in seen_id.items():
        if c > 1:
            errors.append(f"{i}: duplicate id")

    seen_q = defaultdict(list)
    longest_hits = longest_n = 0
    longest_by_type = defaultdict(lambda: [0, 0])
    pos = Counter()
    jnn_pos = Counter()
    types = Counter()
    ev_missing = []
    for p, it in flat:
        qid = it["id"]
        opts = it.get("options") or {}
        keys = sorted(opts)
        if not 3 <= len(opts) <= 4:
            errors.append(f"{qid}: {len(opts)} options")
        for k, v in opts.items():
            if not isinstance(v, str) or not v.strip():
                errors.append(f"{qid}: empty option {k}")
        vals = [norm(v) for v in opts.values() if isinstance(v, str)]
        if len(set(vals)) != len(vals):
            errors.append(f"{qid}: duplicate options")
        ans = it.get("answer")
        if ans not in opts:
            errors.append(f"{qid}: answer {ans!r} not in options {keys}")
            continue
        for f in ("question", "evidence", "type", "id"):
            if not str(it.get(f, "")).strip():
                errors.append(f"{qid}: empty {f}")
        if it.get("modelDrafted") is not True:
            errors.append(f"{qid}: modelDrafted label missing")
        if it["type"] != "jnn" and not str(it["question"]).strip().endswith(("?", "?\u201c")):
            warns.append(f"{qid}: question has no '?'")
        seen_q[norm(it["question"])].append(qid)
        pos[ans] += 1
        if it["type"] == "jnn":
            jnn_pos[ans] += 1
        types[it["type"]] += 1
        lens = {k: len(v) for k, v in opts.items()}
        top = max(lens.values())
        winners = [k for k, v in lens.items() if v == top]
        longest_n += 1
        longest_by_type[it["type"]][1] += 1
        if winners == [ans]:
            longest_hits += 1
            longest_by_type[it["type"]][0] += 1
        ev = it.get("evidence", "")
        tr = transcripts.get(p["passage_id"], "")
        if ev and norm(ev) not in norm(tr):
            ev_missing.append(qid)

    for q, ids in seen_q.items():
        if len(ids) > 1 and all(i.rsplit("-", 1)[-1] in ("n01", "q01") for i in ids):
            continue  # shared hauptaussage stem ("Worum geht es in der Aufnahme im Kern?") is by design
        if len(ids) > 1:
            same_passage = len({i.rsplit("-n", 1)[0] for i in ids}) < len(ids)
            (errors if same_passage else warns).append(
                f"duplicate question text {'within one passage' if same_passage else 'across passages'}: {ids}")

    n = len(flat)
    print(f"passages {len(pool['passages'])}, questions {n}")
    print("types:", dict(types))
    print("answer position:", {k: f"{pos[k]} ({100*pos[k]/n:.1f}%)" for k in sorted(pos)})
    print("true/false/not-in-text (jnn) answer position:", dict(jnn_pos))
    share = 100 * longest_hits / longest_n
    print(f"correct option is strictly the longest: {longest_hits}/{longest_n} ({share:.1f}%)")
    for t, (h, c) in sorted(longest_by_type.items()):
        print(f"   {t}: {h}/{c} ({100*h/c:.0f}%)")
    if share > 50:
        errors.append(f"length bias: correct option is longest in {share:.1f}% of questions (> 50%)")
    print(f"evidence quote not found verbatim in transcript: {len(ev_missing)} of {n}")
    for q in ev_missing[:15]:
        print("   ", q)
    if ev_missing:
        warns.append(f"{len(ev_missing)} evidence quotes are not verbatim in the transcript (may be paraphrases)")
    print(f"warnings {len(warns)}, errors {len(errors)}")
    for w in warns:
        print("WARN", w)
    for e in errors:
        print("ERROR", e)

    rnd = random.Random(args.seed)
    sample = rnd.sample(flat, min(args.sample, n))
    out = []
    for p, it in sample:
        out.append(f"### {it['id']}  [{it['type']}, {it.get('revision')}]  asr_match={p.get('asr_match')}")
        out.append(f"Q: {it['question']}")
        for k in sorted(it["options"]):
            out.append(f"  {'*' if k == it['answer'] else ' '} {k}) {it['options'][k]}")
        out.append(f"evidence: {it['evidence']}")
        out.append(f"transcript: {transcripts.get(p['passage_id'], '')}")
        out.append("")
    if args.sample_out:
        Path(args.sample_out).write_text("\n".join(out), encoding="utf-8")
        print(f"sample of {len(sample)} written to {args.sample_out}")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
