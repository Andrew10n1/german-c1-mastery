# Slice why-today (9 Dec 2026)

## What changed
- `DailySessionPlanner`: new pure `explain(...)` returning structured `PlanReason`s (kind, phase, skill, templated German
  sentence, the numbers used). `DailySessionBlueprint.reasons` carries them. `PlannerInput.dueSrsCount` (default 0) only
  words the explanation. Reasons come from the same evidence `primarySkill` scores: weakness score + observation count
  (single observation labelled "zählt nur halb"), recent gap, weekly rhythm, due cards (Behalten), phase minutes.
  Interests are deliberately NOT a reason (planner stays interest-agnostic; content picks use them).
- Level is not a planner input, so no level reason is shown (nothing invented).
- Hörbuch day: pure `DailySessionPlanner.hoerbuchStint(...)`: listening-focus day + Hörbuch not opened for 3+ days (or never)
  + Listen budget >= 3 min -> 3..5 min Hörbuch clip stint. Rendered on Heute as a button to the existing `hoerbuch` route.
  It is NOT inserted into the session queue (the session player has no Hörbuch beat type); it sits beside the session.
- Transport: `OptimizedStintPlan.sessionPlan` -> `MasterControlState.sessionPlan` (null for pre-composed journeys, then no line).
- UI: `HeuteWhyToday.kt` (`HeuteWhyTodayLine`), wired in `CoachHomeScreen` above the existing "Warum heute dieser Fokus?"
  toggle. Tags: `heute_whytoday_summary`, `heute_whytoday_toggle`, `heute_hoerbuch_stint`.
- Recency: `HoerbuchRecency` (SharedPreferences `hoerbuch_recency`), stamped when the Hörbuch route opens (opened, not
  necessarily played) in `MainActivity`.

## Tests
Run: DailySessionPlannerWhyTest 6/6 (new), DailySessionPlannerTest 8, DailySessionPlannerSimulationTest 3, CoachHomeScreenTest 5, HeuteNextStepTest 7, all green.

## Unverified (needs emulator / real phone)
- Visual look and spacing of the line and buttons on Heute; two "Warum" toggles stack (new planner one + older evidence one).
- rc_walk.py / session_walk.py use no "Warum"/"Hörbuch-Clip" strings; the new buttons sit below the cover so existing taps
  are unaffected (not emulator-run).
- After changing session length, the reasons still describe the original plan minutes.

## Strings for editorial review
- "Warum heute? · N Gründe", "Gründe ausblenden", "Hörbuch-Clip · N Min"
- Templates in `DailySessionPlanner.explain` / `hoerbuchStint` (e.g. "… ist dein schwächster Bereich: Schwächewert 60 % aus 3 Beobachtungen.",
  "Hörfokus und noch kein Hörbuch geöffnet: 5 Min Hörbuch-Clip (echte Sprecherstimme).")
