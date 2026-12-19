# Testing Strategy

> **Historical snapshot.** Archived on 19 December 2026 (Instinct). Commands, branches, approvals, counts and gate language below describe the dated handover; they are not current operating instructions. See [landing and verification](../quality/MAIN-LANDING.md).


> **Update (5 Dec 2026 (Berlin), Instinct):** historical notes below about CI being unavailable or a self-hosted runner are out of date; CI runs on GitHub-hosted runners and is green on `40e2a3b` (see [CURRENT-STATE-2026-12-05](../CURRENT-STATE-2026-12-05.md)). The 750-entry collocation bank was removed on 4 Dec 2026. Room database version is 26.


## Test the user-visible outcome
Prefer behavior tests that trace real flow: entry point → state/action → domain logic → callback/navigation → persistence or final outcome. A test that only instantiates a class, renders a screen, checks metadata, or verifies a mocked call may be useful but is not end-to-end proof.

> **Reconciliation (28 Nov 2026, updated for HEAD `f46564a6`):** the 27 Nov figures below are frozen at that
> commit (`291f323`: 159 classes, 929 tests, 0 failures, 79 skipped); on `main` @ `2f05ad5` the unit suite was uncompilable until the
> `ConnectivityMonitorTest` fix, and then ran 926 completed, 5 failed, 1 skipped. A separate 27 Nov snapshot in `RELEASE_NOTES.md` (eighth batch) records 170 suites, 1009 tests, 83 skipped, 0 failures. Current `main` is `f46564a6` (28 Nov 2026, `3ce0aa4` plus the 1.2.6 version bump and doc corrections, no code changes since `3ce0aa4`); no full-suite run on `3ce0aa4` or later is recorded yet. See [full project audit](../qa/full-project-audit-2026-11-28.md)
> for current verification status and known hanging UI tests.

> **Update (29 Nov 2026, HEAD `373cb4f5`, 130 commits since audit HEAD `3ce0aa4`):** the reconciliation above is frozen at 28 Nov (`main` @ `f46564a6`) and `main` has moved on — 12 commits since `e1b7023f` (finish-lane redesigns `9af42af7`/`dc6a3b9f`/`0e3227c1`/`887a70a0`/`74ddf89a`/`12639652`/`373cb4f5`, photos `eaca91c0`). Still no full-suite run on `3ce0aa4` or later; the unit-test suite does **not** compile at this HEAD (lane F fixed 269/270 unresolved-reference sites at `a7ac5317` and exactly 1 error remains, `VocabularySourcesTest.kt:48/53`, `col_ges_095`, whose fix is a `C1Pillar` taxonomy change needing owner approval + a JDK/compile check). The hanging-UI-test failure mode recorded here was fixed at `a0e234d3` (each test now asserts nothing until after its target event fires). Python suites were last re-run for real at `a7ac5317`: **73 pass + 2 infra errors**. CI is not running (minutes used up). Device verification remains pending.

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

## Determinism (2 Dec 2026, Instinct, owner directive)
- **Animations off in test builds:** BeatShotTestBase zeroes the animator/window/transition duration scales and freezes the Compose main clock (`mainClock.autoAdvance = false`); tests hand-step frames with `settle()` so infinite animations never block idle.
- **Controlled clock:** scrolls under the frozen clock use the instant `ScrollToIndex` action (`performScrollToIndex`), never animated scrolls (`performScrollToNode` on lazy containers), which never settle and OOMed a runner via ShadowTrace growth (run 46832756149).
- **Mocked/controlled network:** unit tests never require the open internet (TestDns, in-memory fakes); the Robolectric android-all jars are pre-fetched with retries so a Maven hiccup cannot masquerade as 13 failed test classes (run 46815397225). The one real-feed screenshot path is evidence-only: no assertions ride on the fetch.
- **Isolation:** the unit suite runs round-robin across 3 shards and screenshot tests across 3 class-list shards (`fail-fast: false`), so one flake fails only its own shard job, never the whole run; screenshot tests self-skip via `assumeTrue` outside the screenshots workflow instead of passing silently.

## CI
Critical checks should run automatically and block promotion/merge when configured. Verify actual repository settings before claiming protections exist. If CI or local testing is unavailable, report it as **Blocked/Unverified**, never passed.
