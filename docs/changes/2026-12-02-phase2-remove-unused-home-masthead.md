# Phase 2: remove the unused Heute masthead composable

Date: 2 December 2026

## Finding

The 2 December main-line redesign moved the Heute cover composition into `CoachHomeScreen` and the shared `HeuteCover` surface. The old internal `HomeMasthead` composable remained in `TodayJourney.kt`, but repository-wide symbol search found no production or test call site beyond its own declaration.

The surrounding file is not dead. `CoachHomeScreen.kt` still calls `TodayRoute`, `DurationSegments`, and `routeWhyToday`. Those live declarations and their supporting route rendering were retained.

## Change

- Removed only the unreferenced internal `HomeMasthead` composable.
- Kept `TodayRoute`, `DurationSegments`, `routeWhyToday`, `RouteRow`, and their constants because they remain part of the current Heute implementation.
- No learner-facing content, layout, routes, public contracts, serialized data, or learning-engine behavior changed.

## Reference trace

- Repository-wide `HomeMasthead` search on current `main` returned the declaration and historical documentation references, but no production or test call site.
- `CoachHomeScreen.kt` was inspected at its current call sites: it uses `routeWhyToday` (standfirst), `TodayRoute` (route index), and `DurationSegments` (session-length selection).
- `TodayJourney.kt` was inspected in full. The removed function was internal and self-contained; no reflection, route registration, serialization, generated resource, or asset references are involved.
- Historical names `TodayPathHero`, `HomeActionTile`, and `QueueTail` in the 29 Nov inventory/directive no longer describe declarations at this source head. A dated correction was appended to the transformation inventory rather than rewriting its historical snapshot.

## Validation and limits

- Source assertions: `HomeMasthead` declaration absent after removal; live `TodayRoute`, `DurationSegments`, and `routeWhyToday` declarations retained; current `CoachHomeScreen` call sites retained.
- No Kotlin compilation or Android tests were run in this GitHub-API-only execution environment.
- CI run #1446 on the preceding PR head completed 1,210 tests with one failure: `ReusableLessonRolesTest.allSevenNamedLessonRolesRenderAndRespond` failed with `OutOfMemoryError`; 2 tests were skipped. Script checks and the macrobenchmark R8 gate passed. This failure is a resource failure, not evidence against this source-only deletion. The latest main reconciliation is a separate commit and must receive its own CI result.
