# Device-specific Macrobenchmark baselines

## No fabricated baseline
The first run is a measurement, not a baseline. Emulator results are not mixed with physical-device results.

## Measured journeys
- coldStartup: cold app launch, StartupTimingMetric and FrameTimingMetric, 8 iterations
- homeToExploreAndBack: UI navigation, FrameTimingMetric, 8 iterations

The physical-device workflow uploads raw Macrobenchmark JSON and traces plus device metadata.

## Run and normalize
Run the manual Benchmark physical device workflow, or locally on a connected supported physical device:

./gradlew :macrobenchmark:connectedCheck --no-daemon
python3 scripts/benchmark_normalize.py --search-root macrobenchmark/build/outputs --device-metadata benchmark-evidence/device.json --output benchmark-evidence/candidate.json

The normalization script extracts the AndroidX benchmark JSON, creates a composite device key (model, API, build fingerprint, variant), and stores median and P95 for each timing metric. It rejects emulators/unverified devices and fingerprint mismatches.

## Establish a baseline
Collect at least 3 separate runs on the same physical device after thermal cooldown. Retain the candidate.json from each run. Aggregate them:

python3 scripts/benchmark_baseline.py --candidate run1.json --candidate run2.json --candidate run3.json --output device-baseline.json

The aggregator refuses fewer than 3 reports or mixed device fingerprints and computes the median across run-level medians and P95s. Keep device baselines separated by model, Android version/build fingerprint, and variant. Keep historical baselines.

## Compare a candidate
Compare a candidate normalized report to the established baseline:

python3 scripts/benchmark_compare.py --baseline device-baseline.json --candidate benchmark-evidence/candidate.json --threshold 0.15

A slowdown beyond the threshold returns REGRESSION and exit code 1. The default 15% alert is advisory until the baseline's variability is understood; it is not a hard release gate.

## Current status
No physical-device baseline is committed. The first three successful physical runs are still required to populate a baseline. The historical 3.5-second startup measurement is emulator-only and is not comparable.
