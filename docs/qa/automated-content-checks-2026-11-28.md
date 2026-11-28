# Automated content checks — 28 Nov 2026

**Date:** 28 Nov 2026. **Repo HEAD at completion:** `8f0751c7` (82 commits since
audit HEAD `3ce0aa4`). **Scope:** automated evidence for educational content
only. **Nothing in this report is human review:** no unit is marked reviewed,
no `humanReviewStatus` value was changed, `docs/qa/teacher-review-package.md`
was not touched. The teacher-review package remains the route to human
sign-off; the user has no teacher (said 23:07 CET) and chose automated checks
first.

Work was done by three parallel workers (A: editorial script + bundle verdict;
B: LanguageTool corpus sweep; C: vocabulary/collocation cross-check) plus a
coordinator adjudication and a verification re-sweep. Staging, scripts and raw
outputs are kept under
`~/workspace/goals/german-c1-mastery-audit/files/auto-content/staging/`
(`worker-a/`, `worker-b/`, `worker-c/`, `resweep/`, `push1/`–`push3b/`).

## 1. The `c1_repo_bundle.json` route — still blocked (item 1)

**Verdict: no working local route exists in this workspace. The full
editorial check over all 46 units + 108 triage items could NOT be re-run.**

What was tried (Worker A, re-verified):

- `c1_repo_bundle.json` (1,367,018 bytes, blob SHA `57dcfa28…`) is not
  retrievable via the GitHub connector: `get_file_contents` refuses it as too
  large, the download URL carries a token and `curl` returns 404, `git
  ls-remote` fails needing auth (exit 128), and the connector's tool list
  (49 tools) has no blob/download/raw tool.
- `c1_curriculum_map.json` (21,065 bytes) holds only topic IDs + ability
  statements, not the 92 unit texts.
- Reconstructing the bundle's inputs from live repo content fetched in pieces
  was considered and rejected: the bundle is the unit/passage/prompt source
  itself, and the underlying sources it aggregates are not separately
  fetchable in a form that reproduces the bundle byte-for-byte, so a
  "reconstructed" run would not be the full editorial check — it would be a
  different check pretending to be it.

What is needed: a local clone on the owner's machine (the file is in the repo;
only this workspace cannot fetch it), then `python3
scripts/editorial_check.py` from the repo root. Until then the full 108-item
run remains the one open automated gap; the 16-passage layer-1 re-run (§8) and
the LanguageTool sweep (§2) are the evidence that exists instead. Do not
treat any number below as the full run.

## 2. German grammar/spelling check — LanguageTool over the full corpus (item 2)

**First-ever LanguageTool run over the app's German texts.**

Method (Worker B, `staging/worker-b/lt_sweep.py`):

- Corpus: all 23 fetchable asset files at HEAD `c4bcd14d` — 7,847 segments,
  815,820 chars, 108,699 words — extracted per file into ordered segments with
  context flags (MODEL / SPOKEN / VTT / FRAGMENT / DISTRACTOR / LEARNER), chunked
  at ≤17,500 chars, POSTed to `https://api.languagetool.org/v2/check`
  (de-DE, level picky), 3.5 s between requests.
- API calls: 62 sweep calls (+2 probes = 64 total). **0 HTTP 429.**
- Out of scope (stated, not hidden): `c1_repo_bundle.json` (see §1);
  `de_frequency_ranks.json` (a word list, no sentence grammar); single-word
  quiz-option lists; 8 English colons.
- The sweep uses form-encoded POSTs. That matters: `scripts/editorial_check.py`
  `languagetool_check` POSTed a JSON body, which the public API rejects with
  HTTP 400 — and the function silently swallowed the error into `[]`, so any
  `--languagetool-url` run against the public API reported zero matches for
  every item. Fixed in push 1 (§7).

Results (Worker B, `staging/worker-b/class_summary.json`):

| | matches |
|---|---|
| total | 3,864 |
| real errors | 510 (508 with a certain correction, 2 without) |
| probable false positives | 2,748 |
| style suggestions | 606 |

Headline findings:

- The Argentina video transcript misspells the president's name throughout:
  `Millet` 11×, `Millets` 2×, `Milley` 4×, `Javier Millet`, `Millet's Partei`,
  `Millet's Millets Partei` (20 occurrences, fixed to Milei/Mileis).
- Biggest bulk defect: missing space before `…` — 304 occurrences in 11 files.
- `von X–Y` → `von X bis Y` (18×); missing space after colon (23 entries);
  mismatched German quotes `„..."` (20 instances).
- Real defects in the 16 reading passages include stray Chinese characters in
  `rp_gesundheit_01` ("sie kosten唯独 Aufmerksamkeit"), 3 missing-space typos
  (`betreibtim`, `Koordinationsfensternso`, `akzeptiertenunterschiedliche`),
  "Die dritte Akt" (must be "Der dritte Akt"), "Zynik" → "Zynismus",
  "commitet" → "committet", "Diskussionhintergrund" →
  "Diskussionshintergrund" (2 passages), "Portalsbetreiber" /
  "Schutzwecke" / "Punktenswert" misspellings, "diffusès" stray accent,
  mismatched „…" quotes in `rp_culture_05` and `rp_science_06`.
- 2 real defects with NO certain correction (author decision needed, not
  fixed): garbled `vis_q_31` explanation ("entscheidend ist jedoch
  weist…") and `risksamen` in `w_schreiben_t1_20`.
- Ambiguous, not fixed: "entsickernder", "tempoanalytische", "Überantwortung",
  "Erst" after a colon in `rp_environment_08`.

Coordinator adjudication (4 disputed defects — Worker A "real" vs Worker B
"false positive"). Worker B's classifier used a generic "valid German
compound, LanguageTool's lexicon lacks it" reason for all four. That reason
is wrong in each case; all four are real, all four were fixed:

- `Zynik` — "Zynik" is not a standard German noun; the noun is "Zynismus".
  Fix: "nicht seine Zynik, sondern seine Logik" → "nicht sein Zynismus,
  sondern seine Logik" (the possessive changes with the gender).
- `Schutzwecke` → `Schutzzwecke` (plural of `Schutzzweck`, double z; the
  standard legal term).
- `Punktenswert` → `Punktewert` (Punkte+Wert).
- `Portalsbetreiber` → `Portalbetreiber` (no Fugen-s after Portal).

Two more coordinator corrections of Worker B's recorded strings (the
recorded old string did not occur; the actual sentence did):

- B recorded 'ein Milliarden Dollar'; the actual sentence (zoelle, cue 100)
  is "Wir haben fast ein 800 Milliarden Dollar pro Jahr Handelsdefizit."
  Fixed by dropping the singular "ein" before the plural amount.
- B recorded 'Seltene Erdöl...' (china, cue 84); cue 84 ends "Beim Thema
  Seltene Erdöl..." and cue 85 begins "Erden merken wir in Deutschland
  gerade wieder...". The spoken phrase is "Seltene Erden"; "Erdöl..." is a
  garbled ASR fragment. Fixed by dropping the fragment.

Two cross-cue VTT fixes (cue metadata sits between the words, so a plain
string match cannot see them):

- 'das Verelendung' → 'die Verelendung' ("das" ends cue 177, "Verelendung"
  begins cue 178; only the article changed, cue structure preserved).
- 'in anderen das Ländern' → 'in anderen Ländern' ("das" is a whole spurious
  0.2 s cue, 266, between "in anderen" and "Ländern"; the cue block was
  removed. Cue numbering now has a gap at 266, which VTT permits.)

One Worker B bulk-rule error, corrected rather than applied: 'Schp...'
(`uni-speak-konflikt` tipDe) truncates the word "sprechen" mid-word, so no
space before the dots is correct. It is not a defect.

## 3. Fixes applied — 496 replacements in 17 asset files (push 2 + push 3b)

Commits:

- `dfb5f57f` — 495 replacements in 17 asset files (461 operations).
- `8f0751c7` — 1 further replacement found by the verification re-sweep
  (§4): "(zwar …allerdings)" → "(zwar … allerdings)" in
  `w_schreiben_t1_forum_02` requiredRegister. The bulk ellipsis pass only
  checks the before-side; a corpus-wide scan confirms this was the only
  missing-space-after-ellipsis in the fixed corpus.

Method (`staging/push2/apply_fixes.py`, `apply_report.json`): JSON-aware,
per listed location only, never file-wide. Each fix was applied only inside
the string value(s) listed in its locations (item id + field path), with
longest-old-first ordering inside a field (so "Millet" never corrupts
"Millets" / "Millet's Partei") and whitespace-tolerant matching for VTT cue
breaks. Example of why targeting matters: the "wohnung" fix targets one
modelResponse and leaves the legitimate "Mietwohnungen" untouched. Files
were re-serialised with their own indent (1 or 2, detected by round-trip);
the structural diff was verified to touch only string leaves (same top-level
keys and item counts). A word-level diff of all three video transcripts
confirms only intended changes.

Applied: Worker B's 143 candidate fixes (508 matches) + 12 manual finds +
4 adjudicated defects + the corrected Milliarden/Erdöl entries + the 2
cross-cue VTT fixes + ellipsis spacing per Duden for U+2026 and ASCII "..."
alike (304 occurrences).

NOT applied (author/content decision needed — recorded, not silently
dropped): `entsickernder`, `tempoanalytische`, `Überantwortung`, `vis_q_31`
garbled explanation, `risksamen`; duplicate collocation entries and
unattested examples (§5) are content decisions, not certain fixes.

## 4. Verification re-sweep — the fixed defects are gone

Method: Worker B's driver unchanged except paths (`staging/resweep/
lt_sweep_resweep.py`), run over a fresh mirror at HEAD `8ea03ac3` (59
chunks, 0 HTTP 429), classified with Worker B's `classify.py` unchanged
(`staging/resweep/class_summary.json`, `staging/resweep/ADJUDICATION.md`).

| | Before (c4bcd14d) | After (8ea03ac3) |
|---|---|---|
| total matches | 3,864 | 3,411 (-453) |
| real errors | 510 | 5 per classifier |
| false positives | 2,748 | 2,764 |
| style suggestions | 606 | 640 |
| unclassified | 0 | 2 |

False positives / style rose slightly (+16/+34) because corrected text is
re-flagged under different rules and chunk boundaries shifted (59 vs 62
chunks). No new real error was introduced by any fix.

The 5 remaining "real" matches, adjudicated:

1. `Schp...` — not a defect (§2).
2. `(GdB 50)…` — not a defect; no space is used after ")" before "…".
3. `(zwar …allerdings)` — real; fixed in push 3b (`8f0751c7`).
4. `risksamen` — real, no certain correction (author decision).
5. `vis_q_31` "ist jedoch weist" — real, garbled, no certain correction
   (author decision).

The 2 unclassified matches are both LanguageTool false positives on fixed
text, verified by hand:

1. `pf_coach_04` "entlang zu schlagen" — LT suggests re-joining to
   "entlangzuschlagen". The fix is correct: "entlang" is a directional
   adverb ("die Linie entlang"), not a separable prefix, so separate
   writing is right.
2. `c1_texttype_migration` "„Würden Sie vielleicht …“ bedeutet" — LT
   suggests a comma after the closing quote. The quote is the grammatical
   subject of "bedeutet", not direct speech followed by a reporting clause,
   so no comma and no capital apply.

Proof the fixed defects are gone: every one of Worker B's REAL overrides
now matches nothing in the re-sweep (the classifier printed a "REAL override
matched nothing" warning for each — Schlussatz, Stundenowiervortrag,
Millet/Millets/Milley, Verelendung, and all the rest). 0 occurrences of
"Millet"/"Milley" remain in the transcripts (23 "Milei"/"Mileis").

Net effect: after push 3b, **zero fixable real errors remain** in the corpus
by LanguageTool + hand adjudication. Two need an author decision; two are
LanguageTool rule overgeneralisations, not defects.

## 5. Vocabulary / collocation cross-check (item 3, Worker C)

Boundary: attestation against the fetched 23-asset corpus only (16,441
string values), not the bundle (§1). `staging/worker-c/FINDINGS.md`.

- **Collocation bank structure PASS** — 750 entries; pillars exactly
  NOMEN_VERB 376 / ADJEKTIV_NOMEN 218 / VERB_ADVERB 156; 10 registers all
  `Goethe C1 / <domain>`; zero empty fields; zero duplicate ids; 24 entries
  carry `trapWarning`; bank blob SHA `eff6fc50…` matches the cited SHA.
- **Content FLAGGED** — 37 distinct expressions duplicated across 78 entries
  (41 extra), 10 groups spanning >1 register; **4 exact duplicates**
  (identical in every content field, differing only by id):
  `col_ges_030`/`col_ges_103` "spürbare Besserung",
  `col_umw_002`/`col_umw_051` "Ressourcen schonen",
  `col_kul_003`/`col_kul_053` "einen Preis verleihen",
  `col_ges2_035`/`col_ges2_089` "eine Abstimmung verlieren".
  These are content decisions (deduplicate or keep as deliberate repetition);
  they were NOT silently deleted.
- **Example attestation (Tier B2)** — 678/750 pass, 72 fail (9.6%): 54 have
  a token only as a substring (compound/inflection/declension/separable
  prefix), **18 have no content token even as a substring** — mostly
  inflected forms of the same lemma, except `col_ges2_069`
  (Protest→Widerspruch) and `col_ges2_074` (führen→debattieren), where the
  example really uses different words. Flagged for an author, not fixed.
- **Word formation table structure PASS** — 154 splits (claimed 154 ✓);
  reassembly exact 154/154; exactly one ROOT each; `VETTED_WORD_DISPLAY`
  154 entries, identical key set; all 154 words attested as whole tokens in
  the bank. **Documentation FLAGGED** — the header claim "every split part
  is attested as a standalone word in the same bank" does NOT hold literally
  (122/333 parts unattested in bank expressions+examples, 37/333 in the full
  corpus; all bound stems/affixes). The data is sound; the header sentence
  overstated it. **Corrected in push 3** (`8ea03ac3`,
  `WordFormationTable.kt` header only; no code, no data, no test changed).
- **Discourse markers PASS** — 47 entries; relations CAUSE 6 / EFFECT 5 /
  CONTRAST 17 / SEQUENCE 9 / EXAMPLE 5 / CONCLUSION 5; no duplicates;
  rejected `darum`/`dank`/`abschließend` absent; all 47 `attestedIn` resolve
  (0 unresolved); **0 zero-attestation markers** (1,633 total word-boundary
  hits; lowest `somit`, `gleichwohl`, `unterm Strich`, `zusammenfassend` — 2
  each). Word-boundary counting is essential (`etwa` 184 by substring vs 36
  real; `schließlich` 25 vs 3).
- **Cross-consistency PASS** — 154/154 morpheme words appear as tokens in
  collocation expressions; 15/750 (2.0%) example sentences contain ≥1
  discourse marker (one, `col_rec_010` "Von Amts wegen", is a fixed phrase,
  not a discourse use).

## 6. Synonym / antonym bank — swept after the workers finished

`app/src/main/assets/c1_synonym_antonym_bank.json` (AI-curated, reviewStatus
`ai-curated-editorial-review-pending`, NOT human-reviewed):

- Structure: 30 entries, entryCount 30, unique ids, relations SYNONYM 13 /
  ANTONYM 17, no missing/empty fields, no duplicate (headword, partner)
  pairs, no headword == partner.
- LanguageTool over all 30 `exampleDe` sentences: **0 matches** (30 API
  calls, 3.1 s apart; re-run on the current 7,603-byte file, also 0).
- Style observation, not a defect: several examples join the pair with
  "beziehungsweise" (e.g. "Der Unterschied ist erheblich beziehungsweise
  deutlich sichtbar."). LanguageTool did not flag it. Whether these are good
  C1 model sentences is a human/teacher call, not an automated one.
- Note: the file grew 7,561 → 7,603 bytes between the two sweeps
  (195e197b → 8ea03ac3); entries, relation split, reviewStatus and the
  "beziehungsweise" examples match the earlier sweep exactly, so the delta
  is in metadata, but the exact 42-byte difference was not diffed (the
  earlier copy was not retained). The bank remains AI-curated and
  unreviewed; do not present it as reviewed.

## 7. LanguageTool transport fix (push 1)

Commit `db2237e6` — `scripts/editorial_check.py` `languagetool_check`
POSTed a JSON body; the public API requires form-encoding and answers HTTP
400, which the function silently swallowed into `[]`. Fixed to
form-encode (`urllib.parse.urlencode`) + 2 regression tests in
`scripts/test_editorial_check.py` (form-encoding asserted via a captured
request; fail-closed on HTTP error). Verified live against the public API:
a probe that returned `[]` under the old code now returns a real match
(PRAEP_DAT). Tests: 5/6 pass (1 error = the pre-existing bundle-missing
test, §1).

## 8. Editorial layer-1 re-run on the fixed passages

Worker A's `layer1_rerun.py` adapted to the post-fix mirror
(`staging/resweep/layer1_rerun_postfix.py`, `layer1_rerun.json`):

- 16/16 passages: ratios 0.0 → real values 0.407–0.663 (the committed
  report's ratios were all 0.0 because of the `main()` bug fixed in
  `1b927687`); **gate scores unchanged 16/16** (40–68, same as committed).
- 2 passages have changed word counts from the missing-space fixes, with
  gate scores unchanged: `rp_environment_08` 734→735 words;
  `rp_long_work_01` 730→732 words (avg sentence length 19.7→19.8).
- The full 108-item run is still blocked on the bundle (§1).

## 9. Python suites re-run at the final HEAD

Commands (from the repo root, scripts fetched live at HEAD `8f0751c7`):

```sh
python3 -m unittest test_visual_regression test_ci_diagnose \
  test_ai_evaluation_golden test_ai_repair test_benchmark_compare \
  test_benchmark_normalize test_editorial_check test_repo_consistency_check \
  test_device_pass
```

| suite | result |
|---|---|
| test_visual_regression | 7/7 OK |
| test_ci_diagnose | 8/8 OK |
| test_ai_evaluation_golden | 13/13 OK |
| test_ai_repair | 8/8 OK |
| test_benchmark_compare | 5/5 OK |
| test_benchmark_normalize | 6/6 OK |
| test_editorial_check | 5/6 (1 error: `test_collect_texts…` — bundle unobtainable, §1) |
| test_repo_consistency_check | 18/18 OK |
| test_device_pass | 3/4 (1 error: `test_sdk_root_from_local_properties` — no Android SDK / `local.properties` in this workspace; the test can only pass where the SDK exists) |
| **total** | **73 pass + 2 infra errors** |

Previous full re-run (HEAD `2d44fcc9`): 68 pass + 1 infra error. The +5 is
the 2 new editorial-check regression tests (push 1) and the 3 passing tests
of the new `test_device_pass.py` suite (landed by parallel work). No suite
regressed. Kotlin tests and CI are untouched by this run: CI has no minutes
(free tier exhausted, confirmed by the user 23:00 CET), so no CI run exists
for any recent commit.

## 10. Content score — 9 / 15

**Content moves 8 → 9.** The gap this closes, exactly: the corpus had never
been independently checked for German correctness — it was lexically
plausible (16-passage gate) but carried 510 live real errors, including a
misspelled head of state throughout a transcript, wrong articles, broken
quotes and garbled subtitles. That gap is now closed with evidence: an
independent grammar check over the full fetchable corpus, 496 corrections
landed, and a verification re-sweep proving zero fixable real errors remain.
The three curated banks are also structurally verified for the first time
(750 / 154 / 47 with exact counts), and the synonym/antonym bank is verified
structurally clean (though still AI-curated, unreviewed).

What still caps the score below 10 — the human gap, unchanged:

- **Teacher review of the 46 units** (human sign-off on pedagogy,
  appropriateness and accuracy of meaning) — no automated check can supply
  this, and no unit is reviewed. The review package at
  `docs/qa/teacher-review-package.md` is ready to hand to a reviewer.
- The 2 no-certain-correction defects (`vis_q_31`, `risksamen`) and the
  ambiguous cases (`entsickernder`, `tempoanalytische`, `Überantwortung`)
  still need an author.
- The 4 exact-duplicate collocations, the 37 duplicated expressions and the
  72 unattested examples still need content decisions.
- The full 108-item editorial run is still blocked on the bundle (§1).

## 11. What remains human-only

- Teacher review of the 46 units and the 3 contested AI-eval cases.
- Author decisions on the items listed in §2/§5 (§10).
- The device pass (user-driven, on the phone, after a local debug build) —
  not attempted here.
- Whether the synonym/antonym bank's "beziehungsweise" examples are good C1
  model sentences.
- Verifying the R8-gate fix claim (commit `60d6c1f9`) and the device-pass
  automation (commit `3b8d5466`) — parallel work, not verified in this run.

## 12. Commits landed by this run

| commit | change |
|---|---|
| `db2237e6` | Fix LanguageTool transport (form-encode) + 2 regression tests |
| `dfb5f57f` | Apply 495 certain LanguageTool corrections to 17 asset files |
| `8ea03ac3` | Correct WordFormationTable header overstatement (docs only) |
| `8f0751c7` | Fix missing space after ellipsis in `w_schreiben_t1_forum_02` |

All verified by read-back (live files byte-identical to staged). No
`.github/workflows/` file was touched; no `humanReviewStatus` changed; no
baselines, licences, test results or CI/device evidence fabricated.
