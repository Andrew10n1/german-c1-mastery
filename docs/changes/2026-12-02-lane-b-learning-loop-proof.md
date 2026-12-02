# Lane B: learning-loop proof (2 Dec 2026, Instinct)

Branch `feat/lane-b-loop`, cut from `feat/editorial-local` at c98e69f. Every code claim below is
backed by an Android CI run (unit tests plus androidTest compile). Fast gate only: lint and the R8
macrobenchmark job were skipped. No emulator, no APK. Nothing here is merged to `main`.

## Defects found and fixed

- **Day minutes ignored real time.** `minutesToday` grew by guessed amounts (1 to 4 minutes per
  event, a fixed 2 at conclusion). Conclusion now tops the day up to the measured session time and
  never credits less than the old 2. Files: `DiagnosticController.kt`, `DiagnosticStintConclusion.kt`.
- **A failed conclusion died silently.** The completion screen stayed on "Zeit wird berechnet"
  forever. `MainViewModel.concludeStintAndAdapt` now reports it through `reportFailure` with a German
  line, and a failed debrief save has its own line.
- **Stored debriefs lost their scores.** `CoachDebriefCodec` dropped `skillScores` on save. It now
  stores them, plus two new fields. Older stored records still decode.
- **Debrief carried only the planned length.** `CoachDebrief` gained `elapsedDurationMinutes: Int?`
  and `plannedDurationMinutes: Int?` (both default null). `durationMinutes` keeps meaning planned.

## Proven by CI

Each row names the test class and the run that passed it.

- Evaluate, Persist, Debrief: `LearningLoopEvaluatePersistDebriefTest`, run 46969642281.
- Start, Continue (mastery and mistakes move with performance): `LearningLoopStartContinueTest`, run 46971344091 (also green in 46985084942).
- Learn (all curriculum quiz items real and answerable), Interact (wrong key and bad index rejected,
  assisted answers earn no score), debrief minutes and codec round trip:
  `LearningLoopLearnInteractTest`, run 46982837693.
- Queue-based Learn, Interact and Continue checks: `LearningLoopQueueTest` (3 tests), run 46985084942.

## Not proven

- No Compose or screen-level proof for Learn and Interact. Existing screen tests belong to other lanes.
- Continue is proven as "next state carries the mistakes just made". It is not proven that the
  next queue changes its composition after a bad session.
- The session screen still passes `controlState.dailyGoalMinutes` as the planned duration. It matches
  the chosen duration only because starting a session writes it as the daily goal.

## Test harness note

Queue tests run their body on a worker thread with a 60 second watchdog that prints the stuck stack.
The same bodies run with `runBlocking` on the Robolectric main thread hung a unit shard in four CI
runs (46973250084, 46976542192, 46977426779, 46979453696). On a worker thread they pass. The cause
was not traced further, so treat it as a harness constraint, not a proven app defect.
