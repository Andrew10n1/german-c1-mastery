# Runtime performance measurement

> **Last status (27 Nov 2026):** the caveats below still hold — emulator numbers are not device
> baselines, and `:macrobenchmark:assembleBenchmark` still fails at R8 so no Macrobenchmark run
> has happened. Measured since: the signed R8 release APK is 12.8 MB; the main-thread
> `runBlocking` removals and StrictMode-in-debug from the reliability pass (`8be3e7c`) are the
> latest responsiveness-relevant changes, not yet re-measured.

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
