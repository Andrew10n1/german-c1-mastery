# Content map (source-read; existence vs connection vs pedagogical integration)

| Leg | Exists | In the unit session | Notes |
|---|---|---|---|
| Visual lesson deck | 36 programmatic unit decks (assets/c1_repo_bundle.json, visualLessonDecks) | Yes, opens each unit beat | Canvas diagrams, not image infographics. No bundled infographic images. |
| Reading + questions | 36 unit readings, questions with explanations | Yes | Manually read for s0-profile, s0-diagnose, s0-repair, s4-challenge, s5-revise, s3-deescalate (s2-data removed from this list 25 Nov 2026 by Instinct: the unit no longer exists, replaced by s2-psy-attention on 23 Nov): deck check and reading question target the same objective. |
| Podcast | 36 lesson-listening entries, each with a reviewed source reference and task | Yes, listening step after reading | 26 Nov check: all 46 entries have `review: reviewed_transcript` and non-empty `keyTerms`, and all 46 direct `audioUrl`s verified live by HTTP 200/206 audio Range responses (13 swr-pd.ard-mcdn.de, 9 podcast-mp3.dradio.de, 9 pdodswr-a.akamaihd.net, 6 ondemand-mp3.dradio.de, 6 radiodownloaddw-a.akamaihd.net, 2 download.deutschlandfunk.de, 1 audio.podigee-cdn.net). Earlier "11 DLF Kultur entries remain page-only" is resolved: every episode now has a verified direct audio URL. Embedded pages do not guarantee playback; local Whisper requires direct audio and the consented model, then transcribes in bounded chunks without a fixed episode-duration cap. Each chunk has a five-minute recognizer timeout; overall completion still depends on device capacity, available download storage, and processing time. See `docs/content/media-linked-vocabulary-audit.md`. |
| Video | One lesson-linked pilot video reference (`s4-argument`); three Explore videos with reviewed captions | Explore: publisher page and reviewed transcript are available in-app; lesson source page is embedded | `PublisherMediaPage` embeds approved publisher pages (including the pilot YouTube video via its privacy-enhanced embed). Explore caption tracks are curated at build/curation time and only `reviewed_transcript` is served. Lesson video transcripts are not added by embedding a player page. |
| Vocabulary | 6–10 unit expressions plus episode `keyTerms` | Unit expressions are not automatically tied to media; lesson `keyTerms` are | All 36 lesson-listening entries currently have transcript-derived `keyTerms`. See `docs/content/media-linked-vocabulary-audit.md` for source mapping and playback limitations. `c1_collocations_bank.json` (25 Nov 2026, complete) contains 500 collocations across 10 domains and feeds the extra vocabulary pipeline via `YearExpansionLoader`. |

## External publisher resources

The Explore catalog includes Quarks and bpb visual-article feeds, SWR Das Wissen, DW Top-Thema, ZDF Global Politix, Deutschlandfunk Kultur, and (since `c1_content_sources.json` v1.6, 26 Nov 2026) the tagesschau and Deutschlandfunk news RSS feeds, both verified live at entry; they also feed the daily-session article fetch. Quarks and bpb items with important graphics open at the publisher so charts and interactive material are not reduced to extracted article text. The SWR feed uses its current official RSS endpoint; DW Top-Thema is learner-adapted (many entries are B1), and DLF Kultur remains a publisher-page source unless an exact episode audio URL is verified. Three ZDF Global Politix videos already have reviewed caption tracks in `c1_video_transcripts.json`; other videos are not assumed to have captions.

These are publisher links, not permission to copy full articles, images, audio, or captions. Podcast transcript availability and video caption status remain episode-specific; only reviewed video tracks are enabled for transcript practice.

Structural tests: UnitSessionContentIntegrityTest. They do not prove semantic alignment.

## Confirmed defects (for batch repair)
- s4-argument: earlier Easy German 703 (party-ban debate) was replaced with Spieltrieb Folge 96 („Vom FUNino ins Kleinfeld“); podcast transcript reviewed (`reviewed_transcript`), `keyTerms` and 2 transcript-grounded quiz items + explanations added.
## Pilot review status
- Video (Funino): spoken content reviewed via auto-transcript (`reviewed_transcript`). Vocab `keyTerms` and 2 transcript-cited quiz items derive from it.
- Podcast (Spieltrieb Ep. 96): spoken content reviewed (`reviewed_transcript`). `keyTerms` and 2 transcript-cited quiz items derive from it.

## Listening verification (26 Nov 2026)

All 7 finished lesson episodes checked live + re-transcribed locally (faster-whisper small) and quiz/key-term grounding checked against transcripts:

- s2-psy-attention: dead audio URL (404) replaced with the same SWR2 episode re-uploaded at a new URL (verified 200, audio/mpeg, range streaming). Transcript matches quiz (6/7 terms grounded; remaining term is a generic technique word).
- s6-retention, s6-general: fully grounded (7/7). s6-specialist, s0-profile, s0-diagnose: topically correct audio, most items grounded; weak hits are generic-word misses of the strict keyword check, not evidence of wrong content.
- s6-checkpoint: wrong audio (themenfeld_wiederaufleben, 2021-02-17, a broadcast about right-wing populism books) replaced with the episode the unit page itself embeds: "Enttabuisiert den Vergleich: Kommt ein neuer Historikerstreit?" (DLF Kultur, 2021-04-01, ondemand-mp3.dradio.de). Re-transcribed locally; audio now matches the unit's Holocaust-comparison task, all 5 key terms and both quiz answers are grounded in the transcript (one quiz answer reworded to Mendel's actual argument; one term appears in verb form "verharmlosen"). DEFECT CLOSED.
