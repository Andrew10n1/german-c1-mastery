# :domain-engine Gradle module (stage 4b of the app module split)

1 Dec 2026, Instinct.

Stage 4b of the Gradle module split (owner directive 1 Dec 2026): the domain
engine moves out of :app into its own library module, shrinking the app
module's Kotlin compile heap for good (the K2 FIR peak OOMed the 12g CI heap
on run 46659414789).

## What moved

- 97 files `app/.../domain/engine/*` -> `domain-engine/src/main/java/com/example/domain/engine/`
  (package unchanged; 71 byte-identical, the rest only the edits below).
- `VocabularyFrequencyRanker.kt` -> `domain-engine/.../domain/vocabulary/` (package kept).
- `PodcastTranscriptRepository.kt` (incl. `PublishedTranscript`) -> `domain-engine/.../audio/` (package kept).
- `GermanPhonemeCategory` enum extracted from `GermanPhonemeAnalyzer.kt` ->
  `domain-engine/.../audio/GermanPhonemeCategory.kt` (package kept).
- `PodcastFeedSpec` + the 16-feed catalog + alias map + `feedForId`/
  `feedForConfigId`/`requireFeedForId` extracted from `PodcastRssClient` ->
  `domain-engine/.../audio/PodcastFeedCatalog.kt`; `PodcastRssClient` keeps the
  network code and delegates, so app call sites are unchanged.
- `C1VocabAndQuizData.kt` -> `domain-engine/.../data/curriculum/` (package kept).
- `PublicLearningSourceFetch.kt` -> `domain-engine/.../data/resource/` (package kept);
  widened from `internal` to `public` because it now serves two modules.

## Ports (engine no longer depends on :app)

- New `CurriculumGateway` interface in the engine (23 read methods, all
  `:core-model` types). `C1CurriculumRepository` implements it; engine
  constructor/parameter types changed from the repository to the gateway.
- New `GeminiCoachingPort` interface in the engine (7 members: `modelVersion`,
  `authenticLessonGenerator`, `orchestrateCurriculumWithAi`,
  `evaluateAdaptiveProductionResponse`, `evaluateProductionPrompt`,
  `evaluateWritingRevision`, `diagramForPillar`). `GeminiC1Service` implements
  it; engine parameter types changed from the service to the port.
- `DiagnosticController`'s secondary constructor (Context-based) moved to the
  app-side factory `createDiagnosticController` in
  `app/.../domain/engine/DiagnosticControllerFactory.kt`; the two app call
  sites (`MainViewModel`, `GeminiLiveVoiceController`) use it.
- The primary constructor's `geminiService` default (`GeminiC1Service()`)
  moved to the 22 test call sites that relied on it (12 test files, explicit
  argument, behavior identical).

## Visibility

All `internal` members of the moved engine files were widened to `public`
(75 declarations): they were previously same-module with :app and its tests.
Pure visibility change, no behavior change.

## Wiring

- `domain-engine/build.gradle.kts`: android library, namespace
  `com.example.domain.engine`, deps `:core-model`, `:data-local`,
  `:data-resource-api`, `:ai-api`, kotlinx-coroutines-core, okhttp.
- `settings.gradle.kts` includes `:domain-engine`; `:app` depends on it.
- Packages are deliberately split across modules where a moved file keeps its
  package (`domain.engine` in :core-model and :domain-engine, `audio`,
  `data.curriculum`, `data.resource`, `domain.vocabulary` in :app and
  :domain-engine) so no call-site imports changed.

## Validation

CI gate run follows this commit (the previous run 46663202662 was cancelled
on the owner's word to land the split first). Local compile was not possible
(no Android SDK in this workspace); correctness evidence is the per-file diff
audit above plus the staged CI gate.
