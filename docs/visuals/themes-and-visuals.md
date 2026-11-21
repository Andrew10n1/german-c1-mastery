# Themes, visuals, and motion

## Theme system

Source paths below are relative to `app/src/main/java/com/example/`.

`GermanC1Theme` provides Material colors, typography, shapes, status/navigation bar contrast, and a `LocalVibePalette` for custom visual tokens. The selected theme is persisted by `MainViewModel` and applied at the app root.

The four `AppVibeTheme` identities are:

| Theme | Visual identity | Shape style |
|---|---|---|
| `PORSCHE_911` | Dark graphite, Guards Red, teal/telemetry accents | Weissach gallery |
| `AMG_RED` | Dark carbon, performance crimson, Petronas teal | Affalterbach performance |
| `MERCEDES_EQ_CYAN` | Midnight navy, electric cyan, sky-blue | EQ aurora |
| `BVB_DORTMUND` | Pitch black, Signal Yellow, amber | Signal Iduna |

All four palettes currently declare a dark appearance. Colors, surfaces, accents, hero imagery, and corner radii are defined in `ui/theme/Color.kt`; `ui/theme/Theme.kt` animates palette transitions and provides the theme to Compose. Theme-specific icons are mapped in `ui/icons/VibeIconSet.kt`.

## Visual learning and session elements

Visual learning is implemented in reusable components and session beats, not only in the theme layer. Current component families include:

- Grammar diagrams and infographics: `VisualGrammarDiagrams.kt`, `VisualInfographics.kt`.
- Visual memory and imprint cards: `VisualMemoryCard.kt`, `ImprintVisualComponents.kt`, `ImprintRepoDiagrams.kt`.
- Story and unit experiences: `VisualStoryModule.kt`, `VisualStoryLearningComponents.kt`, `UnitVisualLearningExperience.kt`.
- Telemetry and audio visualizers: `VisualTelemetryGraphs.kt`, `VoiceWaveformVisualizer.kt`.
- Session integration: `ThemedSessionWrapper.kt`, `VisualSessionBeat.kt`, `DailyBeatVisualCards.kt`, and `SessionVisualBlueprintBeat.kt`.

Use the shared palette and existing component patterns rather than hard-coding theme colors in screens. A visual metaphor should reinforce the learning objective and must not be the only way to understand a state or instruction.

## QA and accessibility

The theme matrix is a pending manual test plan, not evidence that every screen has been visually checked. Run it across all four themes and record screenshots/device/build details. Also test text scaling, contrast, TalkBack order/labels, touch targets, and selected states that do not rely on color alone.

See [Theme regression matrix](../qa/theme-regression-matrix.md) and [Device QA checklist](../qa/device-checklist.md).
