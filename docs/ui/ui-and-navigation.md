# UI and navigation

## Entry and primary flow

Source paths below are relative to `app/src/main/java/com/example/`.

`MainActivity` hosts `GermanC1AppRoot`, applies the selected theme, collects `MainViewModel` state with lifecycle awareness, and defines the Compose navigation graph.

- **Onboarding** — choose initial preferences and proceed into the learning flow.
- **Session hub** (`CoachHomeScreen`) — home surface for current learning state and actions into plan/session flows.
- **Plan** — the plan route opened from the hub flow.
- **Session** (`SessionPlayerScreen`) — present and complete session beats.
- **Profile** (`ProfileScreen`) — theme, learner settings, API configuration, and data controls.

Additional feature screens are opened from these flows rather than being primary destinations. Check `MainActivity.kt` for the live route wiring; `ui/screens/` contains screen implementations.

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
