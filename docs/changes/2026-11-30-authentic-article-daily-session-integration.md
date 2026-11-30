# Authentic article daily-session integration — 30 Nov 2026

## Scope

Wire the existing article lesson engine into the persisted daily-session path without adding a second progress store or copying publisher article bodies into lesson records.

## Implementation

- Live publisher resources are loaded before daily source selection, removing the startup race in which the podcast track could claim the unique day row first.
- Article-track days (excluding the existing listening-focused schedule and Sunday) select a live article using measured focus-skill fit and declared topic interests.
- A selected article is persisted as `AUTHENTIC_ARTICLE` using the existing Room lesson/stage tables. The article body remains in the existing native-reader cache, while lesson stages persist source ID, URL/title at the lesson level, access note, phase, task instructions, timing, image credit and learning objective.
- The daily article path deliberately has no automatically paired podcast. Only one source is claimed as the anchor; unrelated audio remains available on listening-focused days.
- Article phases use shared `SessionPhase` ordinals: Discover 0, Input 1, Produce 4, Refine 5. The connected-session validator now accepts ordered gaps for legitimately omitted phases rather than requiring consecutive ordinal values.
- The session projector restores pending article stages from Room after process recreation. Refine is withheld until the learner's own Produce response exists, and the assessed stage is tied to the article source ID/URL.
- Opening a publisher article in the native reader ingests its successfully cached body into the reusable content-asset library. A metadata-only feed entry is not counted as extracted text.
- Existing listening lessons, their seven phases, transcript provenance checks and generation fallback remain unchanged.

## Acceptance checks added

- Article engine phase ordinals and stable source IDs.
- Article-only journey contains one source and honest omitted phases.
- Room persistence stores phases `[0, 1, 4, 5]` and does not replace an existing article lesson with a later audio preparation call.
- Source id, URL and access metadata flow into the stage evaluation prompt and recorded evidence.

## Verification

- Changes and regression tests authored: **implemented, not executed**.
- Kotlin compilation, unit tests and Robolectric persistence tests: **not run in this environment**.
- Live feed reachability and actual publisher article extraction: **not end-to-end verified**.
- No Room schema migration; existing data is retained.
