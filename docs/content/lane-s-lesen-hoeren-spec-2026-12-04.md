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

## Domain keys (field "domain", exactly one of these)
ACADEMIC_RESEARCH, BUSINESS_CORPORATE, CULTURE_ARTS, ENVIRONMENT_URBAN, LEGAL_ADMINISTRATIVE, POLITICS_SOCIETY, PSYCHOLOGY_SOCIETY, SCIENCE_TECHNOLOGY.

## ZUORDNUNG (Lesen Teil 4 style) exact fields
One task, several short texts in passageDe, a pool of the matching labels or statements, one question per item to match.

```json
{
  "id": "lesen_t4_zuord_01",
  "skill": "LESEN",
  "teil": 4,
  "format": "ZUORDNUNG",
  "domain": "CULTURE_ARTS",
  "titleDe": "Vier Stimmen zur Theaterreform",
  "instructionDe": "Lesen Sie die Texte A bis D. Welche Aussage passt zu welchem Text? Eine Aussage bleibt übrig.",
  "passageDe": "Text A: ... Text B: ... Text C: ... Text D: ...",
  "pool": ["Aussage 1", "Aussage 2", "Aussage 3", "Aussage 4", "Aussage 5"],
  "questions": [
    {"id": "lesen_t4_zuord_01_q1", "stemDe": "Text A", "correctIndex": 2, "explanationDe": "Warum Aussage 3 zu Text A passt und die nächstähnliche nicht."},
    {"id": "lesen_t4_zuord_01_q2", "stemDe": "Text B", "correctIndex": 0, "explanationDe": "..."},
    {"id": "lesen_t4_zuord_01_q3", "stemDe": "Text C", "correctIndex": 4, "explanationDe": "..."},
    {"id": "lesen_t4_zuord_01_q4", "stemDe": "Text D", "correctIndex": 1, "explanationDe": "..."}
  ]
}
```
Rules: pool has more entries than questions; every correctIndex is different; questions have no options field. The app shuffles the pool on load, so write correctIndex against the order you write.

## Parts the loader supports today
- LESEN: teil 2 (SATZERGAENZUNG), teil 3 (MC), teil 4 (ZUORDNUNG). Teil 1 is the separate Lückentext bank (c1_lesen_lueckentext_bank.json).
- HOEREN: teil 1 (RICHTIG_FALSCH), teil 2 (MC). Both use self-written transcripts, no audio files.
- Not supported yet: Hören Zuordnung or longer multi-speaker discussions with several questions per speaker (could be MC with a longer transcript, up to 900 characters), Lesen with tables or images, any open-answer task.
