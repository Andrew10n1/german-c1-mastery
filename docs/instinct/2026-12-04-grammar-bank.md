# Grammar bank loader (2026-12-04, Instinct)

c1_grammar_bank.json (lane G batch 001: 6 topics, 60 items) is served by the new GrammarBankLoader as C1QuizItem, merged into C1CurriculumRepository.mergedQuiz after the precision tasks. No new renderer.
Item rules: 4 distinct options, correctIndex in range, non-blank prompt and explanation; bad items are skipped, duplicate ids keep the first.
Topic fields explanationDe and examplesDe are in the file but not yet shown anywhere (no topic-card UI yet).
Archetype comes from the pillar (SATZGEFUEGE word order, KONJUNKTIV mood, NOMEN_VERB case, ADJEKTIV_NOMEN participle, else register) unless the topic has an `archetype` field.
Status: UNCOMPILED locally. CI is the proof. Test: GrammarBankLoaderTest.
