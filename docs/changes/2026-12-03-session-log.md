# Session log, 3 Dec 2026 (Berlin), Instinct

Dated record of the lane work on 3 Dec 2026 and the CI evidence behind it. Run ids are under https://github.com/Andrew10n1/german-c1-mastery/actions/runs/. Commit times are from `git log` on `main` (Berlin). This log is a record of what was committed and run, not a fresh verification. Commits marked UNCOMPILED were pushed before a CI run.

## Lanes and what they delivered

- **Lane A, session UI.** Combined end-of-session debrief (`84149e6b`), header step rail, debrief render proof with a dedicated screenshot test (`1abd35ee`, tall-viewport shots `7c9d1680`, `66bbf0ee`), coach feedback card, reading cards, Weiter docked at the bottom (`9080eaa0`, `566ca9bb`), a diagram card that boxes only the focused node (`56d9729e`). Stint end opens the debrief once (`5296e25c`). Debrief CI: 47067890404 green. A visual-led redesign (verdict, coverage visual, one-line coach note, before/after chips, plan strip) is in progress on the lane branch.
- **Lane B, learning loop.** Queue tests parked after hanging a shard (`6f4d059d`), restored with a watchdog that reports the stuck stack (`2fcb0a45`), Continue-state test (`062007fa`). Merged as `7c49ca24` and `52432766`.
- **Lane C, screens.** Heute, Entdecken, Bibliothek (`cfde4738`, run 46985607423).
- **Lane D, grammar topics.** `bdbfded9`, run 46979585130.
- **Lanes E and F, spec passes.** Mascots removed, no-mascot result kept in the F merge (`898a2b4d`, `23786ccc`). Profil has no mascot, with a test. Week dots announce weekday and state. Nominalisation infographic lost its B2/C1 labels (C1 only rule).
- **Lane G, tests only.** About 20 invariant test files for the engine (FSRS-4, IRT and 3PL calibration, EVPM, change-point detection, planner budgets, coach debrief thresholds). No mastery-model change, no migration. Merged as `518f6bb3`, run 47003993184.
- **Lane H, new features.** Six tools: Fehler-Journal, Wort-Sichtungen, Diktat, Register-Leiter, SRS-Prognose, Wochen-Brief. Independent audit on 3 Dec found the journal had no write path and Diktat had no audio; fixed in chunks 12 to 17 (`3293964d` journal write path and hardened store, `8e2c1113` Diktat audio and Groß/Klein scoring, `9a6f9b2e` Wochen-Brief inputs, `d942fe57` inflection matching, `b7d750dd` SRS-Prognose, `d57562d4` Register-Leiter ladders). Branch proof run 47017280989 green for the first version. The branch also holds temporary bisect commits chasing a Diktat idle hang; those are not for `main`.
- **Lane I, UI round 2.** Heute cover fits small phones, Fortschritt title leads, explore fallback-hero credit, Profil primary action; six failing shot tests fixed and the 39-minute pilot-b hang removed (`0adbf48d`). Masthead scales to viewport width (`bafa5b1c`). On `main`, all six screenshot shards green after one rerun (run 47067354075, `main` at `7fd94ce4`). The first pilot-b attempt failed on Maven Central HTTP 429.
- **Lane J, session exercise cards.** Friendly cover step titles (`c6cd33e9`), idea deck comparison and recall on `DaylightExerciseCard` (`c14f9699`), vocabulary as one word card (`32391641`), ivory snap puzzle, idea deck and listening card (`e0aeb803`), ivory dialogue, speaking and episode cards with an honesty line and a drawn diagram per archetype (`80f8face`). Lane J shot test and shard (`80150125`).
- **Lane L, stability and bug scan.** Branch `feat/lane-l-stability`, commit `a6dbf9eb`, CI 47042481643 green (fast gate; lint, benchmark and screenshot workflow not run). German-only user messages, cancellation of feed fetches, and cleanup of `integ/r1` to `integ/r9` (all were ancestors of `main`). Details in [the bug-scan note](2026-12-03-lane-l-bug-scan.md).
- **Lane M, Vokabelkarten.** Chunk 1 on `main` (`b9f2bc53`, `99de378a`, shard `f98e6303`). Chunk 2 (saved words as priority deck, grades to engine SRS) on `feat/lane-m-lingvist`; CI 47069490065 on `ee5362c2` was running.
- **Lane P, one-piece flow.** Static trace of the session-end write-back (no emulator). Dead `werkstatt` route removed (`f26a5163`) and stint offset persisted (`e446466f`), CI 47069708317 running.

## CI events

- Main run 47038119560 (`8647da73`): MainViewModelPersistenceFailureTest x2, FirstInstallHomeSmokeTest and TouchTargetAuditTest failed with "MainViewModel jobs did not finish within 10000ms". The sibling run 47038119651 on the same push passed. Mitigation on `main`: teardown wait raised to 60 s (`112bbb1f`). Lane L's feed-cancellation fix targets the likely cause (a blocked feed connection that ignored cancel); one green run, not yet proven by repeats.
- Robolectric jar downloads failed on HTTP 429 from Maven Central. The pre-fetch now tries a Google mirror first, aborts stalled transfers (`518f6bb3`, `cfde4738`).
- Bibliothek expand-row test was flaky; it now alternates click styles and prints the tree on failure (`913cd881`).
- Two 19 to 25 minute unit-shard hangs were cancelled and rerun; cause not found.

## Decisions recorded today
- Foreign keys and new migrations deferred ([note](2026-12-03-foreign-keys-deferred.md)).
- Wortschatz entry to lead to Vokabelkarten.
- Branch cleanup: `integ/r1` to `integ/r9` deleted; `integ/r10` to `integ/r13` and all other branches kept.

## Documentation pass (this entry)
README rewritten, [current state](../CURRENT-STATE-2026-12-03.md) and [open items](../OPEN-ITEMS-2026-12-03.md) added, stale "not merged" headers corrected in the design system and navigation map, route table extended, traceability dated note added. MASTER-SPEC §05 and §47.1 body text not touched (audit-fix lane).

## Lane L chunk 2 (calm wording)
Branch `fix/lane-l-calm-wording`: 76 failure strings replaced with a calm neutral line, raw exception text removed from user messages. See [the change note](2026-12-03-lane-l-calm-wording.md).
