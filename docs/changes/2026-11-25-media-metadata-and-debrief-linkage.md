# 2026-11-25 — Media metadata gaps and debrief answer linkage

Three confirmed gaps from the content audit are now made explicit and honest; no transcripts or captions were fabricated (WS07 No-Fabrication Rule).

> **Historical intermediate state:** both the title-based debrief key and the media statuses below
> were superseded later on 25 Nov by the unique-session-id and curation updates recorded in
> [`2026-11-25-session-id-and-media-curation.md`](2026-11-25-session-id-and-media-curation.md).
> Keep this entry as change history; use that later record and
> [`media-linked-vocabulary-audit.md`](../content/media-linked-vocabulary-audit.md) for
> current debrief-key and media-curation status.

## Saved debrief answer now belongs to its own debrief

- `domain/engine/CoachFeedbackPolicy.kt`: `CoachFeedbackRequest` carries a new optional `debriefKey` (the debrief's session title). Encoding appends it as a sixth field; decoding old records without it yields `null`.
- `ui/MainViewModel.kt`: replaced the global `lastCoachResponse` (latest answer by timestamp across all sessions) with `lastCoachResponseFor(debriefKey)` — only the answer to the debrief currently on screen is shown after process death.
- `recordCoachPlanResponse` stamps every answer with the debrief it responds to.
- `MainActivity.kt` (ROUTE_DEBRIEF): passes `debrief?.sessionTitleDe` into the lookup.
- Tests: debriefKey encode/decode round-trip and legacy-record null fallback.

## Eight c1x podcast links marked metadata-only

- All 8 `c1x-*` entries in `assets/c1_repo_bundle.json → lessonListeningEpisodes` now carry `review: "metadata_only"` explicitly. Links exist but are show/outlet pages, not curated episodes with reviewed transcripts. No `keyTerms` were invented.

## Three ZDF videos confirmed metadata-only

- All 3 items in `assets/c1_video_transcripts.json` now carry `confirmedMetadataOnly: true` alongside `review: "metadata_only"`. No caption track fetched or reviewed; tap-to-practice still refuses `metadata_only` / `auto_transcript`.

## Media-linked vocabulary audit

- New `docs/content/media-linked-vocabulary-audit.md`: unit-by-unit audit showing that only the pilot `s4-argument` has transcript-derived `keyTerms` (Spieltrieb Ep. 96 podcast + Funino explainer video); the other 35 units have none and cannot gain them without a reviewed transcript.
- `docs/CONTENT_MAP.md` updated to reflect current state.

## Verification

- `:app:testDebugUnitTest` — BUILD SUCCESSFUL.
- JSON assets validated via ConvertFrom-Json.
