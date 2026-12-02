# Phase 2: remove unused visual-learning dependencies

**Date:** 2 December 2026  
**Module:** `:ui-visual-learning`

## Change

Removed three direct implementation dependencies from `ui-visual-learning/build.gradle.kts`:

- `androidx.compose.ui:ui-tooling-preview`
- `androidx.activity:activity-compose`
- `androidx.lifecycle:lifecycle-runtime-compose`

No production Kotlin source, public signature, resource, or runtime behavior changed.

## Reference audit

The module contains 23 production Kotlin files and no `src/test` Kotlin source set. GitHub code search scoped to the complete module path found:

- No `@Preview` annotations or `androidx.compose.ui.tooling.preview` imports.
- No `androidx.activity.compose` imports or `BackHandler` usage.
- No `androidx.lifecycle` imports, `LifecycleOwner` references, or `collectAsStateWithLifecycle` calls.

The code-search results for the three target artifacts contained only the dependency declarations in this module's Gradle file. This is a source-reference check, not a substitute for Gradle dependency resolution or compilation.

The extended Material Icons dependency was deliberately retained: source imports exist in `ImprintRepoDiagrams.kt`, `VisualStoryLearningComponents.kt`, `SentenceBuilder.kt`, `WordFormationTable.kt`, and `GrammarDiagrams.kt`.

## Validation and limitations

- 8/8 lightweight source/tree assertions passed: target declarations existed exactly once, no source usages were found for the removed APIs, the module had 23 production Kotlin files, and no module test source set was present.
- No test was added because this module has no test source set and the change removes build dependencies only.
- Gradle resolution, Kotlin compilation, lint, and Android tests were not run locally.
- PR CI run [#46880484374](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/46880484374) predates this commit and therefore does not validate this change. Its Android shards failed in app UI tests; script checks and R8 passed, while lint was skipped.

This is a narrow dependency hygiene change. Public API edges and all production source remain unchanged.
