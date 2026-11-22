# Legacy content: semantic repair and shortcut regressions

This pass reviews the existing banks after the new 36-unit reading expansion. It does not certify CEFR level or replace learner testing.

## Included

- 60 personalized questions, 30 general-domain questions, 23 questions across three scenario packs, 36 questions across six older readings, and 20 standalone grammar probes accompanying live media missions.
- The six older readings now contain 615-657 words. The 36 unit readings remain at 610-857 words and 126 questions.
- Answer positions are balanced within each combined bank. All four character-length ranks are checked, not merely the longest answer. Exact current counts are in `legacy-semantic-audit-metrics.json`.
- The unit bank's previously repeating 0/1/2/3 key sequence is replaced by a deterministic shuffled balanced pool. The primary question mirror and every passage question retain the same correct meaning.

## Meaning and provenance

- Replaced the purported immigration decision and the related legal-language scenario. They are now explicitly fictional administrative-document exercises, without fabricated statutes, travel permissions, retroactive status rules, or a universal objection deadline.
- Removed invented attribution of technical study results to a real university and unspecified journals. Technical numbers are identified as synthetic example data, not evidence from a publication.
- Corrected the categorical claim that n=3 makes significance testing impossible, the unsupported sample-size recommendation, and the suggestion that more historical datasets alone establish validity.
- Removed automatic manufacturer-liability claims, automatic criminal-liability claims, guaranteed exam scores and several promises of predictable social outcomes.
- Separated medical recommendations from definitive or exhaustive treatment decisions. The fictional consultation is not personal care advice.
- Corrected unsupported motive attribution in literary interpretation and scoped workplace conventions to the fictional team.
- Replaced unmeasured technical diagnoses and arbitrary live-calibration instructions with a distinction between observations, hypotheses, testing and the applicable approval process.
- Rolling-media routing metadata is preserved. The stored grammar questions are expressly not tests of the current podcast episode. Their derived probes are marked AI-generated and GRAMMAR.
- Derived scenario probes now include the case setup as well as the spoken turns. They are marked AI-generated and READING, rather than being mistaken for listening evidence or grammar evidence.

## Validation

`LegacyContentEditorialIntegrityTest` checks answer positions, every answer-length rank, option length spread, unique choices, reading lengths and provenance, retained policy retrieval roles, full source context in derived case questions, and separation of grammar probes from live-listening evidence. The existing unit-bank test checks passage/question parity and repository loading. JSON and context-cap checks also run during editing.

These regressions prevent specific shortcuts and provenance mistakes. They cannot establish that a distractor is plausible, that every interpretation is unique, that a text is C1, or that an engineering/medical/legal example is suitable for real-world use. Those remain editorial and domain-review responsibilities. UI rendering is verified separately by the application's screenshot workflow.
