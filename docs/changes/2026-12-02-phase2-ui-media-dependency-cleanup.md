# Phase 2: remove unused UI media dependencies

**Date:** 2 December 2026  
**Module:** `:ui-media`

## Change

- Removed `androidx.activity:activity-compose`, `androidx.compose.material:material-icons-extended`, and `androidx.compose.ui:ui-tooling-preview`. Neither production source imports or references these packages, and the module contains no preview declarations.
- Replaced `lifecycle-runtime-compose` with `lifecycle-runtime-ktx`. The two player files use `Lifecycle`, `LifecycleEventObserver`, and `LifecycleOwner`, but no lifecycle Compose integration such as `LocalLifecycleOwner` or `collectAsStateWithLifecycle`. The runtime KTX artifact is the direct dependency matching the APIs actually used.
- Kept the API edges to `:core-model`, `:domain-engine`, `:audio-app`, and `:ui-components`. The public player signatures expose types from all four, including `DomainHero` from `:ui-components` through a same-package reference. Those edges must not be narrowed without changing the public contract.
- Kept the other Compose, Media3, Coil, coroutine, and AndroidX dependencies used by the player implementations.

## Reference trace

The module tree contains two production Kotlin files (`PodcastTranscriptPlayer.kt`, `VideoLearningPlayer.kt`) and one manifest. It has no test source set, resource directory, or generated-code configuration. The app directly declares its own Activity Compose, Material Icons, UI tooling preview, and Lifecycle Compose dependencies, so removing these implementation-only edges does not remove compile dependencies from the app.

## Validation

- 9/9 source/API assertions passed: the three removed artifact packages are absent from both player sources; lifecycle runtime APIs are present; the catalog alias exists; the app retains its own dependencies; and the four public API edges remain.
- No production source, manifest, resource, public signature, or runtime behavior changed.
- Gradle dependency resolution, Kotlin compilation, Android tests, and lint were not run in this GitHub-API-only environment; current-head CI remains the build verification path.
