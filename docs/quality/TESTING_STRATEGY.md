# Testing Strategy

## Test the user-visible outcome
Prefer behavior tests that trace real flow: entry point → state/action → domain logic → callback/navigation → persistence or final outcome. A test that only instantiates a class, renders a screen, checks metadata, or verifies a mocked call may be useful but is not end-to-end proof.

> **Reconciliation (28 Nov 2026, updated for HEAD `f46564a6`):** the 27 Nov figures below are frozen at that
> commit (`291f323`: 159 classes, 929 tests, 0 failures, 79 skipped); on `main` @ `2f05ad5` the unit suite was uncompilable until the
> `ConnectivityMonitorTest` fix, and then ran 926 completed, 5 failed, 1 skipped. A separate 27 Nov snapshot in `RELEASE_NOTES.md` (eighth batch) records 170 suites, 1009 tests, 83 skipped, 0 failures. Current `main` is `f46564a6` (28 Nov 2026, `3ce0aa4` plus the 1.2.6 version bump and doc corrections, no code changes since `3ce0aa4`); no full-suite run on `3ce0aa4` or later is recorded yet. See [full project audit](../qa/full-project-audit-2026-11-28.md)
> for current verification status and known hanging UI tests.

> **Current state (27 Nov 2026, evening):** `:app:testDebugUnitTest --rerun-tasks` on `main` @
> `291f323` = 159 classes, 929 tests, 0 failures, 0 errors, 79 skipped. Screenshot-workflow tests
> are skipped by default and run with `BEAT_SCREENSHOTS=1` and the `RealContent*ShotTest` /
> `FocusStageVisualShotTest` filters; renders land in `app/build/screenshots/` (gitignored).
> Device tests and benchmarks are not runnable in this workspace — they stay unchecked.

## Test layers
1. **Unit:** deterministic domain logic, boundaries, scoring, answer validation, planning, state transitions.
2. **Integration:** connected components, repositories, state, persistence, and callback wiring.
3. **UI journey:** user actions through actual navigation and rendered feedback.
4. **Regression:** every confirmed defect gets a test that would fail before the fix.
5. **Content quality:** structural/grounding checks plus separate human editorial assessment for German accuracy, level, naturalness, and pedagogy.

## Critical learner journeys
Maintain automated coverage for journeys applicable to the app:
- Fresh install → access Heute without mandatory onboarding gate → start a session.
- Start session → receive meaningful activity content → interact/submit.
- Incorrect answer → specific correction/explanation.
- Correct answer → validation and progression.
- Activity completion/skip → correct next activity and session state.
- Session finish → outcomes (progress, XP/streak/etc.) recorded as intended.
- Interrupt/reopen → progress resumes or resets according to documented rules.
- Error/empty/unavailable content → recoverable user state, no silent dead end.

## Test integrity
- Assert outcomes and important state changes, not just screen existence or invocation.
- Include edge cases and alternate routes to the shared invariant boundary.
- Do not weaken, delete, skip, quarantine, or suppress a failing test to make CI green.
- Do not hardcode test-only outputs that bypass real behavior.
- Avoid screenshot-only gating for critical functional journeys.
- Use fresh test results for the exact source commit. Report commands and environment.

## CI
Critical checks should run automatically and block promotion/merge when configured. Verify actual repository settings before claiming protections exist. If CI or local testing is unavailable, report it as **Blocked/Unverified**, never passed.
