# Phase 2 playback-time formatter consolidation (2 Dec 2026)

## Evidence and reference tracing

The current `main` and cleanup branch each contained three independent implementations of the same elapsed-time conversion:

- `ui-media/.../PodcastTranscriptPlayer.kt`: private `formatMs(Int)`.
- `ui-media/.../VideoLearningPlayer.kt`: private `formatVideoTime(Int)`.
- `ui-visual-learning/.../ListeningSupport.kt`: public `listeningFormatMs(Int)`.

All three clamp negative milliseconds to zero and format with `Locale.US` as unbounded elapsed minutes plus two-digit seconds. The distinct `ExamSimulationScreen.formatClock` formats hours, minutes, and seconds and is intentionally not part of this consolidation.

Repository search found formatter references only in their respective player/support files and the existing `ListeningSupportTest`. The listening helper is a public Kotlin symbol, so it remains as a compatibility wrapper instead of being removed.

## Implementation

- Added `formatPlaybackTimeMs(Int)` to `ui-components`, the shared module already depended on by both `ui-media` and `ui-visual-learning`. This follows the documented one-way UI dependency direction and introduces no feature-module cycle.
- Replaced the podcast and video players' private formatter bodies with the shared function.
- Kept `listeningFormatMs` source-compatible while delegating its implementation to the shared formatter.
- Added `PlaybackTimeFormatterTest` coverage for zero, ordinary elapsed time, negative input, and the 59:59 → 60:00 boundary.

## Behavior and scope

Formatting remains `M:SS`, uses `Locale.US`, clamps negative values to zero, and does not roll minutes into hours. Playback state, seek behavior, transcript timing, UI layout, content, and public player APIs are unchanged.

## Validation

- Source-level checks confirmed all three old formatter bodies were removed or reduced to the compatibility delegate, all former player call sites now use the shared formatter, and the shared module dependency exists in both feature UI modules.
- Regression tests were added but not executed in this GitHub-API-only environment. Kotlin compilation, Android unit tests, lint, and device checks remain unverified.
