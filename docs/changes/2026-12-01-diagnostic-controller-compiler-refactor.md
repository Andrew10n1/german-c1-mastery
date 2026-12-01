# P1 Kotlin compiler stability refactor — 1 Dec 2026

## Goal

Reduce peak Kotlin K2/FIR compiler memory pressure by decomposing high-complexity controller code into smaller, independently analyzable helpers. This is a behavior-preserving refactor; it does not intentionally change UI, curriculum, persistence, or learner-facing behavior.

## Work completed on `p1/compiler-stability-refactor`

The latest branch head at this note is `aa36ccba6aa4b6abf25d717725a3c8e3fc2bf1f3`.

Session commits:

- `d8c27d07`: extracted quiz/adaptive prompt serialization and normalization helpers into `DiagnosticSerialization.kt`.
- `5636e713`: extracted narrative/adaptation copy builders into `DiagnosticNarrativeBuilders.kt`.
- `5ffbd67c`: extracted active vocabulary card assembly into `DiagnosticVocabularyBuilders.kt`.
- `e5420000`: removed imports made obsolete by the extraction.
- `aa36ccba`: corrected the vocabulary-builder call argument order to match its signature.

Other extractions already present on the branch include directive, pillar/readiness, SRS prioritization, visual-module, repository-unit and personalized-exercise projections. The branch contains 20 commits total; the above list is only the five commits made in this session and is not attribution for all branch work.

## Source-size evidence

`DiagnosticController.kt` was approximately 260,746 bytes before this work and is approximately 219,748 bytes at the inspected head, a reduction of roughly 41 KB (~16%). Helpers are now in separate source files. This is source-size evidence only, not a measured compiler-memory reduction.

## CI status at documentation update

GitHub Actions run 1325 (run ID `46644064120`) is testing head `aa36ccba`:

- Script checks: **passed**.
- Unit tests and Android-test compilation: **in progress**.
- Android lint: **in progress**.
- Macrobenchmark R8 gate: **in progress**.

No full local Android build was run from this environment. Therefore compilation, unit-test, lint and macrobenchmark success are **not yet verified**. Do not merge this refactor until all required checks complete successfully on the exact head SHA. If any gate fails, inspect the logs and fix the source before merging.

## Remaining high-risk compiler target

`buildMasterControlState` remains a large method (approximately 454 lines in the inspected source). It assembles calibration, recent activity, strategy, remediation, evidence, pillar projections, vocabulary/SRS, cognitive load, visual modules, roadmap projections, personalized library, readiness, media/discussion progression, predictions and final state.

Do not split this method mechanically. The next refactor should isolate cohesive projection stages with explicit inputs/outputs, preserve behavior, and use CI as the compile/test arbiter. The method is dependency-heavy, so an arbitrary cut risks semantic drift.

## Merge policy

The branch is pushed and PR #12 is open. Merge only after CI passes on the current head. If the branch head changes, re-run the required checks and verify against that exact SHA.
