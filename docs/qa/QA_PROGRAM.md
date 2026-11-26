# German C1 Mastery QA Programme

## Scope and status
This programme is a verification plan, not proof that the tests pass. Test the actual Android implementation, adaptive planner, content pipeline, AI evaluations, persistence and device UX. Avoid treating README test counts as execution evidence.

## Run baseline locally
From project root:
```bash
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon lintDebug
./gradlew --no-daemon compileDebugAndroidTestKotlin
./gradlew --no-daemon assembleDebug
```
Record command, commit SHA, date, exit code, duration and failure summary. Preserve XML/HTML test reports. Do not run release signing tasks without a valid signing key.

## Existing coverage found in source inspection
Already present test classes include:
- `DailySessionPlannerTest`: phase order, duration budget totals, profile budget behavior, isolated vs recurring listening weakness, blueprint anchor.
- `AdaptiveLoopSimulationTest`: multi-session weak-skill steering, noisy strategy stability, genuine decline/recovery.
- `AdaptiveLearningLoopTest`: Room-backed adaptive loop and resource-discovery cases.
- `LoopPhaseCoverageTest`: beat-to-phase coverage.
- `EvpmCalibrationEngineTest`: prediction records, over/under-delivery, minimum samples, outcome window.
- `CoachDebriefEngineTest`: evidence-only assessment, plan changes and disagreement.
- `ContentGateTest`: structural defects, model-review failure, answer consistency, missing evaluator version.
- `ContentAssetPipelineTest`: source discovery/extraction/objective mapping/validation.
- `LearnerEvidenceEngineTest`: evidence thresholds, recurring errors and trends.
- UI screenshot and interaction tests across session, reading, Explore, navigation, story and themes.

## Priority gaps to close
1. Initial learner calibration: test the actual new-user state and ensure uncalibrated is not marked calibrated by default. Use separate confidence for each skill and short progressive probes.
2. End-to-end session cohesion: generated beats must be linked to the topic/anchor, and language learned earlier must be reused in later production. Phase mapping alone is not enough.
3. Full content lifecycle: discovery → source/provenance validation → material extraction/transcript truth → grounded activities → gate → persist/version → session selection → replace/remove safety. Test real IDs and provenance.
4. AI evaluation golden set: fixed reviewed cases with accepted alternatives and dimension-specific scoring. Run repeatably and track model/prompt/evaluator versions. AI review is not independent validation.
5. Learner-state safety: invalid, low-confidence, duplicated, delayed or contradictory assessments must not corrupt mastery; one mistake must not create a persistent weakness.
6. Duration reconciliation: selected duration, planner budgets, queue estimates and actual activity time must agree; specifically test 15/25/35/45/60 requested modes against the optimizer's effective bounds.
7. Longitudinal stability: simulate 30+ days, weak/strong learners, due review backlog, skill recovery, topic diversity, new-content exposure and repeated activity avoidance.
8. Recovery/device: app force-close, offline transitions, permission denial, failed AI request, audio interruption, pending evaluation, duplicate completion and migration/backup recovery.

## Learner simulation scenarios
Use the JSON fixture `learner-scenarios.json`. For every scenario generate 15-, 25-, and 45-minute sessions. Save the session blueprint, selected beat IDs/types, source/anchor IDs, skill distribution, rationale, planned vs actual duration, and subsequent learning evidence. Compare scenarios; different profiles must produce meaningfully justified differences without neglecting foundational skills or review.

## Content QA
Use `content-quality-cases.json` as an initial seed. Expand to at least 30 real resources and 100 AI assessment cases. Keep expected answers/review criteria independently teacher-reviewed. Measure provenance accuracy, source match, factual answer-key validity, German naturalness, level fit, duplicate rate, and pedagogical value. Serious answer-key/provenance errors are hard failures, not score averages.

## Acceptance gates (initial engineering targets, not scientific benchmarks)
- All deterministic tests and builds pass on the same SHA.
- No unexplained failing CI workflow.
- 100% source/provenance attribution correctness in sampled items.
- 100% answer-key correctness in reviewed cases.
- ≥95% grounded activity/source alignment in sampled content.
- ≥90% C1 level fit and pedagogical value in teacher-reviewed samples.
- No duplicate learner progress when retrying/resuming.
- Session duration variance is documented and within a practical tolerance; proposed ±20% for first test.
- Learner simulations show weakness prioritization, recovery, review, and diversity without runaway focus.
- Real-device critical-path smoke test passes before release.

## Evidence template
For each test: ID; commit SHA; environment/device; setup; steps; expected; actual; result (PASS/FAIL/BLOCKED); severity; screenshot/log/report; follow-up issue.
