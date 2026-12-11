# Engine, planner, SRS and diagnostics audit (11 Dec 2026)

Scope: audit only, no production code changed. Reasoned from code on branch `claude/engine-audit-42d665`
(main `8387037c7`); nothing here was run on a device. "Certain" = follows directly from the code shown;
"likely" = depends on a runtime fact I did not verify (flagged). The two 9 Dec audit docs named in the brief
(`...-bug-audit.md`, `...-app-audit-10-to-20.md`) are not in this checkout (they live on `claude/bug-audit` /
`claude/app-audit`), so overlap with their 24 findings is possible.

Files covered: `SessionController`, `SessionLengthPlanner`, `SessionExercisePicker.kt` (holds
`DefaultSessionExercisePicker`; there is no separate file), `PlannerWeightTuner.kt` (holds `PlannerTuningStore`),
`SessionResumePlanner`, `FsrsPersonalizationStore`, `FsrsPersonalizationWorker`, `VocabularySrsRollout`,
`DiagnosticController` / `DiagnosticRecording` (SRS, placement, daily activity, wipe), `PlacementResponseLog`,
`DiagnosticDao`, `core-diagnostics`, `MainViewModel` session/length/wipe paths, `CoachHomeScreen`.

## Ranking at a glance

| # | Kind | Finding | Impact |
|---|---|---|---|
| 1 | bug | `minutesToday` is never reset at day rollover on read: next morning Heute shows yesterday's minutes, "Ziel erreicht", and counts today as practised | every user, every morning |
| 2 | bug | Starting a session writes the Dauer chip's value into the persisted daily goal, also when the chip is hidden (5 Min / Lang), and seeds it from the plan total | silent goal change, plan differs from preview |
| 3 | weak design | Resume signature is the ordered beat ids of the live-recomputed queue; changing length, goal or any queue drift drops today's progress and then overwrites it | lost progress, repeated beats |
| 4 | bug | "5 Min" label is not honest: first two beats are kept regardless of minutes | owner rule 4 (honest labels) |
| 5 | bug | "Alle Lerndaten löschen" leaves `crash-reports/` (stack traces with exception messages) | privacy |
| 6 | bug | `PlannerTuningStore.appendPlanThrottled` freezes after a backwards clock change | planner learning silently stops |
| 7 | weak design | SRS review write is several non-transactional DAO calls; placement apply likewise | torn state after process death |
| 8 | weak design | LONG never adds a second beat of an existing type and appends extras after the body regardless of phase | LONG often a no-op or mis-ordered |
| 9-14 | smaller | see "Smaller findings" | |

## 1. Bug: stale `minutesToday` after midnight (Heute goal and streak)

- `DiagnosticController.kt:1241` passes `config.minutesToday` straight into `MasterControlState`.
- The only place that rolls it over is the write path: `DiagnosticController.kt:2975`
  (`if (config.lastActiveEpochDay == today) minutesToday + gain else gain`). Nothing masks it on read
  (grep of `lastActiveEpochDay` shows only seed, wipe and that write path).
- `CoachHomeScreen.kt:197` `practisedToday = todayEpoch in activeDays || controlState.minutesToday > 0`,
  `:212-213` goal line and ring, `:236` CTA "Ziel erreicht · weiter üben?", `FortschrittScreen.kt:827` same OR.

Failing scenario: learner does 20 of 20 min on Tuesday evening, opens the app Wednesday 07:00 without having
studied. `minutesToday` is still 20, `lastActiveEpochDay` is Tuesday. Heute shows "20 von 20 Min", the goal ring full,
CTA "Ziel erreicht · weiter üben?", and `practisedToday` is true, so `StreakPolicy.evaluate(activeDays + todayEpoch, ...)`
counts a day that has not happened. Self-heals only after the first answer of the day.
Same family, `:2971-2972`: if the device clock moves backwards (travel, manual change) `lastActiveEpochDay > today`
falls into `else -> 1` and resets `streakDays` to 1 and `minutesToday` to the gain.

Fix shape: mask on read where the state is built, `minutes = if (config.lastActiveEpochDay == currentEpochDay()) config.minutesToday else 0`
(and the stored `streakDays` likewise, though the UI streak already comes from `StreakPolicy`). Test with the existing
`epochDayProvider` seam (`DiagnosticController.kt:3006`): record activity on day N, set provider to N+1, build state,
assert `minutesToday == 0`. Protected area: needs owner OK, no migration needed.

## 2. Bug: the Dauer minute target and the Länge choice (answer to the explicit question)

Does "Dauer" map onto SessionLength only when stored length is STANDARD? Partly. Only the *display* does:

- `CoachHomeScreen.kt:217` chip: `durationMinutes = selectedMinutes` only when `sessionLength == STANDARD`, else null.
- `:240` CTA label: `selectedMinutes` when STANDARD, else `totalMinutes`.
- `:245` the action: `onStartSession(selectedMinutes)` **always**, regardless of length.
- `MainActivity.kt:542` -> `startSessionWithDuration(minutes)` -> `MainViewModelSession.kt:16-33`: `sessionDurationOverride = minutes`
  and `diagnosticController.updateDailyGoal(minutes)` (persists `dailyGoalMinutes`, `DiagnosticController.kt:2897-2900`).
- `selectedMinutes` is seeded once from the plan total (`CoachHomeScreen.kt:133-135`, nearest of 15/25/35/45/60,
  ties to the smaller), with plain `remember` (lost on process death and on leaving the screen).
- The goal feeds the planner (`StintSequenceOptimizer.kt:114`, `:1352 targetMinutes = effectiveGoalMinutes`,
  `DailySessionPlanner.phaseBudgets`) and the progress ring (`goalMinutes`). So "Dauer" is the daily goal, not a per-session length.

Failing scenarios (certain from the code):
1. Learner picks "5 Min" (QUICK). Total shown is about 8 min; the chip is hidden. `selectedMinutes` was seeded to 15
   (nearest to the trimmed total). Tap start: goal is silently persisted as 15, whatever it was (e.g. 25). The ring
   and "Ziel erreicht" now use 15.
2. Learner picks "Lang". Seed is e.g. 45 (nearest to a 50 min total). Start persists goal 45; the planner rebuilds the
   *base* queue at goal 45, then LONG extends it again, so the session started is not the queue previewed on Heute.
3. Standard with stored goal 25 but a plan totalling 19 min (planner under-fills): seed is 15 (`|15-19|=4 < |25-19|=6`),
   start persists 15 although the learner never opened the sheet. A shorter plan; the beat ids can change (goal changes
   the plan), which also trips finding 3.
4. `updateDailyGoal` runs inside `withTimeout(8_000)`; on timeout the in-memory override stays but the DB write may not
   happen, so after restart the goal reverts.

What a correct, tested change looks like (small, three parts):
1. Pure function in `domain-engine`, e.g. `SessionLengthPlanner.durationToApply(length, selectedMinutes): Int?` returning
   `selectedMinutes` for STANDARD and `null` for QUICK/LONG. Unit tests: STANDARD -> value, QUICK -> null, LONG -> null,
   value clamped 5..60.
2. `startSessionWithDurationImpl(minutes: Int?)`: when null, skip `sessionDurationOverride`, `updateDailyGoal` and the
   `first { dailyGoalMinutes == ... }` wait (use `controlState.first { it != null }`). `CoachHomeScreen` calls
   `onStartSession(durationToApply(sessionLength, selectedMinutes))`; `MainActivity.kt:542` passes the nullable through.
3. Seed `selectedMinutes` from the stored goal (`controlState.dailyGoalMinutes`, snapped to the options) with
   `rememberSaveable`, not from the plan total. Test: a Compose test in the existing `CoachHomeScreen` test file with
   goal 25 and a 19 min queue asserts `onStartSession` receives 25 (STANDARD) and null (QUICK, LONG); plus a
   `MainViewModel`/controller test that start with null leaves `dailyGoalMinutes` unchanged.
Bigger design question for the owner: two overlapping knobs (Dauer 15..60 and 5 Min/Standard/Lang). Cleaner is one knob
that sets a per-session budget without touching the daily goal. That is a product decision, not part of this fix.
I did not add a failing test for this: it needs new API, so any test would be written against my own design.

## 3. Weak design: resume keyed on the live queue's ordered ids

`SessionResumePlanner.kt:33-34,43-45`: progress is honoured only if `queueSignature` (ids joined in order) equals the
current queue's. The queue is recomputed from Room flows on every burst (`MainViewModel.kt:~870-960`), then trimmed or
extended by length, or replaced by a manual order.
- `persistSessionProgress` (`MainViewModel.kt:1747-1761`) on a mismatch builds `base` from empty and **overwrites** the
  stored completed set, so earlier completions are destroyed, not just ignored.
- Scenario: learner finishes 2 beats on Standard, switches to "5 Min" (different ids) and finishes one: stored progress
  is now just that one beat and Standard shows 0 of N again; switching back repeats the two done beats. Evidence for the
  first run was recorded, so no double credit, but the learner repeats work and the "Heute" path card resets.
- Same with the goal change in finding 2, and with ids that depend on mastery-driven picks (`beat_unit_<unitId>_$stintOffset`,
  `StintSequenceOptimizer.kt:705`), which can change right after a beat completes (likely, not verified on device).
Fix direction: key progress per (day, length) or store completed ids per day independent of order and filter to the
current queue; at least do not overwrite on mismatch. Needs tests in `SessionResumePlannerTest`; owner decision since it changes resume semantics.

## 4. Bug: "5 Min" can be 10+ minutes

`SessionLengthPlanner.kt:226`: `if (picked.size >= 2 && minutes > QUICK_MINUTE_CAP) continue` lets the first two beats
through at any size. The existing test `SessionLengthPlannerTest` documents review 4 + listen 6 = 10 min under the label
"5 Min"; two 8 minute beats would show 16. The label `SessionLength.QUICK.labelDe = "5 Min"` and the cap of 8 are
also inconsistent with each other. Honest-label rule: show the real estimate (`plan.estimatedMinutes`) in the chip, or
prefer shorter beats when the two best exceed the cap. Owner decision on which; small test either way.

## 5. Bug: crash reports survive "Alle Lerndaten löschen"

`CrashCapture` writes `filesDir/crash-reports/*.txt` with `throwable.stackTraceToString()` (`CrashCapture.kt:49-50`), which
includes exception **messages**; `ErrorLog` explicitly never stores messages for privacy (`ErrorLog.kt:8-10`), so the two
policies disagree. The wipe list (`MainViewModel.kt:1832-1853`) and `BackupScope.DEVICE_LOCAL_NOT_BACKED_UP` do not contain
`crash-reports` (only `ProfileScreen.kt:940` clears them, manually). Scenario: a parser exception whose message quotes
the learner's pasted text is captured, learner wipes all data, the text remains on disk and can be exported. Fix: add the
dir to the wipe and to `DEVICE_LOCAL_NOT_BACKED_UP` (BackupScope has an inventory test that should be extended), and strip
or truncate messages in `writeReport`. Also `ErrorLog.clear()` is not called by the wipe (check `errors.log` is under `diagnostics/`;
if it is, it is covered).

## 6. Bug: planner plan log stops after a backwards clock change

`PlannerWeightTuner.kt:221-223`: `if (last != null && timeMs - last < MIN_GAP_MS) return false`. If the newest logged
`timeMs` is in the future (clock set forward then back, bad NTP, travel with a manual clock), `timeMs - last` is negative
and every later plan is dropped until real time passes the bad entry. The tuner then trains on a stale log.
Failing test added in a separate commit (`PlannerTuningStoreClockTest`). Fix: `if (last != null && timeMs >= last && timeMs - last < MIN_GAP_MS)`.
Related cost: `appendPlanThrottled` re-reads and parses the whole log (up to 200 KB, 1500 lines) on each
`buildMasterControlState` run (`StintSequenceOptimizer.kt:1363`), on `Dispatchers.Default`. Cache the last timestamp.

## 7. Weak design: torn writes on process death

- `recordSrsReviewImpl` (`DiagnosticRecording.kt:~315-405`): `upsertSrsState`, then mistake upsert, then observation, then
  `upsertControllerConfig` (daily activity), then the FSRS log line is written *before* the mistake and observation
  (`:354`). Kill between them: card rescheduled but no observation, no minutes, no streak credit; or log line without DB
  row. Nothing double-counts, but progress/streak under-count. Wrap the DAO parts in one `@Transaction` DAO method (needs a
  DAO addition, protected area).
- `applyPlacementResult` (`DiagnosticController.kt:624-650`): per-pillar upserts in a loop, then config flag last. Kill mid-loop
  leaves a mix of old and new pillar mastery with `diagnosticCalibrated` still false, so the placement is offered again;
  harmless-ish, but a transaction is cheap. It also does not call `ensureInitialized()` and silently skips the flag if no
  config row exists yet.
- `FsrsPersonalizationStore.appendReview` (`:24-32`) and `PlannerTuningStore.appendPlan` have no try/catch; the callers
  wrap (`DiagnosticRecording.kt:354`), so a full disk only loses the log line. `appendText` is not atomic: a torn last line
  without newline merges with the next appended review and both are dropped by `loadReviews` (two reviews lost, tolerated).
- `saveAccepted` (`:52-58`) writes `prev` then `cur`; a kill between leaves prev == cur, so "rollback" is a no-op.
- `PlacementResponseLog` is solid (guarded, finite checks, malformed lines skipped). Its note that it is backed up under
  `progress/` is true only as an OPTIONAL dir; a schema-1 restore leaves it untouched, as designed.

## 8. Weak design: SessionLengthPlanner LONG and locks

- `:254` `it.beatType !in queueTypes`: LONG can only add types the queue lacks. A day whose queue already contains the common
  types (listen, speak, SRS, read) gets "Heute gibt es keine weiteren passenden Schritte" even with many available beats.
- `:267-269` extras are appended after the whole body, sorted among themselves by phase, so an extra LISTEN beat lands after
  PRODUCE. The phase loop order is not preserved, only RETAIN stays last.
- `:211-212` `isLocked`: any repoUnit, authentic lesson or adaptive task makes 5 Min and Lang no-ops with a note. On days with a
  connected unit (the common case once a unit is active) the control does nothing. Honest, but the control should be disabled
  or explain this before the tap rather than after.
- `:216` a due-review beat from `available` is accepted if `isDueReviewBeat`, which treats any card with `state != null && isDue`
  as due, including cards just enrolled by `enrollVocabularyCards` (state row with 0 stability, `DiagnosticRecording.kt:~302-312`).
  Enrolled-but-never-seen words count as "genuinely due review"; verify against `PrioritizedSrsCard.isDue` semantics.

## 9. SessionController (reviewed, no defects found)

Duplicate-id handling, resume index, completion-wins restore, idempotent `completeBeat` and skip/revisit look correct and are
covered by `SessionControllerSkipTest`. One edge: `revisitSkippedBeat` after `initialBeatIndex` skips: `queue.take(resumeIndex)`
beats become skipped-not-completed and can be revisited, fine. `activeBeat` is O(n) per access, irrelevant at this size.
Process death mid-beat loses the in-beat answers by design (only beat-level progress is stored).

## 10. SRS / FSRS personaliser

Sound overall: held-out acceptance, previous-weights rollback, paused marker, per-dir process lock, worker never retries.
Weak spots:
- Clock: `VocabularySrsRollout.nextState` clamps `elapsedDays` to >= 0 (`:102`), so a card reviewed after the clock moved back is
  treated as reviewed "now" with zero elapsed time: stability grows as if reviewed on time. If the clock was moved *forward* and
  back, `nextReviewAt` is far in the future and the card disappears for that long. No guard or repair; acceptable but undocumented.
- `read()` accepts `Infinity` (`toFloatOrNull` parses it, passes `!isNaN && > 0`) in both stores' weight files; a corrupted file
  would feed infinite weights into the scheduler. Add `isFinite`.
- `DiagnosticController.recordPronunciationReview` (`:1967-2005`) and `recordSrsReviewImpl` read-modify-write without a lock:
  two reviews of one card in flight (double tap, session + Grammar-fällig screen) can lose one lapse. Low probability.
- Leech refresh on every lapse reads the whole review log (`MainViewModel.kt:175`, up to 4000 lines) on the review path.

## 11. Diagnostic / placement stack

- Placement apply and first run: see finding 7. Retake keeps history (`:625-627`), good.
- `ensureInitialized()` (`:544-600`) is called from almost every entry point and re-runs `recalibrateIrt()` each time
  (`:584`): a full recompute on every call, including each review. Cheap now, worth measuring with large histories.
- `deleteAllLearnerData` DAO (`DiagnosticDao.kt:625-661`) is one `@Transaction` and its list matches
  `BackupScope.ROOM_TABLES_WIPED` (34 entities vs 32 + 2). Good. File deletion afterwards is not transactional: on failure of one
  directory the DB is already wiped and the user sees "nicht geklappt" (`MainViewModel.kt:1833-1851`), retry works.
  The in-memory drafts (`placementDraft`, `checkInDraft`, `_sessionProgress`) are not reset by the wipe (verify `_sessionProgress`).

## 12. Offline, first run, backup

- First run: queue is null until pillars exist (`MainViewModel.kt:~880 core.pillars.isEmpty() -> null`); `startSessionWithDuration`
  then waits up to 8 s for `controlState.first{...}` before navigating (`MainViewModelSession.kt:38`). Offline AI prompts only skip
  warm-up (good), `onReady` always runs in `finally` (good).
- Backup/restore: `fsrs` and `progress` are in scope; `sonare_session_length`, `sonare_level_calibration` and
  `sonare_exercise_feedback` are device-local and not restored, so a restore to a new phone resets length choice, level
  calibration counters and exercise feedback. Document or include (owner decision).
- `FunnelLog` has no lock and `trim` is not atomic with `log`; it still lists paywall/trial/purchase event names in a free-only,
  private app (dead constants, remove when convenient).

## Missing features (not defects)

- Per-session budget separate from the daily goal (see 2).
- Day-rollover handling as one tested unit (minutes, streak, "today" flags) instead of per-screen ORs.
- A learner-visible explanation when 5 Min / Lang cannot apply (locked queue).
- Transactional "answer recorded" DAO method (SRS state + observation + daily activity).
- Backup of the device-local preference files, and a restore test that round-trips `fsrs` + `progress`.

## Verification status

Nothing executed (no Android SDK locally). Failing test for finding 6 is added in a separate commit; run it through CI
(`./gradlew :domain-engine:test --tests "*PlannerTuningStoreClockTest*"`). It is expected to fail until the one-line fix in finding 6 lands.
