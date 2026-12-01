# Phase 2: unused-import cleanup (1 Dec 2026)

## Scope
Initial low-risk cleanup slice on `p2/technical-debt-cleanup`. Removed imports with no reference in the corresponding source body after excluding Kotlin delegated-property operators (`getValue` / `setValue`) from the simple reference-count check.

## Files
- `app/src/main/java/com/example/ui/MainViewModel.kt`: removed `IOException`, `DiscussionEngine`, `SimulationEngine`.
- `app/src/main/java/com/example/MainActivity.kt`: removed `scaleOut`.
- `app/src/main/java/com/example/ui/screens/ExploreScreen.kt`: removed `CircleShape`, `testTag`, `Role`, `semantics`, `DsScreenHeader`, `DsReadingBodySmall`.
- `app/src/main/java/com/example/ui/screens/SessionPlayerScreen.kt`: removed `clickable`, `CircleShape`, `RoundedCornerShape`, `clip`, `sp`, `DailySessionBeat`, `DsIconChip`, `DsLinearProgress`, `DsMonoValue`, `AppIcon`.
- `app/src/main/java/com/example/ui/screens/HeuteCover.kt`: removed `fillMaxSize`.
- `app/src/main/java/com/example/ui/screens/CoachHomeScreen.kt`: removed nine unreferenced imports.
- `app/src/main/java/com/example/ui/screens/PlacementScreen.kt`: removed `fillMaxSize`.
- `app/src/main/java/com/example/ui/screens/SkillRouteScreens.kt`: removed `background`.
- `app/src/main/java/com/example/ui/screens/SpeakHomeScreen.kt`: removed `GraphicEq`, `ArgumentMove`, `C1CurriculumRepository`.

## Verification
- Source fetched from `main` and import/reference checks performed before each edit.
- Branch comparison confirms 14 source files changed and 44 imports removed (plus the change note and index), with no runtime code changes.
- Kotlin compile, unit tests, lint, and device checks were not run in this pass. This is a small cleanup slice, not completion of the full Phase 2 technical-debt audit.

## Structural decomposition started

- Extracted 138 lines of Explore resource metadata, routing, labels, icons, reading-time, and sentence-selection helpers into `ExploreResourceHelpers.kt`. The extracted functions are package-internal so existing call sites continue to work.
- Extracted navigation route constants, dock destination mapping, route-parent mapping, and route set from `MainActivity.kt` into `NavigationRoutes.kt` (98 lines). MainActivity reduced from 1,424 to 1,326 lines.
- Extracted 163 lines of top-level UI state types from `MainViewModel.kt` into `MainViewModelUiState.kt`, reducing MainViewModel from 3,415 to 3,252 lines.
- `ExploreScreen.kt` reduced from 1,720 to 1,583 lines.
- These are structural extractions only. Compilation and tests are not available through the current GitHub-only editing workflow and have **not** been run. `MainViewModel.kt` remains the highest-priority decomposition target (3,415 lines); it has not yet been refactored because state ownership and dependency boundaries must be traced before moving behavior.
