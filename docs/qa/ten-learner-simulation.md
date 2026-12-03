# Ten-learner engine simulation

Status: first deterministic integration experiment, added 3 Dec 2026.

## Purpose

Exercise the shipped quiz curriculum through the production `:domain-engine` `DiagnosticController`, with ten independent Room databases representing ten independent learners. The test verifies that answer events become persisted evidence and that the production psychometric update produces distinguishable learner mastery states.

## Experiment design

- 10 learner profiles, with ability tiers 1–4 and distinct response-time offsets.
- 24 distinct quiz items loaded from `C1CurriculumRepository.getAllQuizItems()`.
- Each profile answers the same item sample. Correctness is generated deterministically from the profile's ability tier and item difficulty, with a seeded random stream.
- Each answer is submitted through `DiagnosticController.recordQuizAnswer`; correctness must match the selected answer index.
- Each learner receives an isolated in-memory Room database. No learner state is shared.
- After 24 answers, the test reads persisted valid observations, mastery by pillar, the mistake ledger and the controller's remediation plan.
- Assertions require all ten profiles to complete, 24 persisted valid observations per learner, finite in-range mastery, and measurable separation in observed accuracy and mastery.

## What this proves

It proves the existing production quiz-recording and psychometric update path can process ten isolated synthetic profiles against real curriculum items, persist their evidence, and produce different learner states under controlled input.

## What this does not prove

- Synthetic correctness probabilities are not empirical learner behavior.
- Response-time offsets are simulated, not measured.
- This test does not call Gemini or validate LLM feedback quality.
- It does not simulate calendar-time forgetting or FSRS review scheduling. Delayed-transfer and weekly-transfer persistence are covered separately by `AdaptiveLearningTrackLoopIntegrationTest`.
- It does not prove the UI flow on a physical device or certify CEFR level.

## Run

```bash
./gradlew :app:testDebugUnitTest --tests com.example.TenLearnerSimulationTest
```

The test prints a compact per-learner report into the Gradle test log. Treat it as a regression experiment, not a product-performance benchmark.
