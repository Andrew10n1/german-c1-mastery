# SHSVL slice 1 (simulation lab)

Test-only package `app/src/test/java/com/example/simlab`. Runs 10 to 100 seeded virtual learners through the REAL
`PsychometricMathEngine` custom SRS (retrievability, urgency, next state) with `SrsCardStateEntity` state.
Run: `./gradlew :app:testDebugUnitTest --tests 'com.example.simlab.*'`. Reports go to `app/build/shsvl/` (or `-Dshsvl.out`).

All results are MODELLED from assumed learner and memory parameters (`ParameterRegistry.kt`). None is calibrated on human
data. Simulated learners are seeded draws from one assumed population, not independent humans. Ground-truth memory uses a
different functional form than Sonare's scheduler. Simulated truth and Sonare estimates are separate event fields.
Event schema: `shsvl.event.v1` (`EventLog.kt`).

Tests: `SimLabSliceTest` (slice 1 lifecycle, controls), `RealLogicChecksTest` (level 1: SRS, DailySessionPlanner and
NotificationPreferences invariants on real code), `LearnerTypeStudyTest` (level 2: production scheduler vs flashcard
baseline by learner type, deck-size sensitivity, reminder settings). Label for every result: simulated learners, real app logic.
