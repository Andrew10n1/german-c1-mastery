# Content vs official C1 requirements — gap analysis (3 Dec 2026, Instinct, lane K)

Owner request (3 Dec 2026): "Content against c1 official requirements".
Scope: Goethe-Zertifikat C1 (2024 handbook) and telc Deutsch C1 format, CEFR C1
descriptors, grammar/vocabulary coverage. The product goal remains functional C1,
not exam prep; this audit measures the app against the official canon and marks
each gap as FIXED on this branch, FIXABLE (proposal ready) or STRUCTURAL (bigger work).

## Sources (read live 3 Dec 2026)

- Goethe-Institut, "Goethe-Zertifikat C1 — Handbuch Prüfungsziele · Testbeschreibung" (2024):
  https://www.goethe.de/pro/relaunch/prf/de/Handbuch_Pruefungsziele_Testbeschreibung_C1.pdf
- telc Deutsch C1 structure: https://www.telc.net/sprachpruefungen/zertifikatspruefung/deutsch/telc-deutsch-c1-beruf/
  and https://www.cornelsen.de/empfehlungen/deutsch-als-fremdsprache/pruefungsvorbereitung/c1/telc-deutsch-c1
  (Lesen+Sprachbausteine 90 min, Hören ~40 min, Schreiben 1 Text 70 min, mündlich ~16-24 min;
  Sprachbausteine = grammar/vocabulary in context, MC).

## Official Goethe-C1 format (handbook 2024)

| Modul | Teile | Items | Punkte | Minuten | Task types |
|---|---|---|---|---|---|
| Lesen | 4 | 30 | 100 | 65 | authentic texts (~2000 words: Zeitschriftenartikel, populärwiss. Kommentar, Fachzeitschrift); T1 Lückentext MC, T2–T4 MC/matching; global, detail and selective reading |
| Hören | 4 | 30 | 100 | 40 | podcast (1x), expert interview (2x), longer discussion (1x), Vortrag (2x); authentic L1 tempo; matching + MC + stimmt/stimmt nicht |
| Schreiben | 2 | — | 100 | 75 | T1 Diskussionsbeitrag in seriösem Forum, ~230 words, neutral register, 4 Inhaltspunkte; T2 halbformelle E-Mail, ~120 words, Sie-Form, 4 Inhaltspunkte; total ≥350 words |
| Sprechen | 2 | — | 100 | 20 | T1 Vortrag ~5 min, structured, 4 Sprachfunktionen, then Q&A; T2 Diskussion pro/contra, react to partner, reach summary/agreement |

Pass mark per module: 60 %. CEFR-C1 descriptors in the handbook require register
control (switch register within one exchange), structured argumentation with
Unterpunkte/Beispiele/Begründungen, clarification strategies, spontaneous handling
of interruptions.

## App inventory (main @ 8647da73 + lane K)

- 46 units (stages s0–s6 + c1x), 18 grammar topics, 25 speech functions,
  publishedReferenceSyllabus: 12 canonical C1 grammar areas, all mapped to authored topics.
- Lesen: 16 curated reading passages with comprehension tasks (628+ words, C1-marked)
  + authentic readings for all 46 units + 7 live feeds.
- Hören: 46 lesson listening episodes, 8 external listening sources, live podcast feeds,
  on-device Whisper fallback.
- Schreiben: 53 prompts = 24 "Schreiben T1" + 10 "Schreiben T2" + 19 free text-type training;
  each prompt carries requiredRegister, target/trap collocations, model response.
- Sprechen: 10 exam-format scenarios (5× goethe_speaking_t1 Vortrag, 5× goethe_speaking_t2
  Diskussion, with expectedStructure + followUpQuestions) + 24 sentence-level pragmatics drills.
- Assessment bank: 18 integrated tasks (WRITING + SPEAKING parts) across BERUF/STUDIUM/
  ALLTAG_AMT/DISKUSSION. Placement bank: 19 items, per-pillar calibration.
- Exam simulation: ExamSimulationEngine assembles a full timed mock (Lesen/Hören/Schreiben/
  Sprechen) from in-app generators, honestly labelled as simulation.
- Wortschatz: 750 collocations, 116 chunk probes, 104 vocab cards, 30 synonym/antonym
  entries, 10k frequency ranks. Sprachmittlung: mediation scenarios exist (C1 core).

## Gaps

### FIXED on this branch (feat/lane-k-engine)

- G1 Exam-simulation durations deviated from the official module table
  (Schreiben 80 → official 75 min; Sprechen 24 → official 20 min).
  Fixed in ExamSimulationEngine.SectionKind; Lesen 65 / Hören 40 already matched.
  No test pinned the old values (checked ExamSimulationEngineTest).
- G2 Schreiben T1 length (fixed 3 Dec 2026). All 24 "Schreiben T1" prompts now ask
  minWords 230 with "(ca. 230 Wörter)" inline (forum_03/forum_04: "von circa 230
  Wörtern"). Every modelResponse was re-authored to 216–256 words (centered on ~230)
  in the prompt's own register and collocation set — expanded argumentation, extra
  evidence/counter-argument blocks, original openings kept where sound; three
  grammatically broken openings (t1_07, t1_09, t1_10) were repaired. T2 prompts
  intentionally unchanged. WritingPromptFormatIntegrityTest pins writingType fields
  only, no word counts (checked).

- G2 Schreiben T1 length below official — FIXED 3 Dec 2026 (see FIXED section below).
  T2 note still open: app T2 asks 120–220 words, official T2 is ~120; left unchanged
  per parent scope (G2 covered T1 only).

### FIXABLE — proposals with exact targets (not applied in this pass)
- G3 Hören exam-format tasks — FIXED 3 Dec 2026. New bank
  app/src/main/assets/c1_hoeren_pruefungsformat_bank.json: for each of the 30 listening
  episodes with verifiable key-term glossaries a Zuordnung set (3-5 statements → terms,
  verbatim glosses, correct by construction) plus 4 stimmt/stimmt-nicht statements
  (2 verbatim glosses, 2 authored counter-claims). 16 of 46 episodes have degenerate
  source glossaries (single-letter terms) and are honestly excluded in excludedUnitIds
  until their source content is enriched. Loader HoerenPruefungsformatLoader (data-app)
  + HoerenPruefungsformatBankIntegrityTest (structure, honesty label, coverage ==
  usable-source episodes, verbatim traceability, loader round-trip). Labelled format
  simulation, not original exam material.
- G4 Lesen Teil-1 format — FIXED 3 Dec 2026. New bank
  app/src/main/assets/c1_lesen_lueckentext_bank.json: 32 authored Lückentext-MC items
  (2 per curated passage, all 16 passages covered), gapping tested C1 features
  (Konnektoren, Korrelate weder/sowohl, Genitiv-Idiome, Konjunktiv I, statt+zu,
  anhand dessen, uneingeleitete Nebensätze), 4 distinct options each, explanationDe
  per item. Loader LesenLueckentextLoader (data-app, fault-tolerant like
  PrecisionTaskLoader) + LesenLueckentextBankIntegrityTest. Labelled as format
  simulation, not original exam material.
- G5 Grammar canon vs C1 inventory — FIXED 3 Dec 2026. Three new authored topics
  added: futur2-vermutung, informationsstruktur, negation-differenziert, each with
  a 3-slide checkpointed visual module (C1GrammarTopicModulesData: mod_futur2,
  mod_informationsstruktur, mod_negation) and two unit hooks each in the curriculum
  map (s1-uncertainty + c1x-data-evidence; s5-revise + c1x-revise-cohesion;
  s5-nuance + s4-challenge). Grammar syllabus now 21 topics, coverage test still
  requires every topic to be unit-hooked. Machine-reviewed, no human sign-off.

### STRUCTURAL / already covered elsewhere

- G6 Register-Wechsel is a graded C1 skill (handbook Schreiben T1/T2, Sprechen).
  Covered in principle (switch-register function, register-nominal topic,
  requiredRegister per writing prompt). The interactive Register-Leiter (12 ladders)
  sits on branch feat/lane-h-new-features, not merged at audit time; lane H owns
  fixing its 3 weak ladders and growing beyond 12. Not touched here.
- G7 Official Sprechen T1 is a ~5-minute Vortrag; app scenarios ask ~3 minutes.
  Acceptable for training granularity; noted, no change proposed.
- G8 telc Sprachbausteine (grammar/vocab MC in context) is covered by the quiz and
  collocation banks (116 probes + 750 collocations) — no gap.
- G9 Sprachmittlung (mediation, CEFR C1 core and telc-relevant) is covered by the
  mediation scenarios — no gap.
- G10 The simulation honestly labels itself "not an official Goethe paper" — keep
  that label on any new exam-format content from G3/G4.

## Notes on evidence level

Format facts above come from the cited official pages/PDF read on 3 Dec 2026.
Content counts come from the JSON banks in app/src/main/assets on this branch.
"Coverage" means training material exists; German correctness of individual items
is editorial review, not established by this audit (see the 110 AI-evaluator cases
still unreviewed in docs/qa/master-spec-traceability.md).
