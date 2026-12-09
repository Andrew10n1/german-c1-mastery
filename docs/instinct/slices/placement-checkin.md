# Slice placement-checkin (9 Dec 2026)

Branch `claude/placement-checkin`. Role: learning engine + Compose UI.

## What changed
1. **Response log** (`domain-engine/.../PlacementResponseLog.kt`). Every placement and check-in answer appends one line to
   `filesDir/progress/placement_responses.tsv`: time, kind (`placement`/`checkin`), seed, item id, chosen index, correct,
   response ms (-1 unknown), theta/se before, theta/se after, answer number. Written from `MainViewModel.logPlacementResponse`
   (IO, guarded). Nothing reads it for scoring; it exists so item difficulty can be calibrated against real answers later.
   Response time restarts if the process was killed between question and answer.
   - Backup: the file sits in `filesDir/progress`, which backup schema 2 already lists as an OPTIONAL directory
     (docs/design/backup-format.md), so it is backed up and restored with the level history; "Alle Lerndaten löschen" removes
     it. Backup scope was NOT changed. If the owner wants the log excluded, move it to its own directory.
   - Size: about 100 bytes per answer, no rotation (append-only on purpose).
2. **Check-in** (`CheckIn.kt`, route `checkin`, `PlacementScreen(checkIn = true)`). Same CAT engine, 12-16 questions,
   one per pillar minimum, `PlacementCat.Config.avoidItemIds` de-prioritises items from the response log (unseen preferred
   per pillar; seen only when a pillar has nothing unseen). Result appends one point to `level_history.tsv` (the Verlauf
   level line). It does NOT call `applyPlacementResult` and does not touch the placement flag or pillar masteries (owner
   decision open: should a check-in ever update the learner model?). Own draft slot, so a half-done check-in does not clash
   with an unfinished placement.
3. **Entry point**: card "Check-in" on Fortschritt (`CheckInCard.kt`), shown only when the latest level measurement is 28 or
   more days old. No notification. Hidden when there is no baseline placement yet.
4. **Uncertainty**: `CheckIn.rangeSentence` (80 % interval theta +- 1.28 se mapped to bands) on the placement/check-in
   result (`placement_confidence_range`) and in the Verlauf level summary.

## Tests run
CheckInTest 12, CheckInCardTest 6, ProgressChartsTest 4, PlacementCatTest 23, FortschrittCoverageTest 1, PlacementScreenLogicTest 3 (all pass; PlacementCat/Fortschritt/Logic ran on the pre-final tree, only ProgressCharts + test files changed after).
plus regression `PlacementCatTest`, `ProgressChartsTest`, `FortschrittCoverageTest`, `PlacementScreenLogicTest`.

## UNVERIFIED (needs emulator / real phone)
- The route `checkin` end to end (card tap, 12-16 questions, result, back to Fortschritt); card appears only with a 28-day-old
  `level_history.tsv` line.
- Process-death resume of a check-in draft; response log lines on a real device.
- rc_walk.py does not reference placement or Fortschritt card strings; no change was needed.

## UI strings for editorial review
- "Check-in", "Zeit für ein kurzes Check-in?", "Deine letzte Niveau-Schätzung ist N Tage alt. Das Check-in dauert etwa 12 bis 16
  Fragen und trägt einen neuen Punkt in deine Verlaufslinie ein. Schon gesehene Fragen kommen nach Möglichkeit nicht wieder.",
  "Check-in starten"
- "DEIN CHECK-IN · SCHÄTZUNG", "Zurück zu Fortschritt"
- "Das Check-in ergänzt nur deine Verlaufslinie. Deine Übungsplanung ändert es nicht, und weil es kürzer ist als die erste
  Einstufung, ist die Spanne größer."
- "Vorläufig. Für mindestens einen Bereich fehlt noch eine Antwort."
- "Mit etwa 80 % Sicherheit liegst du innerhalb von X." / "... zwischen X und Y."
