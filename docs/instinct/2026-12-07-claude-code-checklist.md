# Running checklist — Claude Code takeover (7 Dec 2026)

Legend: DONE = merged to main with gate evidence · VERIFIED = compiled and tested in CI on the exact commit,
not yet merged · WRITTEN = code exists, not yet compiled/verified · TODO.

## M0 — handover on main
- DONE: main fast-forwarded to `789387f1` (exams hidden, 4-tab dock, FSRS slices, rc_walk fix).
  Evidence: RC smoke PASS 36 checks (run 47761261963); CI run 47761259160 green except lint at exact
  baseline (41/69, 7/6, only the two allowed entries); shard 1 passed after rerun (Robolectric Maven fetch, known non-code red).
- NOTE: pre-merge main was `b76115b4`. The authoring sandbox cannot push tags (git "remote end hung up", refs API 403), so
  no remote `rollback-pre-*` tag exists; the pre-merge SHA is recorded here and in each report instead.
  Owner decision needed on how rollback points should be made.

## M1 — real listening
- VERIFIED (compile + unit tests green on e1ae0c01): Hörbuch loader, player wrapper, library/player screen, Studio + Fortschritt tile, route,
  Diktat with real clips, Nachsprechen entry, Diktat-bank misses wired to the Fehler-Journal.
- Content: Zweig (12 clips), Freud (16), Kant "Zum ewigen Frieden" (3): real LibriVox voices, Gutenberg text, ASR-aligned sentence times
  (labelled "nicht von Menschen angehört"). Wegener dropped (0 usable clips).
- WRITTEN, compiled (compile check 4c7c2322): Originaltexte — 9 non-Wikipedia reading texts (Tucholsky, Gerlach, Benjamin, Weber, Kant,
  Einstein, Freud, Wegener, Rathenau) from Wikisource/Gutenberg, tap-a-word, source + licence per text; Studio tile, rc_walk leg.
- Variety decisions pending the owner: ASR transcripts for podcasts without published text (Forschergeist, Uni Innsbruck, Logbuch),
  share-alike sources, Bundestag Mediathek terms. See scratchpad reports podcast-sources.md and reading-sources.md (summarised in the report).
- TODO: link/embed cards for Tier-2 sources; Spoken-Wikipedia-based Hören üben stays (real audio, model-drafted questions now labelled).

## M2 — real speaking
- WRITTEN, compiled: Hörbuch-Nachsprechen (real voice model, recording, ShadowingSessionEngine, "modellgeschätzt" acoustic note), result into the FSRS log.
- TODO: emulator leg for the shadowing flow.

## M3 — FSRS
- VERIFIED in CI (e1ae0c01): learner-visible status + rollback in Profil, pronunciation reviews logged.
- DONE in code: FSRS store process-wide lock + atomic writes; "Alle Lerndaten löschen" now removes fsrs/diagnostics/prefs.

## M4 — bug sweep / gap audit (report: audit-m4.md)
- Fixed: fake "record" button, placement retake keeps history, backup rules, essay survives recreation, "modellgeschätzt" on writing feedback and Hören üben,
  writing evaluator sees the full task, Hören free response wired, exam routes guarded, "Prüfungssprint" typo, placement option shuffle (key was A for 16/19).
- TODO (owner decision or larger): paywall copy (private distribution), offline WebView state, resumable Whisper download, Story TTS label,
  placement score range/CAT, exam-formatted practice policy, backup export/import.

## M5 — design polish
- TODO.

Exams stay hidden (`ExamFeature.enabled = false`). No exam content is built.
