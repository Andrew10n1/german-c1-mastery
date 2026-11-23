# Performance measurement (§39/40)

Measurement date: 23 Nov 2026. Device: emulator `german-c1-api35` (API 35, x86_64,
swiftshader_indirect GPU). APK: debug build (R8/minify disabled, debug signing).

## Cold start
- `adb shell am start -W` → **TotalTime 3501 ms**, **WaitTime 3503 ms**.
- Logcat `Displayed ... +3s501ms`.
- Breakdown: `GermanC1App` (Hilt) init + `MainViewModel.launchStartupJobs` (Room open,
  `ensureInitialized` pillar seeding on first run, `warmUpCurriculum` 3 parallel asset
  loaders joined) + first `controlState` emission (debounced 120 ms).
- Mitigation already in place: `AppStartupSkeleton` renders immediately while
  `controlState == null` (MainActivity.kt:206-212), so the user sees content, not a
  blank screen, during the wait.
- **Target <2 s is for real devices**; emulator cold start is 2–5 s typical. A real
  device measurement is still required (§40).

## Optimization opportunities (not yet applied)
1. Defer `warmUpCurriculum()` (asset pre-parse) until after first frame — currently
   blocks the IO dispatcher but not the main thread; still competes for CPU.
2. `ensureInitialized()` seeds 6 pillars in one transaction on first run only; subsequent
   launches return immediately. First-run cold start will always be slower.
3. Reduce the 120 ms debounce only if it measurably delays first emission.

## Scrolling / theme switch
- Not measured (no frame-stats capture yet). Recommended: `adb shell dumpsys gfxinfo
  com.aistudio.germanc1.vxmqpl framestats` during a scroll + theme toggle, check
  90th-percentile frame time < 16.7 ms (60 fps) and jank count.
- Theme switch uses `animateColorAsState` (480 ms) — within §27.13 (subtle, fast).

## Verdict
- Cold start: 3.5 s on emulator (acceptable for emulator; real-device target pending).
- No jank observed qualitatively during the P0 smoke (home → session → reader).
- Full §39/40 verification requires a physical device (§40).
