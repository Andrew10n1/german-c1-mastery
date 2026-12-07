# Exams hidden from the app (7 Dec 2026, Instinct)

Owner order (7 Dec 2026, 06:42, via Main): "Stop the exams for now" and "Remove it (the
exams) from the app for now." All exam / mock-test entry points are now behind one
reversible flag. No code, content, routes or assets were deleted.

## The flag
`app/src/main/java/com/example/ExamFeature.kt` — `ExamFeature.enabled`, default `false`.
Flip to `true` to bring every entry point back exactly as it was.

## What is gated
- Studio tool grid: the "Prüfung" tile ("C1-Modelltest") is no longer listed
  (`StudioScreen.kt`). The grid simply shows five tiles; no empty slot, no dead link.
- Fortschritt > Werkzeuge: the "Prüfungstraining" row is no longer listed
  (`FortschrittScreen.kt`). All other tools (Hören üben, Schreibaufgaben, Diktat, …)
  and their counts are untouched.
- With both tiles gone, no exam route is reachable: `ROUTE_EXAM`,
  `ROUTE_EXAM_TRAINING`, `ROUTE_EXAM_MOCK`, `ROUTE_EXAM_MOCK_GOETHE` stay registered
  but unreachable.

## What was checked and left alone
- Bibliothek, Heute (next step / Tagesplan), Coach home, Entdecken, Profil, Roadmap:
  no exam/mock entry points exist there (verified by grep on 7 Dec 2026). Nothing to gate.
- The "Exam Stage" name in CoachHome/ExamStageHero is a design name for the Heute hero,
  not an exam feature; unchanged.
- The stored exam date (`examEpochDay`) is only persisted, not rendered; unchanged.
- Tests that prove the exam training entry and hub shot still run with the flag turned
  on inside the test; a new test asserts the row is gone by default.
- `tools/emulator/rc_walk.py` no longer looks for the Studio "Prüfung" tile; the deep
  exam-walk branch stays in the script, dormant, for when exams return.

## What the learner sees now
Studio has five tool tiles instead of six; Fortschritt > Werkzeuge has no
Prüfungstraining row. Everything else, including all counts, is unchanged.
