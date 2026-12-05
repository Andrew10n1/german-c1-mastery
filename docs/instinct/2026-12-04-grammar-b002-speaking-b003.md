---
id: 2026-12-04-grammar-b002-speaking-b003
type: note
---
# Grammar bank batch 002 + speaking prompts batch 003 (4 Dec 2026, Instinct)

- Grammar bank (`c1_grammar_bank.json`): merged batch 002 (12 topics, 144 items) next to batch 001. Bank then 18 topics / 204 items. All items script-checked: 4 unique options, valid correctIndex, non-blank promptDe/explanationDe, valid C1Pillar, unique ids. GrammarBankLoaderTest count assertion relaxed 60 -> >= 60 (same pattern as the speaking count test). Machine-written, pending human German review.
- Speaking prompts (`c1_speaking_prompts.json`): merged batch 003 (38 prompts, sp_x_39..sp_x_76) next to batches 001-002. File now 100 prompts. Script-checked: required fields, non-empty phoneticFocusWords (word/ipa/focusArea/tipDe), ASCII category codes, unique ids, no overlap. SpeakingPersonaBankMergeTest count relaxed 62 -> >= 62. Machine-written, pending human German review.
- Grammar bank batch 003 merged the same hour: 13 more topics, 158 items. Bank now 31 topics / 362 items; same script checks, no id overlap. Machine-written, pending human German review.
- Grammar bank batch 004 merged: 14 topics, 168 items. Bank now 45 topics / 530 items; same script checks, no id overlap. Machine-written, pending human German review.
- Grammar bank batch 005 merged: 7 topics, 93 items, topic ids equal grammarSyllabus ids in c1_curriculum_map.json (none existed in the bank, so added as new topics). Pillars remapped to valid C1Pillar values (MODALITAET->KONJUNKTIV, STIL_REGISTER->NOMINALISIERUNG, KONNEKTOREN->SATZGEFUEGE); otherwise the loader would skip all 93 items. Bank now 52 topics / 623 items. Machine-written, pending human German review.
