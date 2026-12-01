# UI module split and CI compile recovery — 1 Dec 2026

## Request and role

The owner reported that Android CI could not compile and asked for the fix to be pushed to `main` and pursued through a green CI run. Role: CI/release engineering with a Kotlin/Compose compile repair.

## Acceptance criteria

- The shared, media, and visual-learning UI modules compile without Kotlin errors.
- The app integration and the workflow's selected Android checks compile and run.
- A full `main` CI run is green before the recovery is reported as complete.

## Changes

- Registered `ui-media` and `ui-visual-learning`; wired the app to both and kept their dependency on shared `ui-components` one-way.
- Moved the podcast/video players and their Media3 dependencies to `ui-media`.
- Moved lesson/word-interaction components and their callers to `ui-visual-learning`; moved the three ambience resources beside the module that consumes them.
- Repaired compile failures exposed by the split: missing Compose delegate/type imports, misplaced composable annotations, missing callback/state parameters, and cross-module smart casts.
- Updated CI changed-path routing and Kotlin-output cache paths for the new modules; documented the module boundaries in the architecture guide.

## Verification

- `:ui-components:compileDebugKotlin` — passed locally with the 5 GB Gradle heap.
- `:ui-visual-learning:compileDebugKotlin` — passed locally with the 5 GB Gradle heap.
- `:ui-media:compileDebugKotlin` — not verified locally: Kotlin K2 exhausted the 5 GB heap in FIR data-flow analysis. This 8 GB workstation is below the 14 GB CI heap; the remote CI result is still required.
- Workflow YAML parse using the installed `python` launcher — passed.
- `scripts/repo_consistency_check.py` — passed with 10 existing warnings.
- The Python regression scripts used by the CI workflow — passed; the Bash retry-wrapper check could not run locally because `bash` is not installed.
- `python -m pytest scripts -q` — 127 passed, 8 failed, 368 subtests passed. The failures are in the existing repository-consistency test file (Windows path expectations and repository-content contract checks), outside this UI/build change.
- `python scripts/docs_link_check.py` — passed (134 relative links checked).
- `npm run lint` and `npm test` could not run as written because this Windows environment has no `python3` launcher; the equivalent YAML lint passed, and the direct pytest result is reported above.
- No rendered UI review was performed; this is a compile/module-boundary change, not a visual redesign.

## Remaining

The app-level integration, unit tests, Android CI, and full `main` workflow are not yet verified. Do not treat this change as green until the pushed CI run succeeds.
