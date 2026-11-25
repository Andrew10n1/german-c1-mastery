# Tier-1 video transcript pipeline (curation-time captions)

> **Intermediate state:** the initial ZDFheute batch described below was later replaced on
> 25 Nov by reviewed ZDF Global-Politix explainers. The current three records are
> `reviewed_transcript`; see
> [`2026-11-25-session-id-and-media-curation.md`](2026-11-25-session-id-and-media-curation.md).

What: videos that arrive through the live ZDFheute feed can now carry a
curated caption track with a review state, served through the Explore study
card with tap-to-practice.

- `domain/engine/VideoTranscriptIngestion.kt` — review states
  (`metadata_only` / `auto_transcript` / `reviewed_transcript`), URL
  normalisation + matching, and the review gate: only a reviewed track is
  parsed (via `PodcastTranscriptRepository.parse`) and served; auto and
  metadata-only entries get an honest German reason, never content.
- `data/resource/VideoTranscriptRepository.kt` — loads
  `assets/c1_video_transcripts.json` (cached), matches a feed resource URL.
- `ui/screens/ExploreScreen.kt` — `ResourceStudyCard` shows a
  "Geprüftes Video-Transkript" section (timestamps + `TappableGermanText`
  cues, same `onWordTapped` → lookup → save flow as podcasts) when served,
  otherwise the review-state badge and the honest reason.
- `scripts/fetch_video_captions.py` — curation tool: fetches a track
  (`--arte PROGRAM_ID` via the public player config API, or `--vtt-url`),
  validates it (size cap, monotonic timing, German-language ratio), emits a
  candidate entry as `auto_transcript`. The editor reviews the text by hand,
  fills in metadata, then flips `review` to `reviewed_transcript`.
- Pilot batch: 3 verified ZDFheute feed items, all `metadata_only`.
- Tests: `VideoTranscriptIngestionTest` (gate, parsing, matching, asset
  consistency). 8 tests.
