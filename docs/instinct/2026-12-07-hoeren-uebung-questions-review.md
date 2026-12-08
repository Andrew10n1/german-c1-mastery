# Hören üben: review of the 156 model-drafted questions (7 Dec 2026)

Scope: the 31 Spoken-Wikipedia passages of `c1_hoeren_practice_pool.json` with their 156 multiple-choice
questions. Owner decision of 7 Dec 2026: the questions may be used if every one of them keeps the label
"modellgeschätzt" and the note that they are not human-reviewed. The audio stays real Spoken-Wikipedia audio
with the real transcript. Exams are hidden (`ExamFeature.enabled = false`), so these are practice questions,
not Goethe/telc claims, and the screen says so.

Machine-readable verdict per question: `docs/instinct/2026-12-07-hoeren-uebung-questions-verdicts.json`
(id, passage, original number, verdict keep/revise/drop/new, failed criteria, note, old question text, final id, type).

## Who reviewed

The review was done by the model that also drafted the replacements. It is a structured self-review against
the transcript, not a human review, and it does not make the questions "human-checked". The label stays.
A person who reads German at C1 level should still skim the pool; the in-app "Frage melden" button is there for that.

## Criteria

| | Criterion |
|---|---|
| a | answerable from the transcript only |
| b | exactly one defensible correct option |
| c | distractors plausible but wrong (no length cue, no absurd option) |
| d | C1 wording of question and options |
| e | no claim that the text does not make |
| f | correct German |
| g | no redundancy (added: two questions asking the same thing) |

## Result for the 156 originals

| Verdict | Count | Meaning |
|---|---|---|
| keep | 61 | passed a to g unchanged |
| revise | 92 | same fact, rewritten stem or options |
| drop | 3 | not fixable, reason in the verdict file |
| new | 211 | written in this pass (206 first round, 5 Haltung questions added later) |

Failures by criterion (an item can fail several): c 89, a 3, d 3, b 2, e 2, f 2, g 1.

The dominant defect was criterion c, a test-wiseness problem rather than a content problem:

- The correct option was the longest in 113 of 156 originals, so "pick the longest" scored about 72 %.
- The answer letters were skewed.
- Many distractors were absurd (for example "Papiermangel", "Pflicht zur Zensur", an unrelated court) and could be
  ruled out without listening.

Fixes: distractors rewritten to the same register, length and specificity as the correct option, letters
rebalanced to 121 / 122 / 121 (a / b / c), correct options shortened where they gave themselves away. A last
pass reworded options of 81 items (mostly new and revised ones) to remove the remaining length cue; the two
"keep" originals it touched were reclassified as "revise". The cue ceiling (correct option clearly longest) is
now 1 item of 299 multiple-choice questions.

The three drops:

- `Pressefreiheit_p016-q07`: the stem refers to question 6 and cannot be answered on its own; its content now lives in a new Haltung question.
- `Pressefreiheit_p137-q02`: asks the same fact as question 1.
- `Mathäser_p035-q02`: a number picked from a dense list of more than 15 figures, and the audio/text match of that passage is only 0.75, so the listener cannot reliably catch it.

## New content

- 8 short passages (`Billardkugel_c000`, `Billardkugel_c006`, `Flugangst_c020`, `Frisbee_c001`, `Osterhase_c023`,
  `Osterhase_c033`, `Enthusiasmus_c018`, `Enthusiasmus_c021`), each 2 to 3 consecutive sentence clips from the
  trial transcripts already in the repo, joined losslessly with `ffmpeg -f concat -c copy`. No new source,
  same licences (text CC BY-SA 4.0, audio CC BY-SA 3.0), 8 new mp3 files in `assets/hoeren_passages/pas/`.
- 211 new questions, every question type covered.
- All evidence strings are verbatim transcript segments (checked by script and by `HoerenPracticeIntegrityTest`).

Final pool: 39 passages, 364 questions.

| Type | Count |
|---|---|
| Hauptaussage | 38 |
| Detail | 189 |
| Wortschatz im Kontext | 35 |
| Haltung/Sprecherabsicht | 16 |
| Schlussfolgerung | 21 |
| Ja / Nein / nicht im Text | 65 |

Ja/Nein/nicht-im-Text questions use one fixed option triple (a Ja, b Nein, c nicht im Text).

## Audio caveat that stays

The recordings were made on an older revision of each Wikipedia article. The audio/text match is 0.70 to 0.88
(speech recognition, not a person). Passages 0 to 8 of the old trial list are "script only, not by ear":
questions about numbers, names and dates there can differ from what is spoken. After an answer the screen shows
the transcript passage as evidence ("Beleg im Text"), so a mismatch is visible. For a "nicht im Text" answer it says
"Dazu sagt der Text nichts. Nächstliegende Stelle: …".

## What changed in the app

- Every question shows a "modellgeschätzt" chip and a type chip; the listening step shows "Fragen modellgeschätzt, Audio echt"; the result screen repeats the note.
- No "awaiting approval" gate existed in code (only this note in `2026-12-07-claude-code-checklist.md`, now updated), so there was nothing to remove.
- "Frage melden" on every question opens the existing `AiContentReportDialog` (stored on the device, share sheet, no backend), pre-filled with the question id and passage.
- `HoerenPracticeItem` gained `id`, `type`, `modelDrafted`, `revision`; `HoerenPracticeSet.rightCount` is the scoring.
- Existing test tags are unchanged. `tools/emulator/rc_walk.py` has no Hören-üben references, so smoke is not affected.

## Tests and checks

- `scripts/validate_hoeren_pool.py` (offline): schema, ids, distinct options, evidence verbatim, flags, labels, letter balance, length cue ceiling, verdict file matches the pool.
- `HoerenPracticeIntegrityTest` (Robolectric, real assets), `HoerenPracticeScoringTest`, `HoerenUebungLabelTest` (label, evidence, report button, score), `HoerenUebungPreviewShotTest` (PNG only, `BEAT_SCREENSHOTS`).
- `HoerenPassageLoaderTest` (31 to 39 passages) and `HoerenPracticeLoaderTest` (31/156 to 39/364; default label "Instinct" to "modellgeschätzt") were updated in the same commit because the data and the label changed on purpose.

## Not verified

- Nothing here was compiled or run: no Android SDK in the authoring environment. The Kotlin and the tests are unverified until CI.
- German correctness and pedagogical quality are checked by the model only. Structural checks cannot find a distractor that is accidentally defensible.
- No emulator run on an exact commit (owner rule 4): this is not "done" until RC smoke and a look at the screen pass.
