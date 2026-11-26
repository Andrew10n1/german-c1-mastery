# Device-specific Macrobenchmark baselines

## Do not invent a baseline
The first run is a measurement, not a baseline. Emulator measurements are retained as historical context but are not mixed with physical-device results.

## Journeys and metrics
- coldStartup: cold app launch, startup timing and frame timing, 8 iterations
- homeToExploreAndBack: UI navigation interaction, frame timing, 8 iterations

Raw Macrobenchmark JSON and trace files are retained as workflow artifacts. The benchmark workflow also captures commit, device model, Android release/API, build fingerprint, CPU ABI, CPU topology, and memory.

## Baseline establishment
1. Run the manual Benchmark physical device workflow on a physical device, or execute ./gradlew :macrobenchmark:connectedCheck on a workstation with a supported attached physical device.
2. Keep the device plugged in, cool, idle, and at a consistent brightness/refresh rate. Avoid background workloads.
3. Collect at least 3 separate runs after cooldown on the same device and build variant.
4. Compare medians and P95, plus the run-to-run variation. Store the baseline per device model, Android version/build fingerprint, and variant.
5. Use a 15% slowdown as an advisory flag only after variability is understood. Do not enable a hard release gate until sufficient stable data exists.
6. Keep old baselines and document any replacement reason.

## Baseline status
No physical-device baseline is committed yet. A physical device must be attached to collect valid data. The existing 3.5-second cold-start measurement is from an emulator and is not comparable.

## Normalized baseline and comparison
Copy baseline-template.json for each distinct physical device/build fingerprint. Fill the metrics using the raw Macrobenchmark artifact; report median and P95 in milliseconds. Keep at least three stable baseline runs and their commit SHAs.

Compare normalized baseline and candidate reports:
python3 scripts/benchmark_compare.py --baseline device-baseline.json --candidate device-candidate.json --threshold 0.15

The physical-device workflow now automatically normalizes AndroidX Macrobenchmark JSON into benchmark-evidence/candidate.json, including device fingerprint and median/P95 per metric. To establish a baseline, repeat on the same device and retain three candidate files, then aggregate them:\n\npython3 scripts/benchmark_baseline.py --candidate run1.json --candidate run2.json --candidate run3.json --output device-baseline.json\n\nThe aggregator rejects fewer than three runs or mixed device fingerprints and computes median values across run-level medians/P95s. Compare normalized baseline and candidate:\n\npython3 scripts/benchmark_compare.py --baseline device-baseline.json --candidate benchmark-evidence/candidate.json --threshold 0.15\n\nThe comparison tool rejects cross-device keys, missing metrics, and invalid baseline values. A slowdown beyond the selected threshold returns REGRESSION and exit code 1.
