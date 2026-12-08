# Hören üben: structural audit and 40-question spot-check (8 Dec 2026)

Data: `app/src/main/assets/c1_hoeren_practice_pool.json` (39 passages, 364 questions, all `modelDrafted: true`, labelled
"modellgeschätzt") plus the passage transcripts in `app/src/main/assets/c1_hoeren_passages_wikipedia.json` (`transcriptDe`, joined by
passage id). Audio is Spoken-Wikipedia audio; the passage metadata says `audioChecked: "script only, not by ear"`.

Who checked: the model (Claude), reading each sampled question against its transcript. This is another model pass, not a human
review, and does not change the "modellgeschätzt" label. No audio was listened to; the audio was not available to me, so
audio/transcript alignment is unverified (ASR match scores in the data range 0.70 to 0.87).

## 1. Script: `scripts/audit_hoeren_questions.py`

Run: `python3 scripts/audit_hoeren_questions.py [--sample 40] [--seed 7] [--sample-out FILE]`. Exit code 1 on structural errors.

Result on the shipped file: 0 errors, 0 warnings.

| Check | Result |
| --- | --- |
| answer key in options, 3 options each (all 364 have exactly 3), distinct, non-empty | pass |
| empty question/evidence/type/id, duplicate ids, `modelDrafted` label | pass |
| `total_items` equals actual count (364) | pass |
| every passage has a transcript | pass (39 of 39) |
| evidence quote found verbatim in the transcript | 364 of 364 |
| duplicate question text | only the shared main-idea stem "Worum geht es in der Aufnahme im Kern?" (by design, skipped); no duplicate within a passage |
| answer position | a 121 (33.2%), b 122 (33.5%), c 121 (33.2%): no position bias |
| correct option strictly the longest | 175 of 364 = 48.1%, under the 50% threshold. By type: detail 43%, wortschatz 34%, jnn 52%, haltung 56%, schluss 57%, hauptaussage 71% (27 of 38) |

Two findings the thresholds do not catch:

1. **True/false/not-in-text questions (65): "Ja, das sagt der Text" is correct only 5 times** (b "Nein" 34, c "nicht im Text" 26). A learner who
   learns this never picks a. Suggest rebalancing by adding a few true statements (content edit, not done).
2. **Main-idea questions (hauptaussage) have the correct option longest in 71% of cases** (27 of 38). Above the 50% line for that
   type; the pool-wide figure hides it.

Caveat: "evidence verbatim in transcript" proves the quote exists, not that it supports the answer. For the "not in text" statements the
evidence is only a nearby sentence (see below).

## 2. Spot-check of 40 questions (random.Random(7).sample over the flat list, reproducible with the script)

Method: each question read against the full transcript. Result: **no wrong answer index, no unanswerable item among the 40.**
No content was edited. Notes below are about quality, not correctness.

**Weak or arguable (4 of 40):**

| Question id | Issue |
| --- | --- |
| `Pressefreiheit_p016-n03` (wortschatz, "Zeugnisverweigerungsrecht ... nach dem Zusammenhang im Text") | The text only says the press has "ein eigenes Zeugnisverweigerungsrecht ... für Journalisten"; it never explains the word. The correct answer c (may refuse to testify, e.g. about informants) is world knowledge, though true. Not answerable from the transcript alone as the stem claims. Reword the stem or drop. |
| `Mathäser_p035-n04` (wortschatz, "Pächterehepaar") | Same pattern: the transcript uses the word without defining it. Correct answer a is right, but it is a vocabulary question, not text comprehension. Label is arguably "wortschatz" so acceptable; mention only. |
| `Hauptzollamt_(München)_p078-n06`, `Aspisviper_p030-n07` (jnn "nicht im Text") | Answer c is correct (Denkmalschutz and a 20-year lifespan are not in the text). The `evidence` field shows an unrelated sentence ("Zum Wetterschutz ist der Beton mit Kupfer verkleidet", "Die Aspisviper ist überwiegend tagaktiv"), which would confuse a reviewer or an in-app "show evidence" view. Evidence for "not in text" items should say so. |

**Borderline wording (2):**

- `Der_Hörverlag_p008-n06`: "Der Hörverlag brachte 1993 sein erstes Hörbuch mit Prominenten heraus." Correct c (not in text), but the text mentions 1993 as the registration date, so the item leans on a subtle mismatch; defensible.
- `Ammersee_p057-q01` (7 years): the same passage also names 5 years (motorboats) and 3 years (waiting list) as distractors; correct and checkable, a bit of a listening-memory trap, not an error.

**Label check:** `kept`/`revised`/`new` and types matched the content in all 40 (the `schluss` type items, e.g. `Apollo_1_p104-n04`,
`FidoNet_p000-n03`, are really detail-with-reason questions answered directly by the text, not inference; harmless).

**Passed without remark (34):** all `detail` questions (Frisbee q02/q06, Ensikat q03/n02, Pressefreiheit p060 q02/q03/q04/q08/q10,
p137 q03/q05/q07, p117 n01/q04/q05, p016 q06/n02/n04, Chruschtschowka q04, Ammersee q04/n05, Apollo q04/n05, Hörverlag q02/n05,
CVJM q04, Mathäser n05, Enthusiasmus q06), the `haltung` items (Aquarell n07, Enthusiasmus n03) and the `jnn` items
Aquarell n06 and Genre-Theorie n06. Each has exactly one defensible option and the answer is in the transcript. Distractors are
generally plausible but weak in a few places (e.g. CVJM q04 "Gemischte Schulen").

## 3. Changes made

None. No answer index was objectively wrong in the sample, so no content item was edited. Only files added:
`scripts/audit_hoeren_questions.py` and this note.

## 4. Not verified

- Audio itself (alignment of the cut audio to the transcript; only ASR scores and a script check exist in the data).
- The other 324 questions were checked structurally only, not read.
- Whether the app's UI shows `evidence` to the learner (not traced).
- German style review by a human C1 reader.
