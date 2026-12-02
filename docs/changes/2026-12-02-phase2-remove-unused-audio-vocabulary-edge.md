# Phase 2: remove unused audio-to-vocabulary dependency

**Scope:** Gradle module graph only. No Kotlin source, public signature, runtime behavior, curriculum, visual, persistence, or learning-engine logic changed.

## Finding and change

Removed `api(project(":domain-vocabulary"))` from `:audio-app`. The dependency had no source-level use in the module and was not needed as a transitive export:

- Inspected all 15 production Kotlin files under `:audio-app`; none imports or fully qualifies a `:domain-vocabulary` type. No `:audio-app/src/test` source files exist.
- Reviewed the module's public declarations and constructor/method signatures. None exposes a `:domain-vocabulary` type.
- Enumerated all four direct consumers of `:audio-app`: `:app`, `:ui-components`, `:ui-media`, and `:ui-visual-learning`.
- Consumers that use vocabulary types already declare their own dependency: `:app` uses `implementation(project(":domain-vocabulary"))`; `:ui-components` and `:ui-visual-learning` use `api(project(":domain-vocabulary"))`.
- `:ui-media` has no vocabulary source reference and no direct vocabulary dependency. Its two production Kotlin files were checked.
- The other `:audio-app` API edges were left unchanged because this slice did not establish that they were redundant.

The module edge is therefore removed rather than changed to `implementation`. No source import, generated resource, reflection string, serialization name, route, or public signature requires it.

## Validation and limits

- Source/dependency assertions: **8/8** planned checks passed after publication (dependency absent; 15 production files clear; no audio tests; all four consumers enumerated; three direct consumer declarations retained; media source clear; no public vocabulary signature; remaining API edges unchanged).
- GitHub tree and source inspection only. Gradle dependency resolution, Kotlin compilation, Android unit tests, and lint were not run in this GitHub-API-only environment.
- Existing CI evidence is recorded in PR #17; this slice does not claim a green Android gate.

This is one narrow module-graph cleanup, not completion of the repository-wide Phase 2 audit.
