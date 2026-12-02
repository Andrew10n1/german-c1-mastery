# Phase 2: repair the data-app JSON helper test relocation

Date: 2 December 2026

## Finding

PR #14 moved `JsonArrayExtensions.kt` and its test from `:app` into `:data-app` so the helpers' `internal` visibility matches the module that owns every production caller.

The source and test move was correct, but the test's module-local build configuration was not carried over. `:data-app/build.gradle.kts` had no `testImplementation` declarations even though `JsonArrayExtensionsTest.kt` imports JUnit and `org.json`. The app module had supplied both dependencies before the move.

The moved test also contained `fun mapTransformsArrayEntries {`, which is not a valid Kotlin function declaration because the parameter list is missing.

## Correction

- Added `testImplementation(libs.junit)` to `:data-app`.
- Added `testImplementation(libs.org.json)` to `:data-app`, matching the test's explicit JSON dependency in the former app module.
- Corrected the test declaration to `fun mapTransformsArrayEntries() {`.

No production source, JSON conversion semantics, public API, schema, learner-facing content, or runtime behavior changed.

## Validation and limits

- Confirmed the only test source under `:data-app/src/test` is `JsonArrayExtensionsTest.kt`.
- Confirmed its JUnit and `org.json` imports and the missing test dependencies in the module build file.
- Source assertions verify both test dependencies and the corrected function declaration.
- Gradle test compilation and execution have not been run in this GitHub-API-only environment; the new PR's CI must verify them.
