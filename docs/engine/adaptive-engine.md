# Adaptive learning engine and controller

> **Update (5 Dec 2026 (Berlin), Instinct):** correction: FSRS rollout is 100 percent (`VocabularySrsRollout.FSRS_ROLLOUT_PERCENT = 100`, owner decision 3 Dec 2026), not 0 percent. Target retention defaults to 0.90 and sessions under 25 minutes use a recall floor of 0.7. The engine is still not recalibrated. The `DiagnosticController` legacy-curve note below was not re-checked.



## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **Discussion producer** (`90e6a314`) + guaranteed discussion slot (`1c913d41`).
- **Duration calibration** landed (`77d420ba`); controller-split slice (`f3636695`,
  `SessionPlayerTransitions.kt` — the full split remains TOO-RISKY).
- **FSRS caveat:** FSRS scheduling (`3f9d18b7`, 0% rollout, saved-vocabulary review only)
  does not yet reach the diagnostic path — `DiagnosticController` still scores cards with the
  legacy retrievability curve, so FSRS cards read slightly inconsistently there until that path
  is scheduler-aware.
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

> **Last status (27 Nov 2026):** since this guide was written, the engine gained the
> ultra-precision calibration batch (`a39b898`): per-item IRT with fitted discriminations,
> likelihood mastery updates, Fisher-information probe selection, personal RT baseline, CUSUM
> drift detection, EVPM v2 and learned gap weights live in `domain/engine/PrecisionCalibration.kt`.
> The 3-answer tier gate is enforced at the `PsychometricMathEngine.gateTierMovement` boundary on
> **every** promotion path including the `adaptedTier` fallback (`205ead4`, regression-tested);
> response speed never grants or blocks promotion. The coach-hub priority logic lives in the new
> `domain/engine/SessionPriorityPlanner.kt` (committed batch). This page still describes the
> controller/repository architecture correctly; read it together with these additions.

## Responsibility

Source paths below are relative to `app/src/main/java/com/example/`.

`DiagnosticController` is the domain coordinator for learner state and learning decisions. It uses `C1CurriculumRepository` for bundled material and `DiagnosticDao` for persisted evidence and progress. `MainViewModel` owns the UI-facing lifecycle and exposes controller state to Compose; screens should not independently compute mastery or write learning evidence.

The controller surface includes initialization, active quiz-pool selection, quiz answer recording, structured assessments, learning observations, SRS reviews, repository-unit progress, speaking/writing records, offline production responses, and daily-session adaptation. See `domain/engine/DiagnosticController.kt` for operation-specific rules.

## Decision/evidence loop

At a high level, the app:

1. Loads curriculum and current persisted learner state.
2. Selects or prepares practice based on current state and available curriculum.
3. Presents a task in the session flow.
4. Records the response and applicable evidence through the controller.
5. Updates learner state and future practice after valid evidence is available.

Decision events and the summarized `MasterControlState` are surfaced to the UI, including a recent-decision view in `ControllerCenterScreen`. Treat the explanation shown to the learner as a summary of the engine's recorded rationale, not as an independent assessment.

## Important boundaries

- Activity completion alone is not proof of mastery. Use the existing evidence rules and validated assessment paths.
- AI feedback and locally calculated progress indicators are practice signals, not CEFR certification or a calibrated exam result.
- Offline production responses are queued for later assessment; queued/unscored work must not be presented as a validated score.
- AI-generated learning content must go through the project's content gates/version review flow before it is treated as approved static curriculum.
- Keep cancellation and service errors visible to the caller. Do not silently substitute success-shaped results.

## Main implementation files

- `domain/engine/DiagnosticController.kt` — state coordination, recording, and adaptation.
- `domain/engine/DiagnosticStateModels.kt` — controller state and decision-event models.
- `domain/engine/LearningEvidenceRules.kt` — evidence validity policy.
- `domain/engine/AdaptiveRemediationPlanner.kt` — remediation planning.
- `domain/engine/ContentGate.kt` — generated-content gating.
- `data/local/DiagnosticDao.kt` and `data/local/AppDatabase.kt` — persistence boundary.
- `data/curriculum/C1CurriculumRepository.kt` — available static and generated curriculum records.
- `ui/MainViewModel.kt` — UI-facing operations and state flows.

## Validation

When modifying a decision path, add or update focused tests for the changed evidence/selection behavior. Do not infer success from compilation alone; exercise valid, invalid, and deferred/offline evidence paths where relevant.
