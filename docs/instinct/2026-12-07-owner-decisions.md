# Owner decisions (7 Dec 2026, Andrew)

Recorded verbatim in substance; these supersede the "owner decision needed" items in CLAUDE.md and the checklist.

| # | Topic | Decision | Consequence |
|---|---|---|---|
| 1 | ASR transcripts for podcasts without published text (Forschergeist, Uni Innsbruck [dropped 8 Dec], Logbuch) | Yes | Local Whisper transcript allowed, always labelled "KI-generiertes Transkript" (existing notice in `PodcastLocalAsrRepository`). |
| 2 | Share-alike sources, Bundestag Mediathek terms | Yes | Usable with source + licence shown per item (link/embed/stream first). |
| 3 | 156 model-drafted Hören-üben questions | Revise, improve, extend and use them | They stay labelled "modellgeschätzt". Revision/extension is allowed; the label stays on every drafted item. |
| 4 | Exam-formatted practice | None for now | `ExamFeature.enabled = false` stays. |
| 5 | Real-person persona "Jörg Bergmeister" | No | Replaced by the fictional "Jan Brandner". |
| 6 | Rollback points | Use branches per milestone | Tags are impossible from the sandbox; `rollback/pre-<name>` branches carry the pre-merge SHA (see below). |
| 7 | Per-skill colours | One main accent colour; skills only as small colour dots | `SkillAccent`/`HubAccent` flatten to the accent; each skill gets a small dot. |
| 8 | Placement | Improve massively; truly adaptive (CAT) for weak-B2 learners heading to C1 | Adaptive engine + calibrated bands, honest "Schätzung" wording. |
| 9 | Backup export/import, sign-in | Yes; sign-in "or something easier" | No cloud/Firebase (free, private): local profile + one-file backup via the system file picker, optional passphrase. |
| 10 | Flashcards "Leicht" (4th grade) | Add it as a real grade, chosen by Claude on owner delegation (8 Dec) | `CardGrade.EASY`: Leitner +2 boxes (Gut +1), shared SRS quality 4. Gut and typed exact recall now write quality 3 (the 1..4 scale Profil already uses), which is more conservative than the 4 they wrote before. |
| 11 | Five unverified podcast sources (Uni Innsbruck, Bundestag Mediathek, media.ccc.de, tagesschau, LNP aktuell) | Stay link-only cards, "Lizenz nicht geprüft" (chosen by Claude on owner delegation, 8 Dec) | The session network refused all five hosts (CONNECT 403) and the environment edit that would allow them was rejected, so no licence could be read from a primary page. Nothing is marked verified without that evidence. Re-run from a machine that can reach them. **Update 8 Dec: Uni Innsbruck, Bundestag Mediathek and media.ccc.de are dropped by the owner (see `2026-12-08-premium-sources.md`).** |
| 12 | Hören-üben 364 questions | Keep using them, label stays (decision 3 already covers it) | No new decision needed. |
| 13 | Backup + sign-in | Local profile + one-file backup (decision 9) | Confirmed as already decided. |

## Rollback branches (pre-merge SHA of each merge to main)
- `rollback/pre-m0` = b76115b4, `rollback/pre-m1` = 789387f1, `rollback/pre-merge2` = 8b0de0d1,
  `rollback/pre-merge3` = 9493d32e, `rollback/pre-merge4` = 15bee989.
- `rollback/pre-merge6` = fea98dd1 (merge 6, fast-forward to 5945daae, 8 Dec 2026).
- From now on: create `rollback/pre-<milestone>` at the pre-merge main SHA before every merge.
| 14 | Licences | Dropped (8 Dec 2026, Andrew: personal-use app, "we can use whatever we want"). Podcast screens no longer show licence chips or a licence button; source credit stays. The catalogue loader's licence fields stay optional metadata for the shipped entries. | Free-only and the no-AI-written-content rule are unchanged. |
