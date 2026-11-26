# Runtime performance measurement

Historical emulator measurements are not physical-device baselines.

## Macrobenchmark coverage
The :macrobenchmark module measures:
- coldStartup: StartupTimingMetric and FrameTimingMetric, 8 iterations
- homeToExploreAndBack: FrameTimingMetric, 8 iterations

Run on a physical device:
./gradlew :macrobenchmark:connectedCheck --no-daemon

The manual GitHub Actions workflow Benchmark physical device requires a self-hosted runner labeled android and benchmark-device with a physical Android device connected. It uploads raw results/traces and benchmark-evidence/device.json. Emulators are excluded from baselines.

## Baseline protocol
- At least 3 separate runs on the same physical device after thermal cooldown.
- Record device model, Android version/build fingerprint, CPU ABI, commit, variant, and run count.
- Compare median and P95; establish run-to-run variance before regression budgets.
- An advisory 15% slowdown flag is provisional and not a hard gate until the baseline is stable.
- Keep device and OS/build variant baselines separate.

See docs/qa/benchmark-baselines/README.md.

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

Physical-device baseline and scrolling/jank metrics remain pending the first benchmark run.
