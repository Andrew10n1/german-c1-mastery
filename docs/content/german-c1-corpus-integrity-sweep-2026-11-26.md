# German C1 corpus integrity sweep, 26 November 2026

## Scope and method

A source-level structural sweep was run against `app/src/main/assets/c1_repo_bundle.json` at the PR branch head after the content repairs. The JSON was parsed and checked for unit identifiers, required fields, duplicate identifiers and text, lesson-deck structure, micro-check shape, listening source metadata, vocabulary examples and assessment-part counts. This was not a linguistic proofread, a live publisher audit or a device-render review.

## Structural results

| Asset | Result |
|---|---:|
| German C1 curriculum units | 46, 46 unique IDs and titles |
| Required fields per curriculum unit | All 46 contain the expected reading, listening, grammar, expressions, questions, answer key, explanations and productive tasks |
| Reading passages | 46 distinct texts, 610–857 words in this bundle |
| Visual lesson decks | 46, one per curriculum unit |
| Visual teaching structure | Each deck has 3 ordered teaching steps, 6 context transformations, a prompted micro-check with an in-range answer index, a clause puzzle whose target uses the same tiles, and a before/diagnosis/after transformation |
| Lesson listening episodes | 46, each with a source label, task, reviewed-transcript status and direct HTTPS audio URL |
| Listening difficulty metadata | 38 core C1 episodes and 8 explicitly marked optional B1+ warm-ups |
| Active vocabulary | 42 unique expressions; all 42 have a natural-example field |
| Assessment bank | 12 tasks, each with 6 parts |

The listening status above reflects the bundle's `reviewed_transcript` metadata. It does not certify that every task, answer explanation or transcript interpretation is linguistically error-free.

## Repairs made during this sweep

- Added the missing publisher/source labels for `c1x-data-evidence`, `c1x-explain-passive`, `c1x-explain-participles` and `c1x-mediate-health`.
- Rewrote the controlled task in `s0-diagnose`: the previous instruction claimed three subordinate-clause word-order errors while the visible example demonstrated only one. The task and model now refer to the actual demonstrated error and preserve source attribution in indirect speech.
- Corrected obvious orthographic errors in the `s0-diagnose` listening title, task, key terms and quiz text (including `Großteil`, `Rückgabe`, `Entschädigung` and `Siedlern`).
- Corrected repeated malformed `Fokusrzeit(en)` spellings in `s2-psy-attention`.
- Rewrote the `s2-psy-attention` visual micro-check field from `question` to `prompt`, matching the Android loader. Before this correction the visible question could be blank even though options and the answer existed.
- Reworked unsupported or awkward attention-lesson claims and examples, including an unsubstantiated numeric recovery claim, absolute language about focus periods and an overclaim that focus periods were already proven to improve everyone's concentration.

Regression checks were added for the micro-check prompt, three-step/six-context visual structure, surgery transformation fields and source/difficulty metadata for all 46 listening entries.

## Provenance and quality limitations

The bundle's own provenance fields describe the 46 reading texts as AI-generated original material. Thirty-six are marked as original AI-generated text that is not externally certified; ten are marked as AI-generated original text based on facts from an SWR programme and not externally certified. These are not publisher-authored articles. A source label on a paired podcast does not make the reading text publisher-authored.

The systematic audit register remains **46 pending units** across seven dimensions: provenance, CEFR alignment, task-answer integrity, linguistic accuracy, skill coverage, progression and cultural authenticity. Every unit's seven dimensions remain `unverified`. The automated sweep confirms structural completeness and identifies obvious defects; it cannot establish idiomatic naturalness, factual interpretation, C1 difficulty, answer-key correctness, redundancy or pedagogical value.

The 110 AI evaluation cases also remain `unreviewed`. The prompt and rubric updates in this PR are not evidence of evaluator accuracy. Independent German C1 teacher review, blind model evaluation and calibration against human ratings are still required.

## Release status

**Structural integrity: passed for the checks listed above. Editorial quality: not signed off.** Do not describe the 46 units or AI evaluation set as fully audited or validated until named reviewers attach evidence to each required dimension and case.
