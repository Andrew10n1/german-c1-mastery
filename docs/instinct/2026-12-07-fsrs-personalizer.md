# FSRS on-device personalisation, slice 1: engine (7 Dec 2026, Berlin, Instinct)

Owner decision (via Main): 6 Dec 22:42 "enable it and optimize" lifts the earlier
no-on-device-fitting stop; 22:43 asked for a lower start than 400 reviews and a
staged design. Thresholds below are Instinct's picks (owner-delegated).

## Design in plain words
- Under 100 reviews: default weights, nothing is fitted.
- 100 to 199: light fit of 2 values (how fast new words are remembered, how fast
  memory strengthens), strongly pulled toward defaults, only 35% of the fitted change used.
- 200 to 399: also lapse penalty and hard/easy effects, 60% of the fit used.
- 400+: also the four first-review stabilities, full fit (still regularised).
- Safety: first 70% of the log fits, the last 30% (chronological) is held out. New
  weights are accepted only if held-out log-loss beats the CURRENT weights by at least
  0.002; otherwise nothing changes. Previous weights are kept by the caller for rollback.
- No network, pure JVM; FsrsWeights.DEFAULT reproduces the old constants exactly.

## This slice
FsrsWeights + FsrsScheduler weights parameter (default unchanged), FsrsPersonalizer,
FsrsPersonalizerTest (simulated learners: under-threshold keeps defaults; 30 small-data
simulations, never worse than defaults on held-out; mismatched learner improves at full stage).
NOT yet wired: review-log table (Room 26->27), weight storage + rollback, charging-idle
worker, scheduler call sites. Those are slice 2 (UNCOMPILED/UNVERIFIED until CI + emulator).

## Slice 2 (7 Dec 2026): wiring
No Room migration: the review log and weights are file-backed (filesDir/fsrs/) via
FsrsPersonalizationStore (pure JVM, unit-tested): fsrs_review_log.tsv (cardId, time, grade,
capped at 4000 recent reviews), current + previous weights (rollback = store.rollback()).
SrsSchedulingConfig carries weights + reviewObserver; vocabulary reviews log after each
review and schedule with the stored weights (defaults until a fit is accepted).
FsrsPersonalizationWorker: 24h periodic, requires charging + device idle, Dispatchers.Default,
no network, never retries in a storm. Not yet emulator-verified; no learner-visible UI.
Pronunciation cards use the same weights but are not logged (vocabulary only).
