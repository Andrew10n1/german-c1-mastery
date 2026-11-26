# Engineering Reliability System

## Objective
Reduce Andrew's time spent debugging by making failures reproducible, classified, evidence-rich, and safe to repair. This system improves defect detection and recovery; it does not promise zero defects or autonomous code repair without an authorized coding agent.

## Automated CI diagnosis
The script scripts/ci_diagnose.py consumes the preserved Gradle log and JUnit XML results. It writes:
- diagnostics.json: machine-readable commit, workflow, classifications, test totals, failures, and evidence lines.
- diagnostics.md: human-readable failure summary.
- ai-investigation-prompt.md: bounded instructions for an AI coding agent to investigate the artifact and full logs.

Pattern classifications are deliberately heuristic. The first matching log evidence is not automatically the root cause. Inspect complete logs and reproduce before changing source code. The Gradle wrapper records each attempt's elapsed time and exit code, and the diagnostic report extracts these timings for build-performance visibility.

## CI responsibilities
- Android CI: unit tests, lint, Android test compilation gate.
- Android quality: release APK assembly and release resource-retention check. Unit tests/lint are not repeated here, avoiding redundant Gradle work.
- Beat card screenshots: pilot and legacy screenshot suites run independently; both outcomes are enforced and artifacts are uploaded even when a leg fails.
- All workflows preserve diagnostic logs and upload diagnostic artifacts after failure.

## Repair protocol
1. Read AGENTS.md and the diagnostics artifact.
2. Inspect the complete logs and identify the earliest causal failure.
3. Reproduce against the failing commit.
4. Categorize as source defect, test defect, flaky/nondeterministic test, Android SDK/configuration, dependency/network, runner/infrastructure, or resource exhaustion.
5. For confirmed source defects, make a minimal fix and add a regression test that fails before the fix.
6. Run the original failing test/task, directly affected tests, and broader gates when feasible.
7. Inspect the full diff for collateral changes and data/architecture risk.
8. Stop after three failed repair attempts. Report the evidence, attempts, and unresolved blocker.
9. Never weaken/delete/skip tests, suppress errors, or hardcode expected outputs to force green.
10. No repair agent auto-commits or pushes. A human remains in control of integration.

## AI repair boundary
The repository now generates an investigation prompt and evidence bundle automatically. It does not itself execute an AI model or autonomously rewrite the repository. Fully automatic repair requires a separately authorized agent integration with repository access, constrained permissions, and an approval gate. Do not add a long-lived personal access token or unrestricted write credential to ordinary CI.

## Performance and regression strategy
Measure rather than guess. Performance tests and comparisons must record:
- commit SHA and build variant
- device/emulator model, API level, CPU/GPU and environment
- scenario and warm/cold state
- repetitions and distribution (median and P95 where enough samples)
- baseline and candidate measurements
- regression threshold and evidence

Priority paths:
1. cold/warm startup and first interactive frame
2. DailySessionPlanner and StintSequenceOptimizer generation
3. learner evidence, mastery and retention updates
4. Room queries, writes and migration paths
5. Compose navigation, recomposition, scrolling and frame jank
6. audio/content fetch, cache behavior, offline transitions
7. memory, CPU, battery and long-session stability

Use docs/qa/performance-measurement.md as the existing measurement record. Do not treat a single emulator measurement as a universal device budget. Establish device-specific baselines before enforcing hard thresholds.

## Reliability metrics
Track over time:
- CI pass rate by workflow and failure category
- time to identify root cause and time to verified fix
- recurring defects by component
- flaky-test rate
- regressions caught before integration
- test suite duration and duplicated execution
- performance trend by device and scenario
- release-blocking unresolved defects

## Release decision
PASS: all required gates pass on a recorded commit and no unresolved critical/high risks remain.
WARN: noncritical gaps or device validation remain, clearly documented.
BLOCK: critical regression, data-integrity risk, core learning/session failure, required gate failure, or unverified release-critical behavior.

This is a continuously improving system. A green CI run is evidence for the tested scope only, not proof that the entire app is defect-free.
