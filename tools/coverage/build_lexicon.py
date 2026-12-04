#!/usr/bin/env python3
"""Build app/src/main/assets/de_coverage_lexicon.tsv (Sonare coverage targeting).

Inputs (download first, see docs/engine/coverage-targeting.md for URLs and licences):
  de_50k.txt         hermitdave/FrequencyWords 2018 (OpenSubtitles), "form count" per line, CC-BY-SA-4.0
  lemmatization-de.txt  michmech/lemmatization-lists, "lemma<TAB>form", ODbL-1.0
Output lines: form<TAB>lemma<TAB>lemmaRank   (all lowercase; rank 1 = most frequent lemma)
Only forms present in the 50k list are kept, plus every lemma form itself.
"""
import re, sys, collections

freq_path, lem_path, out_path = sys.argv[1:4]
LETTERS = re.compile(r"^[a-zäöüß]+$")

freq = {}
for line in open(freq_path, encoding="utf-8"):
    p = line.split()
    if len(p) != 2 or not LETTERS.match(p[0]):
        continue
    freq[p[0]] = freq.get(p[0], 0) + int(p[1])

form_to_lemmas = collections.defaultdict(set)
for line in open(lem_path, encoding="utf-8-sig"):
    line = line.rstrip("\r\n")
    if "\t" not in line:
        continue
    lemma, form = line.split("\t", 1)
    lemma, form = lemma.lower(), form.lower()
    if LETTERS.match(lemma) and LETTERS.match(form):
        form_to_lemmas[form].add(lemma)
        form_to_lemmas[lemma].add(lemma)

def pick(form):
    c = form_to_lemmas.get(form)
    if not c:
        return form
    # prefer the candidate lemma that itself is most frequent as a surface form
    return max(c, key=lambda l: (freq.get(l, 0), -len(l), l))

lemma_total = collections.Counter()
form_lemma = {}
for form, n in freq.items():
    lemma = pick(form)
    form_lemma[form] = lemma
    lemma_total[lemma] += n
ranked = [l for l, _ in sorted(lemma_total.items(), key=lambda kv: (-kv[1], kv[0]))]
rank = {l: i + 1 for i, l in enumerate(ranked)}

with open(out_path, "w", encoding="utf-8", newline="\n") as out:
    for form in sorted(form_lemma, key=lambda f: (rank[form_lemma[f]], f)):
        out.write(f"{form}\t{form_lemma[form]}\t{rank[form_lemma[form]]}\n")
print(len(form_lemma), "forms,", len(rank), "lemmas")
