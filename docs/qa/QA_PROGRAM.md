# German C1 Mastery QA Programme


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **"Last status (27 Nov 2026)" is a frozen snapshot, not the current state.** The 929-test
  suite-green figure is frozen at its 27 Nov snapshot (`main` @ `291f323`). There is no
  full-suite run on `3ce0aa4` or later, and the unit-test suite does **not** compile at HEAD
  `373cb4f5` (lane F fixed 269/270 unresolved-reference sites at `a7ac5317`; 1 error remains,
  `VocabularySourcesTest.kt:48/53` `col_ges_095`). Python suites were last re-run for real at
  `a7ac5317`: **73 pass + 2 infra errors**.
- **SUPERSEDED 29 Nov 2026 — "any on-device pass newer than the 25 Nov run":** an automated
  pass ran 28–29 Nov 2026 ([summary](device-pass-summary-2026-11-28.md), instrumented suite
  interrupted at 5/22, no device row done). Run A: 13 tests / 3 failures (G1 word-tap,
  G2a play-button, G2b video buffering); Run B: crashed on setup. Fixes landed — G1 `b33b785d`,
  G2a `b95dbf21`, G2b `04702715` — all UNVERIFIED on device. Run B's crash is still unverified.
- **SUPERSEDED 29 Nov 2026 — "Macrobenchmark (R8 gate still failing)":** the R8 *build* gate is
  fixed locally (`60d6c1f`, `:macrobenchmark:assembleBenchmark` + `:app:assembleDebug` BUILD
  SUCCESSFUL). What is still missing is physical-device baselines (battery 7% +
  NOT-SELF-INSTRUMENTING blocked the runs; benchmark variants are now unshrunk, so future
  numbers must be labelled unminified).
- **CI is not running** (minutes used up). No CI run exists for any recent commit, so CI green
  cannot be confirmed and there is no CI-built APK for the device pass.
- **NOT verified in this pass:** no compile, no test run, no device, no CI, no screenshots.

> **Last status (27 Nov 2026, evening):** unit/integration suite green —
> `:app:testDebugUnitTest` 159 classes, 929 tests, 0 failures, 0 errors, 79 skipped
> (screenshot-workflow tests), `main` @ `291f323`, `--rerun-tasks`.
> Robolectric visual shot tests render and are inspected (`FocusStageVisualShotTest`,
> `DomainHeroShotTest`, `DomainHeroWideShotTest`, `QuellenKarteShotTest`). Still not covered:
> any on-device pass newer than the 25 Nov run on build 1.2.3 (releases v1.2.4/v1.2.5 are
> unsigned-keystore-signed, installable, but untested on hardware), `connectedDebugAndroidTest`,
> and Macrobenchmark (R8 gate still failing).

## Scope

Operational failure triage and bounded AI-assisted repair are defined in [RELIABILITY_SYSTEM.md](RELIABILITY_SYSTEM.md). CI workflows preserve Gradle logs and emit diagnostic JSON/Markdown plus an investigation prompt; classification is heuristic and is not root-cause proof.
This is a verification programme, not proof that any test currently passes. Validate the Android implementation, adaptive planner, content pipeline, AI evaluations, persistence, and device experience. README counts are not execution evidence.

## Baseline Commands
From project root, run and record on the exact commit SHA:
```bash
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon lintDebug
./gradlew --no-daemon compileDebugAndroidTestKotlin
./gradlew --no-daemon assembleDebug
```
Record command, SHA, environment, date, exit code, duration, and failure summary. Preserve reports. Do not run release-signing tasks without credentials.

## Existing Coverage to Verify Against Source
Test classes previously identified include DailySessionPlannerTest, AdaptiveLoopSimulationTest, AdaptiveLearningLoopTest, LoopPhaseCoverageTest, EvpmCalibrationEngineTest, CoachDebriefEngineTest, ContentGateTest, ContentAssetPipelineTest, and LearnerEvidenceEngineTest, plus UI screenshot and interaction tests. Reconfirm names and coverage in the current commit before relying on this inventory.

## Priority Gaps
1. **Initial calibration:** fresh learner must not be marked calibrated without measurement; progressive probes, per-skill confidence, and uncertainty.
2. **Session cohesion:** source inspection now shows a seven-stage persisted composition path: Discover prediction → Input transcript comprehension → Language noticing → Listen to the same verified source → independent Produce → evidence-gated Refine → closed-book Retain. All beats share a lesson/source anchor. Verify source-to-task dependencies and stage order in `AuthenticLessonEngineTest`; verify the persisted stage lifecycle and migration in `AuthenticLessonPersistenceTest`. An acute repair/override or absence of an eligible source intentionally falls back to the ordinary queue and must not be reported as a complete seven-stage session.
3. **Content lifecycle:** discovery → provenance/source validation → extraction/transcript verification → grounded activity creation → quality gate → persistence/versioning → selection → replacement/removal safety.
4. **AI evaluation:** fixed independently reviewed gold cases; accepted alternatives; dimension scores; model, prompt, and evaluator versions; false-correction tracking.
5. **Learner-state safety:** low-confidence, duplicate, delayed, contradictory, or malformed assessments must not corrupt mastery. One isolated error must not create a persistent weakness.
6. **Duration reconciliation:** compare requested duration, phase budgets, content-derived beat estimates, and observed activity time. Test 15/25/35/45/60-minute requests including coach adjustments. The 45-minute optimizer ceiling has been removed; an exact budget sum is not proof that playable content fills the requested time.
7. **Longitudinal stability:** simulate 30+ days, recovery, review backlog, skill neglect, new-content exposure, topic diversity, and activity avoidance.
8. **Recovery and device:** force-close, offline/online, permission denial, failed AI calls, audio interruption, pending evaluation, duplicate completion, and migration/backup recovery.

## Seven-stage composer acceptance checklist (26 Nov 2026)

These tests are present on PR #3 but must be executed on the exact tested SHA before any item is marked PASS:

| Area | Required result | Regression coverage |
|---|---|---|
| Phase order and one anchor | Exactly Discover, Input, Language, Listen, Produce, Refine, Retain; one mission/source/objective | `AuthenticLessonEngineTest.sevenStagesAreComposedInPedagogicalOrderAroundOneAnchor` |
| Real source dependencies | Input and Language use the same transcript; Listen uses the same validated audio mission; production is independent | `AuthenticLessonEngineTest` |
| Refine dependency | Refine is not exposed until scored Produce evidence exists; rendered context carries the learner's response and coach feedback | `AuthenticLessonAssessmentTest` plus controller/UI integration test still required |
| Closed-book Retain | No transcript, notes, collocations, source context or prior answer in the retained task payload | `AuthenticLessonPersistenceTest` and `AuthenticLessonEngineTest` |
| Time estimate | Explicit configured seconds win over rounded display minutes; aggregate sums seconds, not rounded minutes | `SessionActivityDurationEstimatorTest` |
| Honest underfill | Queue stops before the first complete stage that exceeds the time target; later stages remain resumable | `AuthenticLessonQueuePolicyTest` |
| Target durations | Content depth changes for short/long targets; verify 5, 15, 25, 35, 45 and 60 minutes; 60-minute thin-source plan remains visibly underfilled | `AuthenticLessonEngineTest`, `DailySessionPlannerTest` |
| Short planner shapes | Seven phase allocations are positive for targets ≥7 minutes; below 7 minutes they are explicitly partial | `DailySessionPlannerTest` |
| Interruption/resume | Completed phases are not repeated; next pending phase is active after process reconstruction | `SessionInterruptionTest` and `AuthenticLessonPersistenceTest` |
| Legacy upgrade | Three-stage records migrate to seven with completed scored evidence retained | DAO/store migration test still required |
| AI generation | Exactly seven distinct generated tasks; independent reviewer rejects phase-order/grounding defects | `AuthenticLessonGeneratorTest` |

The durations are estimates from activity configuration. Do not use these checks as evidence that real learners spend the estimated time; that requires instrumentation and observed-time analysis.

## Learner Simulation
Use `learner-scenarios.json` (schema v2: 12 profiles, including the full 10-profile required matrix — guessing, repeated concept failure, rapid improver, multi-day skip, regression after mastery, insufficient evidence). `AdaptiveLoopSimulationTest` loads the file and asserts per-profile planner invariants; `C1ContentExpansionIntegrityTest` enforces that every profile uses only current `C1SkillDomain` ids. For every profile also test 15-, 25-, 35-, 45-, and 60-minute sessions, including coach duration adjustments and queue-underfill cases. Additionally validate 5-minute and 7–14-minute short shapes, where seven stages may be compressed or an honest partial prefix may be returned. Use multiple random seeds and 30+ simulated days in the full planner harness where feasible. Capture selected beat IDs/types, source/anchor, skill distribution, planner rationale, expected vs actual duration, and subsequent evidence. Profiles should differ for defensible reasons without abandoning foundational skills, review, or diversity.

## AI Evaluation Benchmarks
`ai-evaluation-cases.json` (schema v2) holds 110 repeatable cases across writing, speaking, grammar, vocabulary/collocations, reading, listening, and mediation. The current record is 107 `ai-reviewed` and 3 `contested` (writing-008 and reading-004/011 need source or teacher judgment); none are independently teacher-reviewed. The AI review corrected objectively contradictory expected verdicts and repaired grammar-011's malformed learner response. It did not establish real model accuracy. Independent teacher review remains outstanding before any teacher-validated claim; blind evaluation requires actual model output records. `C1ContentExpansionIntegrityTest` enforces review metadata and rejects AI reviewer metadata under `teacher-reviewed`. The writing rubric is v2 and includes naturalness; this contract change is not accuracy evidence.

## Content QA
Use `content-quality-cases.json` as negative/positive seed fixtures. The per-unit sweep lives in `content-quality-unit-audit.json`: all 46 curriculum units mapped against 7 quality dimensions (provenance, CEFR alignment, task-answer integrity, linguistic accuracy, skill coverage, progression, cultural authenticity), generated from `c1_curriculum_map.json` and structurally validated by `C1ContentExpansionIntegrityTest`. A 26 Nov source-level structural sweep is summarized in `docs/content/german-c1-corpus-integrity-sweep-2026-11-26.md`: 46 units, visual deck schema, audio/source metadata, vocabulary examples and assessment-part structure. It repaired specific metadata/spelling/prompt defects. Dimension statuses nevertheless remain `unverified`; all 46 current units remain pending until a named reviewer records evidence for every dimension and no fixture case fails against the unit. Mechanical checks may identify missing metadata, duplicate IDs/text and invalid source fields, but they cannot sign off German correctness, naturalness, C1 difficulty or pedagogical value. Also expand to at least 30 real resources and 100 evaluation cases. Review source attribution, provenance, transcript/source alignment, answer-key validity, German naturalness, level fit, duplicate rate, and pedagogical value. Critical source or answer-key errors are hard failures, not defects that can be averaged away.

## Initial Engineering Acceptance Targets
Targets are provisional QA thresholds, not validated educational-science claims:
- Deterministic tests/build/lint pass on one recorded SHA.
- No unexplained failing CI workflows.
- 100% source/provenance correctness in sampled cases.
- 100% answer-key correctness in teacher-reviewed cases.
- ≥95% source/activity grounding in sampled items.
- ≥90% C1 level fit and pedagogical value in teacher-reviewed samples.
- No duplicate learner-progress application on retry/resume.
- Session duration variance documented; initial tolerance target ±20%. Report requested, planned, estimated and observed minutes separately; never present the requested goal as guaranteed elapsed practice time.
- Simulations demonstrate weak-skill prioritization, recovery, review, and diversity without runaway focus.
- Real-device critical-path smoke test passes before release.

## Evidence Record
For each test, record ID, commit SHA, environment/device, setup, steps, expected result, observed result, PASS/FAIL/BLOCKED, severity, evidence (logs/reports/screenshots), and follow-up issue. Never claim a test was run if it was only designed.
