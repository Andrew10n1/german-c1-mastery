# Podcast player composition split — 1 Dec 2026

## Request and role

The owner asked whether decomposing the code could improve Kotlin compile reliability and requested that the refactor proceed. Role: Compose UI/compiler-stability engineering.

## Acceptance criteria

- Extract independent transcript and listening-workflow rendering from `PodcastPlayerCard` without changing playback, transcript-follow, word-tap, quiz-reporting, or self-check behavior.
- Compile `:ui-media` and verify the existing podcast interaction tests on the resulting source.
- Keep the podcast player’s existing visual and interaction design unchanged.

## Changes

- In `PodcastTranscriptPlayer.kt`, extracted transcript-ready rendering, cue rows, workflow quiz questions, and the immersion self-check into smaller composables. Playback ownership, persisted state, and callbacks remain in `PodcastPlayerCard`.
- Added no new learner-facing behavior and no UI redesign.

## Verification

- `git diff --check` — passed.
- `:ui-media:compileDebugKotlin` with the Android SDK, one Gradle worker, and requested `-Xmx5g` — failed locally with Kotlin K2 FIR data-flow `OutOfMemoryError`; Gradle reported an effective 3.3 GiB heap on this 8 GB workstation.
- Existing podcast unit/Compose tests — not run because the module compile failed first.
- The pending CI run `46733724128` targets the prior commit `2460c690`, not this change. A fresh run on this source is required.
- No rendered screen inspection was performed; this is a behavior-preserving composition refactor, not a visual acceptance claim.

## Remaining

The refactor is not build-verified. Confirm the module compile and existing podcast tests in CI before treating it as complete.
