# Running checklist — Claude Code takeover (7 Dec 2026)

Legend: DONE = merged to main with gate evidence · VERIFIED = compiled and tested in CI on the exact commit,
not yet merged · WRITTEN = code exists, not yet compiled/verified · TODO.

Rollback note: the authoring sandbox cannot push tags (git "remote end hung up", refs API 403), so no remote
`rollback-pre-*` tag exists for these merges. The pre-merge SHA is recorded instead; owner decision needed on how
rollback points should be made. Pre-merge SHAs: `b76115b4` (before M0), `789387f1` (before M1).

## M0 — handover on main
- DONE: main = `789387f1` (exams hidden, 4-tab dock, FSRS slices, rc_walk fix). RC smoke PASS 36 checks (run 47761261963);
  lint at exact baseline (41/69, 7/6, only the two allowed entries).

## M1 — real listening (merged: main = `8b0de0d1`)
- DONE: Hörbuch (LibriVox voices + Gutenberg text, ASR-aligned sentence times, labelled "nicht von Menschen angehört"):
  Zweig 12 clips, Freud 16, Kant "Zum ewigen Frieden" 3. Library/player, Diktat on real sentences, Studio + Fortschritt tile.
  Wegener dropped (0 usable clips; stays as text in Originaltexte).
- DONE: Originaltexte — 9 non-Wikipedia reading texts (Tucholsky, Gerlach, Benjamin, Weber, Kant, Einstein, Freud, Wegener,
  Rathenau) from Wikisource/Gutenberg, tap-a-word, source + licence per text, genre filter.
- Evidence for 8b0de0d1: Android CI #2711 (shards green after known-flake rerun, R8 gate green), lint at exact baseline,
  compile check #403, RC smoke #52 PASS (46 checks, includes Hörbuch + Originaltexte + Schreibaufgaben tiles).
- Open, owner decisions: ASR transcripts for podcasts without published text (Forschergeist, Uni Innsbruck, Logbuch),
  share-alike sources, Bundestag Mediathek terms (see reports podcast-sources.md / reading-sources.md).
- TODO: link/embed cards for Tier-2 sources. Hören üben (Spoken-Wikipedia audio, model-drafted questions labelled
  "modellgeschätzt"): owner approved on 7 Dec on condition that the label stays. Revised and extended to 364 questions over
  39 passages, per-question label + "Frage melden" (see 2026-12-07-hoeren-uebung-questions-review.md). Unverified until CI + emulator.

## M2 — real speaking
- DONE (merged): Hörbuch-Nachsprechen (real voice model, recording, ShadowingSessionEngine, "modellgeschätzt" acoustic note),
  result into the FSRS log.
- Batch 2 on branch `claude/brave-albattani-hqmrnd`: emulator leg for Nachsprechen in rc_walk (WRITTEN until RC smoke is green on the tip).

## M3 — FSRS
- DONE (merged): learner-visible status + rollback in Profil, pronunciation reviews logged, store lock + atomic writes,
  "Alle Lerndaten löschen" removes fsrs/diagnostics/prefs.
- TODO: visual acceptance of the Profil FSRS group; investigate `FsrsPersonalizerTest.mismatchedLearnerImprovesAtFullStage`.

## M4 — bug sweep / gap audit (report: audit-m4.md)
- DONE (merged): fake "record" button replaced, placement retake keeps history, backup rules, essay survives recreation,
  "modellgeschätzt" on writing feedback and Hören üben, writing evaluator sees the full task, Hören free response wired,
  exam routes guarded, "Prüfungssprint" typo, placement option shuffle (key was A for 16/19).
- Batch 2 (branch, WRITTEN until CI is green on the tip): system back leaves Hörbuch/Originaltexte sub-views, offline state for the
  in-app article WebView, placement copy (real pillar titles, count from data), Story player labelled "Synthetische Stimme (KI)",
  Whisper model download no longer cut off by a fixed 5-minute deadline (size cap + stall timeout remain).
- TODO / owner decisions: paywall still sells the exam (private distribution), exam-formatted practice policy, placement CAT /
  score range, backup export/import, resumable (range) Whisper download.

## M5 — design polish
- TODO.

Exams stay hidden (`ExamFeature.enabled = false`). No exam content is built.
