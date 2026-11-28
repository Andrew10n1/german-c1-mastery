# Editorial triage — German C1 Mastery (read-only preparation)

**Date:** 28 Nov 2026 · **Repo:** `Andrew10n1/german-c1-mastery`, branch `main`, HEAD `a7e9c745` at preparation; the §4 script defect was fixed in commit `1b927687` the same day
**Prepared by:** subagent, read-only (no GitHub writes, no pushes)
**Status:** TRIAGE ONLY — nothing in this document is a human editorial sign-off.

## 1. The script

`scripts/editorial_check.py` exists on `main` @ `a7e9c745`
(blob SHA `ab776738cba701151c91f19048e6959831bd3454`, 174 lines, Python 3, stdlib only).
Its own docstring:

> "Free automated editorial review pipeline for the German C1 corpus. No paid API
> required. … Output: a JSON report under docs/content/editorial-review-report.json.
> This is a triage tool, not a human sign-off. See editorial-review-checklist.md."

Three layers:

| Layer | What it does | Required? |
|---|---|---|
| 1 — Local/offline lexical check | Per item: word count, average words per sentence, count of distinct C1 markers present (from a 15-phrase list: insofern, insbesondere, jedoch, zwar, dennoch, gleichwohl, ferner, des Weiteren, im Hinblick auf, angesichts, trotz, aufgrund, mittels, ungeachtet, hinsichtlich), ratio of very frequent words (rank < 2000 in `de_frequency_ranks.json`), and a composite `c1GateScore` (0–100) | Always runs |
| 2 — LanguageTool grammar/style | Optional `--languagetool-url` (local server or the public non-commercial API, `de-DE`, level `picky`, bounded to 18,000 chars per item, 3 s delay between requests) | Optional |
| 3 — Local LLM second pass | Optional `--ollama-url` + `--ollama-model` (default `qwen2.5:14b`); prompts the model in German as a C1 proofreader, first 12,000 chars per item | Optional |

### Inputs the script needs (all paths relative to the repo root)

- `app/src/main/assets/c1_repo_bundle.json` — `collect_texts()` reads
  `bundle["curriculumUnits"]` and takes each unit's `content["reading"]` and
  `content["grammar"]` (92 items).
- `app/src/main/assets/de_frequency_ranks.json` — frequency ranks (fetched: top-level
  keys `meta` + `ranks`; 10,000 ranked forms under `ranks`; source hermitdave/FrequencyWords,
  OpenSubtitles2018-derived, CC-BY-SA-4.0).
- `app/src/main/assets/c1_reading_passages.json` (8 passages),
  `c1_reading_passages_long.json` (4), `c1_reading_passages_expansion.json` (4) —
  16 reading passages.
- Output: `docs/content/editorial-review-report.json` — 108 items expected
  (46 readings + 46 grammar explanations + 16 passages), per
  `docs/content/editorial-review-checklist.md`.

## 2. Did it run here? No — full run blocked

**The script did NOT run end-to-end in this workspace.** The blocker is the
bundle input, demonstrated, not assumed:

1. `get_file_contents` on `app/src/main/assets/c1_repo_bundle.json` refuses to
   display it: "File … is too large to display (1367018 bytes). Use the download
   URL to fetch the content". The download URL it returns contains the literal
   string `token=<redacted>` — no usable token is delivered — and fetching that
   URL returns `404: Not Found`.
2. `search_code` with a `repo:Andrew10n1/german-c1-mastery` qualifier IS repo-scoped
   (verified: results come from this repo @ `a7e9c745`), but it returns short text
   snippets only — it cannot deliver a 1.37 MB JSON file.
3. A faithful replica of the repo layout was built in `/tmp/triage-run/repo`
   (script + frequency data + all three reading-passage files present, bundle
   absent; Python 3.12.3) and the script was executed. It fails exactly here:

   ```
   FileNotFoundError: [Errno 2] No such file or directory:
   '/tmp/triage-run/repo/app/src/main/assets/c1_repo_bundle.json'
   ```
   (`collect_texts()`, `editorial_check.py` line 126.)

4. The optional layers are also unavailable here: no Ollama server
   (`http://localhost:11434` unreachable) and no LanguageTool server locally.
   They were not attempted, because layer 1 already blocks; they are moot until
   the bundle is available.

**What environment would run it:** a local clone of the repo (or any machine
holding `c1_repo_bundle.json` + `de_frequency_ranks.json` + the three reading-passage
files in the layout above), Python 3, then `python scripts/editorial_check.py
[--languagetool-url …] [--ollama-url …]`. No Java / Android SDK is needed.
The repo is not publicly cloneable via git from this workspace (auth required),
so the clone step needs the owner's machine or credentials — this task did not
attempt it.

## 3. What WAS verified here (partial re-run, real data, not a full run)

The script's own `lexical_check()` function was imported from the fetched script
and run over the 16 reading passages fetched from `main`, using the fetched
frequency data. Result: **0 mismatches out of 16** against the committed report
`docs/content/editorial-review-report.json` (every field — word count, average
sentence length, marker count, frequent-word ratio, gate score — reproduces
exactly). That confirms the committed report is genuine output of this script's
layer 1. The 92 unit items could NOT be recomputed here, because their source
texts live only in the unfetchable bundle.

## 4. Recorded triage state (the repo's own committed report — not a fresh run)

Source: `docs/content/editorial-review-report.json`
(blob SHA `5409c01a797e99188747e701a5faf4b27eb9858b`), 108 items,
note: *"Automated triage only; not a human editorial sign-off."*
Cross-checked against `docs/content/editorial-review-status.json`
(blob SHA `d6d8f9427f64fa6ad9d8b9c6df9125d35281e545`, `generated: 2026-11-28`):
all 46 units `automatedStatus: "pass"`, all 46 `humanReviewStatus: "pending"`;
reading word counts and gate scores agree exactly between the two files
(0 disagreements). **No pass threshold for `c1GateScore` or for
`automatedStatus` is stated in any file fetched for this task** — "pass" is
recorded, not defined here; do not treat it as a quality bar.

- **0 of 108 items** carry `languageToolMatches` and **0 of 108** carry
  `ollamaReview`: the optional layers have never run in the committed report.
  The committed triage is layer 1 (offline lexical) only.
- **Unit readings (46):** gate scores 55–69 (mean 60.2), 610–857 words.
  26 of 46 readings contain **zero** of the 15 C1 markers; 9 sit at the floor
  score of 55. Full per-unit table in §5.
- **Unit grammar explanations (46):** gate scores 15–55 (mean 29.3), 17–178
  words. These scores are structurally low: the scoring formula awards its
  30 word-count points only for 600–1000-word texts, so short grammar blurbs
  can never score like readings. Grammar gate scores are **not comparable**
  to reading gate scores and are not, on their own, evidence of bad grammar.
- **Reading passages (16):** gate scores 40–68 (mean 54.8), 340–734 words.
  Lowest: `rp_wirtschaft_01` (40), `rp_medien_01` (44), `rp_legal_02` (45),
  `rp_bildung_01` (45). Full table in §6.

### Known defect in the script (found during this task; fixed in `1b927687` on 28 Nov 2026)

`main()` loads the frequency file and passes the **whole JSON object** to
`lexical_check()`, but the ranks live under the `"ranks"` key:

```python
freq = json.loads(FREQ.read_text(encoding="utf-8"))   # keys: "meta", "ranks"
...
entry = {"id": item["id"], **lexical_check(item["text"], freq)}
```

`lexical_check` does `freq.get(token, 99999) < 2000`. The top-level dict has
only the keys `meta` and `ranks`, so no token ever matches:
`freq.get("und")` → `99999`, while `freq["ranks"]["und"]` → `9`.
Consequence, visible in the committed report: **`veryFrequentWordRatio` is
0.0 for all 108 items** — that component of the triage is vacuous. The fix
is one line (`lexical_check(item["text"], freq["ranks"])`) and it landed as
commit `1b927687` on 28 Nov 2026 (verified locally: the same text scores 0.0
before the fix, 0.538 after). The figures in this document are from the
committed report generated before the fix, so its ratio column stays 0.0; a
fresh run after the fix will populate it. Any re-run after the fix will change
every item's ratio (and may change gate scores only if the score formula used
the ratio — it does not: the score uses word count, sentence length and
marker density only).

Two further properties of the scoring, for whoever reads the numbers:

- `c1Markers` counts **distinct markers present**, not occurrences (a text using
  "jedoch" ten times scores 1 for it). 76 of 108 items score 0 markers.
- Marker matching requires the marker surrounded by spaces, so markers at the
  very start/end of a text or next to punctuation in some positions can be missed.

## 5. Per-unit triage results (recorded, from `editorial-review-status.json`)

`automatedStatus` is `pass` and `humanReviewStatus` is `pending` for every unit.
`c1GateScore` / `readingWords` are the layer-1 lexical figures for the unit's
reading (identical values in the committed report).

| Unit id | Title | Reading words | c1GateScore | Automated | Human review |
|---|---|---|---|---|---|
| s0-diagnose | Verstehen und Produzieren diagnostizieren | 648 | 66 | pass | pending |
| s0-profile | Sprachbiografie und Zielprofil | 680 | 60 | pass | pending |
| c1x-explain-passive | Möglichkeit, Pflicht und Passiversatz | 773 | 55 | pass | pending |
| s0-repair | Verständnisprobleme sichtbar machen | 668 | 55 | pass | pending |
| s0-retrieve | Abrufen statt Wiederlesen | 687 | 62 | pass | pending |
| s1-explain | Einen Ablauf verständlich erklären | 758 | 60 | pass | pending |
| s1-feedback | Konstruktiv Rückmeldung geben | 769 | 60 | pass | pending |
| s1-justify | Eine Entscheidung nachvollziehbar begründen | 795 | 65 | pass | pending |
| s1-uncertainty | Unsicherheit präzise ausdrücken | 761 | 62 | pass | pending |
| c1x-data-evidence | Daten lesen: Zusammenhang ist nicht Ursache | 706 | 60 | pass | pending |
| c1x-data-percent | Prozent und Prozentpunkte unterscheiden | 714 | 62 | pass | pending |
| c1x-explain-participles | Partizipialattribute sicher entpacken | 733 | 60 | pass | pending |
| c1x-summarise-attribution | Indirekte Rede: Quelle und eigene Aussage | 663 | 60 | pass | pending |
| s2-psy-attention | Fokus unter Druck: Aufmerksamkeit, Unterbrechung und die Sprache der Gewissheit | 676 | 60 | pass | pending |
| s4-challenge | Annahmen kritisch prüfen | 638 | 60 | pass | pending |
| s5-nuance | Bedeutungsnuancen verstehen | 674 | 60 | pass | pending |
| s4-argument | Komplexe Argumentation strukturieren | 610 | 63 | pass | pending |
| s4-present | Adressatengerecht präsentieren | 669 | 57 | pass | pending |
| s5-revise | Texte stilistisch überarbeiten | 641 | 66 | pass | pending |
| c1x-argument-concession | Einwände aufnehmen, ohne die Logik zu verlieren | 695 | 68 | pass | pending |
| s2-register | Register bewusst wechseln | 670 | 62 | pass | pending |
| s3-agree | Vereinbarungen absichern | 718 | 55 | pass | pending |
| s3-deescalate | Konflikte deeskalieren | 749 | 65 | pass | pending |
| s3-disagree | Differenziert widersprechen | 731 | 60 | pass | pending |
| s3-negotiate | Interessen aushandeln | 634 | 63 | pass | pending |
| s5-spontaneous | Spontan zusammenhängend reagieren | 725 | 60 | pass | pending |
| c1x-mediate-health | Sprachmittlung: verständlich, ohne Versprechen | 803 | 62 | pass | pending |
| c1x-revise-cohesion | Textzusammenhang: Bezüge und Perspektiven | 827 | 60 | pass | pending |
| s2-mediate | Zwischen Perspektiven vermitteln | 702 | 60 | pass | pending |
| s2-summarise | Kernaussagen verdichten | 695 | 60 | pass | pending |
| s4-ethics | Dilemmata erörtern | 666 | 69 | pass | pending |
| s5-facilitate | Mehrparteiengespräche moderieren | 751 | 60 | pass | pending |
| s6-checkpoint | Übungsprofil auswerten und weiterlernen | 771 | 62 | pass | pending |
| s6-general | Unvorbereiteter allgemeiner Transfer | 761 | 60 | pass | pending |
| s6-retention | Langfristige Verfügbarkeit nachweisen | 857 | 60 | pass | pending |
| s6-specialist | Unvorbereiteter fachlicher Transfer | 715 | 68 | pass | pending |
| c1x-exp-01 | Vom Labor zur Firma: Wissenstransfer an Hochschulen | 649 | 58 | pass | pending |
| c1x-exp-02 | Stadtbäume messen: Passiv, Zweck und Ursache | 636 | 58 | pass | pending |
| c1x-exp-03 | Heidegger und die Technik: Positionen in indirekter Rede wiedergeben | 630 | 55 | pass | pending |
| c1x-exp-04 | KI beweist Sätze: Vermutungen und Belege auseinanderhalten | 613 | 55 | pass | pending |
| c1x-exp-05 | Live-Musik im Labor: Gegensätze und Erklärungen darstellen | 625 | 58 | pass | pending |
| c1x-exp-06 | Psychologische Sicherheit im Team: Fehler zugeben, Kritik höflich äußern | 632 | 55 | pass | pending |
| c1x-exp-07 | Mentale Stärke im Sport: Techniken beschreiben und Partizipialattribute nutzen | 618 | 55 | pass | pending |
| c1x-exp-08 | Echte Pausen: Belastung, Erholung und Zahlen im Arbeitsalltag erklären | 629 | 58 | pass | pending |
| c1x-exp-09 | Zurück ins Büro? Hybrides Arbeiten sachlich abwägen | 616 | 58 | pass | pending |
| c1x-exp-10 | Fachkräfte gesucht: Personalnot im Handwerk und Betrieb erklären | 642 | 55 | pass | pending |

## 6. Per-passage triage results (recomputed here, 0/16 mismatches vs committed report)

| Passage id | Words | Avg words/sentence | C1 markers | Frequent-word ratio | c1GateScore |
|---|---|---|---|---|---|
| rp_academic_01 | 628 | 23.3 | 1 | 0.0 | 63 |
| rp_bildung_01 | 359 | 18.9 | 1 | 0.0 | 45 |
| rp_business_03 | 626 | 13.9 | 1 | 0.0 | 48 |
| rp_culture_05 | 627 | 22.4 | 1 | 0.0 | 63 |
| rp_environment_08 | 734 | 25.3 | 0 | 0.0 | 60 |
| rp_gesundheit_01 | 340 | 17.0 | 2 | 0.0 | 46 |
| rp_legal_02 | 657 | 14.0 | 0 | 0.0 | 45 |
| rp_long_lang_01 | 623 | 26.0 | 0 | 0.0 | 60 |
| rp_long_law_01 | 715 | 22.3 | 0 | 0.0 | 60 |
| rp_long_mobility_01 | 714 | 22.3 | 3 | 0.0 | 68 |
| rp_long_work_01 | 730 | 19.7 | 1 | 0.0 | 62 |
| rp_medien_01 | 404 | 18.4 | 1 | 0.0 | 44 |
| rp_policy_04 | 615 | 17.1 | 1 | 0.0 | 58 |
| rp_psychology_07 | 627 | 20.2 | 0 | 0.0 | 60 |
| rp_science_06 | 649 | 15.1 | 0 | 0.0 | 55 |
| rp_wirtschaft_01 | 343 | 17.1 | 1 | 0.0 | 40 |

(The 0.0 frequent-word ratios are the script defect described in §4, not a
property of the texts.)

## 7. Caveat — read this before quoting any number above

- These are **automated triage figures**: word counts, sentence lengths, a
  15-phrase marker count and a composite score. They say nothing about whether
  a reading is genuinely C1-level, whether its questions have unambiguous
  answers, whether a transcript matches its audio, whether grammar explanations
  are correct, or whether any fact is fabricated. Those are exactly the
  dimensions in `docs/content/editorial-review-checklist.md` — and every one of
  them is still unverified for every unit.
- `automatedStatus: "pass"` is a recorded label with no stated threshold in the
  files fetched; it is not a pass mark and not a sign-off.
- The committed report's optional layers (LanguageTool, Ollama) have never run.
- The frequent-word ratio column is vacuous (0.0 everywhere) because of the
  defect in §4.
- **No `humanReviewStatus` value was changed by this task, and none is changed
  by this document. All 46 units remain `pending`.**

## Sources (all fetched 28 Nov 2026 from `main` @ `a7e9c745`)

- `scripts/editorial_check.py` (SHA `ab776738…`)
- `docs/content/editorial-review-checklist.md` (SHA `a09a40da…`)
- `docs/content/editorial-review-report.json` (SHA `5409c01a…`)
- `docs/content/editorial-review-status.json` (SHA `d6d8f942…`)
- `app/src/main/assets/de_frequency_ranks.json` (SHA `accf259f…`)
- `app/src/main/assets/c1_reading_passages.json` (SHA `b986f740…`),
  `c1_reading_passages_long.json` (SHA `215b4df7…`),
  `c1_reading_passages_expansion.json` (SHA `797ae687…`)
- `app/src/main/assets/c1_curriculum_map.json` (SHA `09e41999…`; `units` is a
  dict keyed by unit id, 46 entries; provenance states the mappings "were
  authored from each unit's actual title, objectives and content.grammar field
  in c1_repo_bundle.json and are not externally certified")
- `app/src/main/assets/c1_repo_bundle.json` — **not retrievable** (1,367,018 bytes;
  `get_file_contents` declines to display; supplied download URL returns 404)
- `docs/qa/ai-evaluation-cases.json` (SHA `95eaf568…`),
  `docs/qa/ai-evaluation-golden-seed.json` (SHA `ce0eee9b…`)
