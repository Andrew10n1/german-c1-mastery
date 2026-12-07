# Running checklist — Claude Code takeover (7 Dec 2026)

Legend: DONE = merged to main with gate evidence · VERIFIED = compiled and tested in CI on the exact commit,
not yet merged · WRITTEN = code exists, not yet compiled/verified · TODO.

## M0 — handover on main
- DONE: main fast-forwarded to `789387f1` (exams hidden, 4-tab dock, FSRS slices, rc_walk fix).
  Evidence: RC smoke PASS 36 checks (run 47761261963); CI run 47761259160 green except lint at exact
  baseline (41/69, 7/6, only the two allowed entries); shard 1 passed after rerun (Robolectric Maven fetch, known non-code red).
- NOTE: pre-merge main was `b76115b4`. The sandbox cannot push tags (git "remote end hung up", refs API 403), so the
  remote tag `rollback-pre-exams-hidden` does not exist; the SHA is recorded here instead. Owner decision needed on rollback points
  before any further merge.

## M1 — real listening (Hörbuch)
- VERIFIED (compile check green on f277044e): loader, player wrapper, library/player screen, Studio + Fortschritt tile, route, rc_walk leg.
- WRITTEN (CI pending on e1ae0c01): Hörbuch-Diktat, Hörbuch-Nachsprechen entry, Diktat-bank miss wiring.
- Content: 12 Zweig clips + Freud lectures, real LibriVox voices, Gutenberg text, sentence timings by ASR (labelled "nicht von Menschen angehört").
- TODO: more works and registers; non-audiobook sources (podcast/radio/talks, Wikinews/Wikisource/§5 UrhG reading) once source checks are in;
  label question for the 156 existing model-drafted Hören-üben questions ("modellgeschätzt", owner approval) — flagged, nothing deleted.

## M2 — real speaking
- WRITTEN: Hörbuch-Nachsprechen (real voice model, recording, ShadowingSessionEngine, "modellgeschätzt" acoustic note), result into the FSRS log.
- TODO: emulator leg, tests for hoerbuchShadowItems.

## M3 — FSRS
- WRITTEN, merged into the working branch (e1ae0c01): learner-visible status + rollback in Profil, pronunciation review logged.
- TODO: CI verification; failing `FsrsPersonalizerTest.mismatchedLearnerImprovesAtFullStage` (existing); "Alle Lerndaten löschen" does not remove filesDir/fsrs.

## M4 — bug sweep / gap audit
- TODO: agent report pending, then fix P0/P1.

## M5 — design polish
- TODO.

Exams stay hidden (`ExamFeature.enabled = false`). No exam content is built.
