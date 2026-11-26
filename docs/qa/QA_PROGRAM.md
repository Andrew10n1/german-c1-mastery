# German C1 Mastery QA Programme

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
2. **Session cohesion:** beats should share topic/source/anchor and later production should reuse earlier input; phase coverage alone does not prove cohesion.
3. **Content lifecycle:** discovery → provenance/source validation → extraction/transcript verification → grounded activity creation → quality gate → persistence/versioning → selection → replacement/removal safety.
4. **AI evaluation:** fixed independently reviewed gold cases; accepted alternatives; dimension scores; model, prompt, and evaluator versions; false-correction tracking.
5. **Learner-state safety:** low-confidence, duplicate, delayed, contradictory, or malformed assessments must not corrupt mastery. One isolated error must not create a persistent weakness.
6. **Duration reconciliation:** compare requested duration, phase budgets, content-derived beat estimates, and observed activity time. Test 15/25/35/45/60-minute requests including coach adjustments. The 45-minute optimizer ceiling has been removed; an exact budget sum is not proof that playable content fills the requested time.
7. **Longitudinal stability:** simulate 30+ days, recovery, review backlog, skill neglect, new-content exposure, topic diversity, and activity avoidance.
8. **Recovery and device:** force-close, offline/online, permission denial, failed AI calls, audio interruption, pending evaluation, duplicate completion, and migration/backup recovery.

## Learner Simulation
Use `learner-scenarios.json` (schema v2: 12 profiles, including the full 10-profile required matrix — guessing, repeated concept failure, rapid improver, multi-day skip, regression after mastery, insufficient evidence). `AdaptiveLoopSimulationTest` loads the file and asserts per-profile planner invariants; `C1ContentExpansionIntegrityTest` enforces that every profile uses only current `C1SkillDomain` ids. For every profile also test 15-, 25-, 35-, 45-, and 60-minute sessions, including coach duration adjustments and queue-underfill cases, and, where feasible, multiple random seeds and 30+ simulated days in the full planner harness. Capture selected beat IDs/types, source/anchor, skill distribution, planner rationale, expected vs actual duration, and subsequent evidence. Profiles should differ for defensible reasons without abandoning foundational skills, review, or diversity.

## AI Evaluation Benchmarks
`ai-evaluation-cases.json` (schema v2) now holds 110 repeatable cases across writing, speaking, grammar, vocabulary/collocations, reading, listening, and mediation, each carrying an explicit rubric, expected judgment, and `reviewStatus: unreviewed`. It includes dedicated probe families: correct-sentence hallucination traps, accepted-alternative cases, ambiguity traps that must return low confidence, and false-correction probes. Until teachers review the cases they remain QA hypotheses and must not be used to claim evaluator accuracy (enforced by `C1ContentExpansionIntegrityTest`). The writing rubric is now v2 and includes naturalness; this is a contract change, not accuracy evidence. The remaining gap is independent teacher review of all 110 cases (`reviewStatus` → reviewed, with reviewer and date), followed by blind model evaluation.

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