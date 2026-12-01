# Phase 2: consolidate reading-time estimation (1 Dec 2026)

## Problem
`ExploreResourceHelpers.kt` and `ArticleReader.kt` independently implemented the same 200-words-per-minute estimate: split on whitespace, count nonblank tokens, round up, and enforce a one-minute minimum. Keeping two copies allows the display rule to drift.

## Implemented
- Moved the shared rule to `ReadingTimeEstimator.kt` as `estimateReadingTimeMinutes`, making the unit explicit in the name.
- Explore and the native article reader now use the same helper.
- Reuses a top-level whitespace regex instead of compiling it on every estimate call.
- Preserved the original calculation exactly: nonblank whitespace-delimited tokens, 200 words/minute, ceiling, and minimum one minute.
- Added boundary regression coverage for empty/whitespace text and 199, 200, 201, 400, and 401 words.

## Source verification
- Source-level assertions passed **8/8** against the committed helper, both callers, and regression test structure.
- Kotlin unit tests, Android compile, lint, device tests, and visual inspection were not run. The available environment has GitHub source/API access but no local Android checkout/toolchain; the tests are added but not executed.

## Scope
Behavior-preserving internal UI utility cleanup only. No learner-facing content, visual redesign, database schema/migrations, public contracts, or learning-engine scoring/behavior changed. The wider Phase 2 audit remains incomplete; PR #15 stays draft.
