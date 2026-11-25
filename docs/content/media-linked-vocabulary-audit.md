# Media-Linked Vocabulary Audit

**Date:** 25 Nov 2026  
**Scope:** All 36 curriculum units  
**Purpose:** Map media-linked vocabulary (`keyTerms` derived from reviewed transcripts/videos) to units, and identify the gap for derivation work.

## Finding

Only **1 of 36 units** has media-linked `keyTerms` derived from a reviewed transcript:

| Unit | Media | Source | keyTerms | Transcript reviewed |
|------|-------|--------|----------|---------------------|
| `s4-argument` | Podcast | Spieltrieb · Vom FUNino ins Kleinfeld (Folge 96) | `das Passfenster`, `schnell umschalten`, `in die Tiefe laufen`, `der Abschluss` | Yes (`reviewed_transcript`) |
| `s4-argument` | Video | Was ist eigentlich? Funino – und warum ist das gut? | `die Schusszone`, `das Minitor`, `der Rotationsspieler`, `die Ballaktion`, `das Feld in Breite und Tiefe bespielen` | Yes (`reviewed_transcript`) |

All other **35 units** have no media-linked `keyTerms`:

`s0-diagnose`, `s0-profile`, `s0-repair`, `s0-retrieve`, `s1-explain`, `s1-feedback`, `s1-justify`, `s1-uncertainty`, `s2-psy-attention`, `s2-register`, `s2-summarise`, `s2-mediate`, `s3-negotiate`, `s3-disagree`, `s3-deescalate`, `s3-agree`, `s4-challenge`, `s4-ethics`, `s4-present`, `s5-nuance`, `s5-revise`, `s5-spontaneous`, `s5-facilitate`, `s6-general`, `s6-specialist`, `s6-retention`, `s6-checkpoint`, `c1x-data-evidence`, `c1x-summarise-attribution`, `c1x-explain-passive`, `c1x-argument-concession`, `c1x-explain-participles`, `c1x-mediate-health`, `c1x-revise-cohesion`, `c1x-data-percent`

## Notes

- `s4-argument` is the pilot unit. Its podcast (Spieltrieb Ep. 96) and video (Funino explainer) transcripts were reviewed and `keyTerms` were extracted directly from them (§see `docs/qa/pilot-reconciliation.md`).
- The 8 `c1x-*` units have listening-episode links (`lessonListeningEpisodes`) but all are show/outlet pages with `review: "metadata_only"` — no transcript exists, so no transcript-derived terms can be extracted.
- The 3 ZDFheute videos in `assets/c1_video_transcripts.json` are all `metadata_only` with `confirmedMetadataOnly: true` — no caption track has been fetched and reviewed, so no terms exist.
- Unit `expressions` (6–10 per unit) exist for every unit but are **not tied to media**; they are unit-internal vocabulary, not media-linked.

## Recommended next steps

1. For units with reviewed media transcripts (only `s4-argument` today): `keyTerms` already exist — no action.
2. For units with show/outlet-page links (`c1x-*`, most `s*` units): no transcript exists, so `keyTerms` cannot be derived unless a caption track is fetched and reviewed via the tier-1 pipeline (`scripts/fetch_video_captions.py` + `VideoTranscriptIngestion`).
3. Do not fabricate transcript-derived terms (WS07 No-Fabrication Rule). `keyTerms` must come from reviewed transcripts only.
