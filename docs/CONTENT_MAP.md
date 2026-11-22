# Content map (source-read; existence vs connection vs pedagogical integration)

| Leg | Exists | In the unit session | Notes |
|---|---|---|---|
| Visual lesson deck | 36 programmatic unit decks (assets/c1_repo_bundle.json, visualLessonDecks) | Yes, opens each unit beat | Canvas diagrams, not image infographics. No bundled infographic images. |
| Reading + questions | 36 unit readings, questions with explanations | Yes | Manually read for s0-profile, s0-diagnose, s0-repair, s2-data, s4-challenge, s5-revise, s3-deescalate: deck check and reading question target the same objective. |
| Podcast | 28 unit episodes, external links with task | Yes, listening step after reading | 24 are outlet landing pages, 4 specific episodes. 8 c1x-* units have none (explicit gap, no random substitute). Content of linked pages not verified. |
| Video | s4-argument (pilot): verified same-subject video (Funino explainer, transcript reviewed). Other units: none. | Pilot only | External YouTube link, labeled; remaining 35 units need curation. |
| Vocabulary | 6-10 expressions per unit | Not tied to media | No field links vocab to episode/video. Needs derivation work. |

Structural tests: UnitSessionContentIntegrityTest. They do not prove semantic alignment.

## Confirmed defects (for batch repair)
- s2-data: episode title (Easy German 709, Aldi) does not match its task (KI-Rechenzentren). Off-subject mapping.
- s4-argument: episode was Easy German 703 (party-ban debate), off-subject vs. the Kleinfeldspiele reading. Replaced with Spieltrieb 'Vom FUNino ins Kleinfeld' (page verified; spoken content NOT reviewed, marked metadata_only).
## Pilot review status
- Video (Funino): spoken content reviewed via auto-transcript (reviewed_transcript). Vocab keyTerms derive from it.
- Podcast (Spieltrieb): page/date/title verified only; content-derived exercises are NOT built from it (metadata_only).
