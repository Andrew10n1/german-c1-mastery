# Per-skill mastery tracker (EMA) — 2026-12-03, Instinct

Owner decision 2026-12-03 23:36 (relayed via Main): layer 2 of the scheduling
work. FSRS (feat/fsrs-scheduler) decides REVIEW timing; this tracker NEVER does.
It only drives the progress display and the daily plan.

## What it is
`SkillMasteryTracker` (domain-engine) folds all valid scored
`LearningObservationEntity` rows into one EMA mastery per `C1SkillDomain`:
- Time-aware EMA, half-life 5 days (alpha from the gap between observations, so
  irregular practice decays correctly; stale evidence decays toward today).
- Confidence 0..1 from the decay-weighted effective observation count.
- Trend IMPROVING/STABLE/DECLINING from a fast EMA (half-life 1.5d) vs the slow
  one, threshold 3 mastery points.

Why not the existing 7d/30d window averages (`LearnerEvidenceEngine`): windows
are blind to ordering — a rebound and a collapse can share an average. The EMA
follows where the learner is now.

## Where it lands
- `MasterControlState.skillMastery` feeds the progress display.
- The daily plan: weak + confidently measured skills raise their
  `skillGapBonuses` entry on the existing 0..MAX_BONUS scale (max-wins with the
  evidence-based gaps), i.e. `DiagnosticController` blends
  `SkillMasteryTracker.weaknessWeight` before `StintSequenceOptimizer` plans.
- Review timing is untouched: SRS due dates come from FSRS only.

## Tests
`SkillMasteryTrackerTest` (10 tests): recency dominance vs window averages,
irregular spacing, trend detection, per-skill independence, confidence growth,
NaN safety.
