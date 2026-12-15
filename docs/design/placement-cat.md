# Adaptive placement (CAT), 8 Dec 2026

Owner decision 8: placement is improved massively and is truly adaptive, for learners who are weak B2
and aim for C1. This note records what exists, what was built, and what is not established.

## Before

- `PlacementEngine.score`: a fixed form of 19 hand-authored items (tiers 2 to 4, 2 to 3 per pillar), every
  learner sees the same questions, "Aufgabe n von 19", a heuristic mastery update with no error model.
  One answer per pillar moved a pillar by a fixed amount; no standard error, no stopping rule.
- Consumers: `MainViewModel.submitPlacement` -> `DiagnosticController.applyPlacementResult` (writes
  mastery, sigma and `targetDifficultyTier` per pillar, sets `diagnosticCalibrated`),
  `PlacementResultScreen`, `LaneNShotTest`, `AdaptiveQueueCompositionTest`, `PlacementApplicationTest`.
- The practice engine already has an IRT layer (`PsychometricMathEngine`: 3PL ICC, tier betas
  -1.15/-0.25/0.60/1.40, discriminations 1.15..1.62, `theta = (mastery - 50) / 22`). The CAT reuses it
  instead of adding a second scale.

## Model

- 3PL on the practice engine's logit scale. `b` and `a` come from the item's tier via the practice engine's
  defaults (zero fitted offsets, so a placement never depends on mutable fitted state); an item may carry
  `b`, `a`, `c` overrides in the bank JSON. `c` = 1 / number of options (0.25 for the four-option bank).
- Ability by EAP on a 0.1 logit grid over [-3.5, 3.5], Normal prior mean -0.6 (weak B2, about 37 on the
  0 to 100 mastery scale), SD 0.9.
- Pillar abilities: each pillar's prior is the posterior of the *other* pillars (leave-one-pillar-out) widened
  by tau 0.55, so a pillar with three answers is pulled toward the learner's overall level and not
  driven by one lucky guess.
- Selection: pillars are round-robin balanced (only pillars with the fewest answers are eligible, so counts
  never differ by more than one and every pillar gets at least two answers); inside them the item with
  maximum 3PL Fisher information at that pillar's current estimate; randomesque exposure control (seeded
  draw among up to three items within 85 % of the best information).
- Stopping: at 28 answers, or from 16 answers on when every pillar has two answers and the overall standard
  error is at most 0.38 logits. Also stops if the bank is exhausted.
- Determinism and resume: state = seed + ordered (itemId, chosen option index). Every choice is a function of
  that, so the state is one string (`v1;seed;id:idx,...`). The screen keeps it in `rememberSaveable`
  (process death) and in the view model (leaving with "Später" and coming back).

## Bands (an estimate, not a certificate)

| Band | theta from | Meaning |
|---|---|---|
| B1 (hoch) | below -1.10 | noch unter B2 |
| B2.1 | -1.10 | unteres B2 |
| B2.2 | -0.45 | oberes B2 |
| C1.1 | 0.20 | Einstieg in C1 |
| C1.2 | 1.00 | gefestigtes C1 |

Cut points sit between the tier anchors (tier 1 at -1.15 is an easy B2 item, tier 2 at -0.25 is B2.2,
tier 3 at 0.60 is C1.1, tier 4 at 1.40 is C1.2). The result also reports the posterior probability of every
band; if the main band holds under 60 % the screen says "zwischen B2.2 und C1.1". The label is "Schätzung",
there is no GER or Goethe claim, and the app says a second run can differ.

Output to the existing consumers: `PlacementResult` keeps its three fields; `PlacedPillar` and
`PlacementResult` gained defaulted fields (theta, standard error, band, answers, `cat` summary), so
`DiagnosticController.applyPlacementResult` and the shot tests are unchanged. Mapping:
`masteryScore = thetaToMastery(theta)` clamped to 25..95, `confidenceSigma = 22 * SE` clamped to 5..20,
`targetDifficultyTier = selectDifficultyTier(mastery, sigma, 2)`, `calibrated` = every pillar has two answers.

## Item bank (c1_placement_bank.json v2, 176 items)

Built by `scripts/build_placement_cat_bank.py` from content already in the repo (deterministic, sha1 order):

| Origin | Items | Authorship | Difficulty |
|---|---|---|---|
| cloze | 64 | real sentences, Tatoeba / Wikipedia, per-item source and licence, only the gap is set | heuristic `b` (answer-word rarity from de_frequency_ranks + sentence length), a = 0.9 |
| grammar-bank | 63 | model-drafted ("KI-generiert, pending human German review") | authored tier 2..4 |
| year-probe | 16 | model-drafted MODALPARTIKELN probes | authored tier 2..4 |
| seed | 19 | the original placement items, model-authored | authored tier 2..4 |
| draft | 14 | VERB_ADVERB had no source anywhere; drafted for this bank | tier 1..4 |

Every model-drafted item carries `modelDrafted: true` and the screen shows "modellgeschätzt" on it; real
items show "Originaltext" and, in the explanation, their source. An item without the flag is treated as
model-drafted. The result screen states how many answered items were real and how many modellgeschätzt.
Two grammar topics that are not what their pillar title says (Zahlwörter and Kommaregeln, filed under
RHETORIK) were left out.

## What is and is not established

Established by `PlacementCatTest` (simulated learners that answer from the model at a known ability, 100 runs
per ability): average length 25 to 28 questions; RMSE of the ability estimate 0.38 to 0.59 logits; the
estimated band is within one band of the true one in 97 to 100 % of runs and exactly right in 47 to 94 %;
no repeats; pillars balanced; deterministic; resumable. Still sound with item difficulties perturbed by
0.4 logits; random guessing ends low (guessing is part of the model).

Not established: that the bank's difficulty values are right for real learners. They are priors (tier
defaults, and a text heuristic for cloze). No response data exist. The bands are therefore anchored to the
practice engine's tier scale, not to an external CEFR measurement. Distractors of the cloze items are
rule-generated, so an occasional item may accept two answers. German of model-drafted items is unreviewed.
What would calibrate it: log (itemId, correct, final theta) per finished placement and fit a Rasch/2PL
model once a few hundred runs exist; the per-item `b`/`a` override fields are where the fit goes.

Known limits: RHETORIK has no tier-4 item and MODALPARTIKELN none at tier 1, so those pillars are bounded
(the result shows "mind. C1.1" when a learner is above a pillar's hardest item). Lesen and Hören
placement (`c1_placement_lesen_proto.json`, `c1_placement_hoeren_proto.json`, `placement_hoeren/`) are not
wired anywhere in the app and are not part of this CAT: they are long passages and dictation with audio, a
different item type. The item model has no skill field yet; adding one is the extension point.

## UI

One question per screen, "Frage n" with no total, a bar for how precisely the level is pinned down,
the explanation after every answer, "Vorherige Frage" reopens earlier questions read-only (an answered
question is final once its explanation was shown), "Später" leaves; hardware Back steps back first.
Result: the band in large serif, its probability, a five-cell band strip shaded by posterior, eight pillar
rows with their own band, provenance line, "Nicht bewertet: Hören, Lesen, Schreiben, Sprechen". Violet
only. Tags kept: placement, placement_prompt, placement_option_N, placement_progress, placement_previous,
placement_later, placement_restart, placement_continue, placement_score (legacy results only).
New: placement_next, placement_number, placement_verdict, placement_explanation, placement_provenance,
placement_band, placement_band_note, placement_band_strip, placement_finishing.

## Verification status

No Android SDK here. The pure logic (`PlacementCat`, `PlacementEngine`, `PlacementBankLoader.parse`,
`C1Models`) was compiled with kotlinc 2.4.21 against a stub of the practice engine's IRT functions, and
`PlacementCatTest`, `PlacementEngineTest`, `PlacementOptionShuffleTest` and
`PlacementAssessmentBankIntegrityTest` pass there. The Compose screen, view model, Robolectric tests and the
shot test are unverified until CI. rc_walk.py does not touch placement.

# Scored Schreiben and Sprechen, 15 Dec 2026 (branch lane/scored-placement)

The 10 Dec four-skill note left Schreiben and Sprechen "nicht bewertet". This change scores them.

## What was built

- `PlacementSkill` gains SCHREIBEN and SPRECHEN. The CAT schedules them like Lesen/Hören: a per-skill
  minimum (`Config.minPerProductionSkill`, default 2; the Check-in config uses 1 so its 16-item budget
  still fits: 8 pillar + 2 Lesen + 2 Hören + 1 + 1), a skill slot every third answer while a skill is
  short, and the stop rule holds until each skill has its minimum or the bank cannot deliver more. A
  skill with no reachable items never blocks stopping and is reported as not measured.
- New items are guided PRODUCTION, scored deterministically by `PlacementProduction` (same pattern as
  the dictation scorer): the response must reach 0.75 of an acceptable answer's words in order (LCS,
  forgiving of case, punctuation, ß/ss, one letter in long words), at least half of the response's own
  words must belong to the match (keyword-stuffing guard), and every required target form (e.g. the
  nominalised word) must appear. The CAT sees one right/wrong answer with c = 0.03. No AI judgement,
  no key, works offline.
- Schreiben bank (`c1_placement_schreiben_proto.json`, 9 items): Umformung tasks: Nominalisierung,
  Konjunktiv I, Konjunktiv II (echte Form), Passiv and Passiversatz, Konnektoren (obwohl,
  verallgemeinerndes wer), register shift. Sprechen bank (`c1_placement_sprechen_proto.json`, 9 items):
  6 read-aloud sentences plus 3 short guided answers. PROVENANCE (15 Dec 2026, integrator requirement):
  no bundled third-party text — source-authentic wording is not needed for guided-production scoring,
  so every sentence, task and acceptable answer is ORIGINAL, written for this bank and quality-checked;
  licence labels are not permission to copy. Items are labelled "modellgeschätzt", which now covers the
  sentences too. Built by `scripts/build_placement_production_banks.py`.
- Mid-run microphone refusal cannot strand the placement: the Sprechen question offers "Ohne
  Sprechen-Bewertung fortfahren", which drops every UNANSWERED Sprechen item from the run (answers
  already given stay and count), the CAT finishes the other skills, and the result reports Sprechen as
  not measured. The same exclusion is passed to submitPlacement so the submitted result matches the
  run. The skip persists with the placement draft (view model) and in rememberSaveable, so both resume
  paths (Später and back; process death) keep it.
- Honest unavailability: Sprechen is gated everywhere (bank load in MainViewModel, question flow,
  recogniser) by ONE strict check, `isOnDeviceGermanRecognitionAvailable` (API 31+, on-device
  recognition only). The shared `GermanSpeechRecognizerController` uses the REGULAR service
  (`createSpeechRecognizer`), which can process audio off-device, so the placement gets its own
  `PlacementSpeakingRecognizer` (audio-app): `createOnDeviceSpeechRecognizer` plus
  EXTRA_PREFER_OFFLINE. Without strict on-device recognition Sprechen is honestly not measured, with
  NO fallback to the regular service; the "Aufnahme verlässt das Gerät nicht" promise is therefore
  true. The "Nicht bewertet" line is data-driven from `cat.skills`. A missing/corrupt bank file drops
  only its skill.
- UI: PlacementScreen asks Schreiben with a text field (same pattern as the dictation) and Sprechen
  with the existing on-device `GermanSpeechRecognizerController` (consent + mic permission as in the
  shadowing screens, recording never leaves the device). Feedback shows the scored evidence
  (share of the target answer, target form present).

## Difficulty priors

Schreiben/Sprechen ANTWORT: b from the task tier on the practice anchors (-1.15/-0.25/0.60/1.40),
a = 0.9, c = 0.03. VORLESEN: the Hören length heuristic without its tempo term,
b = -0.7 + 0.2 x (words - 9), clamped to [-1.0, 0.8], a = 0.8. All uncalibrated priors; the response
log records every answer for later fitting, as before.

## Verification (this lane)

kotlinc 2.4.21, JVM harness against the real shipped assets and the real parsers (the practice
engine's IRT functions stubbed with their exact bodies, as for the 8 Dec verification). 445 checks,
0 failures, plus the real JVM unit suites (PlacementProductionTest 17 tests, PlacementFourSkillTest
17 tests, both OK): banks load with provenance and unique ids; every acceptable answer passes its own scoring
key; the scorer accepts variants/case/ß-ss/one-letter slips and rejects empty, partial, scrambled,
keyword-stuffed and target-form-dodging answers; simulated learners at theta -1.5..1.5 (32 runs):
every run 16..28 items, no repeats, all five skills measured >= 2, resume replays the exact next
item, per-skill estimates recover ability (theta(-1.5) ~ -1.5 vs theta(1.5) ~ 1.1..1.2 per skill),
overall bias -0.24, RMSE 0.43; Check-in fits production into 12..16; a three-skill bank and a
no-recogniser bank run to completion with Schreiben/Sprechen honestly at answered = 0.
Compose/CI and the emulator walk remain with the integrator lane (no Android SDK here).

## What is not established

Production scoring is right/wrong against written acceptable answers: it measures controlled
production of the target structure, not free writing or free speaking, and the bands stay an
estimate on the practice scale. ASR errors on read-aloud pass/fail are uncalibrated (0.75 share is a
prior). A mic-permission denial mid-run leaves the Sprechen question unanswerable until granted;
"Später" always exits. AI-rubric scoring of free writing (user's own Gemini key) is a possible later
extension, deliberately not this candidate.
