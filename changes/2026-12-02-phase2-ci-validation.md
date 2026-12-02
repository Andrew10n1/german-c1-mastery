# Phase 2 CI validation update

Date: 2 December 2026

## Current-head run

GitHub Actions run [#46893181193](https://github.com/Andrew10n1/german-c1-mastery/actions/runs/46893181193) validated commit `f02f07e1fbde8d9a72bd265f63422b9b67036551`.

| Gate | Result |
|---|---|
| Script checks | Passed |
| Macrobenchmark R8 gate | Passed |
| Android lint | Skipped |
| Unit-test shard 1 | Failed: 1 test |
| Unit-test shard 2 | Failed: 4 tests |
| Unit-test shard 3 | Failed: 5 tests |

## Reported test failures

- Shard 1: `TouchTargetAuditTest` (1 failure; 425 tests, 19 skipped).
- Shard 2: `ReadingFlowInteractionTest` (3 failures: `closeReader_returnsToLibrary`, `marginale_wrongAnswer_showsExplanation_notCounted`, `marginale_headerCountsCorrectAnswers`) and `WorkerDVisualPassTest.readingLibraryRendersAtWideWidth` (1 failure; 492 tests, 15 skipped).
- Shard 3: `ReusableLessonRolesTest` (2 failures: `allSevenNamedLessonRolesRenderAndRespond`, `unitVisualAndSummaryTogglesRenderSentenceBuilderAndSentenceTransformation`), `StoryBranchSceneInteractionTest.branchSceneRendersQuickRepliesAndShowsReactionAndQuality` (1 failure), and `VisualSessionBeatTest` (2 failures: `unstampedReadingBeatWithPassage_rendersKonnektorenMapInPassageBranch`, `grammarDiagramBeatWithPassage_rendersKonnektorenMapInPassageBranch`; 501 tests, 32 skipped).

The run completed with test failures rather than a compiler out-of-memory error. The R8 and script gates passed. Lint did not run.

## Merge readiness

PR #17 is not merge-ready. Do not treat the passing script/R8 gates as a green Android validation. Reproduce each failure on the exact commit, establish root cause, make the smallest justified correction, and rerun the affected tests plus the full required CI gates. Do not delete, skip, weaken, or suppress tests to obtain a green result.

This report records observed CI output only. It does not claim that the failures are caused by the Phase 2 cleanup.
