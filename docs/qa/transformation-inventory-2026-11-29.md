# Transformation inventory — German C1 Mastery (Phase 1, directive §2/§24)

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

This inventory's base is `37a7a6f7` (29 Nov 2026, morning). The closures below landed after
that base; the inventoried counts are unchanged (30 surfaces, 20 gaps G1–G20 + G21) — this
section only records what closed.

- **G1 fixed** (`b33b785d`, 28 Nov): transcript word-tap now invokes `onWordTapped`. UNVERIFIED
  on device.
- **G2 fixed** via G2a (`b95dbf21`, play button moved below the header) + G2b (`04702715`,
  video buffering fix). Both UNVERIFIED on device.
- **G3 — 269/270 fixed** (`a7ac5317`, 29 Nov): 270 unresolved-reference sites in 32 files,
  269 fixed; 1 error remains (`VocabularySourcesTest.kt:48/53`, `col_ges_095`), blocked on a
  `C1Pillar` taxonomy decision.
- **G5 summary updated** (`6ece95a3`, 28 Nov) — the "Not fixed here" note in
  `device-pass-summary-2026-11-28.md` was superseded by the G5 update.
- **G9 decision record landed** (`373cb4f5`, 29 Nov): `docs/qa/session-stage-legibility-2026-11-29.md`.
- **G11 deleted** (`eb905ae3`): `OnboardingIntroScreen` (never wired as a first-run gate).
- **G20 deleted** (`c7928495`): Explore fallback deleted.
- **GlowHero deleted** (`a61460ff`, 29 Nov): confirmed unreferenced.
- **Finish lanes landed** (29 Nov): Entdecken `9af42af7`, Lesen/Hören/video `dc6a3b9f`, Heute
  `0e3227c1`, Sprechen `887a70a0`, grammar `74ddf89a`, reflective `12639652`, Üben `373cb4f5`.
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

**Date:** 29 Nov 2026 · **Repo:** `Andrew10n1/german-c1-mastery`, branch `main`
**Base HEAD:** `37a7a6f7` ("Add PodcastPlayerCard scroll regression test (29 Nov 2026, visual pass)",
2026-11-28T23:41:10Z) — verified live via `list_commits` at inventory time (96 commits since audit HEAD `3ce0aa4`).
**Method:** read-only against code. Live code read via GitHub MCP `get_file_contents` (directory listings +
full-file fetches, saved and grepped locally) and repo-scoped `search_code` at HEAD `37a7a6f7`.
No code edits, no file deletions, no build, no emulator, no device, no screenshots claimed.
**Reference:** user-uploaded screenshot `workspace/user/files/1000398713_0_pnf1.jpg`
("Help Request / The experience we want": Article reader — "Editorial typography, immersive reading";
Audio player — "Expressive artwork, waveform, elegant", with "Explore this" / "Save Moment" buttons;
Video player — "Immersive viewing, unobtrusive…"). Viewed for this inventory; the standard applies to
the WHOLE app, not just the players. Prior verdicts reused, not re-derived: the design-standard audit
(`files/design-standard-audit.md`, HEAD `96d5f9f4`) and `implementation-progress.md` (read in full, 394 lines).

**Concurrent-work warning:** HEAD moved twice during this inventory (`cfe3b3e4` → `03e2a88f` →
`37a7a6f7`) while the visual pass landed items 1–3. All file:line evidence below was re-checked
against the final HEAD `37a7a6f7` where a file changed; directory listings taken at the intermediate
HEAD `2396fd8f` were spot-verified unchanged at `37a7a6f7` for the files this inventory cites
(README blob `0b9dc246` matched the `cfe3b3e4` record; `CoachHomeScreen.kt`, `PodcastTranscriptPlayer.kt`,
`RoadmapPathScreen.kt`, `docs/qa/device-build-verification-2026-11-29.md` re-fetched at `37a7a6f7`).

**Status words used below:** ALIGNED = meets the reference standard on code evidence (device/screenshot
verification still pending unless stated); PARTIAL = standard work landed on part of the surface;
NOT STARTED = no transformation evidence found in code or log; VISUAL PASS = owned by the running
visual pass, verify in place, do not re-implement.

## 1. Route inventory (NavHost — `app/src/main/java/com/example/MainActivity.kt`)

`NavHost` at `MainActivity.kt:387`, `startDestination` Heute (`ROUTE_HUB`, `:430`) unless a reminder
deep-links to Üben. `TopLevelRouteSet` (`:164–172`): hub, explore, uben, coach, profile, roadmap, session.
Top destinations (`topDestinationsFor`, `:119`): Heute / Entdecken / Üben / Coach / Profil.
Route constants at `:97–118`.

| # | Route | Destination (file:line in MainActivity.kt) | Screen file |
|---|---|---|---|
| 1 | `hub` ("Heute") | `composable(ROUTE_HUB)` :430 → `CoachHomeScreen` | `ui/screens/CoachHomeScreen.kt:64` |
| 2 | `explore` ("Entdecken") | `composable(ROUTE_EXPLORE)` :456 → `ExploreScreen` | `ui/screens/ExploreScreen.kt:124` |
| 3 | `lesesaal` | `composable(ROUTE_LESESAAL)` :482 → `ReadingLibraryScreen` | `ui/screens/ReadingLibraryScreen.kt:135` |
| 4 | `uben` ("Üben") | `composable(ROUTE_UBEN)` :497 → `UebenHubScreen` | `ui/screens/UebenHubScreen.kt:45` |
| 5 | `coach` | `composable(ROUTE_COACH)` :517 → `CoachHubScreen` | `ui/screens/CoachHubScreen.kt:51` |
| 6 | `ai_training` | `composable(ROUTE_AI_TRAINING)` :554 → `AiTrainingScreen` | `ui/screens/AiTrainingScreen.kt:42` |
| 7 | `speak` | `composable(ROUTE_SPEAK)` :571 → `SpeakHomeScreen` | `ui/screens/SpeakHomeScreen.kt:84` |
| 8 | `fortschritt` | `composable(ROUTE_FORTSCHRITT)` :598 → `FortschrittScreen` | `ui/screens/FortschrittScreen.kt:66` |
| 9 | `session?startIndex={startIndex}` | `composable(route = ROUTE_SESSION)` :616 → `SessionPlayerScreen` | `ui/screens/SessionPlayerScreen.kt:85` |
| 10 | `debrief` | `composable(ROUTE_DEBRIEF)` :763 → `CoachDebriefScreen` | `ui/screens/CoachDebriefScreen.kt:58` |
| 11 | `story/{scenarioId}` | `composable(route = ROUTE_STORY)` :784 → `StoryRoute`/`StoryPlayerScreen` | `ui/screens/StoryRoute.kt:27`, `StoryPlayerScreen.kt:41` |
| 12 | `roadmap` | `composable(ROUTE_ROADMAP)` :799 → `RoadmapPathScreen` | `ui/screens/RoadmapPathScreen.kt:68` |
| 13 | `exam` | `composable(ROUTE_EXAM)` :868 → `ExamSimulationScreen` | `ui/screens/ExamSimulationScreen.kt:65` |
| 14 | `paywall` | `composable(ROUTE_PAYWALL)` :906 → `PaywallScreen` | `billing/PaywallScreen.kt` |
| 15 | `legal/{document}` | `composable(route = ROUTE_LEGAL)` :919 → `LegalDocumentScreen` | `legal/LegalDocumentScreen.kt` |
| 16 | `placement` | `composable(ROUTE_PLACEMENT)` :929 → `PlacementScreen` | `ui/screens/PlacementScreen.kt:21` |
| 17 | `profile` ("Profil") | `composable(ROUTE_PROFILE)` :936 → `ProfileScreen` | `ui/screens/ProfileScreen.kt:110` |

Üben hub routing (verified `MainActivity.kt:497–516`): spontaneous speaking → `speak`; listening → `session`;
reading → `lesesaal`; writing → `session`; grammar → `roadmap`; dialogue → `speak`; drill → `ai_training`.
Coach hub routing (`:517–553`): debrief → `ROUTE_DEBRIEF`; progress → `fortschritt`; talk-to-coach → `speak`;
roleplay day → `story/{contentId}`, else → `roadmap`; AI training → `ai_training`.

## 2. Screen inventory with per-screen status (30 surfaces: 17 routes + 13 sub-surfaces)

### 2.1 Top destinations

| Surface | File:line | Status | Evidence |
|---|---|---|---|
| Heute (CoachHomeScreen) | `ui/screens/CoachHomeScreen.kt:64` | PARTIAL | `C1RadarChart` wired in place (import `:33`, usage `:465`, commit `03e2a88f` — VISUAL PASS, verify don't re-implement); `DsSkeletonLines` `:434`, `DsStateView` `:439`; `HomeStatRow` `:480`; deterministic hero variety + a11y descriptions landed earlier. No evidence of a full Heute redesign beyond these. |
| Entdecken (ExploreScreen) | `ui/screens/ExploreScreen.kt:124` | PARTIAL (audio ALIGNED) | Native `PodcastAudioSheet` (`:1229`, `ModalBottomSheet` `:1240`) + `PodcastPlayerCard`; square artwork, "Moment speichern" (`PodcastTranscriptPlayer.kt:763`), `onExploreThis` (`:237`, `:754–757`); `WordMeaningSheet` `:785`; `DsStateView` `:569`; `CircularProgressIndicator` `:245` (legacy spinner still present alongside `DsStateView`). Open: word-tap defect G1, device failures G2, card fallback G20. |
| Üben (UebenHubScreen) | `ui/screens/UebenHubScreen.kt:45` | PARTIAL | Hero/category a11y descriptions (Phase 2, `0a965402`); `DsStateView` empty `:297`; SRS deck wiring (SemanticMap/CollocationWeb/WordFormation into deck). No full Üben redesign evidenced. |
| Coach (CoachHubScreen) | `ui/screens/CoachHubScreen.kt:51` | PARTIAL | Rückblick empty → `DsStateView(EMPTY)` `:195`, loading/error `DsStateView` `:129` (Phase 2, `87f76359`). No full Coach redesign evidenced. |
| Profil (ProfileScreen) | `ui/screens/ProfileScreen.kt:110` | PARTIAL | Credits reader wired: "Bildnachweise" `DsGhostAction` `:804` → `onOpenLegal("credits")` (legal text `:797`); `SavedWordsCard` `:966`, `ProgressionCard` `:1234`, `StylePill` `:1166`; `AlertDialog` `:930` (only `AlertDialog` found in the screen files fetched). No full Profil redesign evidenced. |

### 2.2 Sub-screens and session surfaces

| Surface | File:line | Status | Evidence |
|---|---|---|---|
| Lesesaal / Reading library | `ui/screens/ReadingLibraryScreen.kt:135` | PARTIAL | `LibraryLoadingFrame` `:665` (`DsSkeletonLines` `:673`), `LibraryEmptyFrame` `:688`, `LibraryErrorFrame` `:699` (`DsStateView` `:690`/`:701`); `PassageReader` `:424`, `MarginQuestionCard` `:562`, `DomainRail` `:290`, `LibraryMasthead` `:251`. |
| Article reader | `ui/screens/ArticleReader.kt:251` (`ArticleReaderOverlay`), `ArticleOpeningStage` `:109` | ALIGNED | Section headings live: `isSectionHeading` `:827` (`isMarkedHeading` `:813`, `looksLikeHeading` `:815`), commit `d579e15f`; hero scrims raised `22b1e3c4`; drop cap + immersive mode + tappable words (`WordMeaningSheet` `:790`); `DsStateView` `:541`/`:553`. Residual: real-photo brightness unmeasured (G17). Not a NavHost route — rendered from Explore's `articleReaderState`. |
| Audio sheet + player card | `ui/screens/ExploreScreen.kt:1229` (`PodcastAudioSheet`); `ui/components/PodcastTranscriptPlayer.kt` (`PodcastPlayerCard`) | ALIGNED except G1/G2 | Square artwork + Explore/Save Moment + cue waveform (`6d5ccb65`); scrollable root `verticalScroll(rememberScrollState())` `:473` + bounded nested transcript `LazyColumn` `:1207` (`2396fd8f`); scroll regression test (`37a7a6f7`). VISUAL PASS file — do not re-implement; G1/G2 fixes are lane C (see §9). |
| Video player | `ui/components/VideoLearningPlayer.kt` (`VideoStage`, `VideoOverlayControls` `:769`) | PARTIAL (overlay ALIGNED) | On-frame auto-hiding overlay live: `controlsVisible` `:611`, auto-hide `LaunchedEffect` `:617–621`, `VideoOverlayControls` `:686`; F0 title fix + N1 Failed → provider embed (`1d676e71`). Native NOT universal: `PublisherMediaPage` WebView / static cover remain for unresolvable sources (G8); 2 device failures (G2). |
| Roadmap / skill path | `ui/screens/RoadmapPathScreen.kt:68` | VISUAL PASS — DONE | Reduced motion unified on shared helper: `import …LocalReducedMotion` `:58`, `LocalReducedMotion.current` `:80` with comment citing `Motion.kt`'s `rememberReducedMotion()` (`e4723771`); `StageHeaderCard` `:154`, `RoadmapNodeRow` `:216`, `RoadmapNodeCircle` `:287`, `DottedConnector` `:397`. Verify in place; excluded from lanes (§8). |
| Session player | `ui/screens/SessionPlayerScreen.kt:85` | PARTIAL | `DsStateView` `:318`, `DsSkeletonLine` `:420–422`; visual-support rendering via `VisualSessionBeat`; controller-split minimal slice (`SessionPlayerTransitions.kt`, `f3636695`); TTS timeouts (`7390b9a5`). Open: session-stage backdrop contrast (G9). |
| Session beats (visual) | `ui/screens/VisualSessionBeat.kt:191` | PARTIAL | Renders `LISTENING_FOCUS` / `ARGUMENT_MAP` / `SPEAKING_SCAFFOLD` cards + grammar/semantic via deck/`VisualMemoryCard` (`9e1eaeb9`); `VisualBeatEmptyCard` `:494`, `VisualBeatTopBar` `:538`, `AdaptiveProductionPracticeCard` `:1584`, `MediaProbeCard` `:2191`; `CircularProgressIndicator` `:1549` (writing-eval loading `:1825`). |
| Lesson deck | `ui/screens/VisualLessonDeck.kt:93` | PARTIAL | `SeeStage` `:219`, `CompressStage` `:233`, `WordTile` `:277`, `ExampleStage` `:294`, `TrapStage` `:318`, `CheckStage` `:346`. Visual-learning library wired, no redesign evidence beyond that. |
| Themed session wrapper | `ui/screens/ThemedSessionWrapper.kt:48` | PARTIAL | `SessionAmbientBackdrop` `:130`, `EnergyFlowBackdrop` `:154`, `SessionHeader` `:209`; two-column stage ≥600dp (per README). Backdrop contrast open (G9). |
| Speak / speaking home | `ui/screens/SpeakHomeScreen.kt:84` | PARTIAL | `DiscussionCard` `:686` + `DiscussionMap` wiring, `DiscussionTopic` producer + guaranteed slot (`1c913d41`); `CategoryTile` `:453`, `RepairDrillCard` `:524`, `NaturalnessCoachCard` `:555`, `SimulationCard` `:821`, `ListeningCard` `:891`; input placeholders are real text fields (`speak_mediation_input`, `speak_quickreply_input`), not stub content. Rich-session effect unmeasured (G15). |
| AI training | `ui/screens/AiTrainingScreen.kt:42` | NOT STARTED | No transformation evidence in code or log; drills + Socratic coach as shipped. |
| Exam simulation | `ui/screens/ExamSimulationScreen.kt:65` | NOT STARTED | `ExamIntro` `:165`, `ExamSectionRunner` `:236`, `ReadingProbesTask` `:360`, `ListeningGapsTask` `:444`, `WritingExamTask` `:535`, `SpeakingExamTask` `:610`, `ExamReportScreen` `:659` — as shipped, no transformation evidence. |
| Fortschritt / progress | `ui/screens/FortschrittScreen.kt:66` | PARTIAL | `CurriculumCoverageMeter` `:590`, `WeeklyProgressCard` `:459`, `MiniRing` `:411`; `DsStateView` insufficient-data `:135`. Skeleton deliberately NOT done (no loading signal — Phase 2 record). |
| Coach debrief | `ui/screens/CoachDebriefScreen.kt:58` | PARTIAL | `FeedbackRow` `:241`, `PlanRow` `:264`, `DebriefSkillBars` `:278`; `FocusCelebration` base exists (Phase 2). No redesign evidence beyond that. |
| Story player / scenes | `ui/screens/StoryPlayerScreen.kt:41`; `StorySceneView.kt:274` (`FullBleedSceneView`), `:401` (`SpeakSceneContent`), `:507` (`BranchSceneContent`), `:181` (`TappableStoryText`) | PARTIAL | Full-bleed scenes + tappable story text live; `StoryRoute` `:27`, `StoryAdapter.trackScenarioToStoryScenes` `:18`. Story dialogue contrast open (G9). |
| Placement | `ui/screens/PlacementScreen.kt:21` | NOT STARTED | `DsSkeletonLines` `:76` only; quiz as shipped, no transformation evidence. |
| Paywall | `billing/PaywallScreen.kt` | NOT STARTED | Uses token radii (`cardRadiusDp`/`largeRadiusDp` clips) + `auroraWash`; no transformation evidence beyond token use. |
| Legal / credits reader | `legal/LegalDocumentScreen.kt` | PARTIAL | Renders `legal/credits` (wired from Profile `:804`); licence wording gap open (G7). |
| Onboarding intro | `ui/screens/OnboardingIntroScreen.kt:67` | NOT STARTED / UNWIRED | No call site found: repo-scoped `search_code` for `OnboardingIntroScreen` returns 3 hits (the definition + 2 doc mentions); `MainActivity.kt` has no import/reference. Decide: wire or remove (G11). |
| Startup skeleton | `ui/screens/StartupSkeleton.kt:34` (`AppStartupSkeleton`) | ALIGNED (skeleton) | Rendered by `MainActivity.kt:267` while `controlState` is null; 20/16dp one-off justified with dated note (`68a7d9b3`). |
| Heute journey | `ui/screens/TodayJourney.kt:63` (`HomeMasthead`), `:188` (`TodayPathHero`), `:334` (`HomeActionTile`) | PARTIAL | Orphan `hero_editorial_focus` wired as empty-queue cover (`c2851069`, `:229`); `DurationSegments` `:294`, `QueueTail` `:277`. |
| Transfer cards + insights | `ui/screens/DailyBeatTransferCards.kt:118`, `:509`; `DuInsights.kt:57` (`StreakCalendarCard`), `:202` (`ProficiencyTrendCard`) | PARTIAL | Transfer cards + streak/proficiency visuals as shipped; 9dp/5dp radii one-offs justified in place (see §4). |

### 2.3 Sheets, dialogs, and states inventory

| Element | Location | Evidence |
|---|---|---|
| `PodcastAudioSheet` (native audio, `ModalBottomSheet`) | `ExploreScreen.kt:1229`, sheet `:1240`, invoked `:635` | ALIGNED (see §2.2); scroll fix `2396fd8f`. |
| `WordMeaningSheet` (gloss / save / translate / speak) | Defined `ui-visual-learning/src/main/java/com/example/ui/components/WordTapComponents.kt`; invoked `ExploreScreen.kt:785`, `ArticleReader.kt:790` | Live; sheet remains in visual-learning; tappable text moved to ui-components on 2 Dec. |
| `AlertDialog` (only one found in fetched screens) | `ProfileScreen.kt:930` | Live; no other `AlertDialog`/`Dialog(` in the 20 screen files fetched. |
| `DsStateView` (empty / error / offline) | `ExploreScreen.kt:569`; `UebenHubScreen.kt:297`; `CoachHubScreen.kt:129`, `:195`; `SessionPlayerScreen.kt:318`; `ArticleReader.kt:541`, `:553`; `FortschrittScreen.kt:135`; `ReadingLibraryScreen.kt:690`, `:701`; `CoachHomeScreen.kt:439` | Standard state component in use on 8 screens. |
| Skeletons | `DsSkeletonLines` (`ExploreScreen` via `DsSkeleton`, `ReadingLibraryScreen.kt:673`, `CoachHomeScreen.kt:434`, `PlacementScreen.kt:76`); `DsSkeletonLine` (`SessionPlayerScreen.kt:420–422`); `AppStartupSkeleton` (`MainActivity.kt:267`) | Loading states standardised; Fortschritt skeleton intentionally absent (no loading signal). |
| Legacy spinners | `CircularProgressIndicator`: `ExploreScreen.kt:245`, `ReadingLibraryScreen.kt` (import `:34`), `VisualSessionBeat.kt:1549`, `:1825` | Still present on 3 surfaces — token/state follow-up for lane E. |
| Video theatre mode | `VideoLearningPlayer.kt` fullscreen `Dialog` (520dp stage, per design-standard audit §3) | Live; overlay auto-hide applies. |
| Completion / feedback / achievement | `CoachDebriefScreen` + `FocusCelebration`; `SuccessReward.kt` (`ui/components`); `DailyBeatTransferCards` | Base celebration exists; no full achievement-system redesign evidenced. |
| Offline state | `DsStateView` offline variant referenced in traceability (`SessionProgressPrefs.TODAY_PHASE_PROGRESS`, widget phase ribbon); no dedicated offline screen found in the route inventory | Gap for lane E to confirm per-screen (not claimed present). |

## 3. Design-system usage check

Tokens live in `ui/ds/DesignSystem.kt` (`DsSpace` `:105`; `DsShape.pill = RoundedCornerShape(99.dp)` `:137–138`;
KDoc `:124–128` records 99dp as canonical) and `ui/theme/` (`Color.kt` dark-only palette, `Type.kt`
Spectral / Plus Jakarta Sans / Space Grotesk / JetBrains Mono, `VibeVisualStyle` radius tokens
`mini/small/medium/large/hero/card/chip/track/optionRadiusDp`).

- **Radii:** repo-scoped `search_code` for `RoundedCornerShape(` returns **52 files** (file-level count;
  the GitHub code-search `total_count` counts files, not occurrences — the prior occurrence count
  **194/202 tokenised** from `674153fe` was NOT re-run exhaustively here and is carried, not re-proven).
  In the 20 screen/component files fetched whole for this inventory, **zero** literal
  `RoundedCornerShape(N.dp)` occurrences were found — all sites use `palette.visualStyle.*RadiusDp`
  or a parameter. No NEW literal site was found in this inventory's file set.
- **Documented one-offs (justified, not gaps):** `docs/visuals/themes-and-visuals.md` § radii —
  8 sites / 12 literal args: `UiPolishPrimitives.kt:163` 26dp; `DuInsights.kt:159,161` 9dp; `:258,268` 5dp;
  `FocusStage.kt:157` 1dp; `SourceInsightVisual.kt:84` 4dp; `VisualStoryLearningComponents.kt:414–419` 4dp
  (dialogue-bubble asymmetry; 18dp sides use `optionRadiusDp`); `DesignSystem.kt:138` pill definition.
  Plus parameter-default sites justified `68a7d9b3` (StartupSkeleton 20/16dp, PodcastTranscriptPlayer 22dp).
- **Typography / accent (decided de facto, ratification open — G10):** code uses Spectral + Plus Jakarta Sans
  + Space Grotesk, accent amber `#E8A33D`; spec says Literata/Manrope/Inter + lime `#D5FF55`.
  Zinnober WCAG failure fixed `#D64B45` → `#F0705F` + pinning test (`886659c3`).
- **Fonts:** `app/src/main/res/font/` ships 6 files (see §6); licences UNVERIFIED.

## 4. Dead code + placeholder / TODO sweep

- **TODO:** repo-scoped `search_code` "TODO" = 23 hits, but 22 are substring false positives
  (`.toDouble()`, `.toDouble` inside engine/audio code) or intentional strings (AI prompt/guard
  placeholder lists, `AiOutputGuard`, `GeminiC1Service`). Genuine `"TODO:"` = **1 hit**, a test-fixture
  string in `scripts/test_ai_evaluation_golden.py` (`'{"feedbackDe": "TODO: mehr üben"}'` — intentional).
  **FIXME = 0 hits. `NotImplemented` = 0 hits.**
- **"placeholder":** 32 hits; genuine product placeholders: `RepoModels.kt` — `artworkRes = R.drawable.ctx_hero_studio`
  with comment "Placeholder artwork until the screens lane ships a teaching visual" (2 sites — G19);
  Explore card fallback icon-block + placeholder copy (`docs/qa/audits/product-visual-ux-audit.md` §5,
  `ExploreScreen.kt:591+`, `:867+` — G20). The rest are intentional: `TextField` `placeholder =` hint text
  (`AiTrainingScreen.kt`, `SpeakHomeScreen.kt`), skeleton/loading placeholders (`DsSkeleton.kt`,
  `FocusImmersion.kt`), AI-output guard lists, docs.
- **Dead code — RESOLVED:** `C1RadarChart` (`ui/components/VisualInfographics.kt:94`) is **no longer dead**:
  wired into `CoachHomeScreen.kt:465` (import `:33`), commit `03e2a88f`. (Note: `search_code` for
  `C1RadarChart` still returned only the definition — the code-search index lags HEAD; the live file
  fetch proves the call site. Do not re-derive this from search alone.)
- **Dead code — remaining:** no other zero-call-site composable was proven in this inventory. The
  following were checked and are LIVE (have call sites): `AppShapes` was already removed (`5f6bd501`);
  `RoadmapPathScreen` motion helper replaced by shared `Motion.kt` (`e4723771`). `OnboardingIntroScreen`
  has no call site (see §2.2/G11) — unwired, not yet classified dead. A full zero-call-site sweep of
  every composable was NOT performed; lane E owns it as follow-up.
- **`BenchmarkKeepRules.java`: verified ABSENT** — repo-scoped search returns 0 hits (removed rather
  than pushed as dead code, per the 00:41 update).

## 5. Media / asset inventory

Directory listings verified live at HEAD `37a7a6f7` (counts from `get_file_contents`):

| Location | Count | Contents |
|---|---|---|
| `app/src/main/res/drawable/` | 19 files | 8 photographs (`ctx_hero_studio.jpg`, `img_coaching_pitch.jpg`, `img_powertrain_cockpit.jpg`, `img_vibe_eq_cyan.jpg`, `img_visual_funino_pitch.jpg`, `img_visual_kasse_alltag.jpg`, `img_visual_powertrain_lab.jpg`, `img_visual_swabia_roundtable.jpg`) + launcher/icon XMLs + `launch_stage.xml`. |
| `app/src/main/res/drawable-nodpi/` | 72 files | 8 domain heroes `img_reader_hero_*.jpg`; 3 topic photos `topic_technologie.jpg`, `topic_gesellschaft.jpg`, `topic_sport.jpg`; `hero_editorial_focus.png` (drawn graphic); 7 `chapter_stage*.webp`; 6 `char_*.webp`; 46 `unit_*.webp` + `c1x-*` covers; `ic_launcher_mark_letter.png`. **No second hero set** (G6). |
| `app/src/main/res/raw/` | 10 files | `credits.md` (12,025 bytes) + 4 ambience `.ogg` (`buero`, `kantine`, `platz`, `uni`) + 4 SFX `.ogg` + `keep.xml`. Uppercase `CREDITS.md` deleted (`a1a4e36c`); lowercase `credits.md` is live. |
| `app/src/main/assets/` | 25 files | All JSON content banks (`c1_*`, `de_frequency_ranks.json`, incl. `c1_repo_bundle.json` 1,367,018 bytes). No photos. |
| `app/src/main/res/font/` | 6 files | `jetbrains_mono.ttf`, `plus_jakarta_sans.ttf`, `space_grotesk.ttf`, `spectral_medium/regular/semibold.ttf` (per `credits.md` §5). |

Attribution coverage — `app/src/main/res/raw/credits.md` (base HEAD `d5b6f78b`, 12,025 bytes, read in full):
- §1 eight domain heroes: credited in-app (`Foto: <name> · Pixabay`) but **UNVERIFIED** — no Pixabay page URL,
  photo ID, or licence recorded for any of the eight.
- §2 three `topic_*` photos: "real photos from the existing Pixabay source set", **no photographer, no
  source URL, no licence recorded; `DsTopicInterestCard.kt` renders them with NO credit line at all**
  (verified live in this inventory: 0 `ImageCredit`/`credit` references in the fetched file) — G7.
- §3 eight `drawable/*.jpg`: **no credit anywhere in the repo**; `SceneStage.kt` states it explicitly;
  they render without a credit line — G7.
- §4 non-photographs: `hero_editorial_focus.png` drawn graphic (no credit applies); `chapter_stage*` /
  `unit_*` AI-generated illustrations credited in-app as `Illustration: KI-generiert`; `char_*` (6)
  provenance **not recorded anywhere**.
- §5 fonts: licence **NOT recorded** for any of the six font files — G7.
- §7 legal wording gap: `docs/legal-pages/privacy.html` §5 says sources are "frei lizenziert" while
  `LegalDocumentScreen.kt` says "CC0/Open Source" — neither backed by a per-photo record — G7.
- **Stale note in `credits.md` §7:** "At HEAD `d5b6f78b` no code in the repo reads this file" — superseded:
  the in-app credits reader landed in `00d64058` (`LegalDocumentScreen` + Profile "Bildnachweise",
  verified live `ProfileScreen.kt:797`, `:804`). The credits file itself has not been updated to record that.
- **No `docs/photo-credits.md` exists** (fetch fails "does not exist"); **no root `CREDITS.md` exists**
  (fetch fails). The live attribution record is `app/src/main/res/raw/credits.md` only.
- Licences: **no licence invented here.** Every bundled photo/font licence is UNVERIFIED per the live
  credits file; whisper.cpp is MIT per the repo `LICENSE` (cited, not re-verified).

## 6. Visual-pass ownership (EXCLUDED from all lanes — verify in place, do not re-implement)

| File | Visual-pass work landed | Evidence |
|---|---|---|
| `ui/components/PodcastTranscriptPlayer.kt` (`PodcastPlayerCard`) | Scrollable root + bounded nested transcript `LazyColumn` | `2396fd8f`; `:473`, `:1207` verified live |
| `ui/components/PodcastTranscriptPlayerTest.kt` (scroll regression test) | Scroll regression test | `37a7a6f7` (commit message; file-level attribution not re-verified beyond it) |
| `ui/components/VisualInfographics.kt` (`C1RadarChart`) | Wired into `CoachHomeScreen` | `03e2a88f`; definition `:94`, call site `CoachHomeScreen.kt:465` |
| `ui/screens/RoadmapPathScreen.kt` | Reduced motion unified on shared `Motion.kt` helper | `e4723771`; `:58`, `:80` verified live |
| `ui/theme/Motion.kt` | Shared `rememberReducedMotion()` / `LocalReducedMotion` | `:67`, `:101`; `RoadmapPathScreen` now consumes it |

Also landed by the visual pass and NOT to be duplicated: `docs/qa/device-build-verification-2026-11-29.md`
(`1e65fe74`, 8,369 bytes, read in full — see §7). **README.md is excluded from all lanes.**
`.github/workflows/` is excluded (5 Phase 5 workflow diffs still blocked on the App 403 — see §9 G12).
FSRS files are excluded from lanes: `domain/engine/VocabularySrsRollout.kt` + `VocabularySrsRolloutTest.kt`
(rollout 0%, OFF). Content banks (`app/src/main/assets/*.json`) and teacher-review work
(`docs/qa/teacher-review-package.md`, any `humanReviewStatus` change) are excluded everywhere.

## 7. Build / test / benchmark status at HEAD (from the live verification doc)

Source: `docs/qa/device-build-verification-2026-11-29.md` (`1e65fe74`, read in full at HEAD `37a7a6f7`).
- **Build:** `:macrobenchmark:assembleBenchmark :app:assembleDebug` → **BUILD SUCCESSFUL, exit 0** on the
  pushed HEAD; `:app:assemblePersonal` also exit 0. The R8-gate task builds locally; the R8 chain is
  recorded in that doc §2 (AGP 9 `com.android.test` ignores `proguardFiles`; benchmark class moved to
  `src/main/java`; `javax.lang.model.element.Modifier` shim). **CI still cannot confirm anything**
  (minutes used up) — no CI result may be claimed.
- **Unit tests DO NOT COMPILE (lane F, G3):** `:app:testDebugUnitTest` could not compile at HEAD —
  **11 pre-existing errors in test sources** (`assertExists`, `assertDoesNotExist`, `assertCountEquals`,
  `compositeOver`, `ADJEKTIV_NOMEN`/`VERB_ADVERB` used as `C1Pillar` values). The new
  `chipsExposeButtonRoleAndSpokenLabel` test in `SentenceBuilderTest` is therefore **unrun / unverified**.
  No Kotlin test result may be claimed until the suite compiles and runs.
- **Instrumented suite, physical S23 Ultra (Run A, 13 tests, 3 failures, 43.5 s):**
  `PodcastTranscriptPlayerDeviceTest.localTranscriptProvenanceAndWordLookupRenderOnDevice` —
  `assertIsDisplayed` failed at `PodcastTranscriptPlayerDeviceTest.kt:137`; two
  `VideoNativePlaybackDeviceTest` tests — no node with test tag `video_play_pause`
  (`realPublisherStreamReachesNativePlayerAndPlays`, `overlayAutoHidesDuringPlaybackAndReturnsOnTap`).
  Passing included `AppDatabaseInstrumentedTest`, `GeneratedAudioCacheProbeTest`,
  `SpeakingSurfacesDeviceTest`, `WeaknessReviewRouteInstrumentedTest`,
  `WeaknessReviewUiRouteTest`, `MigrationChainTest`. **Run B crashed** during
  `PodcastPlaybackProbeTest` (`INSTRUMENTATION_CODE: 0`, no stack retained) after parallel edits to
  `PodcastTranscriptPlayer*` — **unverified, no fix assigned (G18)**.
- **Macrobenchmark (G4):** both benchmarks executed but **REJECTED** — `LOW-BATTERY (7%)` and
  `NOT-SELF-INSTRUMENTING`. Self-targeting `<instrumentation>` added to
  `macrobenchmark/src/main/AndroidManifest.xml`, **not yet re-run**. Benchmark variants are **unshrunk**
  and AGP's obfuscation check was excluded for those runs; release/personal remain R8-minified.
  `docs/qa/performance-measurement.md` records: "no physical-device baseline collected … benchmark
  variants are currently unshrunk so any future numbers must be labelled unminified". **No baseline
  exists; no benchmark result may be claimed.**
- **Device-pass summary is STALE (G5):** `docs/qa/device-pass-summary-2026-11-28.md` (1,492 bytes, read
  live) still shows the OLD open-finding text ("Not fixed here — the component belongs to the
  visual/media lane") for the now-fixed scroll issue, and does not record the word-tap defect. The
  verification lane must update it; implementation lanes must not treat the summary as current.

## 8. File-ownership map for implementation workers

Every screen/file below is assigned to **exactly one lane**. Excluded files (§6) appear in no lane.
Shared files a lane touches only at its own call sites are marked (shared). Re-verify-live-first files
(§9 G21) are marked ⚠ — HEAD moved under parallel work; fetch live before editing.

### Lane A — core shell
`MainActivity.kt` ⚠ (nav graph + dock); `ui/screens/CoachHomeScreen.kt` (Heute — radar call site is
visual-pass-owned, do not move it); `ui/screens/CoachHubScreen.kt`; `ui/screens/CoachDebriefScreen.kt`;
`ui/screens/ProfileScreen.kt`; `ui/screens/PlacementScreen.kt`; `ui/screens/OnboardingIntroScreen.kt`;
`ui/screens/UebenHubScreen.kt`; `ui/screens/FortschrittScreen.kt`; `ui/screens/DuInsights.kt`;
`ui/screens/TodayJourney.kt`; `ui/screens/StartupSkeleton.kt`; `billing/PaywallScreen.kt`;
`billing/BillingHook.kt`; `billing/PremiumBillingManager.kt`; `legal/LegalDocumentScreen.kt`;
`ui/components/C1RoadmapComponents.kt`; `ui/components/MiniPathCard.kt`; `ui/components/DsGoalKnob.kt`.

### Lane B — grammar + vocabulary
`ui/components/visuallearning/GrammarDiagrams.kt`; `ui/components/visuallearning/SentenceBuilder.kt`;
`ui/components/visuallearning/VocabularyMaps.kt`; `ui/components/visuallearning/VocabularySources.kt`;
`ui/components/visuallearning/WordFormationTable.kt`; `ui/components/VocabularyProductionPractice.kt`;
`ui/components/VisualMemoryCard.kt`; `ui/components/VisualMemoryWall.kt`;
`ui/screens/VisualLessonDeck.kt`; `ui/components/ModuleCheckCard.kt`;
`ui/components/GrammarTagLabel.kt`; `ui/components/LessonRoleComponents.kt`;
`domain/engine/FsrsScheduler.kt` (engine only — the FSRS rollout flag files are excluded, §6).
Vocabulary review data: `PersonalVocabularyRepository.kt` (shared — FSRS branching inside is excluded).

### Lane C — reading + listening + audio + video
`ui/screens/ExploreScreen.kt`; `ui/screens/ArticleReader.kt`; `ui/screens/ReadingLibraryScreen.kt`;
`ui/components/VideoLearningPlayer.kt`; `ui/components/PublisherMediaPage.kt`;
`ui/components/DomainHeroes.kt`; `ui/components/DsTopicInterestCard.kt`; `ui/components/TopicImage.kt`;
`ui/components/visuallearning/ReadingStructure.kt`; `ui/components/visuallearning/ListeningSupport.kt`;
`ui/components/NativeShadowingCard.kt`; `ui/components/SentenceShadowingDeck.kt`;
`ui/components/VoiceWaveformVisualizer.kt`; `ui/components/PhonemeFeedbackCard.kt`;
`ui/screens/StoryPlayerScreen.kt`; `ui/screens/StorySceneView.kt`; `ui/screens/StoryRoute.kt`;
`ui/screens/StoryAdapter.kt`; `ui/components/VisualStoryLearningComponents.kt`;
`ui/components/VisualStoryModule.kt`; `ui/components/ImprintRepoDiagrams.kt`;
`ui-components/src/main/java/com/example/ui/components/TappableGermanText.kt` (owns `TappableGermanText` tap handling for G1; moved from WordTapComponents on 2 Dec); `ui-visual-learning/src/main/java/com/example/ui/components/WordTapComponents.kt` retains `WordMeaningSheet`.
`ui/components/PodcastTranscriptPlayer.kt` is visual-pass-owned (§6) — G1/G2 fixes there are lane C
work done in coordination with the visual-pass owner, not a lane reassignment of the file.

### Lane D — speaking + writing + argumentation + sessions
`ui/screens/SpeakHomeScreen.kt`; `ui/screens/AiTrainingScreen.kt`; `ui/screens/ExamSimulationScreen.kt`;
`ui/screens/SessionPlayerScreen.kt`; `ui/screens/SessionPlayerTransitions.kt`;
`ui/screens/VisualSessionBeat.kt`; `ui/screens/DailyBeatTransferCards.kt`;
`ui/screens/ThemedSessionWrapper.kt`; `ui/components/LiveVoiceRoleplayDeck.kt`;
`ui/components/visuallearning/DiscussionMap.kt`; `ui/components/visuallearning/DiscourseMarkers.kt`;
`ui/components/visuallearning/SpeakingScaffold.kt`; `ui/components/visuallearning/WritingStructure.kt`;
`ui/components/SuccessReward.kt`.

### Lane E — design system + immersion + states
`ui/theme/Color.kt`; `ui/theme/Type.kt`; `ui/theme/Theme.kt`; `ui/theme/AccentStyle.kt`;
`ui/theme/HeroArt.kt`; `ui/theme/ImmersiveEffects.kt`; `ui/theme/ThemeAppIcon.kt`;
`ui/theme/UiPolishPrimitives.kt`; (`ui/theme/Motion.kt` — EXCLUDED, visual pass, §6);
`ui/ds/DesignSystem.kt`; `ui/ds/DsSkeleton.kt`; `ui/ds/FocusStage.kt`; `ui/ds/FocusImmersion.kt`;
`ui/ds/SceneStage.kt`; `ui/components/GlowHero.kt`; `ui/components/SourceGenreVisual.kt`;
`ui/components/SourceInsightVisual.kt`; `ui/components/ThemeIcon.kt`;
`ui/components/GeneratedSceneCanvas.kt`; `ui/icons/*`; `ui/sound/*` (ambience/SFX wiring).
(`ui/components/VisualInfographics.kt` — EXCLUDED, visual pass, §6.)

### Lane F — test-suite health (new lane, 29 Nov 2026)
All test sources (`app/src/test/`, `app/src/androidTest/`), scoped first to the 11 compile errors in
`docs/qa/device-build-verification-2026-11-29.md` §3, then to macrobenchmark validity
(self-instrumentation re-run, battery gate) and to re-running the full unit suite. No lane may claim a
Kotlin test result until lane F reports the suite compiling and green (CI is the arbiter; CI minutes
are exhausted, so local runs are the interim evidence).

### Not assigned to any lane (excluded — see §6)
Visual pass: `PodcastTranscriptPlayer.kt`, `VisualInfographics.kt`, `RoadmapPathScreen.kt`,
`ui/theme/Motion.kt`, `PodcastTranscriptPlayerTest.kt` (scroll regression test).
Docs/config: `README.md`, `.github/workflows/*`, `docs/qa/teacher-review-package.md`.
FSRS: `domain/engine/VocabularySrsRollout.kt`, `VocabularySrsRolloutTest.kt`.
Content: `app/src/main/assets/*.json` (content banks — no edits in this transformation).

## 9. Prioritized gap list (20 gaps; evidence for each)

| ID | Lane | Pri | Gap | Exact evidence |
|---|---|---|---|---|
| G1 | C | P0 | **Transcript word-tap defect (NEW, open):** tapping a transcript cue does NOT invoke `onWordTapped` (`tappedWord` stays null) on BOTH devices. Suspected tap-handling defect in `TappableGermanText`/cue layout. Test NOT weakened, no `@Ignore`, still red. | Device evidence verified 00:37 CET (parent handoff; test still red). Wiring exists in code: `PodcastTranscriptPlayer.kt:1277–1290` (`TappableGermanText` → `onWordTapped`) and `ui-components/.../TappableGermanText.kt` (current tap/long-press handler; moved from WordTapComponents on 2 Dec). Fix in lane C, coordinated with visual-pass owner of `PodcastTranscriptPlayer.kt`. |
| G2 | C | P0 | **Instrumented failures (Run A, 13 tests, 3 failures):** transcript lookup `assertIsDisplayed` + 2 video tests missing `video_play_pause`. | `docs/qa/device-build-verification-2026-11-29.md` §4.2: `PodcastTranscriptPlayerDeviceTest.kt:137`; `VideoNativePlaybackDeviceTest.realPublisherStreamReachesNativePlayerAndPlays` + `overlayAutoHidesDuringPlaybackAndReturnsOnTap` — no node with test tag `video_play_pause`. |
| G3 | F | P0 | **Unit tests DO NOT COMPILE:** 11 pre-existing test-source errors; new semantics test unrun. | Build-verification doc §3: `:app:testDebugUnitTest` could not compile — `assertExists`, `assertDoesNotExist`, `assertCountEquals`, `compositeOver`, `ADJEKTIV_NOMEN`/`VERB_ADVERB` as `C1Pillar`; `SentenceBuilderTest.chipsExposeButtonRoleAndSpokenLabel` unrun/unverified. |
| G4 | F | P0 | **Performance evidence still absent; no baselines.** Macrobenchmark runs rejected (7% battery, NOT-SELF-INSTRUMENTING); self-instrumentation fix untested; variants unshrunk. | Build-verification doc §4.3 + §5; `docs/qa/performance-measurement.md`: "no physical-device baseline collected … any future numbers must be labelled unminified". Do NOT claim any benchmark result. |
| G5 | Docs / verification lane | P0 | **Device-pass summary is stale** — still shows OLD "Not fixed here" text; word-tap defect not recorded. | `docs/qa/device-pass-summary-2026-11-28.md` (1,492 bytes, read live at `37a7a6f7`): "Not fixed here — the component belongs to the visual/media lane." Verification lane must update it. |
| G6 | C | P1 | **Second hero set missing** (Phase 2 item 6b): only 8 domain heroes exist; 8 more photos + credits must be sourced/licensed by the owner. | `drawable-nodpi/` listing (72 files, §5): 8 `img_reader_hero_*.jpg`, no second set. NEEDS-USER-DECISION (progress log, Phase 2 close-out). |
| G7 | C (+ E for legal text) | P1 | **Photo/font attribution gaps:** `topic_*` (3) render with NO credit line; `img_*` (8) no credit anywhere; ALL photo/font licences UNVERIFIED; `char_*` (6) provenance unrecorded; legal wording mismatch ("frei lizenziert" vs "CC0/Open Source"). | `app/src/main/res/raw/credits.md` §1–§3, §5, §7 (read in full); `DsTopicInterestCard.kt` verified 0 credit references; `docs/legal-pages/privacy.html` §5 vs `LegalDocumentScreen.kt`. No licence invented. |
| G8 | C | P1 | **Video native playback NOT universal:** unresolvable sources fall back to WebView `PublisherMediaPage` or static cover. N2 live check open. | Design-standard audit §3 + `docs/qa/video-sources-2026-11-28.md` (DW native plausible unproven; SWR/ARD/tagesschau/DLF unverified; YouTube cannot go native; SRF/ARTE blocked). |
| G9 | D (+ E) | P1 | **Session-stage backdrops + story dialogue contrast need a design decision.** | Progress log, design-standard push-5 close-out ("Still open: session-stage backdrops + story dialogue contrast (need design decision)"). No decision recorded since. |
| G10 | E | P2 | **Typography/accent ratification (audit Q9) unanswered:** code uses Spectral/Jakarta/Grotesk + amber `#E8A33D`; spec says Literata/Manrope/Inter + lime `#D5FF55`. | Design-standard audit §0 + §5.6; `Color.kt` / `Type.kt` verified live (progress log, pre-device push 5). |
| G11 | A | P1 | **Onboarding intro unwired:** `OnboardingIntroScreen.kt:67` has no call site. | Repo-scoped `search_code` `OnboardingIntroScreen` = 3 hits (definition + 2 doc mentions); `MainActivity.kt` has no import/reference. Wire or remove — owner decision. |
| G12 | Release / CI | P1 | **CI cannot confirm anything (minutes used up); R8 gate builds locally only; Phase 5 workflow files still unpushed (App 403).** | Progress log (CI minutes exhausted; 5 workflow diffs staged at `files/push-staging/phase5-workflows/`); build-verification doc §2 (local BUILD SUCCESSFUL). |
| G13 | — (out of scope) | — | **Teacher review outstanding** — left alone per user instruction 16:58 CET 28 Nov 2026. | `docs/qa/teacher-review-package.md` (19,718 bytes); no `humanReviewStatus` change anywhere in this inventory. |
| G14 | E | P2 | **No visual target:** `docs/qa/visual-baselines/` contains only `README.md`; no approved first capture; comparator fails closed. | Design-standard audit §4; progress log (verified at `96d5f9f4`; nothing since adds a baseline — no baseline file appears in any later commit message). |
| G15 | D | P2 | **Discussion rich-session effect unmeasured:** guaranteed slot landed, but whether Discussion survives the cut in rich sessions is analytic prediction only. | Progress log, pre-device push 3 (`1c913d41`): "rich-session effect NOT verified by this test … rich-fixture extension is the follow-up". |
| G16 | B | P2 | **FSRS diagnostic-path caveat:** `DiagnosticController` scores FSRS cards with the legacy retrievability curve; rollout 0% OFF pending device validation. | FSRS push record (`3f9d18b7`, progress log): `computeCustomSrsRetrievability` / `computeCustomSrsUrgency` at `DiagnosticController.kt` ~1353–1364. Do not raise the percent until device-validated. |
| G17 | C | P2 | **Real-photo brightness unmeasured:** hero/poster contrast FAILs are worst-case bounds over a white photo; a dark photo passes. | `docs/qa/contrast-pass-photo-hero-scrim-2026-11-28.md` §§1a–1f (article kicker 1.02–2.16:1, video kicker 1.09–1.39:1 vs 4.5:1). Needs screenshots, not code. |
| G18 | — (unverified) | — | **PodcastPlaybackProbeTest crash (Run B) — UNVERIFIED, no fix assigned.** Process crashed (`INSTRUMENTATION_CODE: 0`), no stack retained, after parallel edits. | Build-verification doc §4.2 Run B. Re-run before assigning; do not fix an unverified crash. |
| G19 | C | P2 | **Placeholder artwork in `RepoModels.kt`** (2 sites): `artworkRes = R.drawable.ctx_hero_studio`, "Placeholder artwork until the screens lane ships a teaching visual." | Repo-scoped `search_code` "placeholder" fragment, `app/src/main/java/com/example/domain/model/RepoModels.kt`. |
| G20 | C | P2 | **Explore card fallback unfinished:** no-hero resources show a bordered icon block, all-caps "Top-Thema" pill, one-line placeholder copy. | `docs/qa/audits/product-visual-ux-audit.md` §5 (`ExploreScreen.kt:591+`, `:867+`) — cited from the live search fragment; full audit re-read is lane C's first step. |

**Gaps by lane:** A 1 (G11) · B 1 (G16) · C 8 (G1, G2, G6, G7, G8, G17, G19, G20) · D 2 (G9, G15) ·
E 2 (G10, G14) · F 2 (G3, G4) · docs/verification 1 (G5) · release/CI 1 (G12) · out of scope 1 (G13) ·
unverified 1 (G18). **Total 20.** G9 is shared D+E (counted under D).

### G21 — Collision warning: re-verify-live-first files (00:41 update)

A "push everything" commit (`1e65fe74`, "Document device/build verification and finalize benchmark
device setup") swept in parallel edits at the owner's explicit instruction. The build-verification doc §6
names: `GeminiApiClient.kt`, `PodcastTranscriptPlayer*`, `editorial-review-report.json`, Room schema
`25.json`, device metadata, benchmark setup; device-pass evidence logcat captures from parallel work
were included the same way. **Any worker touching these files must fetch them live and re-verify its
base before editing — do not stage from a remembered copy.** `BenchmarkKeepRules.java` was removed
rather than pushed as dead code (verified absent: repo-scoped search 0 hits).

## 10. What this inventory could NOT verify

- **No compilation, no rendering, no screenshots.** No JDK/SDK/device exists in this workspace; no
  Kotlin test was run here; CI minutes are exhausted. Every "ALIGNED" verdict above is a code-structure
  verdict, not a visual match.
- **Occurrence-level token recount not re-run.** The 194/202 radii figure is carried from `674153fe`;
  this inventory verified 0 new literal sites in its 20 fetched files + the documented one-off list,
  but did not re-grep every file in the repo.
- **Full zero-call-site sweep not performed.** Only `C1RadarChart` (resolved), `AppShapes` (already
  removed), and `OnboardingIntroScreen` (unwired) were checked at call-site level.
- **Search-index lag.** GitHub `search_code` returned stale results for `C1RadarChart` (index predates
  `03e2a88f`); every load-bearing claim here was confirmed by a live file fetch, not by search alone.
- **Word-tap defect mechanism not diagnosed.** The defect itself is parent-verified device evidence
  (00:37 CET); this inventory confirmed only that the wiring exists in code
  (`PodcastTranscriptPlayer.kt:1277–1290`, `ui-components/TappableGermanText.kt`). The handler was subsequently moved from WordTapComponents on 2 Dec.
- **Scroll regression test file attribution** for `37a7a6f7` was not re-verified at file level
  (`get_commit` is not in the connector's reviewed read set); the commit message is the evidence.
- **G20's audit** (`docs/qa/audits/product-visual-ux-audit.md` §5) was cited from a live search
  fragment, not a full read.
- **Counts:** screens inventoried **30** (17 routes + 13 sub-surfaces); gaps **20** (G1–G20 + G21
  collision flag); genuine TODOs **1** (intentional test fixture), FIXME **0**, `NotImplemented` **0**;
  `RoundedCornerShape(` files **52** (file-level search count); assets **19 + 72 + 10 + 25 + 6** (§5).

## 11. Sources (all live at HEAD `37a7a6f7` unless noted)

- `MainActivity.kt` (61,406 chars, full fetch + grep); directory listings: `ui/screens/` (29 entries),
  `ui/components/` (33), `ui/theme/` (9), `ui/ds/` (5), `ui/components/visuallearning/` (11),
  `res/drawable/` (19), `res/drawable-nodpi/` (72), `res/raw/` (10), `assets/` (25), `docs/qa/` (35),
  `legal/` (1), `billing/` (3).
- Full-file fetches (grepped locally): `ExploreScreen`, `UebenHubScreen`, `CoachHubScreen`,
  `SpeakHomeScreen`, `ProfileScreen`, `SessionPlayerScreen`, `VisualSessionBeat`, `ArticleReader`,
  `RoadmapPathScreen` (×2, pre/post `e4723771`), `FortschrittScreen`, `ExamSimulationScreen`,
  `StoryPlayerScreen`, `StorySceneView`, `ReadingLibraryScreen`, `AiTrainingScreen`,
  `CoachDebriefScreen`, `PlacementScreen`, `OnboardingIntroScreen`, `TodayJourney`,
  `DailyBeatTransferCards`, `VisualLessonDeck`, `ThemedSessionWrapper`, `StoryRoute`, `StoryAdapter`,
  `StartupSkeleton`, `SessionPlayerTransitions`, `DuInsights`, `CoachHomeScreen`, `PodcastTranscriptPlayer`,
  `VisualInfographics`, `WordTapComponents`, `Motion`, `DesignSystem`, `DsTopicInterestCard`,
  `VideoLearningPlayer`, `themes-and-visuals.md`, `credits.md` (`res/raw`), `device-pass-summary-2026-11-28.md`,
  `device-build-verification-2026-11-29.md` (×2), `performance-measurement.md`, `README.md` (blob `0b9dc246`).
- Repo-scoped `search_code`: `C1RadarChart` (1 file — stale index, see §4), `TODO` (23, incl. false
  positives), `"TODO:"` (1), `FIXME` (0), `NotImplemented` (0), `RoundedCornerShape(` (52 files),
  `placeholder` (32), `topic_` (11), `OnboardingIntroScreen` (3), `BenchmarkKeepRules` (0),
  `PodcastPlaybackProbeTest` (6), `assertExists` (31), `implementation-progress` (0).
- Non-existence verified by failed fetch: `docs/photo-credits.md`, root `CREDITS.md`,
  `docs/qa/transformation-inventory-2026-11-29.md` (this file — new).
- Local: `files/implementation-progress.md` (394 lines, read in full),
  `files/design-standard-audit.md`, reference screenshot `workspace/user/files/1000398713_0_pnf1.jpg` (viewed).
- `list_commits` (HEAD `37a7a6f7`, 96 commits since audit HEAD `3ce0aa4`).

## Dated correction (2 Dec 2026): current Heute journey declarations

The 29 Nov inventory row above is a historical snapshot and its declaration list is stale at current `main`.

- `HomeMasthead` had no production or test call site and was removed in the Phase 2 cleanup. The current cover is assembled by `CoachHomeScreen` and `HeuteCover`.
- `TodayPathHero`, `HomeActionTile`, and `QueueTail` are not declarations in the current `TodayJourney.kt` source; references to those names above describe earlier revisions.
- `TodayJourney.kt` is **not** an entirely dead file. `CoachHomeScreen` still uses `TodayRoute`, `DurationSegments`, and `routeWhyToday`; these remain in place.
- The current file's retained route rows and duration control continue to render the session queue and selection state. No learner-facing behavior was removed by the cleanup.

## Dated correction (2 Dec 2026): orphan editorial hero drawable

The 29 Nov `drawable-nodpi` inventory above remains a historical snapshot at 72 files. The unreferenced `hero_editorial_focus.png` asset (14,554 bytes) was removed from current HEAD in the Phase 2 cleanup after repository-wide checks found no Kotlin `R.drawable` use, XML `@drawable` reference, dynamic `getIdentifier` lookup, or plain-name code reference. The current directory count is 71. Its historical provenance remains recorded in the bundled `credits.md`; no live screen or visual composition used the file.

