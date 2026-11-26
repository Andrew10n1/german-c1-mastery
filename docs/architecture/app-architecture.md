# App architecture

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

## Data and control path

1. `C1CurriculumRepository` loads and combines bundled curriculum data through `RepoBundleLoader`, `YearExpansionLoader`, and `PersonalizedLibraryLoader`.
2. `DiagnosticController` uses the repository and Room-backed DAO to initialize state, provide practice, record evidence, and update the learner's plan.
3. `MainViewModel` exposes controller state and feature operations to Compose. Screens render that state and send explicit user actions back through the ViewModel.
4. Room stores learner progress and operational records. Optional AI and media features call their configured external services when used.

Keep presentation decisions in the UI, learning policy and evidence rules in the domain, and file/database parsing in data loaders. New cross-layer behavior should have a typed boundary rather than embedding storage or scoring logic in a composable.

## Navigation

The navigation graph is defined in `MainActivity.kt`. Its five primary destinations are **Heute** (`CoachHomeScreen`), **Entdecken** (`ExploreScreen`), **Sprechen** (`SpeakHomeScreen`), **Fortschritt** (`FortschrittScreen`), and **Profil** (`ProfileScreen`). Session, Story and Roadmap are contextual routes opened from those destinations — not extra tabs. Onboarding was removed by owner decision (22 Nov 2026); the app opens straight into Heute. Route names and actual screen wiring are authoritative in that file; update this summary when the graph changes.

## Source of truth

This is a map, not a promise that every optional pathway is enabled in every build. Confirm behavior in the source files linked above and use [Learner data flow](../data/data-flow.md) for privacy/storage details.

## Language platform boundary

The initial language-neutral contract lives in \`domain/language/LanguagePlatform.kt\`: BCP-47 language identity, script and direction metadata, open skill descriptors, configurable proficiency frameworks, versioned pack manifests and an immutable pack catalog. The active curriculum and adaptive engine remain German C1-specific. The migration gates and required compatibility strategy are documented in [Universal language platform migration](universal-language-platform.md). Do not treat the manifest contract alone as multi-language product support.
