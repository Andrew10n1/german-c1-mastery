# Track H3 UI: shadowing session flow wired to ShadowingSessionEngine (6 Dec 2026, Berlin, Instinct)

- NativeShadowingCard now runs as a guided multi-cue session: every scored
  attempt feeds ShadowingSessionEngine.scoreCue (coverage + word-level,
  model-estimated pronunciation feedback) and is kept per cue index.
- New UI (no existing testTag or asserted string changed): the engine's
  honest verdictDe under the coverage line, a session progress line
  ("Abschnitt X von Y · Z bewertet"), and an end-of-session summary
  (completed/total, mean coverage, top FOCUS words, honesty note) once every
  cue has a scored attempt.
- The pronunciation part stays labelled "modellgeschätzt" via the engine's
  ACOUSTIC_NOTE_DE; without alignment evidence the verdict says only
  transcript coverage was scored. Nothing is presented as human judgement.
- SpeakHomeScreen: the stale "keine Aussprachebewertung" suffix removed
  (wrong since H2's labelled check); comment updated.
- No content JSONs, no assets, no test strings touched.
