# Phase 2: keep data-app internal to UI feature modules

Date: 2 December 2026

## Finding

The three presentation modules depended on `:data-app` with Gradle's `api` configuration even though the data-layer types are used only inside their implementation. Their public composable signatures do not expose `:data-app` types.

The dependency was therefore being re-exported to downstream compile classpaths without being part of these modules' public Kotlin contracts.

## Changes

Changed the `:data-app` edge from `api` to `implementation` in:

- `:ui-components`
- `:ui-media`
- `:ui-visual-learning`

The dependency remains available to each module's own production source. Only its exposure to consumers is narrowed.

## Reference and consumer audit

The source references remain implementation details:

- `:ui-components`: `ContentPrefs`, `contentDataStore`, `DraftPrefs`, and `draftsDataStore` are read or written inside composables in `NativeShadowingCard`, `SentenceShadowingDeck`, `VocabularyProductionPractice`, `VoiceWaveformVisualizer`, and `LiveVoiceRoleplayDeck`.
- `:ui-media`: `ConnectivityMonitor`, podcast preference/store types, `PodcastSavedMoment`, `ZdfVideoStreamResolver`, and `VideoPlaybackPrefs` are used inside the podcast/video player implementations.
- `:ui-visual-learning`: `AuthenticReadingLoader` and `YearExpansionLoader` are used inside the authentic-anchor and word-tap implementations.

None of those data-app types appears in the public composable signatures inspected for these modules. Public signatures continue to use their existing model, domain, audio, and vocabulary types, whose API dependencies were not changed.

Every current consumer that needs the data layer declares it directly: `:app`, `:ui-media`, and `:ui-visual-learning` each retain their own `:data-app` dependency. In particular, both feature modules that consume `:ui-components` keep their direct data dependency, so they do not rely on the removed re-export.

## Validation and limits

- Source checks confirm all three modules retain `:data-app` as `implementation`, with no remaining `api(data-app)` edge.
- Consumer build files were inspected to confirm their direct dependency remains.
- Imports and production call sites were not removed or rewritten.
- Gradle dependency resolution and Kotlin compilation were not run in this GitHub-API-only environment. CI must verify the classpath change.

No learner-facing content, visual design, database schema, public Kotlin signature, or learning-engine behavior was changed.
