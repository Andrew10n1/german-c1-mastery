# Content map (source-read; existence vs connection vs pedagogical integration)

> **Last status (27 Nov 2026):** no curriculum content changed since this map was written;
> the bundle still holds 46 units / 46 decks / 46 listening entries as described below.
> The 27 Nov work was engine calibration, reliability, diagnostics and visuals
> (see `docs/README.md` → Current state); the §47.7 Coach-hub + photography batch is committed
> on `main`, followed by the premium visual/UX mission (`a60263c`, `3f8ba4b`, `291f323`).

| Leg | Exists | In the unit session | Notes |
|---|---|---|---|
| Visual lesson deck | 46 programmatic unit decks (assets/c1_repo_bundle.json, visualLessonDecks) | Yes, opens each unit beat | Each deck now structurally contains 3 ordered teaching steps, 6 context transformations, a prompted micro-check, a clause puzzle and a before/diagnosis/after correction. The source-level sweep found and fixed a blank micro-check prompt in s2-psy-attention. These structural checks do not prove conceptual clarity, German correctness or rendered visual quality; a teacher/device review is still open. No bundled infographic images. |
| Reading + questions | 46 distinct unit readings, questions with explanations | Yes | Bundle lengths are 610–857 words. Provenance fields describe all 46 as AI-generated original text: 36 are not externally certified and 10 are based on facts from an SWR programme, also not externally certified. Not publisher-authored articles. A structural sweep confirmed the required fields and unique text, but the 46-unit editorial audit remains pending. The previous manual reading sample is not a sign-off for the full corpus. |
| Podcast | 46 lesson-listening entries, each with source label, task and transcript-review metadata | Yes, listening step after reading | Bundle structure: 38 core C1 entries and 8 explicitly optional B1+ warm-ups. All 46 have `review: reviewed_transcript`, a source label, non-empty `keyTerms` and a direct HTTPS audio URL. Four missing publisher labels were added in the 26 Nov integrity sweep. Previous live HTTP 200/206 Range checks are recorded below; this pass did not repeat network checks. Transcript status does not validate every task/answer or establish native editorial quality. Embedded pages do not guarantee playback; local Whisper requires direct audio and the consented model, then transcribes in bounded chunks. See `docs/content/media-linked-vocabulary-audit.md`. |
| Video | One lesson-linked pilot video reference (`s4-argument`); three Explore videos with reviewed captions | Explore: publisher page and reviewed transcript are available in-app; lesson source page is embedded | `PublisherMediaPage` embeds approved publisher pages (including the pilot YouTube video via its privacy-enhanced embed). Explore caption tracks are curated at build/curation time and only `reviewed_transcript` is served. Lesson video transcripts are not added by embedding a player page. |
| Vocabulary | 42 active vocabulary entries plus episode `keyTerms` | Unit expressions are not automatically tied to media; lesson `keyTerms` are | Source-level sweep found 42 unique active expressions, each with a non-empty `naturalExample`. Episode `keyTerms` are present on all 46 entries. This checks structure, not idiomatic naturalness. `c1_collocations_bank.json` contains 750 collocations across 10 domains and feeds the extra vocabulary pipeline via `YearExpansionLoader`. |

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

## German C1 integrity sweep (26 Nov 2026)

The 46-unit structural sweep and concrete repairs are recorded in `docs/content/german-c1-corpus-integrity-sweep-2026-11-26.md`. It also corrects the earlier scope ambiguity: the reading passages in the bundle are AI-generated original material, not publisher articles. All 46 units remain pending seven-dimension editorial review; structural validation is not a quality sign-off.
