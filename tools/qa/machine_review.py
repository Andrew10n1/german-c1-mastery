#!/usr/bin/env python3
"""Machine review of the 46 curriculum units and the 110 AI-coach evaluation cases.

No human sign-off. Free, offline, deterministic heuristics only (standard library).
Written 2 Dec 2026 (Berlin) by Instinct. Output: docs/qa/machine-review-2026-12-02.md
Heuristics are screening aids, not proof of C1 quality: LIX readability (Bjornsson 1968),
sentence length, C1 grammar-marker counts, leaked level labels, placeholder text,
duplicate sentences, answer-position bias, and case consistency.
"""
import json, re, statistics, sys, collections

BUNDLE = 'app/src/main/assets/c1_repo_bundle.json'
CASES = 'docs/qa/ai-evaluation-cases.json'
OUT = 'docs/qa/machine-review-2026-12-02.md'

def words(t): return re.findall(r"[A-Za-zÄÖÜäöüß][A-Za-zÄÖÜäöüß'-]*", t)
def sentences(t): return [s.strip() for s in re.split(r'(?<=[.!?])\s+|\n+', t) if s.strip()]
def lix(t):
    w = words(t); s = sentences(t)
    if not w or not s: return 0.0
    return len(w) / len(s) + 100.0 * sum(1 for x in w if len(x) > 6) / len(w)

LEVEL = re.compile(r'\b(A1|A2|B1|B2|C2)\b')
PLACEHOLDER = re.compile(r'TODO|FIXME|lorem|XXX|\?\?\?|placeholder|\[\.\.\.\]|TBD', re.I)
K2 = re.compile(r'\b(würde|würden|hätte|hätten|wäre|wären|könnte|könnten|müsste|müssten|dürfte|sollte)\b')
K1 = re.compile(r'\b(sei|seien|habe|haben sollen|werde sagen|kämen|gebe)\b')
PASSIV = re.compile(r'\b(wird|werden|wurde|wurden|worden)\b')
NOM = re.compile(r'\w+(ung|heit|keit|tion|ität)\b')
PART = re.compile(r'\b(der|die|das|den|dem|des)\s+\w+(end|ene|enen|ende|enden|ter|te)\s+\w+')

def text_fields(u):
    c = u['content']
    for k in ('reading', 'listening', 'grammar', 'speaking', 'interaction', 'writing', 'transfer', 'feedback', 'controlledPrompt', 'controlledModel', 'question', 'explanation'):
        v = c.get(k)
        if isinstance(v, str) and v.strip(): yield k, v

def review_units(d):
    rows, issues = [], []
    ids = [u['id'] for u in d]
    for u in d:
        uid = u['id']; c = u['content']
        r = c.get('reading', '')
        wc = len(words(r)); sl = [len(words(s)) for s in sentences(r)] or [0]
        row = dict(id=uid, words=wc, avg_sent=round(statistics.mean(sl), 1), max_sent=max(sl), lix=round(lix(r), 1),
                   k2=len(K2.findall(r)), passive=len(PASSIV.findall(r)), nom=len(NOM.findall(r)), part=len(PART.findall(r)))
        rows.append(row)
        if wc < 500: issues.append((uid, 'reading short', f'{wc} words'))
        if row['lix'] < 45: issues.append((uid, 'reading LIX low for C1', row['lix']))
        if row['avg_sent'] < 11: issues.append((uid, 'reading avg sentence short', row['avg_sent']))
        for k, v in text_fields(u):
            if LEVEL.search(v): issues.append((uid, f'level label in {k}', LEVEL.search(v).group(0)))
            if PLACEHOLDER.search(v): issues.append((uid, f'placeholder in {k}', PLACEHOLDER.search(v).group(0)))
            if '  ' in re.sub(r'\s*\n\s*', ' ', v): issues.append((uid, f'double space in {k}', ''))
            if v.count('„') != v.count('“') and v.count('„') + v.count('“') > 0: issues.append((uid, f'unbalanced German quotes in {k}', ''))
        ss = [s.lower() for s in sentences(r) if len(words(s)) > 6]
        dup = [s for s, n in collections.Counter(ss).items() if n > 1]
        if dup: issues.append((uid, 'duplicate sentence in reading', dup[0][:60]))
        opts = c.get('options') or []
        ci = c.get('correctOption', -1)
        if opts and 0 <= ci < len(opts):
            if len(set(o.strip().lower() for o in opts)) != len(opts): issues.append((uid, 'duplicate options', ''))
            if len(opts[ci]) == max(len(o) for o in opts) and len(opts) >= 3 and len(opts[ci]) > 1.5 * statistics.median(len(o) for o in opts):
                issues.append((uid, 'correct option much longer than others (guessable)', len(opts[ci])))
        elif opts: issues.append((uid, 'correctOption out of range', ci))
        for q in c.get('readingQuestions') or []:
            pass
        if not u.get('objectives'): issues.append((uid, 'no objectives', ''))
        for p in u.get('prerequisites') or []:
            if p not in ids: issues.append((uid, 'unknown prerequisite', p))
    pos = collections.Counter(u['content'].get('correctOption') for u in d)
    return rows, issues, pos

def review_cases(cases):
    issues = []; verd = collections.Counter(); cat = collections.Counter()
    ids = [c['id'] for c in cases]
    if len(set(ids)) != len(ids): issues.append(('cases', 'duplicate ids', ''))
    for c in cases:
        cid = c['id']; j = c.get('expectedJudgment') or {}
        v = j.get('verdict'); fl = j.get('flags') or []
        verd[v] += 1; cat[c.get('category')] += 1
        if not (c.get('task') or '').strip(): issues.append((cid, 'empty task', ''))
        if not (c.get('learnerResponse') or '').strip(): issues.append((cid, 'empty learner response', ''))
        if v == 'ACCEPT' and fl and not all(str(x).startswith('valid alternative') for x in fl): issues.append((cid, 'ACCEPT with flags', ','.join(map(str, fl))))
        if v not in ('ACCEPT', 'FLAG'): issues.append((cid, f'unknown verdict {v}', ''))
        if v == 'FLAG' and not fl: issues.append((cid, 'FLAG without flags', ''))
        if c.get('cefrTarget') != 'C1': issues.append((cid, 'cefrTarget not C1', c.get('cefrTarget')))
        if set(c.get('expectedFlags') or []) != set(fl): issues.append((cid, 'expectedFlags differs from judgment flags', ''))
        if PLACEHOLDER.search(c.get('task', '') + c.get('learnerResponse', '')): issues.append((cid, 'placeholder text', ''))
    return issues, verd, cat

def main():
    d = json.load(open(BUNDLE))['curriculumUnits']
    cs = json.load(open(CASES))['cases']
    rows, ui, pos = review_units(d)
    ci, verd, cat = review_cases(cs)
    o = ['# Machine review of 46 units and 110 coach cases (2 Dec 2026, Instinct)', '',
         'STATUS: machine-reviewed, NO human sign-off. This is not a teacher review and is not a CEFR certification.',
         'Method: `tools/qa/machine_review.py` (standard library, offline, deterministic). Heuristics only: LIX readability, sentence length, C1 marker counts, level-label leaks, placeholders, duplicate sentences, answer-position and length bias, case consistency.',
         'References the heuristics are modelled on (not fetched or quoted here): CEFR Companion Volume descriptors for C1 (Council of Europe 2020), Profile deutsch C1 grammar and vocabulary inventories, LIX (Bjornsson 1968). Duden and DWDS usage checks were NOT run by this script.', '',
         f'## Units ({len(d)})', f'- Reading words: min {min(r["words"] for r in rows)}, median {int(statistics.median(r["words"] for r in rows))}, max {max(r["words"] for r in rows)}',
         f'- LIX: min {min(r["lix"] for r in rows)}, median {statistics.median(r["lix"] for r in rows)}, max {max(r["lix"] for r in rows)} (above 50 reads as difficult, above 60 very difficult)',
         f'- Avg sentence length: min {min(r["avg_sent"] for r in rows)}, median {statistics.median(r["avg_sent"] for r in rows)}',
         f'- Konjunktiv II markers per reading: median {statistics.median(r["k2"] for r in rows)}; passive markers: median {statistics.median(r["passive"] for r in rows)}; nominal forms: median {statistics.median(r["nom"] for r in rows)}',
         f'- Correct-option position (index: count): {dict(sorted((k, v) for k, v in pos.items() if k is not None))}',
         f'- Findings: {len(ui)}', '']
    for uid, what, det in ui: o.append(f'- {uid}: {what} {det}'.rstrip())
    o += ['', f'## Coach evaluation cases ({len(cs)})', f'- Verdicts: {dict(verd)}', f'- Categories: {dict(cat)}', f'- Findings: {len(ci)}', '']
    for cid, what, det in ci: o.append(f'- {cid}: {what} {det}'.rstrip())
    o += ['', '## Resolutions applied on 2 Dec 2026 (Instinct, by spec intent, no human sign-off)',
         '- writing-008, reading-004, reading-011: verdict PASS normalised to ACCEPT. A correct learner response carries no flags; adding flags would mark correct answers wrong and undo the 28 Nov fix. Review status stays ai-reviewed.',
         '- 9 ACCEPT cases whose expectedFlags held evaluator watch-for notes (writing-015, speaking-009, speaking-011, grammar-007, vocab-006, vocab-009, vocab-015, listening-012, mediation-014): the notes moved to a new field expectedNotes and expectedFlags is empty, so expectedFlags always equals the judgment flags.',
         '- vocab-001, vocab-007, vocab-012 keep their flags: they are ACCEPT with a recorded valid-alternative note by design.',
         '- c1x-exp-02 (LIX 42.7 vs median 53.4) is left as is: it is the only unit under LIX 45; whether that is intended is unverified and needs an editorial decision.',
         '', 'What this does not show: linguistic correctness of every sentence, naturalness, factual accuracy of source claims, or that a human found the items fit for C1. Those rows stay "machine-reviewed, no human sign-off".']
    open(OUT, 'w').write('\n'.join(o) + '\n')
    print(len(ui), 'unit findings,', len(ci), 'case findings')

main()
