# Speaking dose and gated readiness, 2026-12-04 (Instinct)

Status: engine only, no UI, not wired to a data source. UNVERIFIED on device.

- PlannerInput.speakingMinutesThisWeek (null = unknown, no change). Below 30 min per week, Sprechen gets a bounded score nudge (0.15 x deficit) in primarySkill. A clearly larger weakness elsewhere still wins.
- ReadinessProjection.gatedReadiness: the weakest evidenced skill among Lesen, Hören, Schreiben, Sprechen, never an average. gatingSkill names it. skillsWithoutEvidence lists skills with no assessment, so the gated score is a ceiling while any is missing.
- Existing readiness fields unchanged.

Not done: nothing feeds speakingMinutesThisWeek yet (needs the weekly speaking-time source), no screen shows gatedReadiness.
