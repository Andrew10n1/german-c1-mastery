# Lane S spec: Lesen and Hören task banks (4 Dec 2026, Instinct)

Two files, same shape: c1_lesen_teile_bank.json and c1_hoeren_clips_bank.json. Look at the seed tasks in them first.

File header: format, noticeDe (must contain "kein Original-Prüfungsmaterial"), reviewStatus (must contain "review pending"), tasks[].

Task fields: id (unique, also across both files), skill (LESEN or HOEREN), teil (int), format, domain (a reading domain key such as BUSINESS_CORPORATE), titleDe, instructionDe, questions[], plus
- LESEN: passageDe (150 to 400 words, fictional, C1 register).
- HOEREN: transcriptDe (150 to 900 characters, spoken style, fictional, no real people or firms). The app speaks it with the KI-Stimme; no audio files.

Formats
- MC: each question has options (3 or 4, distinct), correctIndex, stemDe, explanationDe.
- RICHTIG_FALSCH (Hören): options exactly ["richtig","falsch"].
- SATZERGAENZUNG (Lesen Teil 2): passageDe contains the markers [1], [2], ... one per question; the task has a pool of sentences, at least one more than the questions; each question's correctIndex points into the pool; no pool sentence is used twice. Questions have no options of their own.
- ZUORDNUNG: pool of texts, one question per item, pool larger than the question count.

Every question needs an explanationDe (more than 20 characters) saying why the right answer is right and the main distractor wrong.

Rules
- Answers must be checkable from the text alone. No outside knowledge.
- Vary the correct index; do not put the answer first in every question.
- No real persons, companies or products. Du-form is not needed; exam texts are neutral.
- Existing ids never change once shipped.
- Delivery: one JSON file per batch, valid JSON, UTF-8. Integrators merge it into the bank; ExamTaskBankIntegrityTest and ExamTaskBankLoaderTest must stay green.
