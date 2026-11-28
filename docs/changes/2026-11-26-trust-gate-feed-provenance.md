# Startup daily AI lesson generation: source eligibility fixed (26 Nov 2026)

## Symptom

The ten bundled missions in `c1_year_authentic_missions.json` could never reach the
daily lesson composer: `audioUrl` was empty and `authenticityVerified` was `false`
on all ten, so `ContentTrustGate` (fails closed) dropped every one of them in
`StintSequenceOptimizer.buildOptimalStint` before pool composition. The full seven-stage
generation pipeline (`AuthenticLessonEngine.todaysLesson` → Gemini → reviewer →
`AuthenticLessonStore.ensureDay`) existed, but the startup call could return
without an authentic mission lesson.

## Root cause

Two provenance models collided:

- The gate only accepted a **direct audio URL on an approved publisher host**.
- The app's actual audio provenance model (per the no-fabrication rule, WS07, and
  the 24 Nov media audit) is **live RSS feeds**: bundled missions stream today's
  episode from feeds registered and verified live in `PodcastRssClient`
  (verified live 2026-11-22/24). A hard-coded episode URL would be perishable and
  a fabricated transcript forbidden — so `audioUrl` was correctly empty, but the
  gate had no way to accept that.

Additionally, missions 4–8 (`auth_rasenfunk_04`, `auth_ams_moove_05`,
`auth_bloch_06`, `auth_manuthiele_07`, `auth_arte_08`) had an **empty
`podcastFeedId`**, which would also have broken playback
(`PodcastRssClient.feedForId` throws on unknown ids).

## Fix

1. **`ContentTrustGate`** now accepts a mission whose audio provenance is a
   **registered live-verified feed** (`PodcastRssClient.feedForId(id) != null`)
   in addition to a direct approved-host URL. Still fails closed: unknown feed
   ids, unverified flags, blank sources/transcripts and inverted segments are
   dropped exactly as before.
2. **`c1_year_authentic_missions.json`**: filled the five empty `podcastFeedId`s
   with their registered feed ids and set `authenticityVerified: true` on all ten
   missions — verification grounded in the feed registry plus named source and
   real external publisher page per mission.

## Tests

- `ContentTrustGateTest`: new cases — registered feed passes without direct URL;
  unregistered feed id fails closed; unverified flag still fails even with a
  registered feed.
- `C1ContentExpansionIntegrityTest.everyBundledListeningMissionPassesContentTrustGate`:
  loads the real bundled missions through `C1CurriculumRepository` and asserts
  **zero** are dropped by the gate (the regression test for this bug).
- Full suite: see release notes entry for the recorded result.

## Consequence

All ten missions are now eligible for `StintSequenceOptimizer` pool composition
and `AuthenticLessonEngine.todaysLesson`, so the startup generation path can
produce the seven-stage AI lesson again. Network audio still requires
connectivity; the publisher-page fallback for missions without direct audio
remains labelled honestly in the UI.
