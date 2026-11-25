# Content map (source-read; existence vs connection vs pedagogical integration)

| Leg | Exists | In the unit session | Notes |
|---|---|---|---|
| Visual lesson deck | 36 programmatic unit decks (assets/c1_repo_bundle.json, visualLessonDecks) | Yes, opens each unit beat | Canvas diagrams, not image infographics. No bundled infographic images. |
| Reading + questions | 36 unit readings, questions with explanations | Yes | Manually read for s0-profile, s0-diagnose, s0-repair, s4-challenge, s5-revise, s3-deescalate (s2-data removed from this list 25 Nov 2026 by Instinct: the unit no longer exists, replaced by s2-psy-attention on 23 Nov): deck check and reading question target the same objective. |
| Podcast | 36 lesson-listening entries, each with a reviewed source reference and task | Yes, listening step after reading | Current bundle check (25 Nov): all 36 entries have `review: reviewed_transcript` and non-empty `keyTerms`; 21/36 have direct `audioUrl` values and 15/36 remain page-only for direct streaming. The player embeds allowlisted publisher pages for page-only entries, but page embedding does not guarantee playable audio; local Whisper still requires a direct audio URL, a confirmed model download, and episodes up to 10 minutes. See `docs/content/media-linked-vocabulary-audit.md`. |
| Video | One lesson-linked pilot video reference (`s4-argument`); three Explore videos with reviewed captions | Explore: publisher page and reviewed transcript are available in-app; lesson source page is embedded | `PublisherMediaPage` embeds approved publisher pages (including the pilot YouTube video via its privacy-enhanced embed). Explore caption tracks are curated at build/curation time and only `reviewed_transcript` is served. Lesson video transcripts are not added by embedding a player page. |
| Vocabulary | 6–10 unit expressions plus episode `keyTerms` | Unit expressions are not automatically tied to media; lesson `keyTerms` are | All 36 lesson-listening entries currently have transcript-derived `keyTerms`. See `docs/content/media-linked-vocabulary-audit.md` for source mapping and playback limitations. `c1_collocations_bank.json` (25 Nov 2026, complete) contains 500 collocations across 10 domains and feeds the extra vocabulary pipeline via `YearExpansionLoader`. |

Structural tests: UnitSessionContentIntegrityTest. They do not prove semantic alignment.

## Confirmed defects (for batch repair)
- s4-argument: earlier Easy German 703 (party-ban debate) was replaced with Spieltrieb Folge 96 („Vom FUNino ins Kleinfeld“); podcast transcript reviewed (`reviewed_transcript`), `keyTerms` and 2 transcript-grounded quiz items + explanations added.
## Pilot review status
- Video (Funino): spoken content reviewed via auto-transcript (`reviewed_transcript`). Vocab `keyTerms` and 2 transcript-cited quiz items derive from it.
- Podcast (Spieltrieb Ep. 96): spoken content reviewed (`reviewed_transcript`). `keyTerms` and 2 transcript-cited quiz items derive from it.
