# Change log, 24 November 2026 (Europe/Berlin): integration gaps, controllers, TTS fallback

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.

> **Historical implementation snapshot:** the 25 Nov wiring audit removed
> `FlowController` and `ActivityController` as unused stubs. `SessionController` remains wired;
> some transition/lifecycle logic still belongs to `SessionPlayerScreen`. See
> [`master-spec-traceability.md`](../qa/master-spec-traceability.md) for the reconciled status.

## Implemented, build-verified, not device-verified

### Controller split + "UI renders state, not logic" (§34/§35)
- New `domain/engine/SessionController.kt`: owns the session state machine previously held in
  `SessionPlayerScreen` — active beat, completed/skipped ids, pause/hint, idempotent
  `completeBeat()`/`skipBeat()`, ETA. Plain Kotlin, unit-testable without Compose.
- New `domain/engine/FlowController.kt`: pure transition logic (`nextBeatId`,
  `validateTransition`, `isStintDone`, `etaMinutes`).
- New `domain/engine/ActivityController.kt`: interface for session lifecycle side effects.
- `SessionPlayerScreen` now delegates to the controllers and renders state only. `DuInsights`
  and `StoryRoute` already delegated their decisions to `ProficiencyTrendEngine` /
  `StoryAdvancePolicy` respectively; residual stage-state in `VisualSessionBeat` remains.

### Writing revision loop wired into the UI (§17)
- `MainViewModel.evaluateWriting` now routes round 1 through
  `diagnosticController.submitWritingDraft()` (`WritingRevisionLoop.firstRound`) and revisions
  through `submitWritingRevision()` (`revisionRound`), with tracked `WritingRevisionRound`
  state and per-prompt reset. Previously the first round used the blind one-shot evaluator and
  revisions used a synthetic dummy round.

### Grammar modules reachable (§18)
- `C1CurriculumRepository.getModuleForPillar` rotates deterministically across all modules of a
  pillar; `VisualSessionBeat` falls back to `getModulesForPillar` selected by beat-id hash.
  `mod_relativsatz` and `mod_passiv` (both SATZGEFUEGE) are no longer shadowed by
  `mod_satzgefuege`.

### Media honesty + feed-id safety (§11)
- `PodcastRssClient.feedForId` is nullable with a strict `requireFeedForId` variant; unknown or
  empty mission feed ids fail honestly via `Result.failure` instead of an uncaught exception.
  `LiveMediaIntegrityTest` updated to use the strict variant.
- `VisualSessionBeat` "ECHTES HÖRVERSTEHEN" badge only renders when `authenticityVerified &&
  audioUrl.isNotBlank()`; otherwise "HÖRVERSTEHEN (externer Feed)" plus a no-audio note.
- Mediation beats: `beatHasRenderableContent` now accepts `mediationScenario`, and
  `renderVisualSituationBeat` renders the mediation source/recipient/pitfalls/model card.

### TTS model fallback (§16/§36)
- `GeminiApiClient` adds `TTS_MODEL_FALLBACK` (`gemini-3.5-flash-tts`), `ttsFallbackChain()`,
  and `generateSpeechWithModel()`; `generateSpeech()` retries on 503/429 across the chain,
  mirroring the text fallback.

### In-app study card for video / podcast / reference sources (§12)
- `ExploreScreen` now routes VIDEO, PODCAST and LEARNING_REFERENCE resources to an in-app
  `ResourceStudyCard` instead of only opening the browser. The curated German fields
  (`summaryDe`, `roleDe`, `sessionUseDe`) render via `TappableGermanText` so a tap translates
  the word and the existing `WordMeaningSheet` saves it to the vocab training list. The external
  source stays one tap away; no video transcript is fabricated (providers expose none).

### AI-voice playback for blank-feed missions (§11/§15)
- `HybridC1AudioController.speakMissionTranscript()` synthesizes speech from a mission's
  clearly-labelled fictional transcript in cached chunks (`playLocalWavSequence`).
  `VisualSessionBeat.renderVisualMediaBeat` now shows a "KI-HÖRBEISPIEL" card with play/stop,
  loading and progress for missions that have no real feed, honest about being AI-generated
  (not authentic radio). The transcript remains tappable for translation + vocab saving.
- Fixed DLF "Der Tag" feed URL in `PodcastRssClient` (old `der-tag-100.xml` returned 404;
  now uses the verified `podcast-104.xml`).

### Connected daily session + AI Coach Debrief (owner spec 24 Nov, MASTER-SPEC §7.8–7.20)
- New `domain/engine/DailySessionPlanner.kt`: pure engine for the seven-phase loop
  (Discover→Input→Language→Listen→Produce→Refine→Retain) around one topic + one authentic anchor.
  Duration variants 15/25/35/45–60 with exact phase budgets, six session profiles with time
  reallocation, weekly rhythm with adaptive override, and the 30/25/20/15/10 weighted selection
  with a "do not overcorrect" rule (a single weak observation is halved).
- `DailySessionBeat` gains `sessionPhase`, `sessionProfileId`, `sessionObjectiveDe`,
  `sessionAnchorId`. `StintSequenceOptimizer` stamps these via the planner after EVPM ranking —
  metadata only, ordering unchanged.
- `domain/engine/CoachDebriefEngine.kt`: evidence-based debrief with the six feedback elements,
  a visible "Mein Plan für dich", and `applyResponse` for Ja/Anpassen/Feedback — recalculates the
  plan without dropping learning data and reframes disagreement as retrieval failure.
- `PostSessionAdaptationSummary.coachDebrief`; dedicated `CoachDebriefScreen` + `ROUTE_DEBRIEF`
  navigation, opened from a CTA on `StintCompletedCard`. `MainViewModel.recordCoachPlanResponse`
  logs the response and rebuilds the next session on adjustment.
- Spec added as MASTER-SPEC §7.8–7.20 and traceability rows marked NOT ASSESSED/PARTIAL pending
  device verification.

### UX & Visual Redesign (owner 24 Nov, MASTER-SPEC §47) — requirements + applied
- Added §47 to MASTER-SPEC as the definitive direction: five destinations **Heute · Entdecken ·
  Üben · Coach · Profil**, Editorial Intelligence identity, navigation behavior, editorial layouts,
  Üben practice hub, Coach intelligence center, immersive session layouts, debrief ending, Profil
  library+settings, shared components, motion rules, light mode, density rules, menu map, roadmap.
  Cross-references at MASTER-SPEC top, §05, §27/28, RELEASE_NOTES make superseding explicit.
- **Navigation applied:** new `ROUTE_UBEN`/`ROUTE_COACH` primary destinations with dock labels
  Üben/Coach; `UebenHubScreen` (spontaneous speaking lead + Hören/Lesen/Dialoge/Schreiben/
  Sprachgefühl) and `CoachHubScreen` (Rückblick/Lernprofil/Lernplan/Gespräch, from real debrief/
  decisionFeed/skillEvidence/nextStintPreviewTitles). Old speak/progress screens remain sub-screens;
  `dockRouteFor` maps roadmap→coach, speak→uben; rail selection fixed; device tests click through
  the Üben hub via tag `uben_spontaneous_speaking`.
- **Light mode applied:** `ThemeMode` (SYSTEM/DARK/LIGHT) persisted via `ContentPrefs.THEME_MODE`;
  `darkVibePalette()`/`lightVibePalette()` (warm paper #F7F5EE, ivory #FFFDF7, charcoal #1A1D20,
  controlled accent) selected by `appVibePalette(isDark)`; `GermanC1Theme(darkTheme=...)` resolves
  System via `isSystemInDarkTheme()`; Appearance pills in Profil; accent override recomputes
  `onPrimaryAccent`. Default stays dark so existing golden images/tests are unchanged.

### Immediate §47 follow-ups (same day)
- **Session header**: `ThemedSessionWrapper` now takes `activeBeat` from `SessionPlayerScreen` and
  renders "DEINE SESSION", phase label (e.g. "Sprachgefühl"), `NN / 07` position, profile pill
  and the one session objective — consuming the metadata the planner stamps on beats (§47.8).
- **Duration picker**: `CoachHomeScreen` now offers 15/25/35/45/60 (was 10/15/25/35/45), with the
  default snapped to the nearest option. Matches `DailySessionPlanner` budgets (§7.9/§47.9).
- **Heute editorial strip**: "Entdecke etwas Neues" now shows up to two curated module cards side
  by side (≤2 secondary cards, one CTA) — §47.4 density rules.
- **Profil library split**: new "Meine Bibliothek" section with Wortschatz, Lesezeichen, Verlauf,
  Meine Notizen and Wiederholung, distinct from "Einstellungen" (§47.10); wired to existing
  surfaces from MainActivity.

### Premium visuals / less text (same day)
- New `ui/theme/HeroArt.kt`: `heroArtFor(AccentStyle)` maps the four styles to real bundled
  photography (studio / vermilion cockpit / lagoon cyan / saffron pitch); `categoryArtFor(topic)` maps practice
  topics to the visual assets. No generated decoration, no stock.
- `UebenHubScreen` and `CoachHubScreen` heroes now use `DsHeroCard(topArt = heroArtFor(style))`
  with `particleDrift`; accent style wired from MainActivity. Coach hub section tabs are
  icon+label pills and skill rows use `DsLinearProgress` bars instead of bare numbers.
- `CoachDebriefScreen`: visual celebration header (progress ring + check glyph + particle drift),
  `DsIconChip` per feedback element, and icon-bearing pills replacing text-only metadata.
- Heute masthead: two long explanatory sentences replaced by three icon pills (TIMER / LEARN /
  STREAK). Profil library rows gained leading `ThemeIcon` glyphs.
- Fixed two latent visual bugs: session "theater" glow now respects reduced motion; the four
  themed session backdrops in `VisualSessionBeat` compared against stale hard-coded colors and
  never rendered — now matched to the real `AccentStyle` accent colors.

## Verification
- `:app:compileDebugKotlin` — BUILD SUCCESSFUL.
- `:app:testDebugUnitTest` — BUILD SUCCESSFUL: **518 tests, 0 failures, 0 errors, 46 skipped**
  (added `DailySessionPlannerTest` 9 tests, `CoachDebriefEngineTest` 6 tests,
  `ConnectedSessionMetadataTest` 3 tests).
- `:app:assembleDebug` — reaches `:app:validateSigningDebug` then fails only because
  `debug.keystore` is absent at repo root (pre-existing signing prerequisite documented in
  README). Provide the debug/production keystore to assemble the APK.
- Compile errors encountered and fixed during the pass: nullable `String?.takeIf`, wrong
  package import for `DailySessionBeat`, declaration order of `sessionStartedAtMs`, nullable
  `activeBeatHint().ifBlank`, and the test's reliance on the previously non-null `feedForId`.

## Not done (remaining scope)
- Production signing keystore; real-device QA (§40); TTS still needs a live key to run.
- Authentic licensed reading/audio content; P0 mediation-T2 module, formal writing templates,
  authentic long-form reading, mock-exam audio; domain rebalance; accessibility/calibration
  on device. See `docs/qa/master-spec-traceability.md` for authoritative status.
