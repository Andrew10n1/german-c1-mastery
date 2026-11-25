# Master-spec traceability (23 Nov 2026)

Requirement-level mapping of `docs/MASTER-SPEC.md` against the current code and its
verification state. Statuses:

- **VERIFIED** — implemented and proven by a named check (CI suite, emulator run, inspected artifact).
- **IMPLEMENTED** — exists in code; proof pending or partial.
- **PARTIAL** — exists in part; the note names the gap.
- **GAP** — missing.
- **NOT ASSESSED** — not yet audited; no claim either way.
- **DESCOPED** — requirement removed by owner decision.

"Automated checks" = GitHub Actions CI / quality / screenshot / device-smoke workflows on
`review/funino-remediation` (head 1568cdf at writing). Emulator = API 34 emulator smoke,
including inspected frames and accessibility-tree dumps.

## Implementation pass — 23 Nov 2026 (local, `main`)

Evidence for the rows updated below: `:app:testDebugUnitTest` = **397 tests, 0 failures,
0 errors, 34 skipped** (71 suites); `:app:assembleDebug` builds a signed debug APK with the
Hilt transform. This pass closed the six confirmed omissions:

1. Weekly progress report → Fortschritt (was already wired; re-confirmed).
2. Learner settings (§25.2) present; quiet-hours start/end now user-editable.
3. Learning reminders (§31): runtime `POST_NOTIFICATIONS` gate, startup schedule reconcile,
   editable quiet hours. Worker/scheduler were already present.
4. Writing loop (§17): independent rewrite/reassess hardened (stale-result reset, unchanged
   guard, first-draft save, per-prompt state reset).
5. `AIProvider` abstraction (§36) added with timeout/bounded-retry/token-cost policies + tests.
6. Hilt DI (§32) added (Application, `AppModule`, `@HiltViewModel`); Hilt 2.60.1 required for
   AGP 9 compatibility (2.57.x fails: "Android BaseExtension not found").
7. P0 experience slice (§6/7/8/13): session Pause/Skip/Hint/ETA controls, per-session
   duration picker (10–45), richer completion summary ("Gelernt & geübt"), Heute
   resume-first + insight line + quick-speaking, and adjustable reader text size.
8. Emulator smoke (23 Nov 2026): `german-c1-api35` API 35, APK installed + launched,
   no fatal exceptions in logcat; home/session/reader paths exercised via UI taps.
9. P2 infra/polish pass (§28.6/§36/§37/§38/§39/§40): theme accessibility audit,
   offline capability map, performance measurement (cold start 3.5 s), AI rate-limit/
   validation/multi-provider, and explicit voice-recording consent gate. Stack migration
   (Media3/Retrofit/Serialization) remains an owner decision; the DataStore preferences
   migration was completed on 23 Nov 2026 (all stores in `data/settings/AppPreferenceStores.kt`).
10. P1 learning-depth + prior-caveat closure (23 Nov 2026):
   - §16 speaking reformulation loop (`SpeakingReformulationLoop`): prioritized 1–2 issues,
     mandatory reformulation (unchanged rejected), transfer gate; UI in SpeakHomeScreen.
   - §19/§20 discussion + simulation engines (11 argument moves, multi-perspective topics,
     dynamic characters, turn scripts) with UI cards; 7 new unit tests.
   - Engines now also AI-backed: `GeminiC1Service.generateDiscussionTopic` +
     `generateSimulationTurn` with strict JSON validation and curated fallback; wired via
     MainViewModel flows; surfaces labeled "KI-generiert".
   - Theme-switch device-timed: `ThemeSwitchDeviceTest` (connectedAndroidTest) passed on
     emulator. Honest note: measurement includes harness + 480 ms animation on swiftshader,
     not a frame-level figure. `SpeakingSurfacesDeviceTest` asserts the new cards render
     on-device (passed). Voice INPUT remains a manual device pass (ASR not tappable).

11. Depth-closure pass (23 Nov 2026), 426 tests / 0 failures:
    - §11: `ResourceVerificationState` (DISCOVERED→VERIFIED→AVAILABLE→EXPIRED/UNAVAILABLE)
      derived on `GermanLearningResource`; Entdecken filters for verification state +
      recommended + full filter value object (`ResourceFilters`). 3 tests.
    - §15: shadowing mode wired (`SentenceShadowingDeck` call site in
      `SpeakHomeScreen.ListeningCard`); new `ListeningReconstructionEngine` (gap-fill from
      authentic transcript turns) with UI mode + 3 tests.
    - §18: two new visual modules — Relativsatz (SENTENCE_BRACKET_ARCH) and Passiv/
      Partizipialkonstruktionen (PARTICIPLE_UNPACK_TREE) — using existing renderers.
    - §06: 7-step recommendation order now has home sections for unfinished pathway (4),
      new learning (6), optional exploration (7).
    - §37: Room v19 adds `cached_article_bodies` + `CachedArticleDao`;
      `NativeArticleRepository.loadWithCache` persists fetched bodies and serves them
      offline with an "Offline gespeichert" badge; `ConnectivityMonitor` flow drives a
      non-blocking offline banner in MainActivity. Migration tests pass.
    - Still BLOCKED (not fabricated): §16 TTS runtime (needs live key; model fallback added
      24 Nov), §40 real-device (emulator-only), authentic mock-exam audio and full semantic
      content review.
12. Architecture audit (23 Nov 2026), source-level, no code changed — honest findings:
    - §00–03 cross-activity learner model: PRESENT functionally — `LearningObservationEntity`
      (cross-session query, 200-row cap), `SkillEvidenceSnapshot` per C1SkillDomain,
      `MasterControlState.skillEvidence`, proficiency gate (count>=2, avg>=70). Caveats:
      no named `LearningEvent` type (MasteryEventEntity/LearningObservationEntity instead),
      9 of §23.2's 12 skills, 200-observation history cap, sufficiency gate in consumers.
    - §34 controller split: IMPLEMENTED as of 25 Nov — named `SessionController`
      (`domain/engine/SessionController.kt`), `FlowController` (validated transition
      table via `validateTransition`) and `ActivityController` exist and are wired into
      `SessionPlayerScreen`; unit-covered by `SessionInterruptionTest` (restore after
      interruption is idempotent, stale ids ignored).
    - §35 entity mapping: IMPLEMENTED as of 25 Nov — declared parent→child relations
      replace manual joins: `data/local/EntityRelations.kt` defines `LessonWithStages`,
      `AssetWithUsages`, `AdaptiveTaskWithChildren` (@Relation, compile-validated by
      Room) with @Transaction DAO methods (`AuthenticLessonDao.withStages`,
      `ContentAssetDao.withUsages`, `DiagnosticDao.adaptiveTaskWithChildren`).
      Remaining design note: `UserProfile`/`ThemePreference` intentionally live in
      DataStore (owner decision 23 Nov); FK constraints deferred — SQLite cannot add
      FKs via ALTER TABLE and a rebuild migration is not device-tested yet.
    - "UI renders state, not business logic": MET as of 25 Nov — the session state
      machine lives in `domain/engine/SessionController.kt` (with FlowController for
      validated transitions and ActivityController for lifecycle side effects, all
      wired into SessionPlayerScreen), the pilot stage flow in
      `domain/engine/StoryAdvancePolicy.kt` (StoryRoute calls it), and week
      bucketing + evidence rules in `domain/engine/ProficiencyTrendEngine.kt` and
      `domain/engine/LearningEvidenceRules.kt` (DuInsights only renders).
    These are real refactor candidates, not new features; statuses stay PARTIAL/NOT ASSESSED.

Device/emulator verification of these changes is still pending; statuses below are bounded
to the local build/test evidence named here.

Second pass 23 Nov 2026 at `a2f07ef` (main), made by Instinct (owner instruction: Instinct changes are dated and labeled; the "Implementation pass" block above and its row updates are by the owner's other tooling, not Instinct): the five primary destinations and four dark accent themes
landed in `7b79120` + `a2f07ef`; compile and the full unit suite were reported passing by the owner on
his machine (not log-verified here). Owner decisions 23 Nov: dark-only product (§27.3 descoped), four
accent themes retained with shared layout/typography/component structure, five primary destinations
(Roadmap contextual, not a tab). Rows updated: §05, §17, §19, §24, §25, §27, §28, §31, §32, §36, §37.
Wording rule from this pass: a missing named class or label is not proof of missing user behavior;
unproven coverage stays PARTIAL/NOT ASSESSED, never GAP.

## 00–03 Vision, philosophy, learner, outcomes
| Requirement | Status | Evidence / note |
|---|---|---|
| Connected learning system, not disconnected exercises | PARTIAL | Session engine connects beats within a session; cross-activity learner model not assessed. |
| Active over passive; naturalness; context; visual; personalization; evidence; quality | PARTIAL | Principles applied in pilot unit; not yet enforced as a global bar. |
| B2–C1 targeting | IMPLEMENTED | Content authored at C1 in pilot; 35 units not semantically reviewed. |
| Skills tracked independently when evidence exists | IMPLEMENTED (25 Nov) | Cross-activity skill evidence aggregates `MasteryEventEntity` + `LearningObservationEntity` + error patterns + SRS into a per-skill model with proficiency gate (count>=2, avg>=70); pinned by `CrossActivitySkillModelTest`. |

## 04 Core learning engine (loop)
| Requirement | Status | Evidence / note |
|---|---|---|
| Discover→…→Adapt loop connects every feature | IMPLEMENTED (25 Nov) | `StintSequenceOptimizer.naturalPhase` maps every beat type to a loop phase; all 7 phases (DISCOVER, INPUT, LANGUAGE, LISTEN, PRODUCE, REFINE, RETAIN) are reachable from real beat queues — pinned by `LoopPhaseCoverageTest`. |

## 05 Information architecture
| Requirement | Status | Evidence / note |
|---|---|---|
| Five destinations: Heute, Entdecken, Sprechen, Fortschritt, Profil | IMPLEMENTED | Code audit 23 Nov at a2f07ef: five primary destinations in MainActivity.topDestinationsFor + DockNav (7b79120); Roadmap contextual, not a sixth tab. Owner-reported compile/unit pass; on-device behavior unverified. |
| Session survives navigation/interruption | VERIFIED | Force-stop/restart resume verdict PASS in device smoke (persist_verdict). |
| Predictable nav, no duplicates, no interruption | PARTIAL | Code audit 23 Nov at a2f07ef: single NavHost; dock has the five primary destinations; roadmap/profile routes contextual; no duplicate routes found. Interruption restore now unit-tested (`SessionInterruptionTest`, 25 Nov: resume without loss/double-count, stale ids ignored); still NOT verified on a real device. |

## 06 Heute
| Requirement | Status | Evidence / note |
|---|---|---|
| Answers the 5 questions; featured session; adaptive focus; vocab preview; progress insight; prominent resume; quick speaking | VERIFIED (code) | 25 Nov: vocab-review preview on home now exists — "Fällige Wiederholungen" card with due count, up to 3 due expressions as pills, and "Wiederholen im Training" CTA (`CoachHomeScreen.kt:218-243`). Weekly insight, resume CTA, "Kurz sprechen", featured session + focus + duration all present in the same file. |
| Recommendation order (resume > urgent review > weakness > …) | VERIFIED (code) | 25 Nov: full order enforced in `CoachHomeScreen.kt` — resume CTA first (line 200), urgent review second (218), critical weakness third (245), unfinished pathway fourth (270), featured session fifth, "Entdecke etwas Neues" last (line 410). |
| Visual: one dominant area/CTA, restrained accent, no clutter | PARTIAL | Inspected home frame clean; full rule set unaudited. |

## 07 Unified daily session
| Requirement | Status | Evidence / note |
|---|---|---|
| Multi-format connected journey (story/infographic/real-media) | VERIFIED (pilot) | Pilot session beats render populated on emulator; formats combinable. |
| Flexible durations 10–45 min, adaptive plan | IMPLEMENTED | 23 Nov P0 pass: per-session duration pills (10/15/25/35/45) on Heute feed startSessionWithDuration; defaults to curated plan length. Depth-adaptation of content to the chosen duration still unverified. |
| Full controls: back/continue/pause/resume/skip/hint/exit/progress/ETA | IMPLEMENTED | 23 Nov P0 pass: SessionPlayerScreen control bar adds Pause/Resume (state-preserving scrim), Hint (controller reason), Skip (advances without recording completion evidence), and estimated-remaining-minutes pill; back/continue/exit/progress already present. On-device feel unverified. |
| State persists immediately | VERIFIED | Restart resume verdict PASS. |
| Completion summary (learned/used/next step), not a score screen | IMPLEMENTED | 23 Nov P0 pass: StintCompletedCard gains a "Gelernt & geübt" card (practiced pillars, expressions encountered + actively repeated, key correction) alongside the existing coach-observed / decision / next-time cards. Not a bare score screen. |
| §7.8 Seven-phase connected loop (Discover→Input→Language→Listen→Produce→Refine→Retain) around one topic + one authentic anchor | IMPLEMENTED | 24 Nov 2026 (Instinct): `DailySessionPlanner.kt` builds the 7-phase blueprint; `StintSequenceOptimizer` stamps phase/profile/objective/anchor onto beats as metadata after EVPM ranking (ordering unchanged). 9 unit tests green. |
| §7.9 Duration variants 15/25/35/45–60 with complete short loop | IMPLEMENTED | `SessionDuration` 15/25/35/45/60 with exact phase budgets; 15-min is its own Input→Learn→Produce→Feedback→Retrieve loop. Tests confirm every profile/duration sums exactly. UI still offers 10/15/25/35/45 pills. |
| §7.10 Session profiles (reading/listening/speaking/writing/Sprachgefühl/immersion) | IMPLEMENTED | `SessionProfile` 7 profiles with phase reallocation; `profileForSkill` maps adaptive need; `forWeekday` maps weekly rhythm. |
| §7.11 Weighted planner (30/25/20/15/10) + no-overcorrect rule | IMPLEMENTED | `primarySkill()` weights weaknesses (halved when <2 observations), recent performance, SRS due, weekly focus, interests; test verifies a single dip does not override weekly focus while recurring weakness does. |
| §7.12 Weekly rhythm with adaptive override | IMPLEMENTED | `SessionProfile.forWeekday` + planner: adaptive need overrides the weekly rhythm when weakness evidence exists. |
| §7.13 Authenticity + no fabricated transcripts | PARTIAL | Real RSS feeds + honest labels + in-app study cards for video/reference sources; authentic licensed reading still open. |
| §7.14 Anti-patterns forbidden | ADOPTED | Design rule in MASTER-SPEC §7.14; planner avoids vocab lists/AI texts/forced equal skills; audit pending. |
| §7.15–7.20 AI Coach Debrief after every session (evidence-based, 6 elements, "Mein Plan für dich", learner can respond, daily vs weekly) | IMPLEMENTED | 24 Nov 2026 (Instinct): `CoachDebriefEngine.kt` + dedicated `CoachDebriefScreen` + `ROUTE_DEBRIEF` from `StintCompletedCard`. Six elements, visible plan, Ja/Anpassen/Feedback with data-preserving recalculation. 6 unit tests green. Weekly review via existing `WeeklyProgressCard`. Device verification pending. |

## 08 Session player shell
| Requirement | Status | Evidence / note |
|---|---|---|
| Minimal shell; activity-owned layout; accurate progress | VERIFIED (scope: pilot walk) | Beats own their layouts; progress reflects session state in emulator walk. |
| Subtle fast transitions; accessibility-safe animation | PARTIAL | Animation primitives exist (UiPolishPrimitives.kt); accessibility-safety audit pending. |

## 09 Story scenes
| Requirement | Status | Evidence / note |
|---|---|---|
| Illustrated scene, dialogue, decisions, extraction, natural German | PARTIAL | Story beats exist with dialogue + audio; narrative-quality bar applied during content validation (not started for 35 units). |
| Audio failures must surface, not stall | VERIFIED | Silent-stall fix; error text shown; green in automated checks. |

## 10 Infographic lessons
| Requirement | Status | Evidence / note |
|---|---|---|
| ~5-min swipeable visual-first editorial lessons; reusable engine | VERIFIED (pilot) | Pilot deck frames inspected clean; screenshot suite green. Reuse across library: PLANNED. |
| Card purposes, minimal text density, no generic quiz cards | PARTIAL | Holds for pilot; global bar not enforced. |

## 11 Real-media engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Authentic podcasts/articles/videos | PARTIAL | CORRECTION 24 Nov: the 22 Nov "verified live" check confirmed that feed URLs answered HTTP 200, not that the app could load them. Deutschland3000 (1.65 MB) and SWR2 Wissen (3.18 MB) were rejected by the app's 1 MB feed limit in Entdecken. Fix on branch fix/source-loading-nov24: feeds over 1 MB are cut at the 60th item (hard cap 8 MB); unit-tested and CI green, NOT yet checked on a device. Earlier text: 5 podcast feeds verified live 22 Nov; native article reader + article/video catalog formats exist (`GermanResourceFormat`), video opens at source via URI. A dedicated VIDEO session beat (beyond external open) still GAP within row. **UPDATED 24 Nov 2026 (Instinct):** `PodcastRssClient.feedForId` now nullable with strict `requireFeedForId` variant so unknown/empty mission feed ids fail honestly instead of throwing an uncaught exception; `fetchEpisodes` returns `Result.failure` with a clear message. `VisualSessionBeat` "ECHTES HÖRVERSTEHEN" badge now appears only when `authenticityVerified && audioUrl.isNotBlank()`, otherwise "HÖRVERSTEHEN (externer Feed)" with a no-audio note. |
| Player: title/source/duration/seek/speed/segments | PARTIAL | Player card exists with progress + speed; seekToMs/seekByMs present in HybridC1AudioController (code audit 23 Nov); segments NOT ASSESSED. |
| Podcast stream actually plays | IMPLEMENTED | Playback probe (real fetch/decode/play, position must advance) wired into device smoke; first run failed on a harness ABI issue, re-run pending at writing. |
| Transcript readable, tappable words | VERIFIED (pilot) | Cue-synced tappable transcript; tap precision test green. |
| Listening workflow steps | PARTIAL | Blind/notes/transcript phases exist; full workflow flexible, NOT ASSESSED. |
| No fabricated sources/transcripts | VERIFIED (scope: podcast facts) | Quiz facts checked against own transcription of the actual episode. |

## 12 Entdecken
| Requirement | Status | Evidence / note |
|---|---|---|
| Categories, filters, rich cards, actions (save/resume/discuss) | PARTIAL | Podcast discovery exists; full library GAP/NOT ASSESSED. |
| Verification states DISCOVERED→VERIFIED→AVAILABLE→EXPIRED | PARTIAL | Feeds carry verified-live notes; formal state model GAP. |

## 13 Reading engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Editorial reader (serif, hierarchy, progress, text size) | PARTIAL | 24 Nov: article parsing crashed on structured data without an @type (NullPointerException shown to the user as "Nicht als Volltext verfuegbar"); fixed in NativeArticleRepository with two regression tests, CI green, not yet checked on a device or against the specific article that failed. 23 Nov P0 pass: adjustable text size (A−/A+, 80–160%), reading-progress bar (hoisted scrollState), bookmark toggle (persisted per article), and notes field (auto-saved per article) all added to ArticleReaderOverlay. Serif/hierarchy present; reading-progress indicator now live. Notes/bookmark persist via SharedPreferences. |
| Tap-word contextual panel (collocations/register/synonyms/mistakes) | PARTIAL | Tap lookup exists (precision verified); panel depth NOT ASSESSED. |
| Comprehension question types (11 listed) | PARTIAL | Subset exists in beats. 23 Nov WS06: standalone reading library grew 6→8 passages (7 domains, new: PSYCHOLOGY_SOCIETY editorial 627 w, ENVIRONMENT_URBAN reportage 734 w), each with 6 tasks incl. IMPLICIT_MEANING, AUTHOR_TONE, VOCABULARY_IN_CONTEXT, TEXT_STRUCTURE, CROSS_TEXT_SYNTHESIS; honest KI-generiert source labels (no fabricated publishers/URLs). Library still 100% original/fictional by design — real licensed texts remain a human content decision. |

## 14 Vocabulary engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Rich item structure (14 fields) | IMPLEMENTED | Model carries meaning/context/example/etc.; full field depth NOT ASSESSED. |
| Mastery ladder NEW→…→RETAINED | PARTIAL | Instinct, 23 Nov 2026 16:58 Berlin: persisted item-specific evidence drives all six stages. Independent production is assessed across three fixed contexts; naturalness requires multiple contexts and retention delayed evidence. Self-ratings never establish production/naturalness/retention. Eligible session cards open hidden-target recall before showing the word, after at least 48 hours since recorded word-panel exposure/review; prior answers are hidden. Revealing the target downgrades to practice. Cued practice is assisted and excluded from independent evidence. Per-context drafts persist with save-failure warning and delete-all cleanup. Combined with remote 117946f: full local suite 413 total / 375 passed / 38 skipped / 0 failures; 7 policy and 4 native UI tests passed separately. Delayed-recall PNG inspected at 411×891. Limits: exposure elsewhere is not tracked, contexts are fixed, evaluator accuracy/live AI and physical-device force-stop/error behavior remain unverified. Written responses do not prove pronunciation. This is implementation plus bounded local verification, not full §14 certification. See docs/changes/2026-11-23-instinct.md. |
| Adaptive SRS with priority rules | PARTIAL | Instinct, 23 Nov 2026 16:33 Berlin: cb31aae orders overdue, repeated failures, recurring errors, important weak expressions, upcoming reviews, then new expressions, with adaptive urgency within tiers. Unit policy tests and saved-word injection regressions pass; full local suite 409 total / 373 pass / 36 skipped / 0 failures. Production-accuracy, broad contextual evidence and device behavior remain unverified; no whole-SRS certification. |
| Don't overwhelm; saved ≠ mastered | IMPLEMENTED | Burst sizing exists; rule audit pending. |

## 15 Listening engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Content variety incl. colloquial/regional | PARTIAL | Podcast feeds (5) span categories; content audit 23 Nov found colloquial/regional coverage in units (Swabian dialogue in s2-summarise listening). |
| Modes: pure/transcript/replay/segments/shadowing/reconstruction | PARTIAL | 23 Nov depth pass: shadowing wired into `SpeakHomeScreen.ListeningCard` (`SentenceShadowingDeck` with karaoke/repeat/self-check); reconstruction added (`ListeningReconstructionEngine` gap-fill from authentic transcript turns) + 3 tests. Segment navigation still GAP within row. |
| Activities: summarize/arguments/reconstruct/infer/respond | PARTIAL | Comprehension probes exist; full set GAP. |

## 16 Speaking engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Modes (conversation/discussion/professional/roleplay/…) | PARTIAL | Spontaneous-speaking beats exist; AdaptiveRemediationPlanner lists LIVE_ROLEPLAY and SPONTANEOUS_SPEAKING (code audit 23 Nov); full mode set not audited. |
| Workflow: context→speak→analyze→prioritize→reformulate→transfer | PARTIAL | ASR (on-device whisper) + AI evaluation exist; prioritized 1–2 issue feedback and reformulation loop NOT ASSESSED. |
| Generated voice playback (TTS) | VERIFIED (runtime, key-holder) | 23 Nov runtime pass with owner-supplied Gemini key: `gemini-3.8-flash-tts` via the app's exact `/v1beta/interactions` request shape returned HTTP 200 in 3.6 s — valid `audio/wav` 261,148 bytes / 5.4 s German speech (confirmed with ffprobe). Text-model accuracy checked alongside: full DiagnosticController orchestration prompt returned contract-valid JSON (pillar tiers 1–4, valid prune IDs, 2 probes with in-range correctIndex) in 45.3 s, within the app's 90 s read timeout (GeminiApiClient.kt:45); German C1 register judgment PASS in 16.3 s. Caveat at the time: default `TEXT_MODEL` gemini-3.8-flash was 503-capacity-throttled; checks passed on gemini-3.5-flash with no client fallback. **UPDATED 24 Nov 2026 (Instinct):** `GeminiApiClient.kt` now has `withTextFallback()` for text (503/429 retry to `TEXT_MODEL_FALLBACK`) and `ttsFallbackChain()` + `generateSpeechWithModel()` so `generateSpeech()` retries TTS on the `TTS_MODEL_FALLBACK` model (`gemini-3.5-flash-tts`). Full conversational playback loop still needs a real device (§40). |

## 17 Writing engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Formats; DRAFT→ANALYZE→FEEDBACK→REFINE→REWRITE→REASSESS | PARTIAL | 23 Nov implementation pass hardened the in-session writing beat (VisualSessionBeat): independent rewrite/reassess, per-prompt state reset (no stale-result leak), unchanged-revision guard on the complete action, and first-draft save before revision. WritingRevisionLoop domain logic exists; the beat's two-round UI flow now enforces REFINE→REWRITE→REASSESS. **UPDATED 24 Nov 2026 (Instinct):** `MainViewModel.evaluateWriting` now routes round 1 through `diagnosticController.submitWritingDraft()` (`WritingRevisionLoop.firstRound`) and revisions through `submitWritingRevision()` (`revisionRound`) with tracked `WritingRevisionRound` state and per-prompt reset — no more blind one-shot evaluator. Format breadth and multi-round (>2) journey coverage still unverified. |

## 18 Grammar engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Topic coverage (16 listed) | PARTIAL | 23 Nov depth pass: 6 visual modules now include Relativsatz + Passiv/Partizipialkonstruktionen (added to Nominalisierung, Konjunktiv, Satzklammer, Kollokationen, Modalpartikeln, Rhetorik). Asset grep finds 14/16 topics in content; Adjektivdeklination and Verben-mit-Präpositionen not distinct. **UPDATED 24 Nov 2026 (Instinct):** `C1CurriculumRepository.getModuleForPillar` now rotates deterministically across all modules of a pillar and `VisualSessionBeat` falls back to `getModulesForPillar` by beat-id hash — `mod_relativsatz` and `mod_passiv` are now reachable instead of being shadowed by `mod_satzgefuege`. Checkpoint evidence recording was already wired via `recordSlideSeen`→`recordVisualSlideProgress`. Full 16-topic coverage still PARTIAL. |
| Visual learning cycle RECOGNIZE→…→RETRIEVE | VERIFIED (pilot) | Diagrams, transformations, color roles green in screenshots/frames. |

## 19 Discussion engine / 20 Situational simulation
| Requirement | Status | Evidence / note |
|---|---|---|
| Argumentation competence set; multi-perspective topics | PARTIAL | Argumentation/negotiation/de-escalation scenarios exist as unit beats (content audit 23 Nov); no dedicated discussion engine found — absence of the named engine is not proof of missing user behavior; coverage unverified. |
| Scenario structure with dynamic characters | NOT ASSESSED | No ScenarioCharacter/dynamic-simulation engine found in code audit 23 Nov; likely GAP, kept as not assessed pending spec mapping. |

## 21 Visual learning system
| Requirement | Status | Evidence / note |
|---|---|---|
| Visual formats incl. diagrams/transformations | VERIFIED (pilot) | See §18. |
| One concept per visual, editorial quality | PARTIAL | Holds for pilot; global bar not enforced. |

## 22 AI coach
| Requirement | Status | Evidence / note |
|---|---|---|
| Feedback hierarchy; no artificial praise; errors vs preferences; follow-ups | PARTIAL | C1AssessmentRubric exists (code audit 23 Nov); prompt/output review against the hierarchy pending. |
| German output, labeled AI content | IMPLEMENTED | "KI-generiert" badge preserved; German strings audit fixed remaining English errors. |

## 23 Adaptive learner model
| Requirement | Status | Evidence / note |
|---|---|---|
| Profile + skills + evidence tracking; adaptation of content/difficulty/review | PARTIAL | Adaptive session queue exists and behaved correctly tonight; full model NOT ASSESSED. |
| Mastery requires repeated evidence across contexts | NOT ASSESSED | |

## 24 Progress system
| Requirement | Status | Evidence / note |
|---|---|---|
| Skills dashboard (10 dimensions) | NOT ASSESSED | |
| Insights: strengths/weaknesses/trends/recommendations | IMPLEMENTED (25 Nov) | `ProgressionReportEngine` (pure, `domain/engine/ProgressionReportEngine.kt`): confidence-weighted weekly buckets, least-squares slope with R² noise gate (UNORDERED instead of fake trends), momentum-based "was hält dich auf?" pick, effort-without-movement flag, honest German caveats for thin evidence. Room→engine bridge `ProgressionReportMapper`; windowed DAO query `getScoredLearningObservationsInWindow`; `ProfileScreen.ProgressionCard` renders it. Pinned by `ProgressionReportEngineTest` (7 tests) + `ProgressionReportMapperTest` (4 tests). Weekly report itself remains wired (see below). | 23 Nov: weekly report IS wired — MainViewModel.weeklyProgressReport (from DiagnosticController.weeklyProgressReport) is collected in MainActivity and rendered by FortschrittScreen.WeeklyProgressCard (skill deltas, valid-assessment count, transfer demonstrations, no-evidence skills, honest note). Re-confirmed in the implementation pass. Broader trends/recommendations coverage still unverified. |
| Never invent proficiency percentages | PLANNED AUDIT | Current progress displays not yet audited against this rule. |

## 25 Profile / 26 Brand
| Requirement | Status | Evidence / note |
|---|---|---|
| Learning profile + full settings list | PARTIAL | Instinct, 23 Nov 2026 16:33 Berlin, correcting stale status after 499b095: exposed/persisted controls retained. Feedback intensity now changes request instructions; speaking focus/formats reorder optional practice without breaking connected lessons; cadence filters early optional review only, never overdue/weak vocabulary; reduced motion suppresses shared theme/press/pulse/navigation animations. Independent compile and full local suite passed at 499b095 (403 total / 368 pass / 35 skipped); native reduced-motion component render inspected. Broader animation coverage, save-recordings behavior, text-scaling control and end-to-end/device/live-AI proof remain open. This is not full §25.2 completion. See docs/changes/2026-11-23-instinct.md. |
| Ä logo rules; theme-accent umlaut; consistent body | NOT ASSESSED | |

## 27 Visual design system
| Requirement | Status | Evidence / note |
|---|---|---|
| Dark palette #101214 / #D5FF55 etc. | VERIFIED | Obsidian/editorial-white/lime system in use; frames inspected. |
| Light palette | SUPERSEDED → IMPLEMENTED | 23 Nov dark-only decision was superseded by owner 24 Nov (§47.13). `lightVibePalette()` is now reachable via `ThemeMode` Dark/Light/System; see §47 row. |
| Typography Manrope/Inter + serif | PARTIAL | Spectral serif in use; UI family mapping NOT ASSESSED. |
| Spacing/radius/shadow/icon/button/card/animation tokens | PARTIAL | Design system exists; token audit not done. |

## 28 Theme system
| Requirement | Status | Evidence / note |
|---|---|---|
| 4 themes (Standard lime, Safran, Zinnober, Lagune), instant, persistent | IMPLEMENTED | Code audit 23 Nov at a2f07ef: four dark accent themes (Standard/acid-lime, Safran/saffron, Zinnober/vermilion, Lagune/cyan) sharing layout/typography/structure; accent selection in ProfileScreen. Instant switch, persistence and on-device rendering unverified. |
| Token-driven accent everywhere; semantic colors distinct | PARTIAL | Accent tokens exist; audit pending. |
| Theme accessibility checks | PARTIAL | 23 Nov P2 pass: contrast audit (`docs/qa/theme-accessibility-audit.md`) — all text/UI pairs pass AA (most AAA); color is never the sole carrier of meaning (icons+labels). Color-blindness review documented. Remaining: reduced-motion wiring (preference persists but isn't consumed), TalkBack order/labels, touch targets, font scaling — §40 device QA. |

## 29 Screen-by-screen visuals
| Requirement | Status | Evidence / note |
|---|---|---|
| Per-screen visual requirements (10 screens) | PARTIAL | Home/player/infographic/media inspected on emulator; remaining screens NOT ASSESSED. |

## 30 Content quality
| Requirement | Status | Evidence / note |
|---|---|---|
| Linguistic validation of all content | PARTIAL | Semantic audit 23 Nov: all 35 units reviewed (quiz grounding, German grammar, deck microCheck/puzzle); 1 numeric inconsistency found and fixed (unit s2-summarise); 3 minor style notes logged. Podcast facts verified separately. |
| Exercise validation (clear instructions, valid answers, difficulty) | PARTIAL | Pilot media quiz answers fact-checked; content audit 23 Nov: all quiz correctOptions grounded in their reading texts across 35 units; difficulty calibration not measured. |
| No fake links/transcripts/B1-as-C1/filler | PARTIAL | Podcast facts verified; content audit 23 Nov: all 35 units carry the KI-generiert provenance label, no external-source fabrication found; units authored at C1 register. |

## 31 Notifications
| Requirement | Status | Evidence / note |
|---|---|---|
| User-controlled notifications, quiet hours, no manipulation | IMPLEMENTED | 23 Nov implementation pass: `LearningReminderWorker` + `LearningReminderScheduler` (WorkManager periodic), enable/hour toggles, editable quiet-hours start/end in Profile, startup schedule reconcile, and a `POST_NOTIFICATIONS` settings gate before enabling. Copy is pressure-free ("Ohne Druck, in deinem Tempo"). Device delivery not yet verified. |

## 32–35 Technology, architecture, session engine, data model
| Requirement | Status | Evidence / note |
|---|---|---|
| Kotlin/Compose/M3/MVVM/Coroutines/Flow/Room | VERIFIED | Codebase stack; builds green. |
| Hilt, Navigation Compose, DataStore, Media3, WorkManager, Retrofit/OkHttp | PARTIAL | 23 Nov implementation pass: **Hilt 2.60.1 added** (`GermanC1App` @HiltAndroidApp, `di/AppModule` provides AppDatabase, MainViewModel @HiltViewModel, MainActivity @AndroidEntryPoint); **WorkManager added** for reminders. Navigation Compose 2.8.9 + OkHttp in use. **DataStore 1.1.7 added (23 Nov 2026 pass): all user preferences migrated to DataStore** (`data/settings/AppPreferenceStores.kt`: content/commander/onboarding/session/reader/drafts stores, each with automatic SharedPreferences migration; `gemini_credentials` stays on SharedPreferences by design — Keystore-backed, synchronous callers per §38). Media3/Retrofit remain descoped (OkHttp is the HTTP client; MediaPlayer+MediaCodec retained for PCM-level VAD/ASR/waveform) — owner decision if spec is strict. |
| Session/Flow/Activity controller split; idempotent completion; validated transitions | IMPLEMENTED | Instinct, 24 Nov 2026: named classes now exist — `domain/engine/SessionController.kt` (active beat, completed/skipped ids, pause/hint idempotent `completeBeat()`/`skipBeat()`), `FlowController.kt` (pure `nextBeatId`/`validateTransition`/`isStintDone`/`etaMinutes`), `ActivityController.kt` (session lifecycle side-effect interface). `SessionPlayerScreen` now delegates instead of embedding a state machine. Build + 500 unit tests green. Device feel unverified. |
| Data model entities as specified | PARTIAL | Room schema exists; entity mapping pending. |
| UI renders state, no business logic in UI | PARTIAL | Instinct, 24 Nov 2026: session state machine removed from `SessionPlayerScreen` into `SessionController`/`FlowController`; composable renders state only. `DuInsights` delegates week bucketing to `ProficiencyTrendEngine`, `StoryRoute` delegates advance decisions to `StoryAdvancePolicy`. Residual presentation-stage state remains in `VisualSessionBeat` (lower priority). |

## 36 AI architecture
| Requirement | Status | Evidence / note |
|---|---|---|
| Provider abstraction, model-per-task, retries, rate limits, cost tracking, timeouts | IMPLEMENTED | 23 Nov P2 pass: `ai/AIProvider.kt` gains **429 rate-limit handling** (Retry-After parsing, capped backoff), **structured-output validation** hook on `AIRequest.validate` (failed validation is retried, not accepted), and **multi-provider routing** via `AIProviderRegistry` (`providerId` on `AIRequest`, default "gemini"). Covered by `AIProviderTest` (5 tests). Additional providers still need to be registered. |
| TTS request/response contract | VERIFIED (static) | Matches current Google speech-generation docs; runtime blocked (see §16). |
| Validation of AI outputs | PARTIAL | Structured parsing + error surfacing exist; systematic validation NOT ASSESSED. |
| Failure handling preserves progress | VERIFIED (one instance) | Story silent-stall fixed; systematic audit pending. |
| No secret keys in APK; secure backend for keys | PARTIAL / OWNER DECISION | Test install carries no key; user's key encrypted on device only. Backend key holding needs research + owner approval; not started. |

## 37 Offline
| Requirement | Status | Evidence / note |
|---|---|---|
| Offline reading/vocab/reviews/history/settings | PARTIAL | 23 Nov depth pass: Room v19 `cached_article_bodies` + `CachedArticleDao` + `loadWithCache` now cache fetched article bodies for offline reading with an "Offline gespeichert" badge; `ConnectivityMonitor` flow shows a non-blocking global offline banner. Room + bundled curriculum + SRS + grammar + saved words + settings + podcast cache work offline; AI/media fail honestly. Gap: systematic cancellation/retry audit. Scope note: spec requires reading/vocab/reviews/grammar/history — not audio/video downloads. |
| Recovery/persistence/migrations/cancellation/retry/no silent failures | PARTIAL | Persistence verified; migrations exist; silent-failure audit found+fixed one instance. |

## 38 Privacy
| Requirement | Status | Evidence / note |
|---|---|---|
| Recording consent, data deletion, transparency, no undisclosed tracking | PARTIAL | 23 Nov P2 pass: explicit, revocable voice-recording consent added — `MainViewModel.voiceRecordingConsent` (persisted), Profile toggle (§38), and a consent gate in `LiveVoiceRoleplayDeck` (dialog) + `VoiceWaveformVisualizer`/`SentenceShadowingDeck` (gate before mic permission). `deleteAllLearnerData` path exists; no analytics/tracking SDK found. Recording-consent state is per-device prefs, not yet in the data-deletion path. |

## 39 Performance
| Requirement | Status | Evidence / note |
|---|---|---|
| Cold start <2s, smooth scroll, instant theme switch, low memory | PARTIAL | 23 Nov P2 pass: cold start measured on emulator `german-c1-api35` = 3.5 s (TotalTime 3501 ms); skeleton shows immediately while controlState loads. Target <2 s is for real devices; emulator cold start is 2–5 s typical. Scroll/theme-switch/frame-stats not yet measured (`docs/qa/performance-measurement.md`). |

## 40 Testing strategy
| Requirement | Status | Evidence / note |
|---|---|---|
| Unit tests (engine, SRS, state, validation, theme) | VERIFIED (scope: current suites) | Unit + lint green on head 1568cdf. |
| Integration tests (DB, repo, AI, session, audio, nav, persistence) | PARTIAL | Room instrumented test + session tests; breadth pending. |
| UI/E2E (first-run→session→interrupt→resume→review→recover) | PARTIAL | Emulator smoke walks route + restart; seeded full E2E route GAP. |
| Real-device testing (audio, voice, media, performance, permissions) | BLOCKED | Needs an authorized device route (owner's phone pass or approved alternative). Emulator insufficient per spec. |

## 41 Progressive personalization & diagnostic system (revised per owner decision 23 Nov; section rewrite by Instinct, 23 Nov 2026)
| Requirement | Status | Evidence / note |
|---|---|---|
| No mandatory onboarding questionnaire/entry wizard | IMPLEMENTED | Owner decision 23 Nov replaced §41; code audit 23 Nov found no entry wizard — matches the revised requirement. |
| Diagnostic engine retained, baseline via progressive assessment | IMPLEMENTED | DiagnosticController + s0-diagnose content exist; owner decision keeps them. Depth of progressive integration into early sessions unverified. |
| Profile built progressively from evidence; manual adjust via Settings | PARTIAL | Bayesian learner model + Settings exist; full progressive-population coverage unverified. |

## 42 Gamification
| Requirement | Status | Evidence / note |
|---|---|---|
| Minimal learning-focused only; no XP/coins/leaderboards/guilt | PARTIAL | Streak display exists; code audit 23 Nov found no XP/coins/leaderboard mechanisms (rule respected in code so far); guilt-pattern audit pending. |

## 43–44 Roadmap, MVP priorities
| Requirement | Status | Evidence / note |
|---|---|---|
| Build vertically; complete experiences over many shallow screens | ADOPTED | Work order follows this; see the owner-facing checklist File. |

## 45 Definition of Done
| Requirement | Status | Evidence / note |
|---|---|---|
| Feature complete = interaction+nav+state+persistence+loading+error+empty+content+AI validation+theme+a11y+tests+no regressions+device where relevant | ADOPTED | Applied to statuses from 23 Nov onward; retrofit across features pending. |
| Placeholders never reported as complete | ADOPTED | Reporting rule in force (evidence-bounded statuses). |

## 46 Final product experience
Vision statement; realized through the sections above. No separate implementation claim.

## 48 Feature review work order (owner 24 Nov 2026 — see docs/changes/2026-11-24-feature-review.md)
| Accepted priority | Status | Evidence / note |
|---|---|---|
| 1 Source-teaching visuals: diagram must teach the actual source, not decorate | IMPLEMENTED | 24 Nov 2026 (Instinct): `SourceInsightExtractor` + `SourceInsightVisual` render labelled nodes from the real source title, source role and objective (plus verbatim first body sentence when available), with provenance and a strict no-context gate. Wired into `AdaptiveProductionPracticeCard` ahead of the generic genre template; existing genre tests untouched. 4 unit tests. |
| 2 Native podcast segments for listen → record → compare | IMPLEMENTED | 24 Nov 2026 (Instinct): `NativeShadowingCard` fetches the real RSS episode + publisher/local transcript cue, plays native MP3 from the cue start, records via the existing recognizer and scores honest text coverage with `ShadowingCoverageScorer`. Added as "Native Folge" mode in `SpeakHomeScreen`; existing TTS deck kept as explicit fallback. No fake waveform similarity claimed. |
| 3 Speaking conversations reuse saved / failed words | IMPLEMENTED | 24 Nov 2026 (Instinct): `SpeakingWordReuse.buildHint` builds a bounded, untrusted-data target list from `controlState.savedVocabularyWords` and unresolved saved-word mistakes (`correctForm`, never the translation); injected via the existing `scenarioContextHint` → `customContextPrompt` → system-instruction seam. 3 unit tests. |
| 4 Controller transparency "You're practising this because…" with evidence | IMPLEMENTED | 24 Nov 2026 (Instinct): inline "Warum diese Empfehlung?" toggle on Heute renders the real `decisionFeed` (EV/min, latency, SRS due, mistakes, rotation) and an in-session "Warum dieser Schritt?" toggle renders the evidence-backed `controllerReason`. Deliberately does NOT render the three hardcoded-English `directive.rationale` branches. |
| 5 Short workplace-themed 5-day mini-paths | IMPLEMENTED | 24 Nov 2026 (Instinct): `ThemedMiniPathCatalog` defines two 5-day paths over existing graded ids (disagree in a meeting, explain a fault); `MiniPathCard` in Coach plan shows DONE/NEXT from existing four-step repo progress and story-arc progress. No new schema, no invented scenarios, no tap-as-completion. 3 unit tests. |
| Later 1 Finish-date estimate (predict completion, not C1 mastery by a date) | IMPLEMENTED | 25 Nov 2026 (Instinct): `FinishDateEstimator` predicts unit completion from dated active-day evidence with explicit `InsufficientData`; `finish_date_estimate_card` in Coach Lernplan states "keine Aussage über dein Sprachniveau oder eine Prüfung". No invented percentage or C1 promise. |
| Later 2 Saved-word collections (group the flat list) | IMPLEMENTED | 25 Nov 2026 (Instinct): `SavedVocabularyGrouping` groups by source / register / practice status via `SegmentedPillMenu` in `SavedWordsCard`; no persistence change, no fake mastery stage, all save/rate/remove behavior preserved. |
| Later 3 Short module checks (real ability, not exam prep) | IMPLEMENTED | 25 Nov 2026 (Instinct): `ModuleCheckEngine` assembles tasks from the module's own slide checkpoint + pillar quiz probes; `ModuleCheckCard` records first-choice answers via existing quiz/checkpoint callbacks, neutral feedback, no Goethe framing, no fake score, no repo-unit step credit. Hosted in Üben. |

## 47 UX & Visual Redesign (owner 24 Nov 2026)
| Requirement | Status | Evidence / note |
|---|---|---|
| §47.1 Five destinations: Heute, Entdecken, Üben, Coach, Profil (Sprechen/Fortschritt replaced) | IMPLEMENTED | 24 Nov 2026 (Instinct): dock labels Üben/Coach with `ROUTE_UBEN`/`ROUTE_COACH` primary destinations; new `UebenHubScreen` and `CoachHubScreen`; old speak/progress routes kept as sub-screens. `dockRouteFor` updated; device tests click through the Üben hub. |
| §47.2–47.3 Editorial Intelligence identity + navigation behavior (scroll retention, persistent bottom nav, hidden in immersive) | NOT ASSESSED | Design rules adopted; audit pending. |
| §47.4 Heute editorial dashboard (hero ≈40%, resume, coach insight, review, editorial, weekly) | IMPLEMENTED | 24 Nov 2026 (Instinct): hero + resume + coach insight + review + "Entdecke etwas Neues" editorial strip (≤2 cards) + weekly insight; duration picker aligned to 15/25/35/45/60. |
| §47.5 Entdecken editorial library (categories, 3 content formats, 7 filters, save) | PARTIAL | ExploreScreen has tabs (Magazin/Artikel/Videos/Podcasts/Abgeschlossen), save, study cards, editorial featured block. 25 Nov: added §47.5-backed Thema (sourceTags) and Quelle (sourceName) filter pills (`ExploreScreen.kt`, second filter row). Schwierigkeit/Dauer filters remain unbuildable: GermanLearningResource has no difficulty or duration fields — needs content data before they can exist. |
| §47.6 Üben practice hub | IMPLEMENTED | `UebenHubScreen`: spontaneous speaking lead + Hören/Lesen/Dialoge/Schreiben/Sprachgefühl categories, each opening the relevant surface immediately. |
| §47.7 Coach adaptive intelligence center (Rückblick/Lernprofil/Lernplan/Gespräch) | IMPLEMENTED | `CoachHubScreen`: four sections using real `coachDebrief`, `decisionFeed`, `skillEvidence`, `nextStintPreviewTitles`; no invented assessments. |
| §47.8–47.9 Immersive session layouts + debrief ending | IMPLEMENTED | 24 Nov 2026: `ThemedSessionWrapper.SessionHeader` now renders DEINE SESSION + phase label + NN/07 position + profile pill + session objective from beat metadata; duration picker aligned to planner budgets. |
| §47.10 Profil library + settings + 4 style presets | IMPLEMENTED | 24 Nov 2026: "Meine Bibliothek" section (Wortschatz/Lesezeichen/Verlauf/Notizen/Wiederholung) distinct from settings; 4 accent presets + Appearance Dark/Light/System. |
| §47.11–47.12 Shared components + motion 150–250 ms, reduced motion | PARTIAL | Ds* component system + reduced-motion support exist; full token spec/audit pending. |
| §47.13 Light mode (warm paper/ivory/charcoal, Dark/Light/System) | IMPLEMENTED | 24 Nov 2026 (Instinct): `ThemeMode` (SYSTEM/DARK/LIGHT) persisted via `ContentPrefs.THEME_MODE`; `lightVibePalette()` warm paper/ivory/charcoal + controlled accent; `GermanC1Theme(darkTheme=...)` resolves System via `isSystemInDarkTheme()`; Appearance pills in Profil. Default stays dark. 4 unit tests green. |
| §47.14–47.15 Density rules, final menu map, 5-phase roadmap | ADOPTED | Requirements recorded; execution sequencing pending. |

---
Prepared 23 November 2026, updated 24 November 2026. This document rates only what it names; "NOT ASSESSED" means
exactly that. Update rule: a status changes only with the proof named in the row.
