# Phase 2: narrow the audio-to-vocabulary API edge

**Scope:** Gradle module visibility only. The runtime dependency remains; only its transitive API exposure is removed.

## Finding and change

Changed `:audio-app -> :domain-vocabulary` from `api` to `implementation`.

A package-only import scan would miss the dependency's actual use: `createDiagnosticController` is declared in the `:domain-vocabulary` module at `domain-vocabulary/src/main/java/com/example/domain/engine/DiagnosticControllerFactory.kt`, but intentionally retains the package name `com.example.domain.engine` after the module split. `GeminiLiveVoiceController` imports and calls that factory from its private lazy `diagnosticController` property. The compile dependency must therefore remain.

The factory and the resulting `DiagnosticController` are implementation details of `:audio-app`; no public `:audio-app` constructor, property, or method signature exposes a type from `:domain-vocabulary`. The edge can be narrowed to `implementation`, not deleted.

## Downstream consumer check

All four direct consumers of `:audio-app` were enumerated:

- `:app` directly declares `implementation(project(":domain-vocabulary"))`.
- `:ui-components` directly declares `api(project(":domain-vocabulary"))`.
- `:ui-visual-learning` directly declares `api(project(":domain-vocabulary"))`.
- `:ui-media` has no vocabulary reference in its production source and no direct vocabulary dependency.

The other five `:audio-app` API dependencies were left unchanged in this slice. All 15 production Kotlin files in `:audio-app` were inspected; there are no `:audio-app/src/test` sources.

## Validation and limits

- Source/API boundary checks: **8/8** passed: dependency retained as implementation; factory's physical module and retained package identified; private call site traced; no vocabulary type in public audio signatures; four downstream consumers enumerated; three direct consumer edges retained; `:ui-media` has no vocabulary use/edge; other `:audio-app` API edges unchanged.
- GitHub source/tree inspection only. Gradle dependency resolution, Kotlin compilation, Android unit tests, and lint were not run in this GitHub-API-only environment.
- No learner-facing content, visual design, database schema, public source signature, or learning-engine behavior changed.

This is a focused module-graph cleanup, not completion of the repository-wide Phase 2 audit.
