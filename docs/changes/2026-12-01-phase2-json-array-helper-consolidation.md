# Phase 2: JSON array string-conversion consolidation (1 Dec 2026)

## Finding
PR #14 already consolidated identical nullable `JSONArray.toStringSet()`, blank-preserving `toStringList()`, and generic `map()` helpers. A reference-traced follow-up found `AuthenticReadingLoader` still had a private string-list conversion with a deliberately different policy: it filters empty and whitespace-only entries, while preserving the original text of nonblank entries, encounter order, and duplicates.

## Changes in this slice
- Added shared `JSONArray?.toNonBlankStringList()` in `data/json/JsonArrayExtensions.kt`, retaining the existing `optString` + `isNotBlank` semantics.
- Replaced the two local call sites for authentic-reading objectives and comprehension options.
- Removed the loader-local conversion helper.
- Added direct helper regression coverage for null, empty/whitespace filtering, duplicates, encounter order, and preserved nonblank text.
- Added a loader fixture regression test for objectives and comprehension options.

## Scope
No learner-facing content, UI, database schema/migrations, public contracts, or learning-engine scoring/behavior was changed. The shared blank-preserving `toStringList()` remains separate because its semantics are different.

## Validation and limitations
- Re-fetched and inspected the exact PR #14 head before editing. The target loader and mapping test were unchanged on current `main` at that inspection.
- Source-level pattern checks and diff review only; no local Gradle/Kotlin build or unit tests are available in this GitHub-only environment.
- CI run #1348 on the prior PR head failed with Kotlin compiler `OutOfMemoryError: Java heap space` in the Android lint, unit-test/compile, and macrobenchmark/R8 jobs; script checks passed. This new commit needs its own CI result.
- The broader technical-debt audit remains incomplete. PR #14 remains draft.
