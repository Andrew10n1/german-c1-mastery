# Exam mocks step 1 (4 Dec 2026, Instinct)

Branch feat/exam-mocks, off main 6fa42e5c.

- Lesen Teil 1 Lückentext now comes from c1_lesen_lueckentext_bank.json (32 items, previously used only by its integrity test). It is the first Lesen task of the mock: 6 items, day-rotated window, duplicates dropped. The existing screen renders it as multiple choice, no UI change.
- Pass mark: 60 percent per module (docs/qa/c1-official-requirements-gap-2026-12-03.md). ExamReadinessReport gets modulePassed and passedAllModules (defaults keep old callers working); the screen does not show them yet.
- Not done: Hören exam-format bank (needs external authentic audio and a new audio control in the screen), telc Sprachbausteine as a distinct part, a Teil structure for Lesen Teile 2-4.
- Content is machine-reviewed authored simulation content, not original exam material; the report disclaimer stays.
