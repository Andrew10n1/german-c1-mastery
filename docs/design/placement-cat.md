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
| grammar-bank | 54 | model-drafted ("KI-generiert, pending human German review") | authored tier 2..4 |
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
