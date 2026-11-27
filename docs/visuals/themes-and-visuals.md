# Themes, visuals, and motion

> **Last status (27 Nov 2026):** the four dark accent themes and tokens below are unchanged.
> Added since: app-wide motion tokens (120–400 ms, easings) in `ui/theme/Motion.kt` with
> `LocalReducedMotion` reading the system animation scale; Focus Stage session visuals
> (scene stages, waveform hero, anchor-morph scopes, glass backdrop, launch frame, drop-cap
> reader, draw-on charts, quiet amber celebration, power-save fallbacks, two-column stage);
> render-verified by Robolectric shot tests (`FocusStageVisualShotTest`, `DomainHeroShotTest`,
> `DomainHeroWideShotTest`, `QuellenKarteShotTest`). The `DsHeroCard` component gained a
> `contentPadding` parameter for edge-to-edge photo bands.
>
> Evening of 27 Nov (visual/UX mission): photography is now the structure of the daily loop, not
> only the roadmap — Heute's cover holds the start action (`HeroStartAction`), Üben scenario and
> review surfaces carry photo/icon covers, Entdecken falls back to `TypographicCover` when a
> source has no photograph, and every image path gained a description. Touch targets: `DsIconAction`
> (48 dp) for icon-only controls, `DsIconChip` with `contentDescription`.

## Design system

Source paths below are relative to `app/src/main/java/com/example/`.

**One dark design, four accent themes (§28).** The product is dark-only per owner decision (23 Nov 2026, re-affirmed 25 Nov 2026 when the brief-lived §47.13 light mode was removed; stored "light" preferences migrate to dark). "Dein Stil" offers four persisted accents — Standard (acid lime `#D5FF55`), Safran (`#EFC93D`), Zinnober (`#D64B45`), Lagune (`#00D2BE`) — that swap only the accent color and selected visual details. They share the same layout, typography, component structure and dark palette; theme changes never alter logo geometry, navigation or content hierarchy. Selection lives in `AccentStyle` (`ui/theme/AccentStyle.kt`), is persisted via SharedPreferences in `MainViewModel`, and is applied over the base palette in `MainActivity`. Optional themed launcher icons use activity aliases.

The signature design ("Dark Editorial Intelligence"): a premium German learning magazine crossed with an intelligent coach - not a gamified language app, not a dashboard.

- Obsidian canvas (`#101214`), graphite cards (`#1A1D20`), slate elevated surfaces (`#262A2E`).
- Editorial white text (`#F2F0E9`) with silver secondary (`#9BA1A5`).
- One signal color at a time: the selected accent (default acid lime `#D5FF55`) with dark ink (`#101214`) on it. Restraint is structural: the accent flows only through `DsMood.PRIMARY`, the hero card, and the primary CTA; supporting accents are silver, muted editorial green (`#7FB069`, success) and rare warm gold (`#E8C872`). See the [contrast audit](../qa/theme-accessibility-audit.md) — all pairs pass WCAG AA.
- Editorial typography: Spectral serif for article surfaces (headline + reading body via `DsArticleTitle` / `DsReadingBody` in `ui/theme/Type.kt`), modern sans (`SpaceGroteskFamily` / `PlusJakartaSansFamily`) for app chrome, tabular `JetBrainsMonoFamily` numerals for stats/timers.
- Clean cards with a fine hero hairline, generous corner radii (14/18/24/30 dp via `VibeVisualStyle.SIGNATURE`), one restrained glowing primary CTA per screen.
- Home is one featured daily session, not a metric grid; secondary routes use compact icon-led actions and coach rationale stays collapsed until requested. Practice uses an icon-first activity grid; discovery leads with source imagery and keeps filters in horizontal rails.
- Progress reads as a competence dashboard (Sprachgefühl / Hörverstehen / Sprechen / Grammatik).
- Navigation has five primary destinations — Heute / Entdecken / Üben / Coach / Profil — matching master spec §47; Sprechen and Fortschritt are contextual sub-screens (opened from Üben/Coach).
- Thin-line icon glyph set (`EqGlyphs`, served via `appIconSet()`).

`GermanC1Theme` provides Material colors, typography, shapes and a `LocalVibePalette` built from `appVibePalette()` in `ui/theme/Color.kt`. All tokens (colors, surfaces, radii, glow) live there; `ui/theme/Theme.kt` provides the theme to Compose. Typography is the single `Typography` in `ui/theme/Type.kt`.

## Contract for screens

- Consume `MaterialTheme.shapes`, `ThemeIcon`, `LocalVibePalette` tokens and the ds primitives in `ui/ds/DesignSystem.kt`.
- Never hardcode hex colors, corner radii, fonts, or accent branches in screens; a token change in `Color.kt` must restyle the whole app.
- Pillar accent colors (`pillarAccentColor`) remain a learning-content signal, not a theme; they tint session stages and progress markers only.

## Visual learning and session elements

Visual learning is implemented in reusable components and session beats, not only in the theme layer. Current component families include:

- **7 named reusable lesson component roles** (`LessonRoleComponents.kt`):
  - `ConceptVisual` — delegates to `ImprintMentalModelCanvas` (`ImprintRepoDiagrams.kt`) for unit mental models or `VisualConceptInfographic` (`VisualInfographics.kt`) for slide infographics; reused across `UnitVisualLearningExperience`, `LessonSummaryVisual`, and `VisualLessonDeck`.
  - `SentenceBuilder` — delegates to `InteractiveClauseSnapCard` (`ImprintRepoDiagrams.kt`) for interactive clause-assembly puzzles (non-solved initial pool safeguard + unambiguous warning/success feedback icons); reused across `VisualSessionBeat` (`pilotStage == 0`) and `UnitVisualLearningExperience` (Stage 2 `visual_toggle_inline_puzzle`), and tested via `ReusableLessonRolesTest`.
  - `SentenceTransformation` — delegates to `SentenceSurgeryVisualCard` (`ImprintRepoDiagrams.kt`) for before/after syntactic surgery with role-colored spans; reused across `UnitVisualLearningExperience` (Stage 1 surgery toggle) and `LessonSummaryVisual` (`summary_toggle_surgery` toggle rendered in `UnitVisualLearningExperience` and `VisualSessionBeat`), and tested via `BeatCardScreenshotTest.sentenceSurgeryRoleColors` and `ReusableLessonRolesTest`.
  - `GrammarHighlight` + `GrammarRoleLegend` — inline grammar role/phrase highlighting (`ImprintRepoDiagrams.kt` / `LessonRoleComponents.kt`); reused across `SentenceSurgeryVisualCard` (`ImprintRepoDiagrams.kt`) and `VisualLessonDeck` (`ExampleStage`).
  - `InteractiveExercise` — shared multiple-choice exercise renderer supporting feedback prefixes, outcome icons, retry/lock modes, and custom footers; reused across `UnitVisualLearningExperience`, `VisualLessonDeck` (`CheckStage`), `VisualSessionBeat` reading retrieval `questionBlock`, `PilotMediaQuizCard`, and `MediaProbeCard`.
  - `ReadingContext` — shared tappable reading surface wrapping `TappableGermanText` + `ReadingHighlights`; reused across `VisualSessionBeat` (pilot/long reading beat) and `ArticleReaderOverlay` (magazine reader).
  - `LessonSummaryVisual` — shared post-recall / summary synthesis card combining `ConceptVisual`, recall takeaways, and collapsed-by-default `SentenceTransformation` toggle; reused across `UnitVisualLearningExperience` and `VisualSessionBeat` (`pilotStage == 5`).
- Grammar diagrams and infographics: `VisualInfographics.kt`.
- Visual memory and imprint cards: `VisualMemoryCard.kt`, `ImprintRepoDiagrams.kt`.
- Story and unit experiences: `VisualStoryModule.kt`, `VisualStoryLearningComponents.kt`, `UnitVisualLearningExperience.kt`.
- Telemetry and audio visualizers: `VisualTelemetryGraphs.kt`, `VoiceWaveformVisualizer.kt`.
- Session integration: `ThemedSessionWrapper.kt`, `VisualSessionBeat.kt`, `DailyBeatVisualCards.kt`, and `SessionVisualBlueprintBeat.kt`.

Use the shared palette and existing component patterns rather than hard-coding colors in screens. A visual metaphor should reinforce the learning objective and must not be the only way to understand a state or instruction.

## Immersive ambience

`ui/theme/ImmersiveEffects.kt` provides three reusable, code-drawn ambience layers — `auroraWash` (slow color drift behind headers/heroes), `particleDrift` (floating accent motes over scenes) and a shimmer sheen for CTAs. `AmbientVibeBackdrop` adds a restrained, slow-moving color field to shared screen surfaces. All effects use `LocalVibePalette` tokens. Aurora and vignette effects draw beneath their content so text and controls remain crisp; the aurora uses soft radial color rather than hard-edged shapes.

## QA and accessibility

The regression matrix is a pending manual test plan, not evidence that every screen has been visually checked. Run it across all screens and record screenshots/device/build details. Also test text scaling, contrast, TalkBack order/labels, touch targets, and selected states that do not rely on color alone.

See [Design regression matrix](../qa/theme-regression-matrix.md) and [Device QA checklist](../qa/device-checklist.md).
