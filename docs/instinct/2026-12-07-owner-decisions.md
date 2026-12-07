# Owner decisions (7 Dec 2026, Andrew)

Recorded verbatim in substance; these supersede the "owner decision needed" items in CLAUDE.md and the checklist.

| # | Topic | Decision | Consequence |
|---|---|---|---|
| 1 | ASR transcripts for podcasts without published text (Forschergeist, Uni Innsbruck, Logbuch) | Yes | Local Whisper transcript allowed, always labelled "KI-generiertes Transkript" (existing notice in `PodcastLocalAsrRepository`). |
| 2 | Share-alike sources, Bundestag Mediathek terms | Yes | Usable with source + licence shown per item (link/embed/stream first). |
| 3 | 156 model-drafted Hören-üben questions | Revise, improve, extend and use them | They stay labelled "modellgeschätzt". Revision/extension is allowed; the label stays on every drafted item. |
| 4 | Exam-formatted practice | None for now | `ExamFeature.enabled = false` stays. |
| 5 | Real-person persona "Jörg Bergmeister" | No | Replaced by the fictional "Jan Brandner". |
| 6 | Rollback points | Use branches per milestone | Tags are impossible from the sandbox; `rollback/pre-<name>` branches carry the pre-merge SHA (see below). |
| 7 | Per-skill colours | One main accent colour; skills only as small colour dots | `SkillAccent`/`HubAccent` flatten to the accent; each skill gets a small dot. |
| 8 | Placement | Improve massively; truly adaptive (CAT) for weak-B2 learners heading to C1 | Adaptive engine + calibrated bands, honest "Schätzung" wording. |
| 9 | Backup export/import, sign-in | Yes; sign-in "or something easier" | No cloud/Firebase (free, private): local profile + one-file backup via the system file picker, optional passphrase. |

## Rollback branches (pre-merge SHA of each merge to main)
- `rollback/pre-m0` = b76115b4, `rollback/pre-m1` = 789387f1, `rollback/pre-merge2` = 8b0de0d1,
  `rollback/pre-merge3` = 9493d32e, `rollback/pre-merge4` = 15bee989.
- From now on: create `rollback/pre-<milestone>` at the pre-merge main SHA before every merge.
