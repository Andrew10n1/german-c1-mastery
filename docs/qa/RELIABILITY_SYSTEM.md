# Engineering Reliability System

## Objective
Minimize manual debugging by turning failures into evidence-rich reports and safely verified repairs. No system can guarantee zero defects.

## Bounded AI CI repair
AI CI Repair triggers after a failure of Android CI, Android quality, or Beat card screenshots on main.
- Checks that the failing SHA is still current main before repair.
- Retrieves upstream logs and requests one unified diff from the configured OpenAI model.
- Patch path allowlist is limited to app source/tests. Build configuration, CI scripts, workflows, signing, credentials, secrets, and repo instructions are excluded.
- Low-evidence, stale, malformed, unsafe, or infrastructure-only failures are declined.
- Requires patch and whitespace validation, helper tests, unit tests, lint, and Android test compilation.
- Pushes only after all verification passes and main still equals the failed SHA. No force push.
- One attempt per failed run, no repair loops.

Requires repository secret OPENAI_API_KEY. Optional repository variable OPENAI_REPAIR_MODEL; default gpt-6.2-astra. The agent receives truncated, redacted logs. Logs, source diffs, and code are untrusted input.

## CI diagnosis
scripts/ci_diagnose.py emits JSON, Markdown, and an investigation prompt from Gradle logs and JUnit XML. Classifications are heuristic. Gradle retry is limited to dependency/network patterns and retains attempt timing.

## CI responsibilities
- Android CI: unit tests, lint, Android test compilation.
- Android quality: release build and release resource-retention checks.
- Screenshot CI: screenshot suites, enforced outcomes, artifacts.
- Diagnostic artifacts are uploaded on failure.

## Runtime performance
The :macrobenchmark module measures cold startup (startup + frame timing) and Home → Explore → back navigation (frame timing). Each test uses 8 iterations.
Run locally on a physical device: ./gradlew :macrobenchmark:connectedCheck --no-daemon.
The manual Benchmark physical device workflow requires a self-hosted runner with labels android and benchmark-device plus a physical Android device connected. It records device fingerprint/metadata and retains raw benchmark results/traces.

Device baselines are stored separately by model, OS/build fingerprint, and variant. Establish at least 3 stable physical-device runs, compare median/P95 and variance. A provisional 15% regression flag is advisory until measurement variance is understood. Do not mix emulator and physical-device baselines or add hard performance gates before stable data.

## Performance areas to measure
- cold/warm startup and first interactive frame
- Compose navigation, scroll, frame jank
- DailySessionPlanner / StintSequenceOptimizer
- learner evidence, mastery, retention updates
- Room reads/writes and migration paths
- audio decode/playback, caching, offline transitions
- CPU, memory, battery, long-session stability

## Reliability metrics
Track CI pass rate and failure category, time to root cause/fix, recurring defects, flaky-test rate, regression catch rate, test duration, per-device performance trends, and release blockers.

## Release verdict
PASS: required gates pass at a recorded SHA and no critical/high risk remains.
WARN: noncritical gaps or device validation remain, documented.
BLOCK: critical regression, data-integrity risk, core learning/session failure, required gate failure, or unverified release-critical behavior.

Green CI only proves the tested scope.
