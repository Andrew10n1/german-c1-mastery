# Heute / Fortschritt / Welcome editorial pass (7 Dec 2026, UX audit B2 + B8)

Status: written blind (no Android SDK in the authoring session). Nothing here is compiled, unit-run or
emulator-verified; CI and `rc_walk` are the gate. Owner constraints applied: one accent (violet), gold only for a
streak day, a streak numeral of 3+ days, a reached goal, and "Gefestigt" mastery; no per-skill hues in new UI;
exams stay hidden; PlacementScreen untouched.

## What changed
- **Heute cover** (`HeuteCover.kt`, `CoachHomeScreen.kt`, new `HeuteEditorial.kt`): photo cover and giant "Heute"
  kept. New: goal ring (violet, gold once the goal is reached), caption, gold streak line, Mo-So week strip,
  resume row above the start button, "Fortschritt" pill (replaces the HH:mm clock text) and a Profil button.
  The duration chooser is now a bottom sheet ("Wie lange heute?") opened from the chip "Dauer: N Min" under the
  start button. Secondary blocks (Mein Mix, next step, coach card, open mistakes, why) sit in one section
  "Heute im Detail" below the route.
- **Fortschritt** (`FortschrittScreen.kt`, `DuInsights.kt`): hero with streak numeral (gold from 3 days) beside the
  goal ring and a labelled 7-day strip; "Dein Rhythmus" is a 7-column bar chart (activities per day, gold = streak
  day); the Sprachprofil rows show mastery in words (Erste Belege / Im Aufbau / Stabil / Gefestigt) plus the
  evidence count and three pips. No percentages. Thresholds live in `masteryLevel` (presentation choice).
- **Welcome** (`SonareWelcomeScreen.kt`): editorial entrance, optional daily-goal card (10 / 20 / 30 Min, nothing
  pre-selected). A choice is persisted through `MainViewModel.setDailyGoal`, the path the Profil goal knob uses.
- **Day maths** is java.time-free (the app has no desugaring): local epoch days, same convention as
  `DiagnosticController`. This also removes the old `java.time` calls in `CoachHomeScreen`, `HeuteCover` and
  `FortschrittScreen`, and fixes `StreakCalendarCard` anchoring "today" a day early east of UTC.

## Tags and strings kept (rc_walk)
`start_session_btn`, "Jetzt eintauchen · N Min" / "Geschichte entdecken" / "Ziel erreicht · weiter üben?",
`resume_session_btn` ("Unterbrochene Session fortsetzen"), `heute_action_fortschritt`, `heute_streak_row`,
`duration_15..60`, `duration_plan_note`, `heute_why_toggle`, `sonare_welcome_start` ("Sonare öffnen"),
"SPRACHEN FÜR DAS ECHTE LEBEN", dock labels. `tools/emulator/rc_walk.py` needs no change.

## New tags
`heute_duration_chip`, `heute_duration_sheet`, `heute_duration_done`, `heute_action_profil`, `heute_goal_ring`,
`heute_week_strip`, `heute_minutes_line`, `heute_detail_section`, `fortschritt_rhythm_chart`,
`fortschritt_streak_numeral`, `fortschritt_mastery_row`, `welcome_goal_card`, `welcome_goal_10/20/30`.

## Tests
`HeuteEditorialLogicTest` (pure), `HeuteCoverSemanticsTest` (Compose: sheet open/close, Profil/Fortschritt,
resume row, ring/strip descriptions, rhythm chart, welcome goal), `HeuteFortschrittPreviewShotTest`
(BEAT_SCREENSHOTS only). `RealContentShotTest` and `RedesignShotTest` now assert `heute_duration_chip` instead of
`duration_25` (the chooser is no longer on the page).
