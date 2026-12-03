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

### FIXABLE — proposals with exact targets (not applied in this pass)

- G2 Schreiben T1 length below official. The 24 "Schreiben T1" prompts ask
  minWords 120–180 ("ca. 150–180 Wörter" inline); official T1 is ~230 words and the
  module total is ≥350. Recommendation: raise T1 minWords to ~230 and T2 to ~120
  (official T2 is ~120; app T2 asks 120–220, partly far above). Text types themselves
  are appropriate (Forum/Stellungnahme/Leserbrief ≈ Diskussionsbeitrag; formal E-Mail/
  Beschwerde = T2). Not mass-edited here: every prompt carries the word count inline
  in its German instruction, so this is 24+10 careful text edits, not a constant flip.
- G3 Hören has no exam-format task types in regular training. Official Hören uses
  matching (statements → items) and stimmt/stimmt-nicht-stimmt/nicht gesagt at
  authentic tempo, texts heard once (T1/T3) or twice (T2/T4). The app trains listening
  via episodes/missions and reconstructs gaps (ListeningReconstructionEngine); the
  exam simulation's ListeningProbes are the only MC-after-audio tasks. Proposal: add a
  "Hörverstehen-Prüfungsformat" generator producing 6-item matching sets from the
  existing 46 listening episodes (transcripts exist), marked as simulation.
- G4 Lesen Teil-1 format (Lückentext MC — careful reading of language in context)
  is not trained as such. Closest existing: chunk probes (vocab cloze) and reading
  passage comprehension tasks. Proposal: derive Lückentext sets from the 16 curated
  passages (gap the tested connectors/particles, 4-option MC).
- G5 Grammar canon vs C1 inventory: the 12-area published syllabus covers the hard
  C1 core (Nominalisierung, Passiv+Ersatz, Konjunktiv I/II, subjektive Modalverben,
  Partizipialattribute, Konnektoren, Funktionsverbgefüge, Pronominaladverbien,
  Relativsätze, Modalpartikeln, Register). Areas a C1 canon usually adds that have
  NO authored topic: Futur II (Vermutung über Vergangenes), Wortstellung/
  Informationsstruktur (Vorfeldwahl, Thema-Rhema), differenzierte Negation.
  Proposal: 3 new grammar topics + at least one unit hook each; content must be
  authored, not generated ad hoc (German correctness needs review).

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
