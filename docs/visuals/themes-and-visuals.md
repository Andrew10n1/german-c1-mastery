# Themes, visuals, and motion

> **Historical theme and implementation notes (19 Dec 2026, Instinct):** The named palette snapshots below are not a live choice list. Use Sonare’s current dark base, scoped skill accents, shared tokens and [visual acceptance](../quality/VISUAL_ACCEPTANCE.md).

## Update — 30 Nov 2026 (Sonare brand tokens)

- Current dark canvas: Obsidian `#111214`; card surface: Graphite `#252528`; raised surface: `#2B2C2F`; primary signal: Antique Gold `#D2A452`; text: Editorial Paper `#EEE9DF`.
- Supporting text uses warm stone `#B6AFA2`; positive learning feedback uses muted sage `#9BAF85`; Zinnober is recalibrated to `#F47D6D` for the new Graphite surface.
- The paper palette remains a reading-only surface. The four accent choices remain a profile preference over the shared base; they do not create separate layouts or full themes.
- The shared primary action now uses a solid accent surface with tactile press feedback. Decorative gradient, shimmer and colored shadow were removed from that primary button. Other media/hero treatments remain screen-specific and must still pass visual review.
- Historical lime, amber and warm-brown palette notes below describe earlier snapshots, not the current default.


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **SUPERSEDED 29 Nov 2026 — Standard accent.** "Standard (acid lime `#D5FF55`)" and
  "default acid lime" are the spec palette, not the shipped code. What ships is amber
  `#E8A33D` (ratified in the redesign directive §1.4, `8e8b955b`); Zinnober is `#F0705F`
  (was `#D64B45`, `886659c3`). The old values are kept in the body as the pre-change record.
- **Immersion effects:** `auroraWash` is being deleted screen by screen per directive §4.2
  in the finish lanes (Heute `0e3227c1`, Fortschritt `12639652`); it remains a reusable layer
  in the design system but its use is being removed.
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

> **Last status (27 Nov 2026):** the four dark accent themes and tokens below are unchanged.
> Added since: app-wide motion tokens (120–400 ms, easings) in `ui/theme/Motion.kt` with
> (Reduced-motion support removed 2 Dec 2026, Instinct — full motion always); Focus Stage session visuals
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
- Navigation has four dock destinations — Heute / Entdecken / Studio / Bibliothek — by owner order of 30 Nov 2026 (master spec §47 names five; the spec text is not yet reconciled). Coach and Profil open from Heute's masthead; Üben, Sprechen, Lesesaal, Prüfung and Fortschritt are sub-screens of Studio or Coach.
- Thin-line icon glyph set (`EqGlyphs`, served via `appIconSet()`).

`GermanC1Theme` provides Material colors, typography, shapes and a `LocalVibePalette` built from `appVibePalette()` in `ui/theme/Color.kt`. All tokens (colors, surfaces, radii, glow) live there; `ui/theme/Theme.kt` provides the theme to Compose. Typography is the single `Typography` in `ui/theme/Type.kt`.

## Contract for screens

- Consume `MaterialTheme.shapes`, `ThemeIcon`, `LocalVibePalette` tokens and the ds primitives in `ui/ds/DesignSystem.kt`.
- Never hardcode hex colors, corner radii, fonts, or accent branches in screens; a token change in `Color.kt` must restyle the whole app.
- Pillar accent colors (`pillarAccentColor`) remain a learning-content signal, not a theme; they tint session stages and progress markers only.

## Token one-offs (28 Nov 2026)

Live recount at HEAD `a1a4e36c` (Worker A, pre-device-pass code work, 28 Nov 2026).
The token system from commit `674153fe` is complete; what remains below are
deliberate one-offs, each justified at its call site with a dated comment —
not un-tokenised oversights. No new token was added for them: each value is a
single use (or a component's own default, or derived from its own geometry),
and a token for it would be a one-use scale step.

**Corner radii — 8 `RoundedCornerShape(N.dp)` sites, 12 literal `dp` arguments**
(the `DsShape.pill` definition itself, `RoundedCornerShape(99.dp)`, is the
canonical pill token, not a one-off):

- `UiPolishPrimitives.kt:163` — `26.dp`, `LuxuryGlassSurface` parameter default; its own default shape, no scale step.
- `DuInsights.kt:159,161` — `9.dp` (clip + border of the same stat cell); the cell's own radius.
- `DuInsights.kt:258,268` — `5.dp` top-only, two chart-bar sites; tied to the bars.
- `FocusStage.kt:157` — `1.dp`, near-square edge of a 40 dp bar.
- `SourceInsightVisual.kt:84` — `4.dp`, half of the 8 dp dot; derived from its size.
- `VisualStoryLearningComponents.kt:414-419` — `4.dp` square corners of a dialogue bubble's deliberate asymmetry (the 18.dp sides use `optionRadiusDp`).
- `DesignSystem.kt:138` — `99.dp` is `DsShape.pill`, the token definition; see its KDoc for why 99dp is canonical.

Parameter defaults that feed `RoundedCornerShape` are also justified in place
(a `Dp`/`Int` parameter default cannot read the palette, so it cannot use a
`VibeVisualStyle` field even where its value equals one): `TopicImage.kt:41`
`14.dp` (= `chipRadiusDp`), `FocusImmersion.kt:466` `6.dp` (=
`miniRadiusDp`), `DomainHeroes.kt:138` `10.dp` (= `tileRadiusDp`),
`DsSkeleton.kt:37` `Int 8` (= `smallRadiusDp`), `StartupSkeleton.kt:50`
`8.dp` (= `smallRadiusDp`), `PodcastTranscriptPlayer.kt:1846` `6.dp` (=
`miniRadiusDp`). Per-bar call-site radii are justified the same way:
`StartupSkeleton.kt:71,73` (`20.dp` / `16.dp`) and
`PodcastTranscriptPlayer.kt:570` (`22.dp`, half of its 44.dp bar).

Every other `RoundedCornerShape` call site uses a token
(`palette.visualStyle.*RadiusDp`, `DsShape.pill`, `DsSpace.md`), a parameter,
or a derived value (`height / 2`). Draw-scope `CornerRadius` px values are
raw-pixel canvas geometry, not dp shape tokens, and stay as-is.

**Font sizes — 9 sites, 9 literal `fontSize` arguments** outside the type scale
in `ui/theme/Type.kt` (whose `fontSize` literals *are* the scale:
`DsArticleTitle`, `DsReadingBody`, `DsReadingBodySmall`, `DsReadingBodyCompact`,
`MonoTelemetryStyle`, `Typography`):

- `VisualSessionBeat.kt:1203` — `DsReadingBody.copy(fontSize = 16.sp, lineHeight = 26.sp)`; single use, `DsReadingBody` is 17/28.
- `VisualSessionBeat.kt:1644` — `DsArticleTitle.copy(fontSize = 22.sp, lineHeight = 28.sp)`; matches `headlineMedium` except letterSpacing, left as an override rather than silently changing spacing.
- `SpeakHomeScreen.kt:856,958` — `DsReadingBody.copy(fontSize = 15.sp)` (two sites); keeps `DsReadingBody`'s 28.sp line height, unlike `DsReadingBodyCompact` (15/24).
- `ExploreScreen.kt:823` — `DsArticleTitle.copy(fontSize = 30.sp, lineHeight = 32.sp)`; single use, no scale step.
- `ExploreScreen.kt:996` — `DsArticleTitle.copy(fontSize = 16.sp, lineHeight = 21.sp)`; single use.
- `ExploreScreen.kt:1006` — `DsReadingBody.copy(fontSize = 14.sp, lineHeight = 20.sp)`; single use (`DsReadingBodySmall` is 14/22).
- `DuInsights.kt:276` — `tnumLabel.copy(fontSize = 9.sp)`; tabular chart label, below `labelSmall` (10.5.sp).
- `DomainHeroes.kt:113` — `if (compact) 8.sp else …`; compact image credit, below `labelSmall`.

Token-relative derivations are not literals and need no comment: `ArticleReader`
scales token sizes by `textScale`, `WordTapComponents` uses
`DsReadingBody.fontSize * 0.9f`.

Rule for future work: a new literal radius or font size needs either a token
(`VibeVisualStyle` radius fields, `DsShape`, `DsReadingBody*` / `Typography`)
or a dated `// No radius token (28 Nov 2026): …` / `// No type token (28 Nov 2026): …`
comment at the site saying why no token fits.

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
