# Runtime performance measurement

> **Dated reconciliation (29 Nov 2026 — benchmark variants unshrunk for device
> runs):** the note below records the 28 Nov gate fix. Subsequent physical-device
> attempts showed that R8 on the `com.android.test` instrumentation APK strips
> AndroidX Test / Kotlin runtime classes (`androidx.tracing.Trace`, `LazyKt`,
> `Intrinsics`), crashing the runner. To execute benchmarks at all, the tested
> `:app` **benchmark** build type and the macrobenchmark test APK are now
> unshrunk, and the obfuscation-consistency check was excluded for those runs.
> Release and `personal` remain R8-minified and buildable. No physical-device
> baseline was produced: battery was 7% and `NOT-SELF-INSTRUMENTING` was raised
> (a self-targeting manifest entry has been added but not yet re-run). Full
> commands and results: `docs/qa/device-build-verification-2026-11-29.md`.

> **Dated reconciliation (28 Nov 2026 — R8 gate fixed, verified locally):** the
> status notes below are historical snapshots and are superseded for the gate
> itself. Two distinct blockers had to be cleared in sequence:
> 1. `:app:compileDebugKotlin` / `:app:compileBenchmarkKotlin` failed on three
>    visual-learning source defects (missing `drawIntoCanvas` imports in
>    `ReadingStructure.kt` and `VocabularyMaps.kt`; `contentDescription`/`role`
>    parameters shadowing the `SemanticsPropertyReceiver` setters in
>    `SentenceBuilder.kt`). Fixed and pushed in `53160dd`.
> 2. With compilation green, `:macrobenchmark:assembleBenchmark` failed at
>    `:macrobenchmark:checkTestedAppObfuscationBenchmark`: the tested `:app`
>    benchmark build type is R8-minified but the instrumentation APK was not.
>    Enabling minification on the test APK then exposed 28 R8 missing classes.
>    AGP 9's `com.android.test` plugin **ignores `proguardFiles`** (its R8 config
>    contains only library `proguard.txt` files plus hard-coded keep-all rules),
>    so the generated `-dontwarn` rules cannot be applied. Fixed by declaring the
>    runtime-only classes as real dependencies in `macrobenchmark/build.gradle.kts`
>    and adding a documented `javax.lang.model.element.Modifier` build shim for
>    the one remaining JDK-only reference from errorprone annotations.
>    The benchmark class also had to move from `src/androidTest/java` (NO-SOURCE
>    in this AGP version — no benchmarks were being compiled at all) to
>    `src/main/java`, and its `MacrobenchmarkRule` import corrected to
>    `androidx.benchmark.macro.junit4`.
>
> Verified locally at HEAD after `53160dd`:
> `./gradlew -PskipWhisperClone :macrobenchmark:assembleBenchmark --no-daemon`
> → **BUILD SUCCESSFUL, exit 0** (test APK mapping file produced, both Kotlin and
> Java sources compiled); `./gradlew -PskipWhisperClone :app:assemblePersonal
> --no-daemon` → **BUILD SUCCESSFUL, exit 0**. No physical device is attached,
> so Macrobenchmark *measurements* and the three device baselines remain
> outstanding — the gate is fixed, the baselines are not collected.

> **Last status (27 Nov 2026):** the caveats below still hold — emulator numbers are not device
> baselines, and `:macrobenchmark:assembleBenchmark` still fails at R8 so no Macrobenchmark run
> has happened. Measured since: the signed R8 release APK is 12.8 MB; the main-thread
> `runBlocking` removals and StrictMode-in-debug from the reliability pass (`8be3e7c`) are the
> latest responsiveness-relevant changes, not yet re-measured.
>
> **R8 gate, exact failure (28 Nov 2026, from `docs/changes/2026-11-26-qa-roadmap-execution.md` §5):**
> `:macrobenchmark:minifyBenchmarkWithR8` fails; R8 reports missing classes
> (`androidx.arch.core.executor.ArchTaskExecutor`, `androidx.concurrent.futures.*`,
> `com.google.errorprone.annotations.*`, `javax.lang.model.element.Modifier`) referenced from
> `androidx.lifecycle`, `androidx.test.*` and `androidx.benchmark` code. Already probed and
> failed: `-dontwarn` rules (including via `app/proguard-rules.pro`) do not clear the error;
> adding the missing runtime artifacts resolves those classes but cascades to further missing
> annotations (the post-probe set was not recorded). No fix is proposed until a CI run captures
> the full R8 log: the exact failing task path, the first causal error, and whether
> `:app:assembleRelease` passes on the same SHA. Do not re-propose the bulk "add the artifacts"
> probe without recording the new missing set after each artifact.

Historical emulator measurements are not physical-device baselines.

## Macrobenchmark coverage
The :macrobenchmark module measures:
- coldStartup: StartupTimingMetric and FrameTimingMetric, 8 iterations
- homeToExploreAndBack: FrameTimingMetric, 8 iterations

Run locally on a physical device:
adb devices
python3 scripts/benchmark_device_metadata.py
./gradlew :macrobenchmark:connectedCheck --no-daemon
python3 scripts/benchmark_normalize.py

The manual GitHub Actions workflow Benchmark physical device requires a self-hosted runner with labels android and benchmark-device plus a connected physical Android device. It uploads raw results/traces, device.json, and normalized candidate.json. See docs/qa/benchmark-baselines/README.md for runner setup.

## Device-specific baselines
Collect at least 3 candidate.json files from separate stable physical-device runs on the same device/build fingerprint. Aggregate:
python3 scripts/benchmark_baseline.py --candidate run1.json --candidate run2.json --candidate run3.json --output device-baseline.json

Compare a candidate:
python3 scripts/benchmark_compare.py --baseline device-baseline.json --candidate benchmark-evidence/candidate.json --threshold 0.15

Comparison uses median and P95 timing metrics and rejects different device fingerprints. A 15% slowdown is advisory until baseline variance is understood. No physical-device baseline is committed yet.

## Historical emulator evidence (not comparable to physical baseline)
Measurement date: 23 Nov 2026. Emulator german-c1-api35 (API 35, x86_64, swiftshader_indirect GPU), debug build, R8 disabled.
- adb shell am start -W: TotalTime 3501 ms, WaitTime 3503 ms.
- Logcat Displayed +3s501ms.
- Startup includes Hilt initialization, MainViewModel startup, Room opening/first-run pillar seed, curriculum warm-up, and first controlState emission.
- AppStartupSkeleton already renders while controlState is null.

## Optimization hypotheses to test, not presumed fixes
1. Defer warmUpCurriculum asset parsing until after first frame if traces confirm it competes with startup.
2. First-run seeding is one-time and should be measured separately from subsequent launch.
3. Change the 120 ms debounce only if a trace demonstrates that it delays user-visible readiness.

Physical-device baseline and scrolling/jank measurements remain pending first benchmark run.
