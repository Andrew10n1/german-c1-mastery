# Phase 2: narrow audio-app data-app API exposure

**Scope:** Gradle dependency visibility only. No Kotlin source, public method signature, runtime behavior, consent behavior, audio playback, curriculum, or persistence changed.

## Change

Changed `:audio-app -> :data-app` from `api` to `implementation`. The dependency remains necessary at compile/runtime because `GeminiLiveVoiceController` reads and observes `ContentPrefs.VOICE_RECORDING_CONSENT` through `contentDataStore`.

## Physical-module and public API trace

- All 15 production Kotlin files in `:audio-app` were enumerated and inspected for `:data-app` references and public API exposure.
- The only `:data-app` types used by `:audio-app` are `ContentPrefs` and `contentDataStore` in `GeminiLiveVoiceController.kt`. Both are used by private consent-check/observation logic. No public constructor, function, property, or return type exposes a `:data-app` type.
- `PodcastLocalAsrRepository.kt` imports `PublicLearningSourceFetch` from package `com.example.data.resource`, but its physical declaration is in `:domain-engine` at `domain-engine/src/main/java/com/example/data/resource/PublicLearningSourceFetch.kt`. Package names alone would misattribute this dependency. The existing `:domain-engine` API paths through `:ai-gemini` and `:domain-vocabulary` remain.
- `:data-app` also contains `PodcastRssClient.kt` in the same `com.example.audio` package. A same-package cross-module reference scan found no `PodcastRssClient` use in `:audio-app`; the audio module does not rely on that declaration.
- There are no `:audio-app/src/test` source files.

## Downstream consumers

All four direct consumers of `:audio-app` already declare their own direct `:data-app` implementation dependency:

- `:app`
- `:ui-components`
- `:ui-media`
- `:ui-visual-learning`

The change therefore removes only the unnecessary re-export from `:audio-app`. The data store remains available to the audio module itself. Other `:audio-app` API dependencies are unchanged.

## Validation and limits

- Source/API boundary assertions: **7/7** passed, covering the dependency replacement, private consent-only usage, the physical module of `PublicLearningSourceFetch`, and all four downstream direct dependencies.
- All 15 production Kotlin files were inspected; no audio-app test sources exist.
- GitHub source/tree inspection only. Gradle dependency resolution, Kotlin compilation, Android unit tests, and lint were not run locally.
- This is a focused module-graph cleanup, not completion of the repository-wide Phase 2 audit.
