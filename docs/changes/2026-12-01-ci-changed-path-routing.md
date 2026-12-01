# CI changed-path routing — 1 Dec 2026

## Request and role

The owner asked to shorten later full builds after a workflow-only edit selected the all-module Android test and compile tasks. Role: CI and release engineering.

## Acceptance criteria

- Editing `.github/workflows/ci.yml` alone does not force the all-module Gradle gate.
- Gradle/build-logic, the Gradle retry wrapper, tools, macrobenchmark, and missing-diff cases continue to select the full gate.
- Changes to application/UI modules continue to use their existing targeted task mapping.

## Changes

- Updated the full-gate path selector to distinguish workflow files from actual build logic and tooling.
- Added regression tests for workflow-only, build-logic, script/tooling, and benchmark paths; wired them into the CI script-check job.

## Verification

- `python scripts/test_ci_changed_module_routing.py` — passed (5 tests).
- `python scripts/repo_consistency_check.py` — passed with 10 pre-existing warnings.
- Workflow YAML parse — passed.
- `python scripts/docs_link_check.py` — passed (135 relative links checked).
- A remote `main` workflow run for this commit is still required; none has been dispatched yet.
