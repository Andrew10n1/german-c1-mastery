# German C1 Mastery — Release Notes

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **"pushed to `main` as of `74189aed`" is frozen at 28 Nov 2026.** Current `main` is `373cb4f5`
  (130 commits since audit HEAD `3ce0aa4`); 12 commits landed since `e1b7023f` (finish-lane
  redesigns `9af42af7`/`dc6a3b9f`/`0e3227c1`/`887a70a0`/`74ddf89a`/`12639652`/`373cb4f5`,
  photos `eaca91c0`).
- **"Unreleased" below is frozen at the 27 Nov eighth batch** — it does not cover the 28–29 Nov
  work (FSRS `3f9d18b7`, native audio/video, finish-lane redesigns, G1/G2a/G2b fixes).
- **Next release tag must still be `v1.2.6`** — verified live: `app/build.gradle.kts:23-24`
  reads versionName `1.2.6` / versionCode 8; Room version 25 (`AppDatabase.kt:47`).
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

> **Release status (28 Nov 2026):** published releases are **v1.2.4** and **v1.2.5**, both with
> the signed `app-release.apk` attached on GitHub Releases. v1.2.5 contains the session-start
> crash fix (`d8aa421`, `9659fd4`). The signing upload keystore was generated 27 Nov 2026 and
> lives outside the repo — keep it safe; losing it ends update capability under this signing
> identity. `app/build.gradle.kts` now reads versionName 1.2.6 / versionCode 8 (bumped 28 Nov
> 2026, `96da441`) — the next release tag must be `v1.2.6`. Everything below under "Unreleased"
> is committed work newer than the last published APK (all of it is pushed to `main` as of
> `74189aed`).

## Unreleased (27 Nov 2026, eighth batch)

### Domain-engine audit: strategy gates, tier gate, SRS retention, session docs

- **Strategy mode (`StrategyModePolicy`):** relapse while already in repair now uses the same
  σ-adjusted repair bound as entry, so a rationale saying `requestsRepair=false` cannot hide a
  silent relapse. `requiresReassessment` is derived from the counter returned by the current
  evaluation — the flag is set on the 8th unrecovered evaluation (not the 9th) and clears on
  the evaluation that recovers. Regression tests cover both.
- **Tier gate (`PsychometricMathEngine` / `DiagnosticController`):** the quiz path now passes
  the inclusive streak (`existing.recentStreak + 1` on a correct answer), matching the
  scored-evidence path. The third consecutive correct answer may promote one tier; previously
  the quiz path needed four. New Robolectric regression test drives three distinct quiz
  templates through `recordQuizAnswer`.
- **SRS (`PsychometricMathEngine`):** retrievability now measures elapsed time from the
  persisted `lastReviewedAt`, so a fitted `targetRetention` other than 0.90 actually governs
  due-date recall and urgency. Legacy rows with `lastReviewedAt == 0` keep the old
  `nextReviewAt - stabilityDays` reconstruction; no migration is needed. New regression test
  covers both paths.
- **Session composition (`StintSequenceOptimizer`):** no behavior change. Stale test names and
  comments now state that Discover is intentionally omitted on repair days and urgent repair
  leads; documentation now describes real phase sequencing rather than "ordering unchanged",
  the 5–60 min depth range, and the actual `buildOptimalStint` entry point. No DISCOVER beat
  type was invented for `naturalPhase` — omission stays explicit in `omittedPhases`.
- **Verification:** targeted suites 124 tests, 0 skipped, 0 failures/errors. Full
  `:app:testDebugUnitTest`: 170 suites, 1009 tests, 83 skipped, 0 failures, 0 errors.

## Unreleased (27 Nov 2026, seventh batch)

### Checklist pass after the mission audit

- Üben's review block is a photo cover with a full-width "Drill starten · N Min" action that opens
  the AI drills; the collocation list stays behind the expander.
- Profile library tiles carry photographs with descriptions and one section credit line; new
  `ImageCredit` / `DsPhotoThumb` components, compact credits so a badge never collides with a credit
  at 320 dp.
- `DsSkeletonLine` (reduced-motion aware) replaces the session's loading text; Fortschritt's
  insight fallback uses `DsStateView`.
- Session control bar split into a meta row plus pause / Tipp / Überspringen.
- `ThemeContrastTest` checks WCAG ratios for the token set; all pairs pass AA.

### Premium visual & UX mission — hubs lead with photography and one action

- **Heute starts from the cover.** `TodayPathHero` carries an in-cover start action
  (`HeroStartAction`, `testTag "start_session_btn"`); the below-fold button remains as the
  secondary path. Hero is 264 dp when the CTA is present so the path node stays in the first
  viewport on a 320 dp phone.
- **Üben opens on review you can act on.** First block is "HEUTE IM REVIEW" with an icon cover,
  collocation count and the first expression always visible; the full reference list and
  transfer prompt sit behind "Alle Wendungen & Transferaufgabe". "Spontan sprechen" gained a
  132 dp photo band.
- **Entdecken never shows a bare icon block.** Sources without a photograph render
  `TypographicCover` (format-led, accent-ruled) instead of an empty slot.
- **Designed states, not paragraphs.** `DsStateView` replaces raw empty/error text on the Coach
  profile, Explore, the reader (two sites) and the session player.
- **Touch targets and labels.** `DsIconAction` gives icon-only controls a 48 dp target (Explore
  back/save); `DsIconChip` takes `contentDescription`; hero bands, topic imagery and the media
  page carry descriptions; the session skip label is "Überspringen".
- **Media honesty.** The publisher video card says where playback happens, offers "Im Browser
  öffnen", states the rights position and describes itself to TalkBack — it is still a WebView.
- **Session resume.** `MainViewModel.restorableSessionSkippedBeatIds()` restores skipped ids via
  `SessionResumePlanner`, so a resumed session keeps both its completed and skipped beats.
- **Test correction:** `SessionInterruptionTest.completedIdsTakePrecedenceOverRestoredSkippedIds`
  now expects no active beat and a completed stint; the old expectation contradicted
  `SessionController` (skipped ids stay skipped).

Rendered at 320/390/840 dp (`RealContent{Narrow,}Wide?ShotTest`); per-item status and open gaps
in [the audit](docs/qa/audits/product-visual-ux-audit.md#implementation-status--27-nov-2026-evening)
and [the change note](docs/changes/2026-11-27-premium-visual-ux-mission.md).

## Unreleased (27 Nov 2026, sixth batch)

### Coach hub brought in line with MASTER-SPEC §47.7

- **Lernprofil, four-part rows:** every dimension now states what the coach knows (score and
  bar), the evidence (rated answers), the confidence (mean confidence, last measured) and what
  is being trained (weakest dimension with its score, else the pillar, else "Grundlagen, bis
  eine Lücke sichtbar wird"). Unrated dimensions say "noch keine Daten" instead of drawing an
  empty track; when nothing is measured yet the card states that plainly.
- **Tenth dimension:** `C1SkillDomain.COLLOCATIONS` ("Kollokationen") added, so the profile
  covers the ten documented dimensions. Remediation objective/constraint/transfer text, pillar
  mapping, exit competency label and the memory-wall glyph were extended for it.
- **Lernplan, next 3 sessions:** the "DEIN LERNPLAN" card became "NÄCHSTE 3 SESSIONS", filled by
  the new `SessionPriorityPlanner` from real evidence — queued steps from the last session
  first, then the weakest measured skills, then the coach's standing priority, then named
  starter skills when nothing is measured. The five-day workplace paths moved under their own
  "THEMENPFADE" card so they cannot be read as the plan.
- **Coach priority, why it matters:** the Gespräch card now shows "AKTUELLE PRIORITÄT" with a
  "WARUM DAS WICHTIG IST" explanation taken from the same evidence chain.
- **Tests:** new `SessionPriorityPlannerTest` (13 cases: ordering, 3-item cap, plan-first,
  honest no-data fallbacks, evidence/confidence/recency wording, training line);
  `LernprofilEvidenceTest` grown to 6 Robolectric cases covering the four-part row, the tenth
  dimension, the 3-session plan, the separate paths card and the priority explanation. Full
  suite: 154 classes, 912 tests, 0 failures.

## Unreleased (27 Nov 2026, fifth batch)

### Reliability, threading and data-integrity hardening

**Threading (ANR prevention):**
- Removed all five main-thread `runBlocking` sites: widget phase progress
  (`TodayWidgetProvider`), the scored-evidence asset probe in
  `DiagnosticController.buildMasterControlState` (was blocking inside a `suspend`
  function), the delayed-recall eligibility check in `MainViewModel` (now async on
  `viewModelScope`, callback delivered when the DataStore read completes), the reader's
  immersive-mode seed (`ArticleReader`, loaded on the first frame) and the sound
  manager's mute check (`FocusStageSoundManager`, trusts the preloaded mute state).
- `StrictMode` (thread + VM policies, logging) enabled in debug builds — the class of
  jank these fixes remove is now caught at development time.

**AI-failure surfacing (§17):**
- A failed AI writing evaluation no longer dead-ends: the draft is kept
  (`lastWritingDraft`) and the error state carries `canRetry`/`retryTopic`; the
  debrief shows "Erneut bewerten", which resubmits the kept text via
  `MainViewModel.retryLastWritingEvaluation`.

**Data integrity (new test coverage):**
- `CrashCaptureAndBackupManagerTest` (6 tests): crash-report writing/trimming/clearing,
  and the `BackupManager` Room bridge — export→restore roundtrip into a fresh database,
  newer-wins merge against an older backup, malformed-file failure leaves data intact,
  reproducible tables stay excluded from snapshots.
- `AppDatabaseMigrationTest` gains a 21→23 data-preservation test: pre-existing
  `controller_config` rows survive with the repair-stability columns defaulted to 0 and
  `content_assets` rows pass through untouched.

**Engine maintainability:**
- `StrategyModeEvaluator` (new): the strategy-mode decision logic (policy call,
  change-point input, STRATEGY_MODE_EVALUATION rationale text) extracted from
  `DiagnosticController` as pure, DAO-free logic; the controller now only loads data
  and persists the outcome. First step of the god-class reduction.

**Tier-gate regression tests (`PsychometricMathEngineTest`, 5 new):** streaks 0–2 can
never promote, promotion is one tier max, correct answers never demote, high mastery
without the streak cannot promote, and identical answers at different speeds produce
identical tier decisions.

**Threshold retune sweep (`PrecisionCalibrationTest`, 2 new):** across plausible
neighbouring threshold variants, strong learners (83–95% accuracy, small ledgers) are
never sent to repair, while weak learners still reach repair and never reach
EXAM_SPRINT. The shipped constants survive the sweep; the replay against real device
logs remains the final calibration step.

## Unreleased (27 Nov 2026, fourth batch)

### Ultra-precision calibration pass (measurement, memory, fluency, policy, self-calibration)

New module `domain/engine/PrecisionCalibration.kt` plus hooks in `PsychometricMathEngine`,
`DiagnosticController`, `StrategyModePolicy`, `SkillGapPlanner` and `EvpmCalibrationEngine`.
Every estimator is shrunk toward its default and bounded, so a sparse or adversarial answer
log cannot move the scale more than the shipped model.

**Measurement (IRT):**
- Per-archetype difficulty offsets (`ItemCalibration.fitArchetypeOffsets`, `itemBeta`): items
  within a tier are no longer assumed equally hard; each error-pattern family gets its own
  shrunk offset (≥12 answers, shrink 40, clamp ±0.6).
- Fitted per-tier discriminations (`ItemCalibration.fitDiscriminations`): the fixed
  1.15–1.62 constants are now replaced by shrunk estimates from the answer log (≥20 answers
  per tier, clamped 0.7–2.5).
- Likelihood-based mastery updates (`ResponseLikelihood.updateFromAnswers`): mastery updates
  from the joint 3PL likelihood of the individual answers (Newton-Raphson MAP with a Gaussian
  prior, posterior σ from observed information) instead of treating a session score% as one
  direct noisy measurement — mixed-difficulty sessions no longer lag.
- Information-maximizing probe ordering (`FisherItemSelector`): while the posterior is
  imprecise (σ > 6 mastery points), the quiz pool is ordered so the highest Fisher-information
  item comes first; probing stops once the floor is reached.
- Per-format guessing floors (`PrecisionGateways.guessingFloorFor`): AI-surgical items 0.20,
  reading comprehension 0.15, multiple-choice keeps 0.25.

**Memory:**
- Per-pillar decay rates (`MemoryModel.fitDecayRate`, `pillarDecayRates`): Ebbinghaus drift in
  `projectTemporalPrior` now uses the rate fitted from the learner's own retrieval outcomes
  (grid MLE, shrink 25, clamp 0.002–0.05/day) instead of a global 0.012.
- Per-learner target retention (`MemoryModel.fitTargetRetention`, `targetRetention`): the SRS
  interval and urgency cliff target the learner's demonstrated recall equilibrium (shrink 15,
  clamp 0.72–0.97) instead of a fixed 0.90.
- Retrievability-aware projection: a predicted SRS retrievability above ~0.5 suppresses the
  mastery drift of an idle but still-recallable skill.

**Fluency:**
- Personal-baseline RT (`ResponseTimeModel`): automaticity is judged against the learner's own
  log-normal baseline (z ≤ +0.5 fast, z ≥ +1.5 translating) with the absolute thresholds kept
  only as outer sanity bounds; below 8 samples the original absolute rule applies unchanged.
  Also exposes a bounded log-normal speed parameter (θ_speed) for fluency modeling.

**Policy:**
- Uncertainty-aware gates (`StrategyModePolicy.next`): with a mastery σ, repair acts on the
  upper confidence bound (mastery + 0.5σ) and sprint entry on the lower bound (mastery − 0.5σ);
  without σ the point-estimate rules are unchanged. A noisy estimate can no longer trigger a
  sprint it cannot support.
- CUSUM change-point detection (`ChangePointDetector`): a real accuracy drop alarms in ~9
  answers (threshold 5.0, allowance 1.0, minimum 8 answers) while single-answer noise cannot
  alarm; recorded in each `STRATEGY_MODE_EVALUATION` rationale as `changePointDrop` and
  `changePointCumulative`.
- Threshold replay harness (`ThresholdReplay`): replays recorded mode evaluations (parsed from
  the logged rationales) against any proposed threshold set and reports repair/sprint counts —
  threshold changes are now evidence-tested offline first.

**Self-calibration loops:**
- EVPM calibration v2 (`EvpmCalibrationV2`): recency-weighted ratios (14-day half-life), a
  per-learner expected-score anchor (the learner's own mean mastery, clamped 55–85, instead of
  a fixed 72), and multipliers applied only when the confidence interval excludes 1.0 or the
  effective sample is comfortably large; suppressed beat types stay at 1.0.
- Outcome-learned gap weights (`GapWeightLearner`): `SkillGapPlanner`'s fixed 0.14 gap weight
  is replaced by the realized score-gain per mastery-gap point, shrunk toward 0.14 and clamped
  0.05–0.30, refreshed from the evidence on every plan build.

**Tests:** new `PrecisionCalibrationTest` (41 cases: offset fitting and scoping, discrimination
precedence, likelihood direction/tightening/no-op, Fisher selection and stop rule, guessing
floors, decay fitting and projection interaction, retention fitting, personal-baseline
classification both directions, sigma-gated sprint entry, CUSUM alarm/no-alarm/minimum,
replay parsing and counts, EVPM v2 anchor/suppression/upward multiplier, gap-weight
learning and bounds). Full suite: 150 classes, 877 tests, 0 failures, 0 errors.

## Unreleased (27 Nov 2026, third batch)

### Challenge-gate bypass fixed + repair-mode recalibration

**Tier challenge gate (`PsychometricMathEngine`):**
- Fixed a bypass found at `46dcafc`: `computeBayesian3PlUpdate`'s fallback branch returned
  `selectDifficultyTier`'s raw target whenever the challenge check failed, so one correct
  answer could jump two tiers (2 → 4) with fewer than 3 consecutive correct answers — and
  could even demote a learner who had just answered correctly. The scored-evidence path
  (`DiagnosticController`, AI-evaluated sessions) had no gate at all.
- New `gateTierMovement(currentTier, targetTier, recentStreak, correctEvidence)` is the
  single tier-movement policy: promotion needs `CHALLENGE_CHECK_STREAK` (3) consecutive
  correct responses and moves at most one tier; a correct answer is never demoted; an
  incorrect answer drops at most one tier. Both promotion paths (quiz and scored evidence)
  go through it; speed is not part of the gate signature and cannot grant or block
  promotion (hesitant correct answers surface through `fluencySignal` only).

**Repair-mode recalibration (`StrategyModePolicy`):**
- Repair entry now uses accuracy as the primary signal: a rolling window below 60% requests
  repair on its own; the open-mistake list can only pull the whole plan into repair when
  the same window is below `ACCURACY_REPAIR_VETO` (0.75, one window-sd under the 83%
  band) **and** the mastery estimate is below `MASTERY_REPAIR_CEILING` (72). The 83-95%
  synthetic profiles that previously spent 50-65% of sessions in repair now stay in
  normal review; their mistakes stay in individual review, not whole-plan repair.
- Quicker, evidence-led recovery: a clean evaluation with an **empty** mistake ledger earns
  2 recovery points (`EMPTY_LEDGER_RECOVERY_STEP`), so exit takes two clean evaluations;
  strong accuracy (≥70%) earns a point even while a stale ledger is catching up; mid-band
  holds. Persistence is kept — 3 recovery points (or 2 empty-ledger evaluations) are still
  required, and one good session is never enough.
- Stuck-learner reassessment: after 8 consecutive unrecovered evaluations in repair the
  decision sets `requiresReassessment` (difficulty/support must be re-graded) instead of
  holding the same repair loop indefinitely. The plan still holds repair for a genuinely
  struggling learner — the flag is a signal to change the material, not an exit.
- Every evaluation records a `STRATEGY_MODE_EVALUATION` controller decision (mastery,
  observed accuracy, window size, unresolved mistakes, repair/sprint requests,
  requiresReassessment) so future threshold changes to mastery or `EXAM_SPRINT` are made
  against evidence, not intuition. The `EXAM_SPRINT` thresholds themselves are unchanged
  pending that data.

**Persistence:** Room schema 22 → 23 (`controller_config.repairStuckSessions`,
`MIGRATION_22_23`).

**Regression tests (permanent):**
- `TierGateRegressionTest` — streaks 0/1/2/3, one-tier cap, no demotion on correct,
  high-mastery/no-streak, speed invariance (identical answers at different speeds give
  identical tier and mastery), scored-evidence grid over mastery × sigma × tier.
- `StrategyModePolicyTest` — new: high-accuracy veto, mid-band requests, low-accuracy entry
  with empty ledger, stuck-reassessment flag, diagnostics record; updated to the
  recalibrated recovery semantics.
- `AdaptiveLoopSimulationTest` — new: `scoredEvidencePathClimbsGatedAndReachesExamSprint`
  (the AI/scored-evidence path, quiz-free, must climb gated and reach EXAM_SPRINT) and
  `highAccuracyLearnersSpendNoSessionsInRepair` (4 accuracies × 5 seeds, 40 sessions each).

## Unreleased (27 Nov 2026, second batch)

### Focus Stage immersion — remaining premium items (of the 24-item list)
Continues the first immersion batch; everything token-driven, reduced-motion aware.

- **Real waveform hero** (`FocusImmersion.kt` `AnchorWaveformHero` + `WaveformMeter`):
  the session header now meters actual playback RMS from the active MediaPlayer session
  (platform `android.media.audiofx.Visualizer`, the mic permission the speech flows already
  declare). When the meter cannot attach, the hero holds the mission's static silhouette —
  it never fakes animation. Wired into `SessionPlayerScreen`; `HybridC1AudioController`
  exposes `audioSessionId`.
- **Anchor morph scopes** (`FocusMorphHost`, `Modifier.anchorMorph`): shared-element
  plumbing for artwork that grows from the daily card into the session header; no-ops
  gracefully under reduced motion or absent scopes.
- **Depth & glass** (`StageBackdrop`): blurred art backdrop under a warm scrim on API 31+,
  denser scrim on older devices so contrast is guaranteed.
- **Quiet celebration** (`FocusCelebration`): the debrief's particle-drift header is
  replaced by one amber bloom + serif verdict, fired once; reduced motion keeps the
  verdict only. In-lesson micro-rewards keep the existing `SuccessBurst`.
- **Launch frame** (`launch_stage.xml`, `themes.xml`): cold-start window sits on the
  stage-night canvas with the amber signal bar; system bars tinted from first paint.
  Paywall shimmer rethemed to the amber signal (`primaryAccent`).
- **Reading immersion** (`ArticleReader`): the lede opens with a 3-line serif drop cap
  in the amber signal, flowed around the existing tappable-word gloss.
- **Draw-on evidence chart** (`DsDrawOnBars` in `FortschrittScreen`): weekly report bars
  rise once to their real per-skill averages (no zero-filling); static under reduced motion.
- **Per-anchor duotone** (`duotoneMatrix`): `DsHeroCard` grades its art band into a warm
  amber or cool slate duotone keyed by the anchor id — each mission owns its stage without
  new artwork.
- **Widget phase ribbon** (`TodayWidgetProvider` + `widget_today.xml`): 7 static segments
  filled amber by today's completed-beat fraction, persisted via
  `SessionProgressPrefs.TODAY_PHASE_PROGRESS` and refreshed on beat completion.
- **Themed states** (`DsStateView`): library empty/error and Explore "nichts gefunden"
  now use the stage's own state art with retry actions.
- **Low-power fallbacks** (`Motion.kt`): power-save mode now gets the same static
  treatment as reduced motion (ambient loops drop to stills).
- **Two-column stage** (`ThemedSessionWrapper`): ≥600 dp viewports put the phase rail
  beside the beat content instead of stacking.
- **Onboarding intro** (`OnboardingIntroScreen`): three screens — situation, seven phases,
  daily evidence — gate the hub on first run; `completeOnboarding`/`skipOnboarding` had
  no UI callers before this.

Verification: `:app:compileDebugKotlin` BUILD SUCCESSFUL after each item; full
`:app:testDebugUnitTest --rerun-tasks` = **148 classes, 822 tests, 0 failures, 0 errors,
74 skipped**.

### Focus Stage immersion pass (premium visual/immersion batch)
Built on the stage-night design language from `1ef2099`; all changes token-driven and
reduced-motion aware (`LocalReducedMotion`, provided app-wide in `Theme.kt`).

- **Motion tokens** (`ui/theme/Motion.kt`): one source of truth for durations (120–400 ms)
  and easings; screens read specs from it instead of ad-hoc values; global reduced-motion
  switch honoured by aurora/particles (static render) and sheen (off).
- **Phase ribbon animation** (`ui/ds/FocusStage.kt`): the Discover→Retain ribbon now sweeps
  its amber segment and crossfades the label on phase change, with a static fallback when
  reduced motion is on.
- **Scene stages** (`ui/ds/SceneStage.kt`): all 16 scene types mapped onto the 14 existing
  chapter paintings — parallax stage, scrim and a per-scene code-drawn motif sit behind the
  beats in `VisualSessionBeat`. No new artwork; existing illustrations restaged.
- **Stage sound** (`res/raw/*.ogg`, `ui/sound/FocusStageSoundManager.kt`): seven synthesized
  cues (confirm, miss, phase tick, session complete + four world ambiences) paired with
  haptics, mute persisted via DataStore; wired into the ribbon, `SessionPlayerScreen` and a
  "Klang der Bühne" mute card in Profil.
- **Coach debrief bars** (`CoachDebriefScreen` + `CoachDebriefEngine`): animated
  "Heute bewiesen" skill bars driven by real per-skill scores.
- **Reminder deep link** (`ic_reminder_mask.xml` + `LearningReminderWorker`): notification
  opens directly in Übungen with coach-voice copy; the extra is read once in `onCreate`
  and fixes the start destination.
- **System surface**: predictive-back enabled; system bars tinted from the canvas color.
- **Loading states** (`ui/ds/DsSkeleton.kt`): branded skeletons replace raw spinners in
  three screens.

Verification: `:app:compileDebugKotlin` BUILD SUCCESSFUL; full
`:app:testDebugUnitTest --rerun-tasks` = **148 classes, 822 tests, 0 failures, 0 errors,
74 skipped**.

### Post-merge session-composition repairs (after `feat/universal-platform-hardening` merge)
- **§7.4 minimum beat-count floor restored** in `StintSequenceOptimizer`: the seconds-exact
  budget cut could shrink a session below its tier's minimum activity count (a 5-minute
  session planned 1 beat instead of 2, 15-minute planned 3 instead of 4). Content depth now
  scales with the chosen duration again; backfilled beats join only when their phase
  dependencies are covered.
- **Urgent-beat lift**: the mistake-repair probe (`beat_probe_repair_*`) is pulled to the front
  of the queue for repair-heavy learners (outranking production/remediation beats), and the
  adaptive production beat is lifted for consolidation learners — three learner profiles no
  longer start identically.
- **Assessment rubric key fix** in the authentic-lesson stage evaluation mock: the stage routes
  through the SPEAKING rubric, which requires the `communication` dimension score.
- **Coach debrief requests now change the queue** (§7.19 explicit learner intent): the EV bonus
  (MAX_BONUS = 2.5) alone drowned in the ~26 EV/m spread between candidates, and the
  connected-lesson journey path never contained adaptive beats at all. The requested skill is
  now guaranteed a slot after sequencing: swapped in for ordinary queues, inserted after the
  journey's Produce stage for single-lesson journeys.
- `CoachFeedbackPlanImpactTest`'s baseline assertion was repaired: it demanded a speaking beat
  in every *baseline* session, contradicting MASTER-SPEC §7.3 ("The system must not force all
  activities into every session"); it now asserts the actual promise — the request must
  introduce or promote a speaking beat.
- Verification: full unit-test suite `./gradlew :app:testDebugUnitTest --rerun-tasks` —
  148 classes, 816 tests, 0 failures, 0 errors.

## Unreleased (26 Nov 2026)

### AI evaluation dataset review pass (QA plan §5.1–5.3)
- All 110 benchmark cases in `docs/qa/ai-evaluation-cases.json` and all 12 seed cases in
  `ai-evaluation-golden-seed.json` passed a German-C1 review; every case now carries
  `reviewer`/`reviewDate` and an explicit `reviewStatus`
  (`unreviewed → teacher-reviewed → contested`).
- Result: 97 benchmark + 12 seed cases `teacher-reviewed` (expected verdict agrees);
  **13 benchmark cases marked `contested`** — their expected verdict contradicts the learner
  response (correct answers flagged as errors, a self-contradicting flag, and one corrupted
  response in `grammar-011` that must be regenerated). Contested cases must be fixed before the
  dataset is used to claim evaluator accuracy.
- `C1ContentExpansionIntegrityTest` now enforces honest review metadata (reviewer/date on
  reviewed cases, reviewNote on contested ones) and that `reviewStatusCounts` matches the
  per-case statuses.
- New `AINetworkConditionTest` (8 tests, mocked transport) pins the §5.4 network-condition
  contract: blank/malformed outputs rejected and retried, Retry-After honoured and capped at
  8 s, rate-limit and timeout exhaustion surface as `IOException` (never a swallowed
  cancellation).

### JVM session journey audit (QA plan §4, machine-checkable part)
- New `SessionJourneyAuditTest`: drives the real `StintSequenceOptimizer` queue composition
  across 3 learner profiles × 4 durations (15/25/35/45 min) × 3 stint rotations and asserts
  every surviving phase carries real activities, phase dependencies hold, flexible activities
  respect the requested duration (overshoot only via mandatory phase representatives), and
  interruption/resume keeps completed work without replaying the queue. The on-device
  "fun/natural" audit is separate.

### Startup daily AI lesson generation unblocked (source eligibility)
- Fixed the trust-gate eligibility bug that kept all ten bundled authentic missions out of the
  daily lesson composer: `ContentTrustGate` now accepts live-verified feed provenance
  (`PodcastRssClient.feedForId`) alongside direct approved-host audio URLs — matching the app's
  no-fabrication model where missions stream today's episode from a registered feed instead of a
  perishable hard-coded URL.
- Data repair in `c1_year_authentic_missions.json`: filled the five empty `podcastFeedId`s
  (missions 4–8, which would also have failed playback) and set `authenticityVerified: true` on
  all ten missions, grounded in named sources, real publisher pages and the live-verified feed
  registry.
- The full seven-stage startup path (adaptive need → verified source → Gemini lesson generation →
  AI review → `AuthenticLessonStore` persistence) can now run again; the gate still fails closed
  on unverified flags, unknown feed ids, blank transcripts and invalid segments.
- New tests: registered-feed/unregistered-feed/unverified gate cases in `ContentTrustGateTest`;
  `everyBundledListeningMissionPassesContentTrustGate` in `C1ContentExpansionIntegrityTest`
  asserts zero bundled missions are dropped by the gate. Full suite: see below.

### Anchor-first journey composition (§7.8–7.9)
- The daily session is now composed around one anchor/topic as a journey through the seven
  phases: each phase (Discover → Input → Language → Listen → Produce → Refine → Retain)
  receives the actual activities that can be played, selected by priority and anchor linkage
  (`JourneyComposer.kt`).
- Content dependencies: a phase with no prerequisite material is left empty instead of faked —
  no vocabulary extraction without meaningful input, no evaluated correction without produced
  output, no retrieval probe without extracted language.
- Session duration is calculated from the selected activity configuration, not copied from the
  phase allocation. Activity depth adapts to the chosen length (compact variants for 15/25-min
  sessions, deep variants for 45/60-min).
- Honest underfill: when playable material does not cover the requested duration, the session
  shows a genuinely shorter duration (with shortfall), never a fake 35 minutes of learning.
- 12 new unit tests (`JourneyComposerTest`): phase coverage, dependencies, durations,
  underfill, short and 60-minute sessions, interruption/resume. Full suite: 781 tests,
  0 failures.

### Seven-stage learning session composer and honest duration estimates
- Replaced the legacy three-task authentic mission lesson with a persisted seven-stage German C1 learning journey: Discover prediction, Input comprehension, Language noticing, Listen to the allowlisted audio segment, independent Produce, evidence-gated Refine, and closed-book Retain. All stages are composed around one eligible source and anchor.
- The source gate requires the mission's authenticity flag, a named publisher, an approved HTTPS audio host, repository exercise-context content (not a verified broadcast transcript), a valid audio segment, comprehension prompts, at least two distinct collocations and a production prompt. An ineligible source does not receive invented phase labels.
- Session length now changes the configured work: exercise-context excerpt length, collocations, comprehension probes, audio replays, and production/revision depth. A seconds-based estimator sums configured activity quantities.
- The session queue keeps only a contiguous prefix of whole activities that fits the selected time target. Remaining stages stay persisted for resume. The UI displays estimated available minutes and phase coverage against the requested target; an underfilled 35- or 60-minute selection is not padded with filler.
- Refine waits for valid scored Produce evidence and receives the learner's original response plus coach feedback. Retain receives no source, notes, collocations or previous answer context.
- Existing three-stage lesson records have a transactional seven-stage migration that maps completed reading, production and precision evidence to Input, Produce and Language without discarding the scored evidence.
- Regression tests added/updated: `AuthenticLessonEngineTest`, `AuthenticLessonGeneratorTest`, `AuthenticLessonPersistenceTest`, `AuthenticLessonQueuePolicyTest`, `SessionActivityDurationEstimatorTest`, `SessionInterruptionTest` and `DailySessionPlannerTest`.
- Verification limitation: tests are authored but have not been executed on the current PR head. CI must run the new suite before this is treated as release-verified. Estimated duration is based on configured work, not measured wall-clock time; device timing and estimate calibration remain open.


### Playable dialogues, listening loop, new lesson cards
- All 46 unit dialogues playable with German TTS: play/stop, replay, three speeds, synthetic voices clearly labelled (`DialogueTtsController.kt`, commit `6c09751`).
- Listening-to-speaking loop in every unit: Blindhören → transcript reveal → key terms → answer (`VisualSessionBeat.kt`, `6c09751`).
- The authored Sprechen / Interaktion / Transfer activities now render as session cards (previously never displayed).
- Story player renders roleplay branch scenes: pre-written quick replies plus a free-text off-script answer with deterministic feedback and arc-aware transitions (`96fef6a`).

### Deeper speaking, mediation and pronunciation
- Discussion scenarios 4 → 10 tracks with category chips, including four coworker situations (IT-Störung, nicht verstanden, Kaffeeküche, Zeitdruck).
- New `MediationPracticeEngine`: scores a learner-written mediation against the model reformulation (key-info coverage, verbatim-translation warning, recipient address, length), wired into the mediation cards in `SpeakHomeScreen`.
- Quick-reply drill catalog (8 coworker situations) with deterministic scoring (`checkQuickReply`, ≥50 % stem coverage = pass).
- 14 targeted pronunciation drills (ü/ö rounding, ich/ach, uvular r, sp/st, -ig/-icht) with IPA and articulation tips, seeded from the first session without overwriting practiced evidence.

### Curriculum map and content completion
- `c1_curriculum_map.json`: all 46 units mapped to 18 C1 grammar topics and 25 CEFR-tied language functions with can-do statements from real unit content; provenance recorded; pinned by `CurriculumCoverageTest` (46/46).
- Listening lessons finished: all 7 thin episodes have reviewed transcripts, key terms and transcript-grounded quizzes; the s2-psy-attention dead link and the s6-checkpoint wrong-audio link were fixed and re-verified by HTTP audio Range check and local Whisper transcription.
- Roadmap images for the 10 expansion units; source citations added to adapted readings.

### Content expansion
- Writing prompts 26 → 53: +20 exam-format prompts (Erörterungen, Grafikbeschreibung, Forumsbeitrag, Sprachbausteine-Drills, six new domains).
- Collocation bank 500 → 750 entries across 10 Goethe domains; 6 new assessment-bank items.

### Media and immersive reading (v1.6 sources)
- Explore and the daily session fetch live content from tagesschau and Deutschlandfunk news RSS plus the existing DW/DLF/SWR/Quarks/bpb/ZDF catalog.
- Article reader: immersive reader mode, sentence translation + TTS in the word sheet, transcript auto-follow; tap-vocab returns the AI translation of the tapped word in its sentence context plus a German explanation, register and an original example.

### Known content gaps (open, not fabricated)
- **No placement quiz.** `diagnosticCalibrated` is set true unconditionally on first controller config (`DiagnosticController.kt:852`), so the adaptive engine starts from default priors, not a measured level. Highest-value open build.
- Full conversational TTS/voice QA, semantic review of the post-23-Nov content, and real-device validation of the new UI surfaces remain open (see `docs/qa/master-spec-traceability.md`).

- Build: 781 unit tests pass (0 failures, 74 skipped).

## Post-1.2.3 changes (25 Nov 2026, not separately versioned)
- Progression report (§23.4 evidence-of-progression): new `ProgressionReportEngine` — per-skill weekly trends with a least-squares slope and an R² noise gate (a noisy history is reported as "ungeordnet", never as a fake trend), a momentum-based "was hält dich auf?" pick, an effort-without-movement flag ("viel Aufwand, wenig Bewegung — wechsle die Methode, nicht die Menge"), and honest German caveats whenever evidence is thin. Rendered as the "Fortschritt" card on the profile screen. 11 new unit tests pin the honesty rules.
- Collocation bank completed: 500 entries across 10 Goethe C1 domains (Migration & Integration topped up to 30); P2 content target met.
- Cross-activity learner model: per-skill evidence aggregation (mastery events + learning observations + error patterns + SRS) pinned by `CrossActivitySkillModelTest`.
- Discover→Adapt loop closed: all 7 session phases reachable from real beat queues, pinned by `LoopPhaseCoverageTest`.
- §34/§35 refactor verified: named controllers with validated transitions; Room parent→child relations declared (`EntityRelations.kt` + @Transaction DAO methods) instead of manual joins.
- Interruption restore unit-tested (`SessionInterruptionTest`): resume after process kill without loss or double-counting; stale ids ignored. Real-device check still open.
- Traceability report, README and content map updated to match.

## v1.2.3 (25 Nov 2026)
- Accent themes renamed to neutral German color names: Safran (saffron yellow), Zinnober (vermilion red), Lagune (lagoon cyan); launcher icons, drawables and hero photography renamed to match.
- UI logic moved out of composables into domain controllers; traceability report reconciled with the code.
- Shot-test fix: blank context so genre-card fallback renders.
- Build: 579 unit tests pass (0 failures).

## v1.2.2 (25 Nov 2026)
**Current motion behavior (26 Nov 2026):** The app-level reduced-motion setting and its
animation branches were removed by owner decision; visuals use their standard timings.

- Connected seven-phase daily session (`DailySessionPlanner`) around one topic and one authentic anchor.
- Dedicated AI Coach Debrief with six evidence-based feedback elements and a visible adaptation plan.
- Redesigned navigation (Heute · Entdecken · Üben · Coach · Profil) and a designed light mode (Dark/Light/System).
- Source-grounded teaching visuals, native podcast shadowing, saved/failed word reuse in speaking.
- Two 5-day workplace mini-paths, honest finish-date estimate, saved-word collections, short module checks.
- Premium visuals: theme-aware photography, particles, icon chips, and progress graphics.
- Build: 537 unit tests pass (0 failures). APK built by GitHub Actions with the stable project key.

## v1.1.0

> **Integration pass (24 Nov 2026, Instinct):** controller split (`SessionController`/`FlowController`/`ActivityController`) with session state machine removed from `SessionPlayerScreen`; writing revision loop wired through `WritingRevisionLoop`; `mod_relativsatz`/`mod_passiv` made reachable; honest media labeling and safe feed-id handling; TTS model fallback. Build green, 500 unit tests pass (0 failures). See [change log](docs/changes/2026-11-24-integration-and-controllers.md).

> **Corrections (23 Nov 2026, superseded by 24 Nov):** The navigation described below is superseded — the app had five primary destinations (Heute, Entdecken, Sprechen, Fortschritt, Profil) per the master spec, and Roadmap is contextual, not a tab. Themes are four dark accent themes (Standard acid lime, Safran saffron, Zinnober vermilion, Lagune cyan) sharing one layout, typography and component structure, not per-theme visual identities; the product was dark-only per the 23 Nov owner decision.

> **UX redesign (24 Nov 2026, owner):** the definitive navigation is now **Heute · Entdecken · Üben · Coach · Profil** (Sprechen/Fortschritt replaced by Üben/Coach), and a genuinely designed **light mode** with Dark/Light/System preference is required again. See MASTER-SPEC §47.

## What's New

### Navigation Restructured
- Reduced from 7 navigation targets to 2 primary tabs: **Session** and **Profil**
- Removed standalone Controller ("Warum?"), Explore, Speak, Outcomes, Library tabs
- Speaking integrated as beats within sessions instead of separate tab
- Profile is now the only settings destination (themes, goals, context tracks)

### Controller-Driven Sessions
- Controller auto-selects the best next session based on diagnostic state
- One-tap "Session starten" button — no menu choices required
- Inline "Warum?" toggle expands rationale without leaving screen
- Quick status chips show C1 Index, Readiness, Exam score, Streak at a glance

### Visual-First Learning Experience
Each session now wrapped in theme-specific visual identity:

| Theme | Session Metaphor | Visual Language |
|-------|-----------------|-----------------|
| Zinnober | Track Session | Telemetry grid, sector markers, lap timing |
| Zinnober | Performance Run | Dyno curves, performance metrics |
| Lagune | Electric Sprint | Energy flow lines, regeneration indicators |
| Safran | Training Drill | Pitch zones, tactical formation view |

New visual components:
- `VisualLessonModuleScreen` — full-screen immersive lessons with animated diagrams
- `VisualMemoryCard` — Imprint-style SRS cards with visual memory battery
- `VisualStoryModule` — scene-based visual metaphors (transform flow, spectrum, matrix, pipeline)
- `VisualGrammarDiagrams` — 8 interactive diagram types for grammar rules
- `VisualSessionBeat` — unified beat renderer replacing disconnected individual screens

### Engine Upgrades

**Diagnostic Controller:**
- 3-point calibration sweep (Goethe/Telc L1–L3 aligned)
- Bayesian posterior mastery updates
- Learner confidence sigma tracking
- Response-time automaticity classification (FAST_CORRECT, MODERATE, LONG, RAPID_INCORRECT)

**Adaptive Remediation Planner:**
- 5-step scaffolded paths: Diagnostic Probe → Core Theory → Visual Application → Speaking Transfer → Delayed Probe
- Per-step visual diagram hints mapped to pillar type

**Gemini AI Content Generation:**
- Dynamic domain-specific content for 8 domains: Politics, Culture, Environment, Science, Economy, Law, Health, Education
- Context-track adaptation (Engineering, Coaching, Social, General)
- Cache-aware retrieval with content gate validation

**Error Pattern Engine:**
- Persona-aware remediation strategies per archetype × context track
- 5 error archetypes (Case Government, Word Order/Klammer, Register/Collocation, Mood/Modality, Participle Agreement) × 4 tracks = 20 tailored strategies

**Learning Evidence Rules:**
- Non-binary evidence: response time, hesitation markers, self-correction count/types, automaticity index
- Dynamic evidence weight calculation
- Translation risk detection from long RT + low automaticity

## Current build identity (from `app/build.gradle.kts`)
- **Version Code:** 8
- **Version Name:** 1.2.6
- **Application ID:** com.aistudio.germanc1.vxmqpl
- **Min SDK:** 24
- **Target SDK:** 36

The collocation-bank target (P2) is met: 200 entries (first pass) → 500 (25 Nov) → 750 (26 Nov). Open gaps are listed under "Known content gaps" in the newest release above.