# Premium immersive redesign (11 Dec 2026)

Goal (owner, 11 Dec 2026): transform the whole app into a premium, immersive, visually striking experience.

Direction: dark cinematic editorial, built on the existing Sonare tokens (`SonareColor`, `SonareType`,
`SonareMotion`). No new hues in slice 1; depth, atmosphere and motion come first.
Colour literals are scattered (see `docs/changes/2026-12-10-design-system-consolidation.md`), so a palette
change waits until they route through the tokens.

## Slices (one branch each, CI + emulator smoke before merge, `rc_walk.py` updated with every UI change)
1. Foundation: `SonareCinema` primitives (glass, glow, photo scrim, hero wash). Additive, nothing adopts them yet.
2. Heute: hero cover, daily session start, glass dock.
3. Session player and debrief.
4. Entdecken and the article, audio and video readers.
5. Studio, practice rooms, Vokabelkarten, Bibliothek.
6. Coach, Profil, Fortschritt, polish pass.

Status of visual acceptance is reported per slice as in `docs/quality/VISUAL_ACCEPTANCE.md`.
