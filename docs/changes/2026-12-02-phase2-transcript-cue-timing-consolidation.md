# Phase 2 transcript cue timing consolidation (2 Dec 2026)

## Finding

The podcast transcript and video transcript each evaluated the same nullable timestamp interval: a cue is active when its start is present, its end is present, and the playhead is in the half-open interval `[startMs, endMs)`. The podcast additionally requires its player to be active; the video player does not have that separate gate.

## Implementation

- Added the internal pure helper `isTranscriptCueActive` in `:ui-media`.
- Replaced the podcast's inline `indexOfFirst` predicate and the video's private `activeCue` predicate with the shared helper.
- Kept the podcast's `isActive` condition explicit as a helper argument; the video passes `true`, preserving its existing lifecycle.
- Added a `:ui-media` JUnit test source set with coverage for inclusive start, exclusive end, missing timestamps, inactive playback, and positions outside the cue.

## Behavior and scope

No playback state, seeking, transcript timing, player lifecycle, UI composition, content, public signature, or learning-engine behavior changed. The helper is internal to the media module.

## Validation

- Source assertions checked that both call sites delegate to the same helper, the podcast active-state guard remains, the video call sites use the same half-open interval, and the old duplicated predicate is absent.
- Four focused JUnit tests were added. They were **not executed** in this GitHub-API-only environment.
- Gradle dependency resolution, Kotlin compilation, Android unit tests, lint, and device checks remain CI-gated.
