# Phase 2: remove unused DataStore API exposure from ui-visual-learning

Date: 2 December 2026

## Finding

`:ui-visual-learning/build.gradle.kts` directly declared `api(libs.androidx.datastore.preferences)`, unlike `:ui-components` and `:ui-media`, which no longer expose DataStore directly.

Repository searches scoped to `ui-visual-learning` for `DataStore`, `Preferences`, `androidx.datastore`, `preferencesDataStore`, and `DataStore<` returned only the Gradle declaration. The module's production Kotlin source and public composable signatures do not reference DataStore or Preferences types.

The module already declares `:data-app` as `implementation`, and `:data-app` retains its own `api(libs.androidx.datastore.preferences)` dependency. That is sufficient for `:ui-visual-learning`'s own compile/runtime needs if an internal source reference is introduced later; it does not require the UI feature module to re-export DataStore to its consumers.

## Change

Removed only the direct `api(libs.androidx.datastore.preferences)` declaration from `:ui-visual-learning/build.gradle.kts`.

Retained `implementation(project(":data-app"))` and all other module dependencies. No Kotlin source, public signature, serialization contract, generated resource, route, or runtime behavior was changed.

## Validation and limits

- Five scoped source searches returned no DataStore/Preferences references under `ui-visual-learning`; the only match was the Gradle declaration being removed.
- Confirmed `:data-app` still declares DataStore as an API dependency and `:ui-visual-learning` still depends on `:data-app` as implementation.
- Compared the UI module build files: `:ui-components` and `:ui-media` already have no direct DataStore API declaration.
- Gradle dependency resolution and Kotlin compilation were not run in this GitHub-API-only environment. CI must verify the dependency change.

No learner-facing content, visual design, database schema/migration, public contract, or learning-engine behavior was changed.
