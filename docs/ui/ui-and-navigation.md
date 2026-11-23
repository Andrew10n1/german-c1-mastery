# UI and navigation

## Entry and primary flow

Source paths below are relative to `app/src/main/java/com/example/`.

`MainActivity` hosts `GermanC1AppRoot`, applies the selected theme, collects `MainViewModel` state with lifecycle awareness, and defines the Compose navigation graph.

Five primary destinations (`MainActivity.topDestinationsFor`):

- **Heute** (`CoachHomeScreen`) — personalized daily home: featured session, adaptive focus, due-review preview, weakness, quick-speaking, prominent resume.
- **Entdecken** (`ExploreScreen`) — authentic content, saved resources, native article reader.
- **Sprechen** (`SpeakHomeScreen`) — live roleplay, naturalness coach with mandatory reformulation + transfer, argumentation/discussion and scenario-simulation cards.
- **Fortschritt** (`FortschrittScreen`) — skills, evidence, weekly progress report, trends.
- **Profil** (`ProfileScreen`) — themes ("Dein Stil"), learner settings, reminders/quiet hours, privacy/accessibility, data controls.

Contextual routes, not tabs: **Session** (`SessionPlayerScreen` — pause/skip/hint/ETA, activity-owned beats), **Story** (`StoryRoute`), **Roadmap** (`RoadmapPathScreen`). Onboarding was removed by owner decision (22 Nov 2026); the app opens straight into Heute. Check `MainActivity.kt` for the live route wiring; `ui/screens/` contains screen implementations.

## State and actions

`MainViewModel` is the UI boundary for state exposed by the controller, evaluations, resource discovery, and preferences. Composables should render the supplied state and invoke callbacks for user intent. Keep network/database work outside composables and represent loading, success, and error states explicitly.

## Main source locations

- `MainActivity.kt` — navigation and top-level screen composition.
- `ui/MainViewModel.kt` — UI state and action orchestration.
- `ui/screens/` — screen-level flows.
- `ui/components/` — reusable cards, controls, visual lessons, and audio interactions.
- `ui/icons/` — app icon definitions and theme-specific mappings.
- `ui/theme/` — Material theme, palette, typography, and shared design primitives.

## UI change checks

- Verify both entry and return navigation for a screen.
- Cover loading, empty, success, and error states where the feature supports them.
- Keep labels and accessibility semantics attached to controls and theme-independent meaning.
- Check long text and font scaling on a smaller device; visual verification is tracked in the [device checklist](../qa/device-checklist.md).
