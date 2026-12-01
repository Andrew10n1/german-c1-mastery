# Phase 2: remove unreachable Explore filter code (1 Dec 2026)

## Evidence

- Repository code search found `ResourceFilters` referenced only by its declaration, its unit test, and the historical bug-scan note. No production caller, navigation route, or resource screen uses it.
- The model's topic/source matching differs from the active Explore behavior (substring matching versus `sourceTags` membership and exact `sourceName` matching). Wiring it in would change results, so it was not a safe candidate for reuse.
- `ExploreScreen` retained a second filter row behind a literal `if (false && ...)` after the row had been removed. The `topicOptions` and `sourceOptions` calculations existed solely for that unreachable block.

## Cleanup

- Deleted the orphaned `ResourceFilters.kt` model and `ResourceFiltersTest.kt`, which tested behavior with no production integration.
- Removed the unreachable second filter row and its unused option calculations from `ExploreScreen.kt`.
- Kept the active category tabs, selected topic/source state, and filtering predicates unchanged.

## Validation

- Reference tracing: code search and source inspection at the current base confirmed the model has no production references; the only matches were its source, tests, and historical documentation.
- Source assertions verified the dead-row identifiers and literal false branch are removed while the active topic/source predicates remain.
- Kotlin unit tests, Android compilation, lint, and device checks were **not run**. This environment has GitHub source/API access but no local checkout or Android toolchain.

## Limits

This is a focused dead-code slice, not completion of the repository-wide Phase 2 audit. The historical 30 Nov bug-scan note remains unchanged; this follow-up supersedes its earlier decision to retain the orphaned model.
