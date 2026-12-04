# Integration plan s1, 2026-12-04 (Instinct)

Branch integ/s1, built off main 6fa42e5c. Rollback tag: rollback-pre-s1 (= 6fa42e5c). Not merged to main. UNVERIFIED on device.

Order and result of applying each lane (source diff only, build paths excluded):
1. fix/audio-app-lint 96277b2e: clean
2. feat/teaching-fixes 5d1994f0: clean
3. feat/fsrs-scheduler fcdb5a31: clean
4. feat/vocab-block a65be618: 1 conflict (DiagnosticController call args), both kept
5. feat/narrow-reading b1c2b176: 2 conflicts in StintSequenceOptimizer (params kept; series continuation wins over the coverage-band pick)
6. feat/lowtime-onboarding a59b8445: clean
7. feat/skill-mastery 585090e2: clean
8. feat/comeback-mode 6ca5dfd3 (includes the step 4 fresh-install fix): clean
9. feat/exam-mocks 9e3b3e81: clean
10. feat/placement-matching a5c8cd4f: clean
11. feat/speaking-dose e4ab8b2b: 1 conflict (PlannerInput params), all kept
12. feat/production-share 7eb7029b: clean
13. feat/varied-examples 9a25eeb3: 1 conflict (FlashcardEngine functions), both kept, one brace restored
14. feat/milestone-engine 8c786e6b: clean

Excluded: feat/reminder-policy 512f7d59 and feat/session-variety b7b967dd. Both sit on the r77 line (87 and 91 commits ahead of main: Lane L buttons, first-run setup, fonts, Heute redesign). Merging them means merging r77, which is a separate decision.

Build artifacts: teaching-fixes, fsrs-scheduler and audio-app-lint branches carry committed */build/ files. They were left out here.

Known overlaps to unify later: the recall-floor ordering exists in fsrs-scheduler and in comeback ComebackPolicy (same formula, duplicated); FlashcardScreen is edited by comeback and still has to read FlashcardEngine.productionIds (production-share is engine only).

Visible UI: comeback catch-up block on the flashcard overview (flashcards_catchup, flashcards_catchup_start). Everything else is engine, content or docs only. Screenshots of the catch-up block are still owed.

Engine only: teaching-fixes, fsrs, vocab-block, narrow-reading (plus a reading series asset), lowtime, skill-mastery, comeback steps 1-3, exam-mocks (Lesen Teil 1 from the bank), placement, speaking-dose, production-share, varied-examples (plus a content asset), milestone-engine.
