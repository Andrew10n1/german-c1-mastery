# Phase 2: redundant module dependency declarations

**Owner request:** Continue the Phase 2 technical-debt audit without changing learner-facing behavior or public contracts.

**Role:** Gradle and module-architecture cleanup.

## Changes

- `ui-components/build.gradle.kts`: removed direct API declarations for `:data-resource-api`, `:ai-gemini`, and AndroidX DataStore Preferences. The same dependencies remain reachable through existing `:data-app` and `:audio-app` API dependencies.
- `ui-media/build.gradle.kts`: removed direct API declarations for `:data-resource-api`, `:ai-gemini`, `:domain-vocabulary`, and AndroidX DataStore Preferences. They remain reachable through `:data-app`, `:audio-app`, and `:ui-components`.
- `ui-visual-learning/build.gradle.kts`: removed direct API declarations for `:data-resource-api` and `:ai-gemini`. They remain reachable through `:data-app` and `:audio-app`.

The direct dependency declarations duplicated paths already exported by other dependencies. No source imports or public function signatures were changed. The effective transitive dependency closure is intended to remain unchanged.

The `:ui-media -> :ui-visual-learning` edge was deliberately retained. This pass did not attempt to alter that module's exported surface while its complete declaration-level usage audit remains open.

## Validation

- Source checks verified that exactly nine intended direct declarations were removed.
- Dependency-path checks verified the replacement API paths:
  - `:data-app` exports `:data-resource-api` and DataStore Preferences.
  - `:audio-app` exports `:ai-gemini`.
  - `:ui-components` exports `:domain-vocabulary`.
- No Kotlin source, public method signature, runtime behavior, resource, schema, or migration was changed.
- Gradle dependency resolution, Android compilation, unit tests, and lint were **not run** in this GitHub-API-only environment.

Suggested verification when an Android toolchain is available:

```bash
./gradlew :ui-components:compileDebugKotlin :ui-media:compileDebugKotlin :ui-visual-learning:compileDebugKotlin --no-daemon
```

## Deliberate non-changes

- No learner-facing curriculum or content.
- No visual redesign.
- No database schema or migration changes.
- No public source signatures or learning-engine behavior changes.
- No dependency was removed from the resolved graph; only redundant direct declarations were removed.

This is a focused module-graph cleanup, not completion of the repository-wide Phase 2 audit.
