# App architecture

> **Update (5 Dec 2026 (Berlin), Instinct):** CI claims below about an unavailable or self-hosted runner are historical (GitHub-hosted CI is green on `40e2a3b`), the 750-entry collocation bank was removed on 4 Dec 2026, and Room is database version 26 (`AppDatabase.kt`), not 25. See [CURRENT-STATE-2026-12-05](../../docs/CURRENT-STATE-2026-12-05.md).



## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **FSRS.** Vocabulary scheduling is now FSRS (`3f9d18b7`, behind a rollout flag at 0%,
  saved-vocabulary review only; `PersonalVocabularyRepository.review()` branches to FSRS with
  results mapped onto the existing `SrsCardStateEntity` fields, no schema change).
- **Discussion producer** (`90e6a314`) and the guaranteed discussion slot (`1c913d41`).
- **Room is version 25** (`AppDatabase.kt:47`); migrations 23→24 (FK, `15f92e0f`) and 24→25
  (`discussion_turns`) landed 28 Nov.
- **NavHost motion** (`04ecf9d9`): transitions route through shared duration
  helpers. (Reduced-motion routing removed 2 Dec 2026, Instinct — the feature
  no longer exists; full motion always.)
- **`OnboardingIntroScreen` deleted** (`eb905ae3`, G11 — never wired as a first-run gate).
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

> **Last status (27 Nov 2026):** the layering below is unchanged. Additions: `PrecisionCalibration.kt`
> and `SessionPriorityPlanner.kt` (committed) in the domain engine; `DomainHeroes.kt` and the
> Focus Stage components in the UI layer; `MainViewModel.restorableSessionSkippedBeatIds()` passes
> restored skipped beats through `SessionResumePlanner`; `MainViewModel.startSessionWithDuration` has an
> overall 8 s warm-up timeout and a catch-all so the session screen always opens (`d8aa421`,
> fixes the v1.2.4 start crash); main-thread `runBlocking` sites removed and StrictMode enabled
> in debug (`8be3e7c`).
> **Dated correction (28 Nov 2026):** the Navigation section below listed the pre-§47 destinations (Sprechen/Fortschritt as tabs). The five destinations on `main` as of 28 Nov 2026 are Heute/Entdecken/Üben/Coach/Profil; Sprechen and Fortschritt are sub-screens under Üben/Coach. See `docs/ui/ui-and-navigation.md` and MASTER-SPEC §47.1.

## Runtime shape

Unless a path starts with `app/src/main/assets/`, source paths below are relative to `app/src/main/java/com/example/`.

The Android app is a Jetpack Compose application. `GermanC1App` (`@HiltAndroidApp`) initializes Hilt; `MainActivity` (`@AndroidEntryPoint`) initializes the Gemini key store, applies `GermanC1Theme`, and hosts the navigation graph. `MainViewModel` (`@HiltViewModel`) exposes screen state and user actions as lifecycle-aware flows. It delegates learning decisions and persistence to `DiagnosticController`. `di/AppModule` provides the Room database singleton.

The main layers are:

| Layer | Responsibility | Main locations |
|---|---|---|
| App and navigation | Activity setup, DI (`GermanC1App`, `di/AppModule`), routes, and shared screen state | `MainActivity.kt`, `GermanC1App.kt`, `di/AppModule.kt`, `ui/MainViewModel.kt` |
| UI | Compose screens, reusable components, icons, and theme | `ui/screens/`, `ui/components/`, `ui/icons/`, `ui/theme/` |
| Domain | Learning models, evidence rules, adaptive planning, and controller decisions | `domain/model/`, `domain/engine/` |
| Data | Curriculum asset parsing, local Room database, and resource discovery | `data/curriculum/`, `data/local/`, `data/resource/` |
| Services | Gemini and speech/audio integrations | `ai/`, `audio/` |

### Gradle UI modules

The Compose sources are split into Android library modules to keep Kotlin compiler units bounded:

- `ui-components` owns shared design-system primitives and cross-feature UI, including the tappable German reading surface.
- `ui-media` owns the podcast/transcript and video players and depends on `ui-components`.
- `ui-visual-learning` owns lesson visuals and lesson-specific interaction components and depends on `ui-components`.
- `app` assembles screens and depends on all three UI modules.

The dependency direction is one-way from feature UI modules to shared UI; the shared module does not depend on either feature module.

## Data and control path

1. `C1CurriculumRepository` loads and combines bundled curriculum data through `RepoBundleLoader`, `YearExpansionLoader`, and `PersonalizedLibraryLoader`.
2. `DiagnosticController` uses the repository and Room-backed DAO to initialize state, provide practice, record evidence, and update the learner's plan.
3. `MainViewModel` exposes controller state and feature operations to Compose. Screens render that state and send explicit user actions back through the ViewModel.
4. Room stores learner progress and operational records. Optional AI and media features call their configured external services when used.

Keep presentation decisions in the UI, learning policy and evidence rules in the domain, and file/database parsing in data loaders. New cross-layer behavior should have a typed boundary rather than embedding storage or scoring logic in a composable.

## Navigation

The navigation graph is defined in `MainActivity.kt`. Since the owner's 30 Nov 2026
order its dock has **four** destinations — **Heute** (`CoachHomeScreen`),
**Entdecken** (`ExploreScreen`), **Studio** (`StudioScreen`) and **Bibliothek**
(`BibliothekScreen`) — from `MainActivity.topDestinationsFor`. **Coach**
(`CoachHubScreen`) and **Profil** (`ProfileScreen`) are no longer dock tabs: both open
from the masthead line on Heute. **Üben** (`UebenHubScreen`), Sprechen
(`SpeakHomeScreen`), Prüfung (`ExamSimulationScreen`), Lesesaal
(`ReadingLibraryScreen`) and Fortschritt (`FortschrittScreen`) are sub-screens of
Studio or Coach (`MainActivity.dockRouteFor`). Session, Story and Roadmap are
contextual routes opened from those destinations — not extra tabs. Onboarding was
removed by owner decision (22 Nov 2026); the app opens straight into Heute.

This four-destination shell supersedes MASTER-SPEC §47.1's five destinations as
written; reconciling the spec text is an open item, and the deviation and its
evidence are recorded in [`../ui/ui-and-navigation.md`](../ui/ui-and-navigation.md)
and [`../qa/master-spec-traceability.md`](../qa/master-spec-traceability.md). Route
names and actual screen wiring are authoritative in `MainActivity.kt`; update this
summary when the graph changes.

## Source of truth

This is a map, not a promise that every optional pathway is enabled in every build. Confirm behavior in the source files linked above and use [Learner data flow](../data/data-flow.md) for privacy/storage details.
