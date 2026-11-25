# 2026-11-25 — Coach debrief answers now change the next session (and persist)

## What was broken
Choosing "Anpassen" or "Nicht einverstanden" in the AI Coach Debrief only bumped the
stint offset: the request was logged, never stored and never influenced what the next
session actually served. The screen promised more speaking / shorter sessions; the app
delivered a different rotation of the same plan. Closing the app also lost the debrief.

## What changed
- `domain/engine/CoachFeedbackPolicy.kt` (new): maps each adjust option and free-text
  disagreement to concrete plan changes — skill bonuses for the stint optimizer
  (Sprechen ↑, Schreiben ↑, Grammatik ↓, Hören ↑), session-length delta (±5 min,
  clamped 5–45), difficulty flags and topic rotation. Requests steer the plan for
  14 days; repeated requests accumulate but are capped so no skill dominates.
  `CoachDebriefCodec` round-trips the whole debrief into one DataStore string.
- `data/settings/AppPreferenceStores.kt`: new keys `coach_feedback_requests_v1`
  (answer history) and `coach_last_debrief_v1` (last debrief).
- `ui/MainViewModel.kt`: `recordCoachPlanResponse` now persists the answer and the
  shown debrief; both are hydrated at app start; requests flow into
  `buildMasterControlState`; session conclusion also persists the debrief.
- `domain/engine/StintSequenceOptimizer.kt`: new `coachAdjustments` parameter —
  coach skill bonuses join beat scoring (explicit learner intent outranks all
  diagnosis weights) and the effective goal minutes reshape sector count, lesson
  selection and session plan.
- `domain/engine/DiagnosticController.kt`: requests applied on every plan build;
  `PostSessionAdaptationSummary.coachAdjustmentSummaryDe` names what changes next.
- `ui/screens/CoachDebriefScreen.kt`: shows that one-liner under "NÄCHSTE SESSION".

## States
- Accept: confirmation that the plan stands (summary line says so).
- Adjust / disagree: answer saved, next plan visibly reshaped, learning data intact.

## Verification
- `CoachFeedbackPolicyTest` (14 tests): label mapping, free-text disagreement,
  staleness, caps, encode/decode round-trips, garbage-safe decode.
- `CoachFeedbackPlanImpactTest` (5 Robolectric tests): same learner model, only the
  persisted request differs — "mehr Sprechen" moves a speaking beat to the front,
  "weniger Grammatik" does not raise the grammar share, "kürzere Sessions" plans
  fewer beats, and all seven screen options map to a visible change.
- Full suite + lint + APK build on this commit: see run record.
- Article sources live-checked from this machine: all 10 feeds parse (quarks, zeit,
  deutschlandfunk, deutschlandfunkkultur, dw, swr, zdfheute, bpb, fluter, easygerman);
  quarks article page yields a real `<article>` body; zeit article pages answer
  HTTP 403 (bot block) — handled as an honest failure: the reader shows the reason
  with an "open original" path, never invented text.
- Not run here: emulator/physical-device checks (no KVM in this environment);
  navigation, audio and restart/resume on a device remain a separate manual pass.

## Dark-only
Both new UI strings use the existing dark palette tokens (`accentFor(DsMood)`); no
light-mode variants introduced.
