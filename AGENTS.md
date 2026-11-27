# Mandatory Repository Instructions

## Read This First
Before doing any work on this repository, read this file completely. These rules apply to every task, every agent, and every session, including after context resets. If you cannot read this file, do not modify the repository. Never claim to have read it unless you actually did.

## Shared Repository
This project is actively developed with multiple AI assistants, agents, IDE tools, and automation. You are one contributor, not the only contributor. Treat the working tree, branches, and files as shared.

## Before Work
1. Inspect the current branch, HEAD commit, working-tree status, and recent history.
2. Re-read the relevant files and search for existing functionality before adding or replacing it.
3. Identify task scope and affected files.
4. Check whether relevant files changed since your previous inspection.
5. Do not rely on stale context, cached code, or assumptions about the repository state.

## Protect Contributions
Never overwrite, discard, revert, or silently alter work you did not create. Never reset the working tree, clean files, force-push, rewrite history, delete branches, or use destructive Git commands without explicit authorization. Do not use commands such as `git reset --hard`, `git clean -fd`, `git checkout -- .`, `git restore .`, or `git push --force`. Do not automatically resolve conflicts by choosing your version.

If a file changes while you are working, re-read it and incorporate the current version. If ownership or conflict is unclear, stop, preserve both contributions, and report the conflict instead of guessing.

## Scope Lock
Modify only files directly needed for the task and relevant tests. Keep changes minimal, isolated, and compatible with existing patterns. Do not turn a small fix into architecture redesign, broad refactoring, dependency replacement, repository-wide formatting, renaming, or unrelated cleanup. Search for existing implementations before creating new ones.

## Branch and Git Safety
Work on a dedicated task branch for each task/session. Never push directly to main or merge automatically. At the end of every session, commit and push that session's intended work to its task branch so it is not left only on one machine; the user retains control of merging/integration. Never commit unrelated or other agents' work. Before committing, inspect the complete diff and ensure only intended files are staged. If a push is blocked, report the exact branch and whether the commit exists locally; do not claim it is backed up remotely.

## Tests and Quality
Review existing tests before adding coverage. Run the smallest relevant tests, then broader tests/build/lint when feasible. After source edits, distrust cached Gradle results: use `--rerun-tasks` for the relevant task, or verify that the relevant test-result XML was written after the source edit. A result is fresh only for the exact source state/commit it tested; record the commit SHA, command, environment, and result. Report only commands actually run and their actual results. Do not disable tests, weaken assertions, suppress errors, or bypass quality gates to make CI green. Distinguish existing failures from regressions.

Automated checks must run before changes are treated as ready, and required checks should block merge to the stable branch. Verify repository settings before claiming branch protection is enabled. If CI is blocked or its free allowance is exhausted, do not spend money or assume GitHub Student Developer Pack includes unlimited Actions. Reduce duplicate runs, use available local checks where possible, and mark anything that could not run as blocked/unverified; do not call it passed.

## Shared Architecture: High-Risk Areas
Use extra care with learner diagnostics/calibration, Bayesian learner model, learner evidence, SRS/retention, DailySessionPlanner, StintSequenceOptimizer, EVPM/ranking, session phase composition, AI evaluation, ContentGate, content discovery/provenance/grounding, content lifecycle/versioning, persistence/database migrations, navigation, shared UI, and themes. Understand downstream dependencies before changing contracts, data models, persistence, scoring, or planner behavior. Add regression tests for behavior changes in these areas.

Engine-wide invariants belong in one authoritative boundary function, not duplicated across individual feature paths. New and existing paths must pass through that boundary, and regression tests must show that alternate paths cannot bypass the invariant. Verify the current implementation and tests before naming or moving the boundary. As inspected on 2026-11-27, `StintSequenceOptimizer.buildOptimalStint` is the session-composition boundary, and its post-sequencing coach-skill guarantee is implemented there; re-check this before changing the architecture.

## Data Safety
Do not delete learner data or reset databases to simplify work. Do not remove or casually rewrite migrations. Database changes must preserve existing installations, migration paths, and user progress; document recovery implications.

## AI Output Is Untrusted Until Verified
Check generated code for fabricated APIs, incorrect assumptions, duplicate functionality, lifecycle issues, coroutine/threading misuse, leaks, races, state inconsistencies, invalid adaptive logic, incorrect German, accessibility defects, and regressions. Verify claims against code and tests.

## Conflict Protocol
If you encounter concurrent edits, incomplete implementations, conflicting changes, unexplained failures, or unclear ownership: stop editing the affected area, preserve all work, identify the files and conflict, and report a safe resolution proposal. Do not clean up or revert it automatically.

## Completion Report
Report: task/scope; exact files changed; implementation summary; tests actually run and outcomes; risks/limitations; and current Git state (uncommitted/committed/pushed). Be explicit about what you could not validate.

## Principle
**Preserve first. Inspect second. Modify third. Validate fourth.** Repository integrity and contributors' work take priority over speed.

## Failure Repair Protocol
When a build, test, lint, screenshot, performance check, or runtime validation fails:
1. Read the generated CI diagnostic report when present (build/ci-diagnostics/diagnostics.md, diagnostics.json, and ai-investigation-prompt.md) and inspect the full logs. Classifiers are hints, never root-cause proof.
2. Identify the earliest causal error and reproduce on the exact commit. Separate code/test defects from runner, SDK, dependency, network, and environment failures.
3. For a confirmed code defect, make the smallest fix and add a regression test that would fail before the fix.
4. Run the failing test/task first, then the directly affected suite, then broader gates as feasible. Inspect the complete diff for collateral changes.
5. Never delete, skip, weaken, quarantine, or suppress a test simply to make CI green. Never hardcode expected outputs to satisfy tests. Flaky tests require an evidence-based fix for nondeterminism.
6. Limit repair loops to three attempts per failure. After that, stop and report evidence, attempted changes, and the unresolved blocker.
7. Do not auto-commit or push during a repair loop. At session closeout, follow Branch and Git Safety: commit and push the intended repair to its task branch, without merging it into `main`.
8. When performance is involved, establish a repeatable baseline and compare on the same device/environment. Do not claim improvement without measurements.


## Session Closeout — 2026-11-27 (Instinct)
- Keep changes isolated by task branch when multiple tools or sessions work in parallel. Re-read the latest file and Git state before editing; never overwrite concurrent work.
- Commit and push each session's intended changes to its task branch. Do not push directly to or auto-merge into `main`; report any unpushed work as incomplete.
- Treat Gradle outputs as stale unless tasks were rerun with `--rerun-tasks` or the relevant result XML is newer than the source edit. Tie every verification claim to the exact tested commit.
- Put engine-wide rules behind the shared boundary function and test that all paths inherit them. The currently inspected session-composition boundary is `StintSequenceOptimizer.buildOptimalStint`; verify before relying on that name in future work.
- Keep CI and checks free-only. Do not infer unlimited Actions from a GitHub Student Developer Pack. If the free allowance blocks CI, minimize duplicate runs, use available local checks, and mark unavailable verification as blocked, not passed. Do not add billing or account-setting changes without explicit approval.
- For content, automated checks can catch malformed structure, missing answers, and broken references; German accuracy needs separate editorial review. Loading successfully is not an editorial sign-off.
