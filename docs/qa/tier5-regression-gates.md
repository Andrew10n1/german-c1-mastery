# Tier 5 regression gates

## Learning-loop integration

`AdaptiveLearningTrackLoopIntegrationTest` executes the production planner,
`DiagnosticController`, Room DAO and `GeminiC1Service` validation/persistence path
for every current `ContextTrack` enum value: GENERAL, SOCIAL, ENGINEERING,
COACHING, UNIVERSITY and WORKPLACE.

For each context it verifies the persisted task and three distinct prompts,
three scored feedback observations, the 24-hour delayed-transfer schedule,
the 168-hour weekly-transfer schedule, a fresh-context review at each stage,
and final task completion. Test time advances by setting the persisted due date
to the past only after first asserting the real future schedule. Production
due-date checks and stage transitions remain active.

The test injects a deterministic `AdaptiveGeminiJsonClient`. It verifies local
prompt parsing, rubric validation and evidence persistence, not remote Gemini
quality, linguistic correctness or network behavior.

## Mastery and SRS properties

`PsychometricMathEngineTest` adds seeded deterministic properties over 1,000
random valid starting states. Each mastery sample applies eight consecutive
correct Bayesian 3PL updates and asserts non-decreasing mastery and bounded
posterior uncertainty. Each SRS sample checks retrievability at 0, 1, 2, 7, 14,
30, 90 and 365 days after review, asserting a non-increasing curve and the
production 0.05 to 1.0 clamp.

These are invariant tests of the current local power-law SRS, not a claim that
the app implements canonical FSRS.

## AI golden regression

The standard CI workflow pins all 12 `expectedFlags` judgments from
`ai-evaluation-golden-seed.json` in `scripts/test_ai_evaluation_golden.py`.
Any change to IDs or judgments requires an intentional update to that pinned map.

The `AI evaluation golden regression` workflow is manually triggered because
it makes live Gemini API calls. Configure the repository secret
`GEMINI_API_KEY`; the workflow defaults to the same `gemini-3.8-flash`
model used by the app and accepts an alternate model input. It sends each
task/response pair without that case's expected flags, parses a strict JSON
`flags` response and fails when the returned set differs from the seed.
The per-case drift report is uploaded as an artifact.

The seed records an AI review pass from 26 November 2026. Independent teacher
review is still pending, as the seed itself states; passing this gate means
model output has not drifted from the current seed, not that the judgments have
received independent human sign-off.

## Visual regression

The screenshot workflow compares PNGs emitted by the existing
`BEAT_SCREENSHOTS=1` tests against `docs/qa/visual-baselines/`. The comparator
fails on missing or unexpected paths, dimension changes, pixel drift above the
configured thresholds, or an empty baseline directory.

No reference PNGs are committed yet. The first screenshot capture must be
visually reviewed and explicitly approved using the baseline-update command in
`docs/qa/visual-baselines/README.md`. Baselines must never be populated
automatically by CI or from an unreviewed current build.
