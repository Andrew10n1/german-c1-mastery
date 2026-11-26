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
6. **Duration reconciliation:** compare requested duration, phase budgets, beat estimates, and observed activity time. Specifically test 15/25/35/45/60-minute requests against optimizer bounds.
7. **Longitudinal stability:** simulate 30+ days, recovery, review backlog, skill neglect, new-content exposure, topic diversity, and activity avoidance.
8. **Recovery and device:** force-close, offline/online, permission denial, failed AI calls, audio interruption, pending evaluation, duplicate completion, and migration/backup recovery.

## Learner Simulation
Use `learner-scenarios.json`. For every profile test 15-, 25-, and 45-minute sessions and, where feasible, multiple random seeds and 30+ simulated days. Capture selected beat IDs/types, source/anchor, skill distribution, planner rationale, expected vs actual duration, and subsequent evidence. Profiles should differ for defensible reasons without abandoning foundational skills, review, or diversity.

## AI Evaluation Benchmarks
Start with `ai-evaluation-golden-seed.json`, then expand to at least 100 independently teacher-reviewed cases across writing, speaking, grammar, vocabulary/collocations, reading, listening, and mediation. Keep accepted alternatives and scoring rubrics explicit. Track correctness, false corrections, missed errors, naturalness, C1 fit, consistency, confidence calibration, hallucinations, and feedback utility. AI review alone is not independent validation.

## Content QA
Use `content-quality-cases.json` as negative/positive seed fixtures. Expand to at least 30 real resources and 100 evaluation cases. Review source attribution, provenance, transcript/source alignment, answer-key validity, German naturalness, level fit, duplicate rate, and pedagogical value. Critical source or answer-key errors are hard failures, not defects that can be averaged away.

## Initial Engineering Acceptance Targets
Targets are provisional QA thresholds, not validated educational-science claims:
- Deterministic tests/build/lint pass on one recorded SHA.
- No unexplained failing CI workflows.
- 100% source/provenance correctness in sampled cases.
- 100% answer-key correctness in teacher-reviewed cases.
- ≥95% source/activity grounding in sampled items.
- ≥90% C1 level fit and pedagogical value in teacher-reviewed samples.
- No duplicate learner-progress application on retry/resume.
- Session duration variance documented; initial tolerance target ±20%.
- Simulations demonstrate weak-skill prioritization, recovery, review, and diversity without runaway focus.
- Real-device critical-path smoke test passes before release.

## Evidence Record
For each test, record ID, commit SHA, environment/device, setup, steps, expected result, observed result, PASS/FAIL/BLOCKED, severity, evidence (logs/reports/screenshots), and follow-up issue. Never claim a test was run if it was only designed.