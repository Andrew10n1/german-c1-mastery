# Themes, visuals, and motion

## Theme system

Source paths below are relative to `app/src/main/java/com/example/`.

`GermanC1Theme` provides Material colors, typography, shapes, status/navigation bar contrast, and a `LocalVibePalette` for custom visual tokens. The selected theme is persisted by `MainViewModel` and applied at the app root.

The four `AppVibeTheme` identities are:

| Theme | Visual identity | Shape style | Personality |
|---|---|---|---|
| `PORSCHE_911` | Dark graphite, Guards Red, teal/telemetry accents | Weissach gallery | Precision instrument: sharp corners, tachometer rings, stopwatch numerals, telemetry grid |
| `AMG_RED` | Dark carbon, performance crimson, Petronas teal | Affalterbach performance | Aggressive: carbon texture, angular cards, bold condensed type, hard-edged glow |
| `MERCEDES_EQ_CYAN` | Midnight navy, electric cyan, sky-blue | EQ aurora | Future: soft diffuse glow, thin lines, glassy airy cards, light type |
| `BVB_DORTMUND` | Pitch black, Signal Yellow, amber | Signal Iduna | Fan energy: chunky rounded cards, big loud type, playful |

All four palettes currently declare a dark appearance. Colors, surfaces, accents, hero imagery, and corner radii are defined in `ui/theme/Color.kt`; `ui/theme/Theme.kt` animates palette transitions and provides the theme to Compose. Theme-specific icons are mapped in `ui/icons/VibeIconSet.kt`.

## Design-system contract (theme differentiation)

**Base style — shared by all four themes.** The reference is a dark, glowing, card-and-stats language: dark canvas with a radial accent glow, glassy cards, glanceable stat panels, one glowing primary CTA per screen. The base never changes between themes; personalities layer on top of it. A theme is NOT a recolor.

**Differentiation tokens.** Each theme differentiates on five token groups, all flowing from `VibeVisualStyle` / `VibePalette` — never from per-theme `if` branches in screens:

1. **Shape scale** (corner radii, wired via `shapesForVibe`). Radii must match the personality, not just differ: Porsche sharpest, AMG angular, BVB chunky-round, EQ softest.
2. **Typography voice.** Per-theme font voice for display/labels/numerals (e.g. mono telemetry numerals for Porsche, heavier condensed weights for AMG, lighter airy weights for EQ, oversized black display for BVB), provided as a theme-driven typography, not a single shared `Typography`.
3. **Icon glyph set.** Already per-theme via `iconSetFor(theme)`; all iconography must go through `ThemeIcon`.
4. **Backdrop texture.** Per-theme canvas layer behind content (telemetry grid / carbon weave / aurora glow / pitch zones), theme-keyed rather than keyed to hardcoded colors.
5. **Glow and elevation intensity.** Per-theme shadow/glow strength for hero cards and primary buttons (EQ diffuse-strong, BVB loud, AMG hard-edged, Porsche restrained).

**Rules for screens.** Screens and ds primitives consume `MaterialTheme.shapes`, `ThemeIcon`, `LocalVibePalette` tokens and the ds primitives in `ui/ds/DesignSystem.kt`. Screens must not hardcode corner radii, fonts, theme colors or per-theme branches; a new theme must be declarable by adding tokens alone. Test proof lives in the [theme regression matrix](../qa/theme-regression-matrix.md): every screen, every theme, screenshots attached.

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
