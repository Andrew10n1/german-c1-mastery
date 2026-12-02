#!/usr/bin/env python3
"""DWDS lemma existence check for lesson key terms (free public API, no key).
2 Dec 2026 (Berlin), Instinct. Machine check only, no human sign-off.
For each single-word key term of every listening episode, asks https://www.dwds.de/api/wb/snippet/
whether DWDS knows the lemma. Unknown terms are NOT errors by themselves (names, new coinages,
inflected forms); they are listed for editorial attention. Usage: python3 tools/qa/dwds_check.py"""
import json, time, urllib.parse, urllib.request, re, sys

BUNDLE = 'app/src/main/assets/c1_repo_bundle.json'
OUT = 'docs/qa/dwds-check-2026-12-02.md'
terms = {}
for e in json.load(open(BUNDLE))['lessonListeningEpisodes']:
    for t in e.get('keyTerms') or []:
        w = t[0] if isinstance(t, list) and t else t
        if isinstance(w, str) and re.fullmatch(r"[A-Za-zÄÖÜäöüß-]+", w.strip()):
            terms.setdefault(w.strip(), []).append(e['unitId'])
import os, time as _t
CACHE = '/tmp/dwds_cache.json'
cache = json.load(open(CACHE)) if os.path.exists(CACHE) else {}
found, missing, errors = [], [], []
start = _t.time()
for w in sorted(terms):
    if w in cache:
        (found if cache[w] else missing).append(w); continue
    if _t.time() - start > 95: errors.append((w, 'not reached in this run, rerun to resume')); continue
    url = 'https://www.dwds.de/api/wb/snippet/?q=' + urllib.parse.quote(w)
    try:
        with urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'sonare-qa/1.0'}), timeout=15) as r:
            data = json.load(r)
        lemmas = {x.get('lemma') for x in data}
        cache[w] = w in lemmas; json.dump(cache, open(CACHE, 'w'))
        (found if w in lemmas else missing).append(w)
    except Exception as ex:
        errors.append((w, str(ex)[:60]))
    time.sleep(0.3)
o = ['# DWDS lemma check of lesson key terms (2 Dec 2026, Instinct)', '',
     'STATUS: machine check against the free DWDS API, NO human sign-off. A term missing here is a prompt for review, not proof of an error (inflected forms, proper nouns, new compounds).',
     f'Terms checked: {len(terms)}. Known to DWDS: {len(found)}. Not found as a lemma: {len(missing)}. Request errors: {len(errors)}.', '',
     '## Not found as exact lemma']
o += [f'- {w} (units: {", ".join(sorted(set(terms[w])))})' for w in missing]
o += ['', '## Request errors'] + [f'- {w}: {m}' for w, m in errors]
open(OUT, 'w').write('\n'.join(o) + '\n')
print(len(terms), len(found), len(missing), len(errors))
