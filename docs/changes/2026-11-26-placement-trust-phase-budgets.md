# 2026-11-26 — Placement quiz, content trust gating, phase budgets applied

Three "missing work" items from the 26 Nov engine review, all built, tested and wired.

## 1. Placement quiz (was the top gap)

Before: `diagnosticCalibrated` was set `true` unconditionally on first controller
config (`DiagnosticController.ensureInitialized`), so every learner started from the
same fixed priors and the adaptive composer adapted from a guess.

Now:
- `PlacementEngine.kt` — pure, deterministic scoring: per-pillar starting mastery and
  confidence sigma from answered items, Day-1 prior kept for unanswered pillars,
  clamped to a B1 floor / C1 ceiling, calibrated only at ≥8 answered items, target
  difficulty tier via the same `PsychometricMathEngine.selectDifficultyTier` the
  practice engine uses.
- `c1_placement_bank.json` — 16 hand-authored items (2–4 per pillar, tiers 2–4) with
  provenance header; loaded by `PlacementBankLoader.kt`.
- `DiagnosticController.applyPlacementResult` — persists placed mastery per pillar and
  sets `diagnosticCalibrated` from the measurement; `isPlacementPending()` exposes the
  gate. First-run config now writes `diagnosticCalibrated=false`.
- `PlacementScreen.kt` + `ROUTE_PLACEMENT` + hub gate: on first run the hub shows the
  placement; after "Lernen beginnen" the normal app starts, now calibrated.

Tests: `PlacementEngineTest` (6) — strong vs weak separation, prior retention, floor/
ceiling clamps, calibration threshold, tier-selector consistency, determinism.

## 2. Content trust gating (was missing on the selection path)

Before: `ContentGate` guarded AI-generated quizzes only; the session composer's
reading/listening pools had no provenance filter.

Now: `ContentTrustGate.gate` runs inside `StintSequenceOptimizer.optimize` BEFORE pool
selection, fails closed: a passage needs a named non-URL source, real text, tasks and
a B2/C1 level; a listening mission needs `authenticityVerified`, a named source, a
direct audio URL on one of the seven vetted publisher hosts, a transcript and a valid
segment. Untrusted items are dropped (and reported), never silently trusted.

Tests: `ContentTrustGateTest` (3) — pass-through, foreign-host/unverified/no-transcript
drops, URL-source/missing-tasks/wrong-CEFR drops.

## 3. Phase budgets applied (was metadata only)

Before: `DailySessionPlanner`'s immersive phase shares were stamped as metadata;
play order was purely EVPM (the code comment admitted "phases are metadata only and
never change ordering").

Now: `annotateConnectedSession` stamps each beat's natural phase (`naturalPhase`) and
`applyPhaseBudgets` enforces the blueprint's per-phase minutes: a phase's first beat
always stays (the loop stays represented), following beats are kept only while they
fit the phase's budget; the cut is a stable filter preserving EVPM and curriculum
sector order (coherence beats re-sorting across sectors). Unphased beats and zero
budgets keep the queue untouched.

Tests: `PhaseBudgetOrderingTest` (4) — over-budget cut, order stability, loop
completeness, unphased/zero-budget pass-through.

## Check results (this turn)

- `./gradlew :app:testDebugUnitTest :app:lint` → `BUILD SUCCESSFUL`,
  `tests=759 failures=0 errors=0 skipped=74`, failing: none, lint-exit=0.
- One old assertion changed: `ExampleRobolectricTest` asserted
  `state.calibrated == true` on a fresh profile — the exact unconditional-true
  behavior this build removes. It now asserts `assertFalse(state.calibrated)`.
