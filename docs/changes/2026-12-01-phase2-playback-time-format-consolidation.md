# Phase 2: consolidate playback-time formatting (1 Dec 2026)

## Evidence

- `PodcastTranscriptPlayer.kt`, `VideoLearningPlayer.kt`, and `ListeningSupport.kt` each implemented the same millisecond-to-`M:SS` conversion.
- The three implementations all clamp negative input to zero, use a US locale for numeric formatting, and do not switch to an hour display after 60 minutes.

## Cleanup

- Added `formatPlaybackTimeMs` as a single internal UI utility.
- Replaced the three local formatters and their call sites with the shared helper.
- Updated the existing regression test to cover the shared formatter, including negative values and durations beyond one hour.

## Validation

- Source-level assertions verified the formatter body, removal of local duplicates, and replacement of all call sites in the three components.
- The Kotlin regression test was updated but **not run**. Android compilation, lint, and device checks were not run because this environment has no local checkout or Android toolchain.

## Limits

This is a behavior-preserving utility consolidation. No learner-facing content, UI redesign, persistence/schema, public contracts, or learning-engine scoring/behavior changed. The wider Phase 2 audit remains open.
