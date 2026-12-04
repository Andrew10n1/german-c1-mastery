# Placement matching, 2026-12-04 (Instinct)

Status: UNVERIFIED on device. Engine-only change, no UI.

Recon: the placement bank has 19 items, tiers 2-4 only (no tier 1), 2-3 items per pillar. Priors sit near 45-56, so a learner far below C1 who missed easy items ended near 39-43 and was pitched too high.

Change: PlacementEngine pulls a pillar toward the floor (25) after a miss on a tier 1-2 item. The result now carries coverageLevel (FAR_BELOW_C1, BELOW_C1, NEAR_C1) and lowEvidencePillars (too few or mixed answers). This reduces under-placement of weak learners' starting tier; it does not remove placement error. Empty answers stay neutral.

Not done: tier 1 items in the bank (content needed), adaptive stopping in the screen, UI use of coverageLevel.

Test note: PlacementCoverageLevelTest lives in its own file (CI shard routing only picks up classes whose file name matches).
