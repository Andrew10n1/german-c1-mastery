# Lessons: device-smoke test cycle, 2026-11-23


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **"Latest verification remains … 159 classes, 929 tests, 0 failures (27 Nov 2026 evening)"
  is frozen at 27 Nov.** There is no full-suite run on `3ce0aa4` or later, and the unit-test
  suite does **not** compile at HEAD `373cb4f5` (lane F fixed 269/270 sites at `a7ac5317`;
  1 error remains, `col_ges_095`). No device-instrumented run has happened since 23 Nov.
  The lessons themselves are still accurate as lessons.

> **Last status (27 Nov 2026):** historical lessons record — still accurate as lessons; the
> device-instrumented route it discusses has not been re-run since (no device attached to this
> workspace). Latest verification remains unit/Robolectric suites: 159 classes, 929 tests,
> 0 failures (27 Nov 2026 evening).

Adding the first on-screen instrumented UI test (`WeaknessReviewUiRouteTest`)
to the emulator smoke workflow took several runs to pass. Most failures were
test- and workflow-authoring defects, not app defects. Recorded here so the
same mistakes don't repeat.

## 1. Verify instrumented tests compile before running the emulator

- Incident: two smoke runs failed at `compileDebugAndroidTestKotlin`
  (a missing import, then a test-API call that does not exist in this
  project's compose-ui-test version). Each failure surfaced only after the
  full emulator job.
- Safeguard (implemented): the CI workflow now runs
  `compileDebugAndroidTestKotlin`, so authoring errors fail the fast
  workflow in minutes. Emulator smoke is dispatched only after that gate is
  green.
- Standing rule: check test-API names against the resolved dependency
  version, not memory. Concretely: resolve the version from
  `./gradlew :app:dependencies --configuration debugAndroidTestCompileClasspath`,
  then confirm the API signature in that exact artifact (its sources or
  class files) before using it in a test.

## 2. Seed instrumented tests hermetically

- Incident: the UI test seeded a PENDING adaptive review task, but the
  app's own remediation collector had already created an earlier-due task
  during the pre-test app walk. The controller surfaces the earliest-due
  task, so the seeded objective never appeared. Two runs failed on this.
- Safeguard (implemented): the test clears `adaptive_learning_tasks` and
  `adaptive_task_prompts` before seeding, and seeds values that pass the
  app's own validation (valid `C1Pillar` id, valid
  `AdaptiveInterventionType` name, `REMEDIATE` stage), matching what
  `DiagnosticController` itself writes.

## 3. Semantics-tree existence is not on-screen visibility

- Incident: once the seed was fixed, the objective node existed in the
  semantics tree, but `assertIsDisplayed()` failed because the card sits
  below the fold on the emulator viewport.
- Safeguard (implemented): scroll to the node (`performScrollTo()`) before
  asserting visibility; assert existence only when existence is the claim.

## 4. A green workflow badge must mean the checks passed

- Incident: a workflow edit captured the gradle exit code across multiple
  script lines, but the emulator runner executes each script line in its
  own shell, so the variable was lost and the step exited 0. One run showed
  green while a test had actually failed.
- Safeguard (implemented): exit-code capture and the exit call now happen
  on a single script line.
- Verification (pending): a scratch branch with a deliberately failing
  assertion will be dispatched to prove the repaired step goes red.
- Standing rule: read the job log for any verdict that matters; the badge
  alone is not evidence.

## 5. Report checkpoints when promised, red or green

- Incident: a promised checkpoint report went out only after a prompt.
- Safeguard: checkpoint wakes send their result report before holding,
  whatever the outcome.

Status: safeguards 1-3 implemented; verification of the full set lands with
the next smoke cycle and the controlled red run from item 4.
