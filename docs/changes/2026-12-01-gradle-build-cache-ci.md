# Gradle build cache in CI — 1 Dec 2026 (Instinct)

Owner request (1 Dec, "Do 3 now"): enable the Gradle build cache in CI with free
options only.

## Starting state (verified in repo before the change)

- `gradle.properties` already sets `org.gradle.caching=true` (and
  `org.gradle.configuration-cache=true`), so the task-output build cache is on
  for every invocation that does not override it.
- Every CI workflow already uses `gradle/actions/setup-gradle@v4`, which
  persists `~/.gradle` (including `build-cache/`) in the free Actions cache
  between runs. Its effect was visible in run `46598191754`, where most tasks
  logged `FROM-CACHE`.
- Exception: `android-quality.yml` ran Gradle without `setup-gradle`, so its
  builds never saved or restored the Gradle home cache.

## What changed

- `.github/workflows/ci.yml`: the three `scripts/ci-gradle-retry.sh`
  invocations (unit tests + androidTest compile, lint, macrobenchmark R8 gate)
  now pass `--build-cache` explicitly, guarding the gate against an accidental
  `-P`/`-D` override of `org.gradle.caching`.
- `.github/workflows/android-quality.yml`: added
  `gradle/actions/setup-gradle@v4` (Gradle 9.3.1, same as the other workflows)
  so the release-assembly job also persists and restores the build cache.

Not changed: the `unit-tests` job's manual `app/build/kotlin` +
`app/build/classes` cache restore (owned by the parallel-gate rewrite) and the
`--no-configuration-cache` profiling run; the build cache is unaffected by
either.

## Verification

Uncompiled until a gate run finishes: this change is gated by the next `ci.yml`
dispatch on `main`, queued behind run `46612642731` (dispatching sooner would
cancel that run via the concurrency group).
