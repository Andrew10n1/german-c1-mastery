# Phase 2: remove unused ui-media to ui-visual-learning dependency

Date: 2 December 2026

## Finding

`:ui-media/build.gradle.kts` declared `:ui-visual-learning` as an API dependency, but the `:ui-media` implementation did not consume any symbol from that module. This made a media-player module depend on a separate visual-learning feature module without a source or public-contract reason.

## Reference trace

- GitHub code search found no `com.example.ui.components.visuallearning` import or package reference under `ui-media/`.
- No `com.example.uivisuallearning` resource reference was found.
- The only `ListeningSupport` matches in `PodcastTranscriptPlayer.kt` are explanatory comments comparing the player's own key-phrase gate; there is no call or imported symbol.
- Searches within `ui-media/` found no `Class.forName`, `ServiceLoader`, generated `uivisuallearning.R`, `@SerialName`, or `NavController` reference that could justify the dependency.
- The inspected public signatures of `PodcastPlayerCard` and `VideoLearningPlayer` expose media/model/domain types, not visual-learning types. `VideoLearningPlayer` does expose `DomainHero` from `:ui-components`, so the existing `:ui-components` API dependency is intentionally retained.
- `:app` declares both `:ui-media` and `:ui-visual-learning` directly. No other module consumer was found relying on a transitive re-export from `:ui-media`.

## Change

Removed only `api(project(":ui-visual-learning"))` from `:ui-media/build.gradle.kts`. No source code or public Kotlin signature changed.

## Validation and limits

- Source/reference searches returned no production, generated-resource, reflection, serialization, or route dependency on `:ui-visual-learning` from `:ui-media`.
- The app's direct dependencies on both feature modules were verified in `app/build.gradle.kts`.
- The `:ui-components` API edge was retained because `VideoLearningPlayer` exposes `DomainHero` in its public signature.
- Gradle dependency resolution and Kotlin compilation were not run in this GitHub-API-only environment; CI must verify the removal.

No learner-facing content, visual design, database schema, public contract, or learning-engine behavior was changed.
