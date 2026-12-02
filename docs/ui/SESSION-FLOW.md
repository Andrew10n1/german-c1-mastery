# Daily session flow (2 Dec 2026, Instinct)

Observed on the emulator (run 46951150662, head 56dbb839) via `tools/emulator/session_walk.py` (on branch `feat/editorial-local`).

1. Heute: button "Jetzt eintauchen · 15 Min" starts the session.
2. Session cover: kicker (pillar and phase), serif title from the lesson, one briefing sentence, "TEIL 1 / 4 · ≈ N min" structure line, "Beginnen". Exit control `session_cover_exit`.
3. Steps (player): header with progress and "Tag x' / y'" pill, phase ribbon, "Warum dieser Schritt?" toggle, Pause / Tipp / Überspringen row, waveform, then the step card (visual lesson deck, source reading, speaking prompt and others via `VisualSessionBeat`). The cream button "Weiter zum nächsten Schritt" advances.
4. Debrief: "Session geschafft" card, "SESSION DEBRIEF", "GELERNT & GEÜBT", "DEIN COACH HAT BEOBACHTET", "C1-TRAJEKTORIE", button "Zurück zur Übersicht". While the coach has no result the cards show a text line only (grey placeholder bars removed, 2 Dec 2026).

## Fixes
- Beat-scoped effects are keyed by active beat id plus completed and skipped counts, so a skipped or finished beat resets cleanly. The resume-load key is unchanged on purpose.
- `!!` removed from SessionPlayerScreen, VisualSessionBeat, VisualLessonDeck, ProfileScreen.
- Lesson deck copy no longer names a level ("So sagst du es im Alltag", "So klingt es präziser").
