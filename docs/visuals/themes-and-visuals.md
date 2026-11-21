# Themes, visuals, and motion

## Design system

Source paths below are relative to `app/src/main/java/com/example/`.

**The app has ONE design.** There are no switchable themes, no theme picker, no per-user theme persistence. The earlier four-way theme system (Porsche/AMG/EQ/BVB) was removed on explicit owner decision (2026-11-21).

The single signature design, derived from the owner's reference screenshots:

- Dark violet-black canvas (`#0A0A12`) with a soft radial violet glow behind content.
- Signature violet accent (`#7C5CFF`) with fuchsia (`#C65CFF`) and electric blue (`#4E8DFF`) supporting accents.
- Clean glassy cards, generous corner radii (14/18/24/30 dp via `VibeVisualStyle.SIGNATURE`), one glowing primary CTA per screen.
- Glanceable stat panels and mono telemetry numerals for timers/percentages.
- Thin-line icon glyph set (`EqGlyphs`, served via `appIconSet()`).

`GermanC1Theme` provides Material colors, typography, shapes and a `LocalVibePalette` built from `appVibePalette()` in `ui/theme/Color.kt`. All tokens (colors, surfaces, radii, glow) live there; `ui/theme/Theme.kt` provides the theme to Compose. Typography is the single `Typography` in `ui/theme/Type.kt`.

## Contract for screens

- Consume `MaterialTheme.shapes`, `ThemeIcon`, `LocalVibePalette` tokens and the ds primitives in `ui/ds/DesignSystem.kt`.
- Never hardcode hex colors, corner radii, fonts, or accent branches in screens; a token change in `Color.kt` must restyle the whole app.
- Pillar accent colors (`pillarAccentColor`) remain a learning-content signal, not a theme; they tint session stages and progress markers only.

## Visual learning and session elements

Visual learning is implemented in reusable components and session beats, not only in the theme layer. Current component families include:

- Grammar diagrams and infographics: `VisualGrammarDiagrams.kt`, `VisualInfographics.kt`.
- Visual memory and imprint cards: `VisualMemoryCard.kt`, `ImprintVisualComponents.kt`, `ImprintRepoDiagrams.kt`.
- Story and unit experiences: `VisualStoryModule.kt`, `VisualStoryLearningComponents.kt`, `UnitVisualLearningExperience.kt`.
- Telemetry and audio visualizers: `VisualTelemetryGraphs.kt`, `VoiceWaveformVisualizer.kt`.
- Session integration: `ThemedSessionWrapper.kt`, `VisualSessionBeat.kt`, `DailyBeatVisualCards.kt`, and `SessionVisualBlueprintBeat.kt`.

Use the shared palette and existing component patterns rather than hard-coding colors in screens. A visual metaphor should reinforce the learning objective and must not be the only way to understand a state or instruction.

## QA and accessibility

The regression matrix is a pending manual test plan, not evidence that every screen has been visually checked. Run it across all screens and record screenshots/device/build details. Also test text scaling, contrast, TalkBack order/labels, touch targets, and selected states that do not rely on color alone.

See [Design regression matrix](../qa/theme-regression-matrix.md) and [Device QA checklist](../qa/device-checklist.md).
