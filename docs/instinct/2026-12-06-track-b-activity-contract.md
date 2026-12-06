# Track B: activity contract (6 Dec 2026, worker 3, patch T v2)

- TRANSFER beats need a real scenario or question to be renderable (no unconditional
  true); the pinned DELAYED_TRANSFER gate test flips by design - an empty recall card
  is honestly unavailable, never a placeholder.
- New UNKNOWN beat type with an honest card; resolveVisualBeatType is exhaustive.
- recordPersonalizedBeat writes practice evidence only for recognized beat names
  (current DailyBeatType entries + legacy BLIND_LISTEN / SPONTANEOUS_SPEAK / TRANSFER);
  anything unrecognized is Viewed-only.
- Tests: VisualBeatContractTest (mapping, UNKNOWN, transfer renderability + positive
  promptDe case, unrecognized-name evidence pin). UNCOMPILED locally; CI-gated.
