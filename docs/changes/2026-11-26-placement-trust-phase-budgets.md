# 2026-11-26 — Placement quiz, content trust gating, phase budgets applied

Change log for the German C1 engine. The first placement/content-gate implementation had a local test result recorded below. The subsequent PR #3 changes are separate and remain unverified by CI because GitHub did not assign runners.

## 1. Placement quiz (was the top gap)

Before: `diagnosticCalibrated` was set `true` unconditionally on first controller
config (`DiagnosticController.ensureInitialized`), so every learner started from the
same fixed priors and the adaptive composer adapted from a guess.

Now:
- `PlacementEngine.kt` — pure, deterministic scoring: per-pillar starting mastery and
  confidence sigma from answered items, Day-1 prior kept for unanswered pillars,
  clamped to a B1 floor / C1 ceiling, calibrated only when every grammar pillar has at least two answered items, target
  difficulty tier via the same `PsychometricMathEngine.selectDifficultyTier` the
  practice engine uses.
- `c1_placement_bank.json` — 15 hand-authored items (2–3 per pillar, tiers 2–4) with
  provenance header; loaded by `PlacementBankLoader.kt`.
- `DiagnosticController.applyPlacementResult` — persists placed mastery per pillar and
  sets `diagnosticCalibrated` from the measurement; `isPlacementPending()` exposes the
  gate. First-run config now writes `diagnosticCalibrated=false`.
- `PlacementScreen.kt` + `ROUTE_PLACEMENT` + hub gate: on first run the hub shows the
  placement; after "Lernen beginnen" the normal app starts when all six grammar pillars
  meet their minimum response coverage. This does not claim full-skill CEFR calibration.

Tests: `PlacementEngineTest` (6) — strong vs weak separation, prior retention, floor/
ceiling clamps, per-pillar coverage threshold, tier-selector consistency, determinism.

Now:
- The result is explicitly labeled a **German C1 grammar profile**, not a general CEFR placement.
- Calibration requires at least two answers in **each** of the six grammar pillars. A large number of answers concentrated in one area cannot unlock calibrated planning.
- The profile score is labeled as a grammar estimate; it does not claim to measure listening, reading, speaking or writing.

The current bank contains 15 items (2–3 per pillar). Its six-domain coverage satisfies the new minimum when all bank questions are completed.

Tests: `PlacementEngineTest` covers concentrated-answer rejection, incomplete pillar coverage and complete 2-item coverage for all six pillars.

## 2. Content trust gating (was missing on the selection path)

Before: `ContentGate` guarded AI-generated quizzes only; the session composer's
reading/listening pools had no provenance filter.

Now: `ContentTrustGate.gate` runs inside `StintSequenceOptimizer.buildOptimalStint` BEFORE pool
selection, fails closed: a passage needs a named non-URL source, real text, tasks and
a B2/C1 level; a listening mission needs `authenticityVerified`, a named source, a
direct audio URL on one of the seven vetted publisher hosts, a transcript and a valid
segment. Untrusted items are dropped (and reported), never silently trusted.

Tests: `ContentTrustGateTest` (4) — pass-through, foreign-host/unverified/no-transcript
drops, URL-source/missing-tasks/wrong-CEFR drops.

## 3. Phase budgets applied (was metadata only)

Before: `DailySessionPlanner`'s immersive phase shares were stamped as metadata;
play order was purely EVPM (the code comment admitted "phases are metadata only and
never change ordering").

Original implementation: phases were stamped as metadata and budgets were per-phase
only. 26 Nov implementation update: the playable queue is now grouped in
`SessionPhase.LOOP` order, preserving EVPM/cognitive priority inside each phase.
Per-phase allocations are enforced and the exact total session cap is hard: a first
beat may exceed its phase allocation only when it still fits the whole-session
remainder. Zero-budget phases are skipped. The planner scales shares to the exact
requested minutes, not only the nearest duration preset.

Tests updated to cover phase-loop order, within-phase priority, 10/20-minute boundary
behavior, retrieval allocation, exact-minute scaling, strict whole-session cap and
unphased fallback. The new tests await CI runner execution.

## Follow-up implementation (26 Nov 2026, PR #3)

- `DailySessionPlanner.PlannerInput.targetMinutes` carries the exact requested duration, including values between presets.
- `phaseBudgets` scales deterministic phase allocations to that exact target.
- `StintSequenceOptimizer` now emits the playable queue in the session's pedagogical phase order, preserves priority within a phase, and drops beats that would exceed the total cap. Sector numbers are reassigned after sequencing.
- `PhaseBudgetOrderingTest` and `DailySessionPlannerTest` were extended for the new behavior.
- CI for the current branch is blocked before any workflow step: jobs complete in ~3 seconds with no runner assigned and no steps. No new test/build result is claimed.

## Historical check results for the initial implementation

The result below belongs to the earlier initial placement/content-gate/phase-budget implementation and is not verification of the subsequent PR #3 edits.

- `./gradlew :app:testDebugUnitTest :app:lint` → `BUILD SUCCESSFUL`,
  `tests=759 failures=0 errors=0 skipped=74`, failing: none, lint-exit=0.
- One old assertion changed: `ExampleRobolectricTest` asserted
  `state.calibrated == true` on a fresh profile — the exact unconditional-true
  behavior this build removes. It now asserts `assertFalse(state.calibrated)`.

## 5. Follow-up engine, tutor and evidence corrections (26 Nov 2026)

- Corrected the activity semantics: `NATIVE_MEDIA_IMMERSION` is a LISTEN activity, not DISCOVER. Explicitly preassigned phase values are retained rather than overwritten by the generic type map.
- The generic `DailyBeatType` mapping has no dedicated DISCOVER type, and the old test incorrectly inferred seven-stage reachability by calling media listening discovery. The article track does, however, contain a genuine pre-reading spoken-prediction task. Its five actual stages are now assigned explicit phases (DISCOVER, INPUT, LISTEN, PRODUCE, REFINE) instead of being misclassified by reusable activity type. The article track still lacks separate LANGUAGE and RETAIN stages, and other session paths do not guarantee this five-stage path; the global seven-stage composer remains incomplete.
- Fixed the optimizer's former 45-minute ceiling. `resolveGoalMinutes` now honours the UI's 15/25/35/45/60 choices, with coach adjustments clamped to 5–60 minutes. Phase allocations still sum to the exact target, but the playable queue may be shorter where eligible content is absent; observed elapsed time is not yet reconciled.
- Coach debriefs now aggregate evidence by skill and require at least two observations in the current evidence set or an explicit cross-session recurring flag before issuing a persistent weakness/mastery plan. A single result is reported as today's observation, not a stable proficiency judgment.
- Writing evaluation now requires the five production dimensions, including naturalness, and uses rubric version `c1-assessment-rubric-v2`. The Socratic tutor prompt separates errors from valid alternatives and limits claims to the submitted sample.
- Tests were added/updated for the duration ceiling, generic phase mapping, explicit article-track phase assignments, debrief evidence thresholds and writing/speaking rubric dimensions. They have **not** been executed on current HEAD: GitHub Actions jobs still fail before runner assignment (zero steps), and no local Gradle runner is available in this workflow.

- The article-track engine now assigns its existing prediction, reading, listening, production and refinement beats to explicit instructional phases. Its regression test asserts DISCOVER → INPUT → LISTEN → PRODUCE → REFINE; this is a five-stage track, not the global seven-stage loop.
- The post-session controller now passes per-task observations separately to the debrief engine. Weakness/mastery actions require repeated in-session or explicitly recurring evidence. The spontaneous-speaking evaluator uses the shared five-dimension speaking contract and stores the five-dimension average rather than naturalness as a proxy.
- Corpus repairs and the structural-only 46-unit sweep are recorded in `docs/content/german-c1-corpus-integrity-sweep-2026-11-26.md`. The content audit register remains 46 pending units; the 110 AI evaluator cases remain unreviewed.

## 6. Remaining work that this pass does not claim to complete

- Complete the global seven-stage composer so every eligible session has one shared source/topic, genuine Discover and Input, a distinct Language activity, listening where the source supports it, learner production, evaluated refinement, and delayed Retain retrieval. The article track currently provides five explicit stages; the missing Language/Retain stages and consistent coverage across other session paths remain open.
- Reconcile target duration with actual playable content and measured elapsed time. Current estimates remain heuristics; no timer/device study proves exact duration.
- Complete editorial review of all 46 German C1 units across linguistic accuracy, idiomatic naturalness, difficulty, redundancy, source integrity, answer validity and pedagogical value. The audit register still marks the units/dimensions unverified.
- Independently review the 110 AI-evaluation cases and benchmark model output against human ratings. Prompt/rubric changes and JSON-quoting of untrusted learner/scenario strings alone do not validate evaluator accuracy.
- Upgrade and inspect every visual lesson for concept-teaching value, perform the full dark-mode UI audit, test adaptivity across long-term learner histories, and complete physical-device, performance, accessibility, persistence and recovery testing.
- Resolve the GitHub Actions runner-assignment failure and rerun unit, integration, lint, instrumentation and screenshot checks. Keep PR #3 in draft until required checks execute and pass.

