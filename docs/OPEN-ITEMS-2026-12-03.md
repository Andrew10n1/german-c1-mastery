# Open items (3 Dec 2026, Berlin, Instinct)

> **Update (5 Dec 2026 (Berlin), Instinct):** superseded by [OPEN-ITEMS-2026-12-05](OPEN-ITEMS-2026-12-05.md). The merge queue below is out of date: only lane L stability, lane N and lane J are still ahead of `main`.


Supersedes [OPEN-ITEMS-2026-12-02.md](OPEN-ITEMS-2026-12-02.md). Closed since then: the merge of `feat/editorial-local` (on `main`), the inner session step cards (Lane J ivory cards), Entdecken fallback-hero credit. Bibliothek empty meta was not re-checked.

## Needs the owner
- Mastery-model change from lane G (repeated correct answers on known templates): unapplied.
- Foreign keys and migrations: deferred until a device migration test exists.

## Decided, not yet on `main`
- The Wortschatz entry leads to Vokabelkarten, the single saved-words training home (decision relayed 3 Dec 2026; routing change is with the audit-fix lane, copy with Lane M).

## Merge queue (CI on the exact merge commit first)
Lane A end screen, Lane L (`a6dbf9eb`), Lane P (`e446466f`), Lane M chunk 2, Lane N chunk 1. Lane K is parked until Lane H's Diktat fix. Lane J waits for its redesign report.

## Verification gaps
- No device pass since the redesign. Run `device-smoke.yml` on `main` and record the result: process-death resume, cold-start deep links, state consistency across Heute, Entdecken and Bibliothek, back-stack after the debrief.
- Pilot-b screenshot shard had a 40-minute hang on 2 Dec (fixed by Lane I in `0adbf48d`); watch for a repeat.
- Studio, Bibliothek and Lesesaal have no pixel coverage in CI yet (audit-fix lane).

## Bugs and polish (bug scan, lane L)
- `UebenHubScreen.kt:253` uses `checkModule!!` on state read inside `remember`; replace with a local val.
- About 40 on-screen lines say "fehlgeschlagen" or "konnte nicht" while the rule is no error wording on main screens. Needs a wording pass in a calm tone.
- Hardcoded gold `0xFFF1C987` should use Ember (audit-fix lane).
- Legal page placeholders, podcast empty waveform, "goal reached" contradiction (audit-fix lane).
- Photographer names for the Pexels photos are not recorded. Lesson art is place-photo crops, so units share imagery.
- Accessibility: 35 images have `contentDescription = null`; check which are clickable.

## Content and review
- DaF reviewer sign-off for content rows marked machine-reviewed (see [machine review](qa/machine-review-2026-12-02.md)).
- Register-Leiter has few ladders; Lane K owns content growth.
- MASTER-SPEC §05 and §47.1 body rewrite to the four-destination IA (audit-fix lane).
