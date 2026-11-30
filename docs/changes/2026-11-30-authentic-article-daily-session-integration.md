# Authentic article daily-session integration — 30 Nov 2026

## Scope

Wire the existing article lesson engine into the persisted daily-session path without adding a second progress store or copying publisher article bodies into lesson records.

## Implementation

- Live publisher resources are loaded before daily source selection, removing the startup race in which the podcast track could claim the unique day row first.
- Article-track days (excluding the existing listening-focused schedule and Sunday) select a live article using measured focus-skill fit and declared topic interests.
- An article may become today's anchor only after the native reader extractor successfully returns at least 300 characters from the exact selected publisher URL. Failed extraction falls back to the existing authentic listening path.
- A bounded, verbatim excerpt from the extracted publisher body is stored in the lesson configuration with explicit provenance and a cached/fresh flag. The full article body stays in the existing native-reader cache.
- Production and Refine assessments receive that exact publisher excerpt as evidence context; the AI is instructed to distinguish source-backed claims from learner interpretation.
- Article stage durations are scaled proportionally when the learner's requested goal is shorter than the authored plan. Goals longer than the plan do not create filler.
- The article is persisted as `AUTHENTIC_ARTICLE` using the existing Room lesson/stage tables. Lesson stages persist source ID, URL/title, access note, phase, task instructions, timing, image credit and learning objective.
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
