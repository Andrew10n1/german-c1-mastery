# Frequency-first vocab block (4 Dec 2026, Instinct)

Owner-approved vocab-yield item 1: a ~25% frequency-first vocabulary block per
session. `VocabBlockPolicy` (DEFAULT_SHARE 0.25, MIN_SHARE 0.10, config via
`PlannerInput.vocabBlockShare`), LANGUAGE floor in `DailySessionPlanner.build`,
PRODUCE never below the SPEAKING-profile budget, honest partial on tiny
sessions. Coverage is wired through `buildOptimalStint` ->
`annotateConnectedSession`.

## Tests

VocabBlockPolicyTest (7).

## CI note

Tip commit a5eff328 (compile fix: vocab block params through
annotateConnectedSession) touched only domain-engine, so the changed-module
router skipped the app unit suite. This docs commit forces full app-test
routing.
