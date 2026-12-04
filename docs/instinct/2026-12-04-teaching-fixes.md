# Teaching fixes (4 Dec 2026, Instinct)

Owner-approved learning-lane teaching fixes on `feat/teaching-fixes` (base: main 6fa42e5c).

## What changed

1. **Coverage-targeted input** (`CoverageBandSelector`, `StintSequenceOptimizer`):
   reading anchors at 95-98% known words, listening at about 95%, using the
   on-device vocabulary model (`VocabCoverage`, moved to core-model, same package).
   Known = cards recalled at least once. Honest fallback: nothing in band -> the
   interest-ranked pick, never a forced out-of-band text.
2. **Writing redesign** (`WritingCadencePolicy`, optimizer writing candidate,
   `DiagnosticController.submitWritingRevision`): the weekly long write becomes
   short timed writes (7 min) on Monday/Wednesday/Friday, immediate AI feedback
   on the first draft, same-session rewrite whose re-check DEFAULTS to the free
   local heuristic (`WritingFeedbackEngine.localRevisionAssessment`, honest
   wording) - an AI re-check stays available behind `useAiRevisionEvaluation`.
3. **Listening**: no new tips beat; the existing ListeningSupport scaffold hints
   stay short; listening minutes go to coverage-targeted audio (see 1).
4. **4/3/2 repeat-retell** (`RetellDrillPolicy`): on speaking days, retell the
   day's anchor content three times under shrinking time (4/3/2 min), recorded
   each round, calm du-form.
5. **Probe desirable difficulty** (`PsychometricMathEngine.selectDifficultyTier`):
   default target success 0.825 with clamp ceiling 0.85 (was 0.72/0.82).

## Explicitly NOT built

- Weakness override cap 3/week (SHSVL real-planner study: no gain over current planner).
- Audio-rate ramping (effective default already 1.0x; spec field was dead code).
- Weakness-score normalisation (strongest arm in the study; awaiting owner confirm).

## Tests

CoverageBandSelectorTest (7), WritingCadencePolicyTest (6),
WritingRevisionLocalCheckTest (3), RetellDrillPolicyTest (4),
ProbeDifficultyTargetTest (2).

## CI note (4 Dec 2026, Instinct)
Tip commit 45126603 (compile fix: WritingRevisionAssessment wrap in DiagnosticController) touched only domain-engine, so the changed-module router skipped the app unit suite ("Nothing for shard"). This docs commit forces full app-test routing so the suite runs on the real tip.

## Hysteresis repair (4 Dec 2026, Instinct)
The 80-85% probe band compresses selectDifficultyTier cost gaps, so the 0.07
promotion hysteresis stranded learners predicted above the band ceiling (e.g.
93% success at tier 2) on too-easy tiers (AdaptiveLoopSimulationTest,
PsychometricMathEngineTest.high_mastery_without_streak_cannot_promote).
Hysteresis now yields when current predicted success exceeds the 0.85 ceiling;
inside the band it is unchanged. Verified locally: PsychometricMathEngineTest,
AdaptiveLoopSimulationTest (13), TierGateRegressionTest (8),
PlacementEngineTest (6), ProbeDifficultyTargetTest (2) all green.
