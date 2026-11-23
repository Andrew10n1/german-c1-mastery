# WS08 — Learning-system integration audit (23 Nov 2026)

Status: **AUDITED — two gaps closed in code, rest verified as already wired.**
Scope rule respected: out-of-scope findings documented, not fixed ad hoc.

## The five requested links, verified against code

1. **Personal vocabulary → context capture + SRS** — ALREADY WIRED (verified, not changed).
   - Capture only on explicit user tap: `MainViewModel.saveTappedWord()` requires a
     `WordLookupUiState.Ready`; there is no background collection. `PersonalVocabularyRepository
     .save()` stores the original `contextSentence`, `sourceTitle`, `sourceUrl`.
   - Real SRS: `review()` routes through `PsychometricMathEngine` and writes
     `LearningObservation` + `MasteryEvent` rows; due ordering via `SavedVocabularyDao`
     (`ORDER BY COALESCE(s.nextReviewAt, 0)`).
   - Injection into sessions: `SavedWordSessionInjection.practiceCards()` →
     `DiagnosticController` vocab merge (line ~4258), attributed to `NOMEN_VERB` with an
     explicit honesty comment that this is an approximation, `isAiGenerated = false`.

2. **Grammar in context: modules ↔ production** — GAP CLOSED this workstream.
   - Defect (audit P0-2 corollary): `buildEnrichedModule()` resolved only
     `getModuleForPillar(pillar)` = first module per pillar, so Relativsatz/Passiv/Adjektiv
     modules could never enter the queue.
   - Fix: new `getModulesForPillar()` + deterministic rotation by `snap.attemptsCount`
     (`pillarModules[visitCount % size]`), so every topic mapped to a pillar is reached
     across sessions. `DiagnosticController.kt` `buildEnrichedModule(..., snapshotVisits)`.
   - Production link: writing/speaking prompts already request C1-domain examples; with
     rotation, the module taught (e.g. Passiv) matches the pillar whose production task is
     scheduled in the same stint (StintSequenceOptimizer pairs `VISUAL_PRODUCTION` beats with
     the pillar's module).

3. **Mediation between grammar/writing/speaking** — ALREADY WIRED (verified).
   - `c1x-mediate-health` unit, `MediationScenarioItem` asset + Speak screen exposure (WS04),
     and `s2-mediate`/`s5-facilitate` units carry mediation pragmatics with contexts.

4. **Adaptive learning on real evidence** — ALREADY WIRED (verified).
   - `DiagnosticController` steps 3–4: error-pattern ledger (`ErrorPatternEntity` per
     `ErrorArchetype`), response-time evidence (`avgLatencyMs`), 3PL/Bayesian mastery with
     sigma, Pareto pruning (`prunedIdSet` feeds module slides AND vocab), power-law SRS.
   - Distinguishing rules honored: low mastery from single lucky guesses is damped by
     `confidenceSigma`; rote/translation risk separated via `TranslationRisk` and retrieval
     asymmetry flags in the snapshots.

5. **AI access to real learner evidence** — ALREADY WIRED (verified).
   - Orchestration prompt (`GeminiC1Service.orchestrateCurriculumWithAi`) receives the
     serialized telemetry: 6-pillar mastery/sigma/latency/retrievability, mistake ledger,
     context track, low-ROI candidates; output is contract-validated (verified live 23 Nov:
     contract-valid plan JSON, see §16 row). Invalid evaluations are quarantined via
     `recordInvalidEvaluation` rather than shown.

## Known remaining gap (documented, NOT fixed here — needs product decision)
- Immersion-check fields (`checkQuestionDe`, `activeReactionPromptDe`,
  `sampleSovereignReactionDe`) have no UI consumer yet (WS07 note). Building the UI is a
  feature addition beyond WS08's "wire existing evidence" scope.
- Saved words' `NOMEN_VERB` attribution is an explicit approximation; a dedicated personal-
  vocabulary pillar would be a schema change (DB v20) — out of scope.
