# Phase 2: narrow audio module API edges

**Scope:** Gradle module visibility only. No Kotlin source, public method signature, runtime behavior, curriculum, visual, persistence, or learning-engine logic changed.

## Changes

- Changed `:audio-app -> :domain-vocabulary` from `api` to `implementation`. The compile/runtime dependency remains required.
- Removed the redundant direct `:audio-app -> :domain-engine` API edge. `:domain-engine` remains on the audio module's compile/runtime graph through existing API dependencies, and every direct downstream consumer declares its own direct `:domain-engine` dependency.

## Same-package cross-module reference traced

A package-only import scan is insufficient here. `createDiagnosticController` is physically declared in the `:domain-vocabulary` module at `domain-vocabulary/src/main/java/com/example/domain/engine/DiagnosticControllerFactory.kt`, but intentionally retains the package name `com.example.domain.engine` after the module split. `GeminiLiveVoiceController` imports and calls that factory from its private lazy `diagnosticController` property.

That is why `:domain-vocabulary` remains an `implementation` dependency rather than being deleted. The factory returns `DiagnosticController` from `:domain-engine`, but the inferred property is private and no public `:audio-app` constructor, property, or method signature exposes a `:domain-engine` or `:domain-vocabulary` type.

The direct `:domain-engine` API edge was redundant because:
- `:domain-vocabulary` already exports `:domain-engine` with `api`.
- `:ai-gemini` already exports `:domain-engine` with `api`.
- The audio module's source-level factory call is owned by `:domain-vocabulary`; no public audio API exposes `:domain-engine` types.

## Downstream consumer check

All four direct consumers of `:audio-app` were enumerated and each already declares a direct `:domain-engine` dependency:

- `:app` — `implementation(project(":domain-engine"))`
- `:ui-components` — `api(project(":domain-engine"))`
- `:ui-media` — `api(project(":domain-engine"))`
- `:ui-visual-learning` — `api(project(":domain-engine"))`

Vocabulary consumers also keep their own direct edge: `:app`, `:ui-components`, and `:ui-visual-learning` declare `:domain-vocabulary`; `:ui-media` has no vocabulary source use or direct dependency. All 15 production Kotlin files in `:audio-app` were inspected; there are no `:audio-app/src/test` sources.

The remaining direct `:audio-app` API edges to `:ai-api`, `:core-model`, `:data-app`, and `:ai-gemini` were left unchanged.

## Validation and limits

- Source/API boundary checks: **8/8** passed: vocabulary edge remains implementation-only; redundant direct domain-engine API edge is absent; both existing API re-export paths remain; factory's physical module and retained package are confirmed; private call site is traced; public signatures do not expose engine/vocabulary types; all four downstream consumers retain direct engine dependencies; remaining API edges and vocabulary consumer edges are preserved.
- GitHub source/tree inspection only. Gradle dependency resolution, Kotlin compilation, Android unit tests, and lint were not run in this GitHub-API-only environment.
- This is a focused module-graph cleanup, not completion of the repository-wide Phase 2 audit.
