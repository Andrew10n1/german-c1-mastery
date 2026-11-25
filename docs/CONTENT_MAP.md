# Content map (source-read; existence vs connection vs pedagogical integration)

| Leg | Exists | In the unit session | Notes |
|---|---|---|---|
| Visual lesson deck | 36 programmatic unit decks (assets/c1_repo_bundle.json, visualLessonDecks) | Yes, opens each unit beat | Canvas diagrams, not image infographics. No bundled infographic images. |
| Reading + questions | 36 unit readings, questions with explanations | Yes | Manually read for s0-profile, s0-diagnose, s0-repair, s2-data, s4-challenge, s5-revise, s3-deescalate: deck check and reading question target the same objective. |
| Podcast | 28 unit episodes, external links with task | Yes, listening step after reading | 24 are outlet landing pages, 4 specific episodes. 8 c1x-* units have none (explicit gap, no random substitute). Content of linked pages not verified. |
| Video | s4-argument (pilot): verified same-subject video (Funino explainer, transcript reviewed). Other units: none. | Pilot only | External YouTube link, labeled; remaining 35 units need curation. |
| Vocabulary | 6-10 expressions per unit | Not tied to media | No field links vocab to episode/video. Needs derivation work. Plus `c1_collocations_bank.json` (25 Nov 2026, complete): 500 Goethe-domain collocations in 10 domains (target 500+ met) feeding the extra vocab pipeline via `YearExpansionLoader`. |

Structural tests: UnitSessionContentIntegrityTest. They do not prove semantic alignment.

## Confirmed defects (for batch repair)
- s2-data: episode title (Easy German 709, Aldi) does not match its task (KI-Rechenzentren). Off-subject mapping.
- s4-argument: earlier Easy German 703 (party-ban debate) was replaced with Spieltrieb Folge 96 („Vom FUNino ins Kleinfeld“); podcast transcript reviewed (`reviewed_transcript`), `keyTerms` and 2 transcript-grounded quiz items + explanations added.
## Pilot review status
- Video (Funino): spoken content reviewed via auto-transcript (`reviewed_transcript`). Vocab `keyTerms` and 2 transcript-cited quiz items derive from it.
- Podcast (Spieltrieb Ep. 96): spoken content reviewed (`reviewed_transcript`). `keyTerms` and 2 transcript-cited quiz items derive from it.
