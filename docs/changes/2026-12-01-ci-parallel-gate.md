# CI gate split into parallel jobs — 1 Dec 2026

The everyday gate was one job that ran `testDebugUnitTest lintDebug
compileDebugAndroidTestKotlin` and then `:macrobenchmark:assembleBenchmark` in
sequence. Nothing could start until `:app:compileDebugKotlin` finished, and on run
`46598191754` that single task took 17m48s (`07:27:07` → `07:44:55`, then FAILED)
while every other task in the same log was already `FROM-CACHE`. Unit tests, lint
and the R8 gate therefore queued behind a compile they do not influence.

## What changed

- `.github/workflows/ci.yml`: the single `verify` job is now four parallel jobs —
  `scripts` (Python and shell checks, 15 min), `unit-tests` (`testDebugUnitTest`
  plus `compileDebugAndroidTestKotlin`, 60 min), `lint` (`lintDebug`, 45 min) and
  `benchmark` (`:macrobenchmark:assembleBenchmark`, 60 min). Each job carries its
  own `timeout-minutes`, so one stuck step can no longer consume a shared
  75-minute budget and hide the other results.
- `app/build.gradle.kts`: the shared `Test` configuration now reads
  `-PmaxTestForks` (default 1) into `maxParallelForks`, so CI can run the
  Robolectric suite in two test JVMs while desktops keep a single fork.
- `unit-tests` restores `app/build/kotlin` and `app/build/classes` from the
  Actions cache, so a second run on the same branch can compile incrementally
  instead of re-reading all 528 source files. Gradle validates every restored
  output against its input hashes, so a stale entry costs a rebuild.
- `unit-tests` runs with `--profile --no-configuration-cache` and uploads
  `build/reports/profile`, so the next tuning round uses per-task timings rather
  than estimates.
- Every Gradle job now runs on Temurin 21 instead of 17.
- `.github/workflows/compile-check.yml` is `workflow_dispatch` only: it used to
  also run `assembleDebug` on every push to `main`, building the same commit a
  second time. It stays available for hand-built debug APKs.

## Evidence

Timings in the previous section are read from the Actions log of run
`46598191754` (`gh run view --log`). Worker limits were read from
`gradle.properties:23` (`org.gradle.workers.max=1`) and the module list from
`settings.gradle.kts:27` (`:app`, `:macrobenchmark`).

## Not verified here

No CI run of the new workflow has completed. Gradle cannot compile the app in
this workspace (no Android SDK, 8 GB host), so the `maxParallelForks` line in
`app/build.gradle.kts` is not compiled locally; the first green `Android CI` run
is the arbiter, and the four jobs' own timings are what decide whether the split
actually shortened the critical path.
