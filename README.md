# Sonare German C1 (German C1 Mastery)

Sonare is a visual-first language-learning product. **Sonare German C1** is its first product: an Android app (Kotlin, Jetpack Compose) that takes an advanced learner to functional C1 German for real work and life in Germany. It is not Goethe exam prep. It is one app for reading, listening, speaking, writing, grammar and vocabulary, steered by an adaptive coach that decides what to learn next from the learner's own evidence.

*README rewritten 3 Dec 2026 (Berlin) by Instinct and corrected 5 Dec 2026 (Berlin) by Instinct against `main` at `40e2a3b`. It describes what is on `main`. Work that exists only on a lane branch is listed as such. Checked so far: CI compile and unit tests, and an emulator tab walk in CI. Nothing here has been checked on a physical device. Full guide: [App guide, 5 Dec 2026](docs/APP-GUIDE-2026-12-05.md).*

**Product identity:** Languages for real life.
**Platform:** Android (minSdk 24), Kotlin, Jetpack Compose. App version `1.2.6` (versionCode 8).
**Language of the product:** German UI, du-form, C1 only (no B2/C2 labels anywhere).

## What the app is today

### Four destinations

| Dock item | What it holds |
|---|---|
| **Heute** | The day: a cover with today's focus, the start button for the daily session, streak and day dots, the due-review badge. |
| **Entdecken** | Authentic German sources (press, video, podcast) with provenance, photo credits and licensed fallback art. |
| **Studio** | The practice rooms (Lesen, Hören, Sprechen, Schreiben), Üben, Prüfung and the tool rows, including Vokabelkarten and the Werkzeuge list. |
| **Bibliothek** | Saved words and texts, collections, filters, and the Lesesaal reading room. |

Coach and Profil open from the Studio header buttons and from Heute. Fortschritt, Coach, Profil and the roadmap are sub-routes that light a parent dock item. The immersive screens (session, reader, players) own the whole viewport and hide the dock. Route table: [navigation map](docs/ui/NAVIGATION-MAP.md).

### Tagesplan: the daily session

The core loop is a duration-aware session built by `DailySessionPlanner` from learner evidence, weekly rhythm and available authentic content. It runs as a sequence of **beats** (reading anchor, vocabulary, grammar idea deck, snap puzzle, listening, speaking, writing, situation work) inside the session player, with a step rail in the header. Each beat writes evidence back (SRS grades, reading progress, quiz probes, writing and speaking assessments). Ending a session opens one combined debrief: the verdict, minutes, steps and best score, skill bars, the coach card, and errors with their corrections, then **Weiter**.

Authentic content comes first: for each unit the session anchors on a real publisher text, and the AI-written passage stays visible but labelled as support. Listening and speaking content that is synthetic is labelled honestly. Details: [session flow](docs/ui/SESSION-FLOW.md), [authentic-content-first curriculum](docs/changes/2026-12-01-authentic-content-first-curriculum.md).

### Visual learning

Learning is led by pictures and drawn structure, not by text blocks: infographic lessons, a drawn diagram per grammar idea-deck archetype, one-word vocabulary cards, story scenes, vocabulary maps and writing-structure visuals (module `ui-visual-learning`). The design language is **dark premium**: charcoal surfaces, ivory serif type and an Ember accent, with full-bleed photographs and no people, no mascots, no lime and no error wording on main screens. That is the stated direction (owner decisions of 3 Dec 2026, relayed). What `main` actually has today is the **Tageslicht** system from 2 Dec: night-plum surfaces under a global 22 percent night scrim, ivory type (Bodoni Moda italic for display, Instrument Serif for reading, Inter for labels) and the Ember accent. The session cards and the end screen are being moved to charcoal on lane branches; the night-plum is being phased out. Minimum text size is 11 sp. Source of truth: [design system](docs/design/DAYLIGHT-DESIGN-SYSTEM.md).

### Vocabulary and Vokabelkarten

Words saved while reading, watching or listening keep their source sentence and URL and feed the spaced-repetition schedule (FSRS-4 scheduler plus a review prioritizer). **Vokabelkarten** (route `flashcards`, entry in Studio) is the Lingvist-style card trainer: cloze cards with a key-word fallback, drawn from real vocabulary only (year cards, collocation bank, active vocabulary). Grades are Leitner-scheduled. The follow-up that merges saved words into the deck is merged on `main` (corrected 5 Dec 2026, Instinct). The collocation bank named above was removed on 4 Dec 2026.

### Coach and adaptive engine

The coach (`DiagnosticController`, `domain-engine`) tracks mastery per skill with Bayesian and IRT-style calibration, schedules reviews, picks the next lesson and writes a debrief with strengths and next steps. Mastery and CEFR figures are learning signals, not certification. See the [adaptive engine guide](docs/engine/adaptive-engine.md).

### Werkzeuge (eleven tiles, corrected 5 Dec 2026, Instinct; the list below names the first six, the full table is in the app guide)

Reachable from Fortschritt: **Fehler-Journal** (recurring mistakes, fed by quiz picks, the puzzle and writing transformations), **Wort-Sichtungen** (your saved words found in current feeds, with inflection matching), **Diktat** (dictation with app TTS audio, noun capitalisation scored), **Register-Leiter** (colloquial, neutral and formal ladders, marked machine-reviewed), **SRS-Prognose** (7-day review load for saved words) and **Wochen-Brief** (weekly coach letter from real sessions, minutes, words and mistakes). Change note: [Lane H new features](docs/changes/2026-12-02-lane-h-new-features.md).

## Repository layout

Gradle modules: `app` (screens, navigation, ViewModels), `core-model`, `core-diagnostics`, `data-local` (Room, database version 26), `data-resource-api`, `data-app` (curriculum loaders, feeds, backup), `ai-api`, `ai-gemini`, `domain-engine`, `domain-vocabulary`, `audio-app`, `ui-components` (design system), `ui-media` (video and podcast players), `ui-visual-learning`, `macrobenchmark`. Architecture notes: [app architecture](docs/architecture/app-architecture.md), [data flow](docs/data/data-flow.md).

## Start here (documents)

| Document | What it is for |
|---|---|
| [App guide, 5 Dec 2026](docs/APP-GUIDE-2026-12-05.md) | Every tab, feature and content set, with what is verified and what is not |
| [Current state, 5 Dec 2026](docs/CURRENT-STATE-2026-12-05.md) | What is on `main`, proof, open labels (supersedes 3 Dec) |
| [Open items, 5 Dec 2026](docs/OPEN-ITEMS-2026-12-05.md) | The current to-do list (supersedes 3 Dec) |
| [Current state, 3 Dec 2026](docs/CURRENT-STATE-2026-12-03.md) | What is on `main`, what is on lane branches, how it was verified, open items |
| [Session log, 3 Dec 2026](docs/changes/2026-12-03-session-log.md) | Dated record of the day's lane work and CI runs |
| [Open items, 3 Dec 2026](docs/OPEN-ITEMS-2026-12-03.md) | Superseded |
| [Design system](docs/design/DAYLIGHT-DESIGN-SYSTEM.md) | Palette, type, surfaces, screens, owner rules |
| [Navigation map](docs/ui/NAVIGATION-MAP.md) | Dock, routes, parents, back-stack rules |
| [Master specification](docs/MASTER-SPEC.md) | Requirements baseline. The four-destination shell supersedes its §05 and §47.1 wording; the rewrite of that body text is assigned to the audit-fix lane |
| [Master-spec traceability](docs/qa/master-spec-traceability.md) | Requirement-level status with dated evidence |
| [Spec status per section](docs/qa/SPEC-STATUS-2026-12-02.md) | Counts per spec section, from the traceability table |
| [Documentation index](docs/README.md) | Every guide, by area |
| Older snapshots | [30 Nov](docs/CURRENT-STATE-2026-11-30.md), [1 Dec](docs/CURRENT-STATE-2026-12-01.md): historical, superseded |

## Build, test and CI

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

CI (`.github/workflows/ci.yml`, "Android CI") runs on GitHub-hosted `ubuntu-latest` (16 GB). It runs on every push to `main`, on pull requests and on `workflow_dispatch`. Jobs: script checks; unit tests split into three shards (the app test classes are divided round-robin) plus the androidTest compile; and, with the `full` input or on pull requests, Android lint and the macrobenchmark R8 gate. `screenshots.yml` renders the Robolectric screenshot shards (legacy, pilot-a, pilot-b and one shard per lane that adds a render test). `device-smoke.yml` is the emulator smoke workflow.

Known CI behaviour: shards can fail on HTTP 429 from Maven Central while fetching Robolectric jars (the pre-fetch tries a Google mirror first and aborts stalled transfers); a rerun of failed jobs clears it. A stuck test is capped by a 40-minute task timeout. A shard that runs past 25 minutes should be cancelled and rerun.

For docs and scripts only: `npm run lint`, `npm test`, `npm run build` (the last runs the docs link check). None of them compiles Android.

## Rules of the repository

- **Proof is CI.** Nothing is claimed as compiled, tested or seen on a device unless a named run or device pass shows it. Commits marked `UNCOMPILED` were pushed before a CI run existed.
- **No emulator or APK work in the lane workflow.** Visual changes get a small dedicated screenshot test and the render is judged honestly.
- **No database migrations or foreign keys** without showing the owner first. The [foreign-key deferral note](docs/changes/2026-12-03-foreign-keys-deferred.md) records the current position.
- **Integration:** lanes work on their own branch cut from `main`; nothing is pushed to `main` directly. The integrator merges onto an `integ/rN` branch, CI runs on the exact merge commit, then `main` moves. See the [integration log](docs/changes/2026-12-03-integration-log.md).
- Do not commit API keys, signing keys, credentials or personal exports. Live Gemini calls use the user's own key and quota. Treat generated learning content as fallible; keep source provenance and review status explicit.

## Status language

Use these labels in issues, docs, PRs and reports: **Implemented** (code exists, no claim about tests), **Source-verified** (code read), **Tested** (a named test ran and passed, cite run and commit), **Device-verified** (observed on a named device and build), **Partial**, **Not assessed**, **Blocked**. Do not turn old test counts into current results; preserve dated snapshots and append dated corrections.

## Working rules for contributors and agents

1. Read the screen, state owner, controller, repository and tests before editing.
2. Keep learning engines and business logic unless the change targets them. Smallest coherent change; no duplicated state.
3. Reason about route and overlay state at the shell level for immersive screens.
4. Add a regression test where practical. Re-fetch the commit to confirm it landed on the intended branch.
5. Update the current-state doc and the focused guide when behaviour or architecture changes. Label doc changes with the date (Berlin) and author.
6. Keep historical QA documents as snapshots; append corrections instead of rewriting evidence.
7. Visual work needs a real render and an honest judgement before acceptance.

When documents disagree, use this order: current code on `main`; the latest dated owner decision; the current-state doc; traceability and QA records (respecting their dates); older snapshots for history only.
