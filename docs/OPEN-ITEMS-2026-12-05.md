---
id: open-items-2026-12-05
type: status
---
# Open items, 5 Dec 2026 (Berlin), Instinct

Supersedes [OPEN-ITEMS-2026-12-03](OPEN-ITEMS-2026-12-03.md). Base `main` at `40e2a3b`.

## Merge queue (ahead of `main`)
Lane L stability (1), lane N Heute progress (16), lane J sessions (2), and the content, engine and UI branches listed in [APP-GUIDE-2026-12-05](APP-GUIDE-2026-12-05.md). Lane A, lane M chunk 2 and lane P are already merged and are no longer open.

## Verification
- No physical-device run. Emulator smoke only opens the dock tabs.
- No named test or device proof for individual features. Green CI means the code compiles and the unit shards pass.
- Lint and the R8 benchmark gate were skipped on the last green run.
- Android CI run 47502351577 on `8e01fb7` failed once while 47499045290 on the same commit passed, so check for a flaky test.

## Content
- Content written by Instinct needs human review: exam mocks items, Lesen and Hören task banks, Schreibaufgaben, speaking prompts, grammar topics, placement bank.
- Audio from Spoken Wikipedia and Tatoeba was aligned by recognition. Nobody listened to it.
- Hard-coded tile labels ("77 Fragen", "40 Aufgaben") must become computed counts or be removed.

## Engine
- Recalibration with real learner data is not done.
- Re-check that `DiagnosticController` uses FSRS retrievability or confirm it still uses the legacy curve.

## Design
- Tageslicht and night-studio systems coexist. Pick one and finish it on every tab, or document the split.
- No current render set (screenshots workflow failing).

## Legal and credits
- Legal page placeholders and photographer names in the credits are open (`fix/legal-credits-text` is unmerged).
- Check that Bundestag, Spoken Wikipedia and Tatoeba credits appear in the in-app credits.

## Docs
- MASTER-SPEC sections 05 and 47.1 still describe five hubs. The owner changed this on 30 Nov 2026. Not rewritten in this pass.
- Older dated blocks keep historic claims on purpose (QA snapshots). Each now carries a banner that points here.
