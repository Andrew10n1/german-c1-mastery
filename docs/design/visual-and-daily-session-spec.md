# Visual design + daily session — consolidated specification and traceability

> **Correction (29 Nov 2026, typography + accent — the shipped system is the system):** the §01 palette / accent / typography lines in this doc describe the spec palette, not the shipped code. What ships is Antique Gold `#D2A452` (`primaryAccent`, `ui/theme/Color.kt:127`) + Spectral (serif) + Plus Jakarta Sans (sans UI) + Space Grotesk + JetBrains Mono (`ui/theme/Type.kt`), ratified for redesign purposes in the redesign directive §1.4 (`8e8b955b`); the spec's acid lime `#D5FF55` and Literata/Manrope/Inter do not apply. Owner decision 29 Nov 2026 ~14:26 CET supersedes §1.4's amber: the accent is Antique Gold `#D2A452` on Obsidian `#111214`. Concretely stale below: §01 "Acid Lime `#D5FF55` (the one signal color)" and "Theme accents (Standard lime, …)"; row 1.1 VERIFIED "exact hex values in `Color.kt:79-96`" (the shipped accent is Antique Gold, `Color.kt:127`); row 1.2 "code uses the platform sans" (the sans are Plus Jakarta Sans + Space Grotesk); row 1.3 "`AccentStyle.kt:21-25` (lime, …)" (`AccentStyle` has no lime entry — `DEFAULT` carries a null accent and renders Antique Gold); §5 item 5 "platform sans instead of Manrope/Inter". The body is kept as the pre-change record; no row status is changed by this note.

> **Last status (27 Nov 2026):** the Focus Stage immersion batches (`5ef748c`, `04564c5`)
> implemented the session-side visual requirements this spec maps: scene stages behind session
> beats, stage sounds with paired haptics and mute, waveform hero, anchor morphs, glass backdrop,
> launch frame, drop-cap reader, draw-on charts and themed empty states. The per-row statuses
> below were reconciled before those batches; re-check a row against the code before relying on
> a GAP/PARTIAL verdict about session visuals.
>
> **Evening of 27 Nov (visual/UX mission `a60263c`, `3f8ba4b`, `291f323`):** the hub surfaces the
> spec calls for now lead with a start action inside the Heute cover; Üben opens with a
> review-reference cover plus expander; Entdecken has a designed typographic cover when no photo
> exists; `DsStateView` and `DsIconAction` carry the state and touch-target requirements on Coach,
> Explore, the reader and the session player. Still GAP per the audit: native video theatre, one
> credit component, second hero set, computed contrast check.

Source: «Ä — Visual Design + Daily Learning Session» integrated product specification (PDF, owner-provided 25 Nov 2026). This page consolidates its requirements and maps each one to the implemented code. Status legend: VERIFIED (code inspected), PARTIAL (implemented with deviations noted), GAP (not implemented), WAIVED (requirement superseded by a later owner instruction).

Code paths are relative to `app/src/main/java/com/example/`. The historical visual-system inspection is from commit `d9dc1b5`; the session-composer status below is superseded by the dated implementation record at the end of this document. New tests are authored but remain unverified until a runner executes them.

## Product principle

Ä should feel like an intelligent editorial learning experience, not a gamified vocabulary app or a generic AI chat. Authentic German content is the raw material; visual learning, active use, correction, retrieval and adaptive coaching turn it into durable C1-level ability.

## 01 · Visual design system — Editorial Intelligence

- Premium digital-magazine art direction with technical clarity; immersive media plus a restrained, precision-engineering interface.
- Palette tokens: Obsidian `#101214` (canvas), Graphite `#1A1D20` (surface/card), Slate `#262A2E` (elevated), Warm White `#F2F0E9` (primary text), Silver `#9BA1A5` (secondary text), Acid Lime `#D5FF55` (the one signal color: action, focus, progress, emphasis).
- Typography: strong hierarchy — large headline, concise subhead, comfortable leading, muted metadata; an editorial serif reserved for headlines and long-form reading. No dense walls of text.
- Theme accents (Standard lime, Zinnober, Lagune, Safran) change the accent and selected component details, never the core logo geometry; only licensed brand marks.
- Layout: one dominant focal point and one primary action per screen; no card overload, nested cards, decorative gradients or redundant icon-label pairs. Reading and speaking screens stay uncluttered.
- Motion: subtle 150–250 ms transitions and no decorative bounce; no in-app motion preference is offered.
- Components define loading, empty, error, disabled, processing, saved, completed and offline states where applicable.

## 02 · Navigation and Heute

Five hubs: **Heute** (daily session, resume, due review, personal focus, weekly snapshot), **Entdecken** (authentic articles, podcasts, videos, topics, sources, saved content), **Üben** (speaking, conversation, roleplay, listening, reading, writing, grammar/Sprachgefühl, vocabulary retrieval), **Coach** (debriefs, learning profile, strengths/weaknesses, adaptive plan, coach conversation), **Profil** (vocabulary library, bookmarks, history, goals, settings, themes).

Navigation stays visible on browsing screens but hides during immersive reading, recording, full-screen activity and debrief when it distracts.

Heute hierarchy: greeting/date with unobtrusive search or profile access; main hero («DEIN TAG · 30–45 MIN» with topic, source image, one-line objective, one Start/Fortsetzen button); resume of an unfinished session in priority position with exact state preserved; one coach-selected personal focus with a reason; a compact review-due entry; one editorial discovery item; a minimal weekly snapshot without streak pressure.

Home state logic: before the session the recommendation shows; during an unfinished session Resume is primary and progress is never discarded; after completion the next meaningful step is shown.

## 03 · Daily session architecture

One adaptive journey, default 35–45 min with shorter and longer variants, weighted by objective, time, weakness, preference and recent evidence. The loop: 1 Discover → 2 Understand/Input → 3 Extract/Language → 4 Immerse/Listen → 5 Produce → 6 Refine → 7 Retain → 8 Coach & adapt. Not every activity appears every day.

Composition mixes story scenes, swipeable infographic lessons (3–6 min, one idea per frame, ending in a retrieval action) and authentic C1 media used as the actual learning material. Duration choices (15/25/35/45/60 min) restructure the session rather than deleting the main objective.

Session controls: immersive header (close, step progress, activity label, discreet overview), pause, skip with reason/confirmation for key activities, hints, replay, retry. Answers, audio position, activity state and position autosave; resume returns to the exact activity with work preserved. Clear exit behavior; confirmation only when unsaved work could be lost.

## 04 · Activity-specific layouts

The session shell stays consistent; each activity gets a layout designed for its cognitive task:

- **Discover/Story scene**: full-bleed imagery, minimal overlay text, tap to continue — no text over busy imagery.
- **Infographic lesson**: swipeable frames, one concept each, progressive disclosure, ends with retrieval/application. Never a paragraph disguised with icons.
- **Reading**: editorial typography, source/date/reading time, selectable text, optional (not per-sentence) highlights and vocabulary, reader controls, compact comprehension task after.
- **Vocabulary/collocations**: recall-first (cue before reveal), phrase + meaning + natural context + register, optional audio; reviews scheduled from recall quality. Isolated word lists are not the main experience.
- **Listening**: media-first with source metadata, clean progress/waveform, replay segments and speed; transcript hidden or selectively revealed; real speech with connected speech and varied speakers, not scripted slow audio.
- **Speaking**: very low clutter — prompt, mic state, timer, playback, stop/submit. Follow-ups, context shifts and disagreement test spontaneity. Feedback distinguishes meaning, naturalness, lexical precision, grammar, register and fluency, prioritizing 1–2 high-impact issues, offers a reformulation, and pushes the improved expression into a new situation.
- **Writing**: focused editor with task/audience/purpose/register, draft autosave, draft → feedback → rewrite → reassess loop; meaning/structure issues separated from stylistic refinements; learner ownership preserved.
- **Grammar/Sprachgefühl**: visual contrasts, transformations, word-order diagrams, timelines; principle → contrast → test → apply, with transfer beyond the exact example. No long rule dumps.

## 05 · AI Coach: feedback and adaptation

A mandatory, evidence-based post-session debrief after every completed session — not a generic score screen. Structure: 1 Completion (calm acknowledgement), 2 Stärke (specific strength with an example), 3 Fokus (one evidence-backed weakness), 4 Pattern (new/recurring/not yet established), 5 Korrektur (1–2 corrections/reformulations with the reason), 6 Behalten (retention items with scheduling), 7 Transfer (brief retry in a new context), 8 Mein Plan für dich (explicit next-session change and why).

Learner controls: accept the plan, adjust it, tell the coach the feedback was inaccurate/too difficult/not useful, inspect evidence, never forced into another session immediately.

Coach rules: assess only skills supported by evidence (mark confidence when limited); one poor response never collapses mastery (distinguish retrieval failure, time pressure, unfamiliar topic, real gaps); prioritize 1–2 issues; quote the learner's formulation and show the better option; the learner model updates across sessions, with a weekly review for longer-term trends.

## 06 · Learner model and adaptation

Continuously updated profile from evidence across sessions; no single opaque score. Tracked dimensions: spontaneous expression/response speed (interpreted cautiously), listening comprehension (connected speech, inference, attitude), lexical precision/collocations/register, grammar automaticity and pragmatic appropriateness, reading and writing quality, retention.

Adaptive logic: input is activity results, learner responses, hint use, retries, effort signals, retention performance and learner feedback; priorities weigh recurring weaknesses, learning value, due reviews, duration, preferences and recent exposure. Mastered material is not needlessly repeated; foundational gaps are not ignored because they are not preferred. The plan is visible and flexible: 2–3 current priorities, explained in plain language, adjustable.

Content quality: authentic German from credible sources with varied genres, voices, topics and registers; checked for native naturalness, collocations, pragmatics and source context. AI-generated tasks are not treated as automatically correct. Speaking tasks stay unpredictable; writing includes revision and reassessment.

## 07 · UI states, accessibility, engineering

Shared components have documented behavior; UI state and learner evidence stay separate from transient screen state. Inventory: buttons, navigation, progress segments, chips, cards, editorial hero, source metadata, expression/vocabulary cards, audio player, waveform, recording controls, transcript reveal, reader, editor, answer input, quiz prompt, coach insight, correction/reformulation, evidence indicator, activity overview, bottom sheet, dialog, search, toast, plus loading/empty/error/offline/disabled/recording/saved/completed states.

Accessibility: comfortable touch targets, labels and screen-reader descriptions, accessible contrast in all themes, meaning never encoded by accent color alone, font scaling, transcripts where available, clear mic permission and recording state with cancel/retry. No app-level motion preference is offered (owner decision, 26 Nov 2026).

Engineering: Kotlin + Compose + Material 3, MVVM/Clean Architecture; theme tokens and reusable components first; session state persists through process death; session activity, evidence, coach feedback, adaptive plan and review scheduling modeled as separate data concerns; visual QA on real rendered screens and device sizes.

## Acceptance criteria

1. Start, pause, leave and resume a session without losing answers or position.
2. Composition adapts to duration and priorities; activity layouts match their task.
3. Every completed session has a concrete, evidence-based debrief with visible next-plan adaptation.
4. The learner can accept, adjust or challenge the coach plan.
5. Review items are scheduled from recall and remain accessible in Profil.
6. Theme accents work consistently and remain readable.
7. Navigation/scroll state survives hub changes; immersive activity hides distracting navigation.
8. Empty/error/loading/processing/completed states are implemented and QA-tested.

---

## Traceability: spec requirement → code

### Visual design system (§01)

| # | Requirement | Status | Evidence |
|---|---|---|---|
| 1.1 | Palette tokens Obsidian/Graphite/Slate/Warm White/Silver/Acid Lime | VERIFIED | exact hex values in `ui/theme/Color.kt:79-96` |
| 1.2 | Editorial serif for long-form reading | PARTIAL | `ui/theme/Type.kt:32` uses Spectral (spec suggests Literata); spec says "Manrope or Inter" for UI — code uses the platform sans. Same role, different families |
| 1.3 | Theme accents Standard/Zinnober/Lagune/Safran, accent-only changes | VERIFIED | `ui/theme/AccentStyle.kt:21-25` (lime, muted guards red, cyan, yellow); logo untouched |
| 1.4 | Dark is default; light mode as warm-paper system; System/Dark/Light setting | WAIVED | Owner instruction 25 Nov 2026 removed light mode; app is dark-only (`ui/theme/Color.kt:16`, `MainActivity.kt:176`). Supersedes this spec section — see `docs/README.md` |
| 1.5 | Reduced-motion respected | VERIFIED | reduce-motion handling in `ProfileScreen.kt`, `SessionPlayerScreen.kt`, `ReadingLibraryScreen.kt` |
| 1.6 | Components define loading/empty/error/disabled/processing/saved/completed/offline states | PARTIAL | states exist per feature (see `docs/qa/offline-capability-map.md`); no single audit confirms all eight states for every shared component |
| 1.7 | One focal point / one primary action per screen; no card overload | PARTIAL | design direction followed in hub screens (`CoachHomeScreen.kt`, `ExploreScreen.kt`); enforced by convention, not by audit |

### Navigation and Heute (§02)

| # | Requirement | Status | Evidence |
|---|---|---|---|
| 2.1 | Five hubs Heute/Entdecken/Üben/Coach/Profil | VERIFIED | `MainActivity.kt:106` `topDestinationsFor` |
| 2.2 | Heute: hero with topic/objective/Start button, resume in priority position, personal focus, review-due, discovery item, weekly snapshot | VERIFIED | `ui/screens/CoachHomeScreen.kt` (weekly line at :210-212); resume logic per §7 of MASTER-SPEC |
| 2.3 | Resume preserves exact session state | VERIFIED | autosave/resume in `SessionPlayerScreen.kt` + `domain/engine/DailySessionPlanner.kt` (see 3.2) |
| 2.4 | Navigation hides during immersive activity/debrief | PARTIAL | immersive session shell owns its chrome; not systematically verified for every hub transition |
| 2.5 | Entdecken: authentic content + saved + Thema/Quelle filters | VERIFIED | `ui/screens/ExploreScreen.kt` incl. §47.5 filter row |
| 2.6 | Üben/Coach/Profil hub contents | VERIFIED | `UebenHubScreen.kt`, `CoachHubScreen.kt`, `ProfileScreen.kt` |

### Daily session architecture (§03)

| # | Requirement | Status | Evidence |
|---|---|---|---|
| 3.1 | 7-phase loop Discover→Input→Language→Listen→Produce→Refine→Retain + Coach & adapt | IMPLEMENTED (code; execution pending) | `AuthenticLessonEngine` composes seven concrete activities from one trust-gated listening mission; `AuthenticLessonStore` persists each ordered stage, `DiagnosticController` connects Refine to the scored Produce observation and keeps Retain closed-book, and `AuthenticLessonQueuePolicy` keeps a contiguous ordered prefix. `ReviewedAuthenticLessonGenerator` now generates/reviews all seven stages. When no eligible source exists or an acute override wins, this is not presented as a complete seven-phase lesson. Tests are authored in `AuthenticLessonEngineTest`, `AuthenticLessonGeneratorTest`, `AuthenticLessonPersistenceTest`, `AuthenticLessonQueuePolicyTest` and `SessionInterruptionTest`; current-HEAD execution remains pending. |
| 3.2 | Durations 15/25/35/45/60 with restructured budgets, profiles (reading/listening/speaking/writing/Sprachgefühl/immersion), weekday rhythm | IMPLEMENTED (content estimate; execution pending) | `AuthenticLessonEngine` chooses transcript words, collocations, comprehension probes, audio replays and output depth from the requested 5–60 min target. `SessionActivityDurationEstimator` sums configured activity seconds; `AuthenticLessonQueuePolicy` selects whole activities in order and stops at the first activity that would exceed the target. The UI shows estimated available minutes and phase coverage against the selected target. Underfill is valid output, not hidden filler. This estimates configured learning work, not actual elapsed wall-clock time; device timing remains open. Tests are authored and await CI. |
| 3.3 | Infographic lessons: swipeable frames, one idea each, retrieval at the end, 3–6 min | PARTIAL (26 Nov structural sweep) | 46 repo decks have three ordered teaching steps, six contextual transformations, a prompted micro-check, a clause puzzle and a before/diagnosis/after correction. `s2-psy-attention` had a blank prompt key, now corrected; a structural integrity test protects the loader contract. This does not prove every visual teaches one clear concept or that each rendered frame is linguistically/editorially sound. |
| 3.4 | Session controls: pause, skip-with-reason, hints, replay, immersive header, autosave | VERIFIED | `SessionPlayerScreen.kt` (pause/skip/hint/ETA header); persistence via planner + `MainViewModel.kt` |
| 3.5 | One topic · one authentic source · one objective per session | IMPLEMENTED (code; execution pending) | Every composed beat carries the same `sessionAnchorId`, lesson key and shared objective; the audio and transcript come from the same trust-gated mission. See `AuthenticLessonEngine.kt` and `AuthenticLessonEngineTest`. |

### Activity layouts (§04)

| # | Requirement | Status | Evidence |
|---|---|---|---|
| 4.1 | Discover/story scene: full-bleed imagery, minimal overlay | VERIFIED | `ui/screens/StorySceneView.kt`, `ui/components/GeneratedSceneCanvas.kt` |
| 4.2 | Reading: editorial typography, source metadata, selectable text, comprehension task | VERIFIED | `ui/screens/ArticleReader.kt`, `ArticleReader`-backed INPUT phase |
| 4.3 | Vocabulary: recall-first, context + register, scheduled reviews | VERIFIED | recall-first production practice (`ui/components/VocabularyProductionPractice.kt`); SRS scheduling in `domain/vocabulary/` |
| 4.4 | Listening: real audio, waveform/progress, replay, transcript reveal | VERIFIED | `ui/components/PodcastTranscriptPlayer.kt`, `ui/components/VoiceWaveformVisualizer.kt` |
| 4.5 | Speaking: low clutter, mic state, follow-ups, reformulate-and-retry | VERIFIED | `SpeakHomeScreen.kt`, roleplay decks (`LiveVoiceRoleplayDeck.kt`), naturalness coach |
| 4.6 | Writing: draft → feedback → rewrite → reassess | PARTIAL | The two-round draft/rewrite/reassess flow is wired through `WritingRevisionLoop` and `MainViewModel`; broader format coverage and journeys beyond two rounds remain unverified. A dedicated screen is not itself required by this criterion. |
| 4.7 | Grammar: principle → contrast → test → apply with transfer | VERIFIED | grammar modules in `UebenHubScreen.kt` + `ui/components/C1RoadmapComponents.kt`; transfer questions in RETAIN |

### AI Coach (§05)

| # | Requirement | Status | Evidence |
|---|---|---|---|
| 5.1 | Mandatory evidence-based debrief (Completion/Stärke/Fokus/Pattern/Korrektur/Behalten/Transfer/Plan) | PARTIAL (26 Nov follow-up) | `CoachDebriefEngine` now aggregates by skill only after retaining per-task evidence and does not create a persistent weakness/mastery plan from one observation. The full longitudinal evidence chain and on-device debrief flow still need validation. |
| 5.2 | Accept / adjust / challenge plan | VERIFIED | `CoachDebriefEngine.applyResponse(LearnerResponse)` wired in `CoachDebriefScreen.kt:134-161` |
| 5.3 | Assess only evidence-backed skills | PARTIAL (26 Nov follow-up) | `DiagnosticController` now preserves separate scored task observations; debrief aggregation requires at least two observations in a skill or an explicit recurring flag before stable weaknesses/mastery alter the plan. One response is described as an observation, not a trend. Longitudinal cross-context validation remains open. |
| 5.4 | Weekly trend review distinct from daily debrief | IMPLEMENTED (code/tests) | Weekly evidence is surfaced separately through the progression report and Lernmuster insight cards; engine/mapper tests exist. Physical-device presentation remains unverified. |

### Learner model (§06)

| # | Requirement | Status | Evidence |
|---|---|---|---|
| 6.1 | Multi-dimension learner model, no opaque single score | VERIFIED | skill-domain evidence model (`C1SkillDomain` in `CoachDebriefEngine.kt`), diagnostics in `domain/engine/DiagnosticController.kt` |
| 6.1a | Longitudinal evidence pipeline: coach answers "what do I struggle with / knowledge gap vs retrieval / recurring mistakes / month improvement / over-practicing / what to stop / why tomorrow" from history without overreacting; every claim carries its evidence | VERIFIED | `domain/engine/LearnerEvidenceEngine.kt` (7 questions, sample-size thresholds, basis per insight), fed from `learning_observations` + `mistake_ledger`, computed in `DiagnosticController.kt`, shown as "Was die Evidenz sagt" in `CoachHubScreen.kt`; tests `LearnerEvidenceEngineTest` (10) |
| 6.2 | Adaptive priorities from evidence + due reviews + preferences | PARTIAL (27 Nov follow-up) | `DailySessionPlanner.kt`, `TopicInterestEngine.kt` and `StintSequenceOptimizer.kt` prioritize available evidence and preferences. Phase mapping preserves explicit assignments and maps authentic media listening to LISTEN. A real source-grounded DISCOVER prediction is now composed and full seven-phase coverage is verified with sufficient content (`SevenPhaseJourneyTest`); short or repair days honestly report omitted phases instead of filler. CI/device verification is still pending. |
| 6.3 | Visible, adjustable 2–3 priorities | VERIFIED | plan surfaced in debrief ("Mein Plan für dich") and `CoachHomeScreen` focus card |
| 6.4 | Authentic content, varied genres/registers, content QA | PARTIAL | Source discovery and media provenance checks exist. The 46-unit quality audit remains unreviewed on linguistic accuracy, level fit, redundancy and pedagogical value; structural integrity is not editorial sign-off. |
| 6.5 | Authentic-source content pipeline: discovery → extraction/transcription/context → C1 objectives/vocabulary/tasks → native-quality review → structured reusable asset (in Ä); assets are reused across sessions, never regenerated as disposable day content | VERIFIED | `domain/engine/ContentAssetPipeline.kt` (5 stages, deterministic validation with named checks), `domain/engine/ContentAssetStore.kt`, `data/local/ContentAssetEntities.kt` + `ContentAssetDao.kt` (`content_assets` keyed by source URL, forward-only stage moves, usage ledger `content_asset_usages`), ingested from the article track and listening missions in `DiagnosticController.kt` (`ingestReusableAsset`/`ingestMissionAsset`), surfaced as "Inhaltsbibliothek" in `CoachHubScreen.kt` (quality score + reuse count per asset); DB migration 20→21; tests `ContentAssetPipelineTest` (6) |

### UI states, accessibility, engineering (§07)

| # | Requirement | Status | Evidence |
|---|---|---|---|
| 7.1 | Shared component inventory with documented states | PARTIAL | DS components in `ui/theme/UiPolishPrimitives.kt`, `ui/ds/`; no per-component state documentation page |
| 7.2 | Touch targets, contrast, no color-only meaning, font scaling | VERIFIED | `minimumInteractiveComponentSize` usage (`UiPolishPrimitives.kt:418`); audits in `docs/qa/theme-accessibility-audit.md`, `docs/qa/theme-regression-matrix.md` |
| 7.3 | Session persists through process death | VERIFIED | session state in `MainViewModel`/data layer; resume acceptance-tested (emulator smoke runs in CI) |
| 7.4 | Activity/evidence/coach/plan/review as separate data concerns | VERIFIED | split across `domain/engine/` (planner, debrief), `domain/vocabulary/` (SRS), `data/` repositories |

### Acceptance criteria (§08)

| # | Criterion | Status |
|---|---|---|
| A1 | Start/pause/leave/resume without loss | VERIFIED (3.4, 7.3) |
| A2 | Composition adapts; layouts match task | VERIFIED (3.2, §04) |
| A3 | Evidence-based debrief + visible next-plan adaptation | VERIFIED (5.1) |
| A4 | Accept/adjust/challenge plan | VERIFIED (5.2) |
| A5 | Recall-scheduled reviews accessible in Profil | VERIFIED (4.3, `ProfileScreen.kt` vocabulary library) |
| A6 | Theme accents consistent and readable | VERIFIED (1.3, theme regression matrix) |
| A7 | Navigation/scroll state across hubs; immersive hides nav | PARTIAL (2.4) |
| A8 | All UI states implemented and QA-tested | PARTIAL (1.6) |

### Genuine gaps

Open items, most important first:

1. **Session estimate versus observed elapsed time (3.2)** — the planner estimates duration from configured activity quantities; it does not yet record actual elapsed learner time per activity or calibrate its estimates against observed durations. The UI must keep labeling the value as an estimate.
2. **Seven-stage execution and recovery tests (3.1/7.3)** — tests have been authored for source dependency, underfill, short/60-minute targets and interruption/resume, but they are not verified until current-HEAD Gradle/CI execution.
3. **Weekly trend presentation QA (5.4)** — weekly evidence cards now exist outside the daily debrief; their full device presentation and learner comprehension remain unverified.
2. **Writing breadth (4.6)** — the two-round rewrite loop is implemented; broader writing formats and journeys beyond two rounds remain unverified.
3. **Component state documentation (7.1, A8)** — DS components exist, but there is no inventory page confirming all eight states per component; would need a systematic audit.
4. **Immersive nav hiding (2.4, A7)** — followed in the session shell, not systematically verified across hub transitions.
5. **Typography families (1.2)** — Spectral instead of Literata, platform sans instead of Manrope/Inter. Deliberate substitution unless the owner wants the exact families.

Waived, not a gap: light mode (1.4) — removed by owner instruction 25 Nov 2026; the spec's System/Dark/Light requirement is superseded (see `docs/README.md`).

## Verification note

Historical VERIFIED rows were checked against the cited source at commit `d9dc1b5`; they are not proof that the current PR head builds or passes. The dated update below records the current source-level implementation. Content editorial review, measured elapsed-time calibration and device validation remain open; see `docs/qa/master-spec-traceability.md`.


## 26 Nov 2026 — seven-stage composer and duration reconciliation

- Composition order is now explicit and concrete: Discover (prediction/activation), Input (transcript comprehension), Language (source-derived collocations and grammar noticing), Listen (verified audio and comprehension), Produce (independent response), Refine (reformulation after scored feedback), Retain (closed-book retrieval).
- All seven tasks use one selected trusted listening mission and carry a shared lesson/anchor/objective. The source gate requires an approved HTTPS audio host, a verified mission, transcript, valid audio segment, comprehension content, and sufficient text/language targets.
- The persisted Room lesson stores one row per stage. Existing three-stage lessons migrate to seven; completed reading/production/precision evidence maps to Input/Produce/Language respectively and remains completed. Pending stages are rebuilt under the new stage IDs. Resume continues from the first incomplete persisted stage.
- Refinement is not exposed until the Produce-stage observation exists. Its context includes the learner response and coach feedback. Retain is projected without transcript, notes, collocations or previous response context.
- Requested duration changes content depth: transcript excerpt length, collocation count, comprehension probes, audio replay count and production target. Activity time is estimated from configured quantities in seconds; the queue selects a complete ordered prefix that fits and does not cut an activity. An underfilled session remains underfilled and the UI shows its estimated available time and phase coverage.
- The duration value is a content-based estimate, not observed wall-clock time. Actual elapsed-time telemetry and estimate calibration remain open.
- Regression coverage added/updated: `AuthenticLessonEngineTest`, `AuthenticLessonGeneratorTest`, `AuthenticLessonPersistenceTest`, `AuthenticLessonQueuePolicyTest`, `SessionActivityDurationEstimatorTest`, `SessionInterruptionTest`, and `DailySessionPlannerTest`. Execution against the current head is pending; no pass is claimed.
