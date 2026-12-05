---
id: current-state-2026-12-05
type: status
---
# Current state, 5 Dec 2026 (Berlin), Instinct

Supersedes [CURRENT-STATE-2026-12-03](CURRENT-STATE-2026-12-03.md). Base: `main` at `40e2a3b`. Feature-by-feature description: [APP-GUIDE-2026-12-05](APP-GUIDE-2026-12-05.md). Precedence when docs disagree: current code on `main`, then the latest dated owner decision, then this page, then QA records, then older snapshots.

## Facts (source-read on `40e2a3b`, 5 Dec 2026)
- App 1.2.6 (versionCode 8), Room database version 26, dock Heute, Entdecken, Studio, Bibliothek.
- `main` includes: session and debrief (lane A), Vokabelkarten from saved words (lane M), flow cleanup with `werkstatt` removed (lane P), audit fixes (lane I), both exam Modelltest screens, FSRS scheduler at 100 percent rollout, grammar bank, speaking personas, the partial night-studio design, and the human-source tools (Diktat mit Aufnahmen, Satzordnung, Bundestag Sprechen).
- Fortschritt > Werkzeuge has eleven tiles (not six).
- The 750-entry collocation bank was removed on 4 Dec 2026.
- Still ahead of `main` and not in the app: lane L stability (1 commit), lane N Heute progress (16), lane J sessions (2), and the other `feat/*` and `fix/*` branches listed in the app guide.

## Proof
- CI on `40e2a3b`: Android CI run 47503313646 success (script checks, 3 unit shards, androidTest compile; lint and R8 gate skipped), compile check 47503313544 success, emulator smoke 47499351441 success (tab walk only).
- Old notes saying "UNCOMPILED until CI" refer to commits that are now inside this green head. That means they compile. It does not mean any feature was tested by name or seen on a device.
- Not done: physical-device run, TalkBack pass, human review of content, engine recalibration, release check.

## Labels that stay true
- Engine not recalibrated.
- Content written by Instinct is not human-reviewed.
- Speech audio was checked by recognition, nobody listened.
- Screenshots workflow on `shots/s4-renders` mostly fails or was cancelled on 5 Dec, so no current render set exists.
