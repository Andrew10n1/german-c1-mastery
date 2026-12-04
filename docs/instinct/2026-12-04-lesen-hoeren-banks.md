# Lesen Teile 2-4 and Hören clip banks (4 Dec 2026, Instinct)
New loader ExamTaskBankLoader (data-app) for c1_lesen_teile_bank.json and c1_hoeren_clips_bank.json. Seed content: 2 Lesen tasks (MC, Satzergänzung), 2 Hören tasks (richtig/falsch, MC), self-written, machine-reviewed only. Not wired to any screen. Format spec for lane S: docs/content/lane-s-lesen-hoeren-spec-2026-12-04.md. data-app compiles locally; tests UNCOMPILED until CI.
- Batches merged 4 Dec 2026: Lesen batch 001 (9 tasks) and Hören batch 001 (10 tasks) from lane S. Options and pools shuffle on load (richtig/falsch keeps order). ZUORDNUNG now rejects reused pool entries. Spec lists domain keys, ZUORDNUNG example and supported parts. UNCOMPILED tests until CI.
- Prüfungstraining screen (4 Dec 2026): ExamTrainingScreen lists the Lesen and Hören tasks, plays Hören transcripts with the KI-Stimme, scores with ExamTaskScoring and explains each answer. Route ROUTE_EXAM_TRAINING, opened from Fortschritt > Werkzeuge > "Prüfungstraining" (new visible row). Nothing is saved. Gemini TTS needs network and is not testable in CI. App code UNCOMPILED until CI. Lesen batch 002 (6 tasks) and Hören batch 001 v2 (pre-shuffled options, same ids) merged; three thin explanations in lesen_t3_mc_12 were rewritten from its passage.
- Lesen batch 003 (5 ZUORDNUNG, first real ones) and Hören batch 002 (8 tasks) merged 4 Dec 2026: 22 Lesen and 20 Hören tasks. Script-checked against all loader rules before merge.
- Hören batches 001 and 002 v3 (expanded richtig/falsch explanations) replaced the earlier versions by id, 4 Dec 2026.
- Hören batches 001 and 002 v4 (MC explanations expanded) replaced v3 by id.
- Two seed Lesen tasks (lesen_t3_mc_01, lesen_t2_satz_01) rewritten to 150+ words, same ids and answers.
- Lesen batches 001 and 002 v2 (expanded explanations) replaced earlier versions by id. Zuordnung 003 and my two seeds unchanged.
- Lesen batch 003 v2 (one explanation fixed) replaced v1 by id.
- Hören batch 003 (8 tasks) merged; 28 Hören tasks.
- ExamTrainingShotTest: scroll with a running clock (frozen clock deadlocks performScrollTo, OOM in run 47298706204). UNCOMPILED.
- Fortschritt > Werkzeuge Prüfungstraining entry: wiring test (FortschrittExamTrainingEntryTest) and hub render test added. UNCOMPILED.
- Lesen batch 004 (5 tasks) merged; 27 Lesen tasks.
- Hören batch 004 (7 tasks) merged; 35 Hören tasks.
- Lesen 005-007 and Hören 005-006 merged (40 Lesen, 44 Hören tasks). Fortschritt Werkzeuge now icon tiles (ToolTileGrid, Material Icons Apache 2.0). UNCOMPILED for app module.
- Lesen batch 008 merged (43 Lesen tasks).
