# Premium redesign: handoff (11 Dec 2026)

Owner goal: a complete, premium, immersive redesign; the app should make you say "wow" every time and be hard to put down. First batch is on `main` (fast-forward to `1876166`, no rollback tag: tag pushes returned HTTP 403 from the cloud session; rollback point is `2b32031`).

## What is on main
- `SonareCinema.kt` (ui-components, `ds/`): `sonareGlass`, `sonareGlow`, `sonareGlowLive` (draw-time alpha, no recomposition), `sonarePhotoScrim`, `sonareHeroWash`, rim and scrim brushes. Additive, same palette.
- Heute cover: overlap with the "Heute" masthead fixed (`topReserve`), photo drifts (Ken Burns), violet horizon glow breathes. Both animations use `guardedAnimateFloat` so Robolectric renders stay static.
- `AppButton` primary: lit sheen and top-lit rim. `SonareCard` (so `DsCard`): top-lit gradient fill and rim. Dock: brighter light line and a lit violet active pill.
- Debrief: score bar fills from empty with a bloom behind the score.
- Studio: lighter photo scrim, lit rims, staggered `sonareReveal` entrance. Hörbuch cover: aurora glow. Lesetexte rows: lit rim.

## Next slices (one at a time, gate per slice)
1. Session player and the practice rooms (Lesen, Hören, Sprechen, Schreiben).
2. Entdecken: article, audio and video readers (distinct, purpose-built, per `docs/quality/VISUAL_ACCEPTANCE.md`).
3. Bibliothek, Coach, Profil, Fortschritt.
4. Motion and reward pass: streak and goal moments, transitions, haptics (`SonareFeedback`). Keep `SonareTransitions` timings (a test pins them).

## Facts that save time
- Cloud sessions have no Android SDK. Use the `visual-preview` skill (edit `scripts/visual_preview_run.json`, push, pull the rendered `docs/preview/*.jpg`). Frozen renders cannot judge motion.
- Colour literals are scattered (`docs/changes/2026-12-10-design-system-consolidation.md`); change tokens in `SonareTokens.kt` only after routing them, and update `SonareTokensTest`.
- Any UI label change must update `tools/emulator/rc_walk.py` in the same slice (a Stop hook now warns).
- Lint now passes with 0 errors in every module (baseline path pinned in `app/lint-baseline.xml`); the 41/69 and 7/6 numbers in `CLAUDE.md` are stale.
- Gate: use the `sonare-merge-gate` and `ci-dispatch` skills. Workflow ids: compile 436170213, CI 425561454, RC smoke 441941171 (~35 min), previews 444192096.
- The platform "unpushed commits" Stop hook miscounts in shallow clones; trust `git ls-remote --heads origin <branch>` against `git rev-parse HEAD`.
- ~1,039 `*/build/` files are tracked in git and dirty after Gradle runs; untrack them in their own change.
