# Phase 2: narrow AI and vocabulary module API exposure

Date: 2 December 2026

## Finding

The dependency audit found three direct api edges that expose implementation-only dependencies:

- :ai-gemini exported :data-app, although its inspected public Kotlin signatures do not expose :data-app types. The only :data-app type used by this module is C1CurriculumRepository, imported and constructed inside implementation bodies in GeminiC1Service.kt and GeminiDomainContent.kt.
- :domain-vocabulary exported :data-app, although its only direct :data-app reference is C1CurriculumRepository inside the body of createDiagnosticController. Public data-layer types in this module's signatures come from :data-local (for example AppDatabase and SavedWordReviewItem), not :data-app.
- :domain-vocabulary exported :ai-api directly. Its direct AI API references (AiTask and OrchestratedJsonClient) are used in default-constructor expressions. Public constructor parameter types use AdaptiveGeminiJsonClient from :ai-gemini. :ai-gemini continues to export :ai-api because its own public provider interfaces require that API.

## Correction

- Changed :ai-gemini -> :data-app from api to implementation.
- Changed :domain-vocabulary -> :data-app from api to implementation.
- Changed :domain-vocabulary -> :ai-api from api to implementation.

The direct implementation dependencies remain declared because production source uses those modules. No public Kotlin signature, runtime behavior, serialized type, route, or learning-engine behavior was changed.

## Downstream dependency trace

Every current direct consumer of the affected modules already declares :data-app directly:

- Consumers of :ai-gemini: :app, :audio-app, and :domain-vocabulary.
- Consumers of :domain-vocabulary: :app, :audio-app, :ui-components, and :ui-visual-learning.

The corresponding Gradle files were inspected. Their direct :data-app edges remain in place, so consumers do not rely on the removed re-export from these two modules.

## Validation and limits

- Inspected all 10 Kotlin production files in :ai-gemini and all 8 Kotlin production files in :domain-vocabulary.
- Traced C1CurriculumRepository usages to implementation bodies and checked the public declarations that expose the affected modules' types.
- Checked all current direct consumers' Gradle declarations for their own :data-app dependency.
- Source assertions verify the three API-to-implementation changes, retained direct dependencies, and documentation links.
- Gradle dependency resolution, Kotlin compilation, unit tests, lint, and runtime tests have not been run in this GitHub-API-only environment.

This is a focused API-boundary cleanup, not completion of the repository-wide technical-debt audit.