---
id: current-state-2026-12-03
type: status
---

# Current product and implementation truth, 3 Dec 2026

> **Update (5 Dec 2026 (Berlin), Instinct):** superseded by [CURRENT-STATE-2026-12-05](CURRENT-STATE-2026-12-05.md). Corrections: Werkzeuge has eleven tiles, not six; lane A, lane M chunk 2 and lane P are merged; the design is partly the night-studio system; CI now runs and is green on `40e2a3b`.


Written 3 Dec 2026 (Berlin) by Instinct. Supersedes [CURRENT-STATE-2026-12-01.md](CURRENT-STATE-2026-12-01.md) (which stays as the 1 Dec record). Base: `main` at `cfaa57a9`. Read-only review of the repository, the Actions run history and the lane reports. No emulator, no device, no APK.

**One-line truth:** the 2 Dec Tageslicht redesign and Lane A to H work are on `main` and CI on `main` is green on recent heads. Everything the learner sees is verified by Robolectric renders and unit tests on CI only. Nothing has been checked on a device since the redesign, and several lane branches carry work that is not merged.

## What changed since the 1 Dec snapshot

- **CI is working again.** The 1 Dec snapshot said CI had been red since 26 Nov for runner memory. CI now runs on GitHub-hosted 16 GB runners (since 30 Nov), the gate is split into script checks plus three unit shards, and recent `main` runs are green (for example 47038119651 and 47067354075 on the screenshot shards after one rerun). Remaining failures seen on 3 Dec were infrastructure (Maven Central HTTP 429 on Robolectric jars) or teardown timeouts, both handled in the [session log](changes/2026-12-03-session-log.md).
- **The redesign is merged.** `feat/editorial-local` (Tageslicht) reached `main` as `ffca04ec`. The [design system](design/DAYLIGHT-DESIGN-SYSTEM.md) and [navigation map](ui/NAVIGATION-MAP.md) describe it. Their "not merged" headers were corrected on 3 Dec.
- **Lanes A to H, I, J and M (chunk 1) are on `main`** (see below). Lane H's later bisect/diagnostic commits are not.
- **Mascots are gone** from every screen (lanes E and F). Profil has no mascot, with a test.

## Design language: stated direction versus `main`

Stated direction (owner decisions of 3 Dec 2026, relayed by the integrator, not verified here): dark premium, with charcoal surfaces, ivory serif type and an Ember accent. On `main` the implemented system is still Tageslicht ([design system](design/DAYLIGHT-DESIGN-SYSTEM.md)): night-plum surfaces, a global 22 percent night scrim, Bodoni Moda italic, Instrument Serif and Inter. Session and end-screen work on lane branches already moves to charcoal and the night-plum is being phased out. The design-system document describes `main`; it will be rewritten once the charcoal language is merged.

## Shell and screens on `main`

Four dock items: Heute, Entdecken, Studio, Bibliothek. Sub-routes: Lesesaal, Fortschritt, Roadmap, AI training, Coach, Profil, Speak, Listening, Writing, Üben, Prüfung, Placement, Story (two forms), Session, Debrief, Paywall, Legal, Flashcards, and the six tool routes (`fehler_journal`, `wort_sichtungen`, `diktat`, `register_leiter`, `srs_prognose`, `wochen_brief`). Route table: [NAVIGATION-MAP](ui/NAVIGATION-MAP.md).

| Area | State on `main` |
|---|---|
| Heute | Cover with focus title, start button, day dots. Masthead scales to viewport width (320 dp clipped the last letter before `bafa5b1c`). Cover fits small phones with the CTA visible (Lane I, `0adbf48d`). |
| Session player | Step rail in the header, friendly step titles on the cover (Lane J), ivory exercise cards for idea deck, snap puzzle, dialogue, speaking and listening episode (Lane J, `e0aeb803`, `80f8face`), vocabulary as one word card at a time. |
| End screen (debrief) | One combined debrief: check, "Session geschafft", minutes, steps, best score, skill bars, coach feedback card, errors and corrections, **Weiter** docked at the bottom (Lane A). A second, more visual redesign is in progress on the lane branch. |
| Studio, Bibliothek, Entdecken | Lane C pass (Heute, Entdecken, Bibliothek). Entdecken shows a fallback-hero credit (Lane I). |
| Fortschritt | Title leads; week dots announce weekday and state and shrink on narrow phones; Werkzeuge section links the six tools. |
| Vokabelkarten | Lane M chunk 1: Lingvist-style cloze cards, Leitner scheduling, Studio entry, real vocabulary only. |
| Werkzeuge | Six tools from Lane H, with the audit fixes (journal write path and hardened store, Diktat audio and case scoring, Wochen-Brief real inputs, Wort-Sichtungen inflection matching, SRS-Prognose label and capacity, Register-Leiter ladders). |
| Grammar | Lane D: grammar topic modules. Lane J: a drawn diagram per idea-deck archetype. |

## Engine and data

- Learning loop proven end to end by Lane B tests (queue tests run with a watchdog). Session end calls `concludeStintAndAdapt`, then persists the post-session adaptation and the coach debrief.
- Database: Room version 26. **No foreign keys and no new migration** until a device migration test exists ([deferral note](changes/2026-12-03-foreign-keys-deferred.md)). The mastery-model change from lane G stays unapplied until the owner decides.
- Reduced motion was removed app-wide on 2 Dec 2026 ([note](changes/2026-12-02-reduced-motion-removal.md)).

## Not on `main` (lane branches, 3 Dec 2026)

- `feat/lane-m-lingvist`: Vokabelkarten chunk 2 (saved words as the priority deck, grades written back to engine SRS, dark theme). CI 47069490065 was running at writing.
- `feat/lane-p-flow`: removal of the dead `werkstatt` route (`f26a5163`) and persisted stint offset across process death (`e446466f`). CI 47069708317 was running.
- `feat/lane-l-stability` (`a6dbf9eb`, CI 47042481643 green): German-only user messages (`userFacingGerman`) and feed fetch cancellation. Merge candidate.
- `feat/lane-a-session`: visual-led end screen redesign.
- `feat/lane-i-audit-fixes`, `docs/lane-l-readme-overhaul` (this documentation pass).
- Lane H: bisect and diagnostic commits for a Diktat idle hang. Not for merge.

## Verification state (honest)

- **Tested on CI:** unit shards and screenshot shards on `main` heads, run ids in the [session log](changes/2026-12-03-session-log.md). The shard test counts quoted by the integrator (516, 559 and 655 tests on run 47065879926) were relayed, not re-read from the logs by this pass.
- **Rendered on CI (Robolectric, not a device):** debrief, header rail, Heute, Fortschritt, session cards, Vokabelkarten.
- **Not verified on a device:** anything. The 1 Dec device-pass items remain open. Process-death resume, cold-start deep links and back-stack after the debrief are covered only by static reading until `device-smoke.yml` has been run and reported.
- **Not a certification:** mastery and CEFR figures are learning signals.

## Corrections to older documents (3 Dec 2026)

- [DAYLIGHT-DESIGN-SYSTEM](design/DAYLIGHT-DESIGN-SYSTEM.md) and [NAVIGATION-MAP](ui/NAVIGATION-MAP.md) said the redesign branch was not merged. It is on `main`.
- README previously described an Obsidian and Antique Gold palette and a failed self-hosted CI. Both are replaced; the palette in force is Tageslicht.
- [OPEN-ITEMS-2026-12-02](OPEN-ITEMS-2026-12-02.md) is superseded by [OPEN-ITEMS-2026-12-03](OPEN-ITEMS-2026-12-03.md).
- MASTER-SPEC §05 and §47.1 still describe the five-hub navigation. The rewrite is owned by the audit-fix lane and is not done here.
