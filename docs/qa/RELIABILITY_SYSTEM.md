# Engineering Reliability System

> **Last status (27 Nov 2026):** the pipeline below is live: the Diagnose export the user can
> trigger in-app now includes the crash report text plus a `session_screen_shown` checkpoint
> (`9659fd4`) — it was exactly this export that localized the v1.2.4 session-start crash, which
> is fixed in `d8aa421` and shipped in release v1.2.5. Main-thread `runBlocking` sites are gone
> and StrictMode runs in debug (`8be3e7c`).

## Objective
Minimize manual debugging by turning failures into evidence-rich reports and safely verified repairs. No system can guarantee zero defects.

## Bounded AI CI repair
AI CI Repair triggers after a failure of Android CI, Android quality, or Beat card screenshots on main. Android quality and screenshots now run only for release candidates (see CI responsibilities), so in practice repair mostly reacts to Android CI.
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
- Android CI (everyday gate): unit tests, lint, Android test compilation. Runs on pull requests to main and pushes to main; skipped only for markdown-only changes (`**/*.md`; `docs/qa/*.json` and other data files that unit tests read still trigger it). If branch protection ever requires this check, a skipped workflow leaves the required check pending, so add an always-running lightweight gate job first; superseded runs on the same ref are cancelled.
- Android quality (release-candidate gate): release build and release resource-retention checks. Runs on `release/**` branches, `v*` tags, or manually.
- Screenshot CI (release-candidate gate): screenshot suites, enforced outcomes, artifacts. Same triggers as Android quality.
- Diagnostic artifacts are uploaded on failure.

## Free-allowance policy (added 2026-11-27, Instinct)
GitHub Actions minutes for this private repo are a limited free allowance; the project does not spend money on CI. Do not infer unlimited minutes from a Student Developer Pack.
- Everyday changes get one run of Android CI, not three heavy workflows.
- Push work to a task branch and open a pull request: one PR run, cancelled and replaced when new commits arrive. Avoid pushing the same commit to several triggers.
- Before tagging or cutting a `release/**` branch, run Android quality and Screenshot CI on that exact commit (push to `release/**` or run them manually). A release candidate with those gates skipped, blocked, or run on a different commit is unverified, not passed.
- If the allowance is exhausted, runs fail before executing. Report that as blocked/unverified, run what can be run locally, and do not call it passed. Do not change billing or spending settings without explicit approval.
- The manual workflows (device smoke, benchmark device, dev APK) stay manual.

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
