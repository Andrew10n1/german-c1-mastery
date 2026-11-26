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
Work on a dedicated task branch where appropriate. Never push directly to main unless explicitly authorized. Never commit unrelated or other agents' work. Before committing, inspect the complete diff and ensure only intended files are staged. Never push automatically unless explicitly authorized.

## Tests and Quality
Review existing tests before adding coverage. Run the smallest relevant tests, then broader tests/build/lint when feasible. Report only commands actually run and their actual results. Do not disable tests, weaken assertions, suppress errors, or bypass quality gates to make CI green. Distinguish existing failures from regressions and record the commit SHA and environment.

## Shared Architecture: High-Risk Areas
Use extra care with learner diagnostics/calibration, Bayesian learner model, learner evidence, SRS/retention, DailySessionPlanner, StintSequenceOptimizer, EVPM/ranking, session phase composition, AI evaluation, ContentGate, content discovery/provenance/grounding, content lifecycle/versioning, persistence/database migrations, navigation, shared UI, and themes. Understand downstream dependencies before changing contracts, data models, persistence, scoring, or planner behavior. Add regression tests for behavior changes in these areas.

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
7. Do not auto-commit or push repair changes. Report verification and leave the user in control of integration.
8. When performance is involved, establish a repeatable baseline and compare on the same device/environment. Do not claim improvement without measurements.
