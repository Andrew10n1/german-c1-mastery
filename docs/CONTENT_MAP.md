# Content map (source-read; existence vs connection vs pedagogical integration)

| Leg | Exists | In the unit session | Notes |
|---|---|---|---|
| Visual lesson deck | 36 programmatic unit decks (assets/c1_repo_bundle.json, visualLessonDecks) | Yes, opens each unit beat | Canvas diagrams, not image infographics. No bundled infographic images. |
| Reading + questions | 36 unit readings, questions with explanations | Yes | Manually read for s0-profile, s0-diagnose, s0-repair, s2-data, s4-challenge, s5-revise, s3-deescalate: deck check and reading question target the same objective. |
| Podcast | 36 unit episodes, external links with task | Yes, listening step after reading | 28 legacy units: 24 outlet landing pages, 4 specific episodes. All 8 c1x-* units now have listening links too — each is a show/outlet page explicitly marked `review: metadata_only` (no curated episode, no reviewed transcript). Content of linked pages not verified. |
| Video | s4-argument (pilot): verified same-subject video (Funino explainer, transcript reviewed). Other units: none. **Explore video transcripts (25 Nov 2026): tier-1 pipeline live** — `assets/c1_video_transcripts.json` + `VideoTranscriptIngestion` + `VideoTranscriptRepository` + `scripts/fetch_video_captions.py`; 3 ZDFheute feed items pinned, all `metadata_only` and `confirmedMetadataOnly: true` until a caption track is fetched and reviewed. | Explore study card | Caption tracks are fetched at curation time, never at runtime. Only `reviewed_transcript` is served for tap-to-practice; `auto_transcript` is refused on purpose (our quality edge over LinguaCap-style raw auto-captions). |
| Vocabulary | 6-10 expressions per unit | Not tied to media | No field links vocab to episode/video. **Unit-by-unit audit (25 Nov 2026): `docs/content/media-linked-vocabulary-audit.md`** — only s4-argument has transcript-derived `keyTerms` (podcast + video); 35 units have none and cannot gain them without a reviewed transcript (WS07). Plus `c1_collocations_bank.json` (25 Nov 2026, complete): 500 Goethe-domain collocations in 10 domains (target 500+ met) feeding the extra vocab pipeline via `YearExpansionLoader`. |

Structural tests: UnitSessionContentIntegrityTest. They do not prove semantic alignment.

## Confirmed defects (for batch repair)
- s2-data: episode title (Easy German 709, Aldi) does not match its task (KI-Rechenzentren). Off-subject mapping.
- s4-argument: earlier Easy German 703 (party-ban debate) was replaced with Spieltrieb Folge 96 („Vom FUNino ins Kleinfeld“); podcast transcript reviewed (`reviewed_transcript`), `keyTerms` and 2 transcript-grounded quiz items + explanations added.
## Pilot review status
- Video (Funino): spoken content reviewed via auto-transcript (`reviewed_transcript`). Vocab `keyTerms` and 2 transcript-cited quiz items derive from it.
- Podcast (Spieltrieb Ep. 96): spoken content reviewed (`reviewed_transcript`). `keyTerms` and 2 transcript-cited quiz items derive from it.
