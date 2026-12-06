# Track C: unified flashcard review write (6 Dec 2026)

- New FlashcardReviewRepository (domain-vocabulary/FlashcardStore.kt): one
  recordReview() call writes the Leitner state and mirrors the grade into the shared
  SRS/FSRS path. Both models stay readable during the migration; nothing moved or deleted.
- FlashcardSession.finish() now goes through the repository instead of two separate writes.
- Tests: worker contract tests (FlashcardReviewRepositoryTest) + Instinct migration,
  restart, date-boundary and corrupted-entry tests (FlashcardReviewMigrationTest).
- Base: f7bf20fe. UNCOMPILED locally; gated by CI on this branch.
