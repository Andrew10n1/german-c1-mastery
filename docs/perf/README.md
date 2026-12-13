# Perf probe (12 Dec 2026, speed/battery/a11y pass)

`perf-probe.yml` runs when a push to a `claude/**` or `feat/**` branch touches `scripts/perf_probe_run.json`.
It builds the `benchmark` variant, boots an API 30 emulator throttled to 2 cores / 2 GB, runs
`tools/perf/perf_probe.py` and commits `probe.txt` and `shots/` here. Evidence label: emulator, not a phone.

What the numbers are good for:
- Cold start (`am start -W`): ~0.9-1.1 s median on the throttled emulator for welcome and Heute, stable across runs.
  Compare runs; do not quote as phone numbers.
- Accessibility: every dock tab at font scale 1.0, 1.3 and 2.0 had 0 clickable targets under 48 dp and 0 clickables
  without a label (one 3 dp sliver at the dock edge at 1.3 is a clipped row, not a control).
- Memory: ~224 MB total PSS after the tab walk (native heap ~107 MB, mostly decoded photos).
- Background jobs: 3 WorkManager jobs scheduled, all constrained (battery/storage/network).

What they are NOT good for: frame timing. The emulator renders with SwiftShader (software GPU), so every frame is
"janky" on every tab. Frame numbers only say Heute is the heaviest tab (p50 ~2x the others), which led to the
Heute cover fix. Real frame timing needs a phone or a GPU emulator.

Baseline profile generator (`macrobenchmark/.../BaselineProfileGenerator.kt`, job off by default): it currently
crashes at the first cold start because the macrobenchmark instrumentation runs inside the app's own process
(logcat shows the output dir under the app package). `self-instrumenting` in the test module did not change that on
AGP 9.1. Fix that before setting `generate_baseline_profile` to true again.
