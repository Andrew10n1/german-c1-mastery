# Workstream 01 — Full content and curriculum audit (23 Nov 2026)


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **SUPERSEDED 29 Nov 2026 — "no curriculum content changed since this snapshot" (27 Nov).**
  The 28 Nov LanguageTool corrections changed the bundle (496 corrections, `dfb5f57f` +
  `8f0751c7`; re-sweep zero fixable real errors remaining). Bundle counts unchanged
  (46/46/46). This audit remains a valid historical snapshot from 23 Nov 2026.

Status: **AUDIT COMPLETE — historical snapshot from 23 Nov 2026; no curriculum content was generated or modified in this workstream.**
Last status: 27 Nov 2026 — still true: no curriculum content changed since this snapshot (the
27 Nov work touched engine calibration, reliability, diagnostics and UI visuals; one added
presentation-level skill domain, `COLLOCATIONS`, in the committed Coach-hub batch).
Method: three independent source-level audits (units/domain, grammar, skills/media) reading actual
JSON assets, loaders, engine code and composables. Every claim below carries a file reference.
This is an evidence-based snapshot, not a German-native-editorial sign-off and not learner testing.
It supersedes the inventory guesses in older docs where they conflict, but later dated updates
supersede this snapshot where noted.

## Status reconciliation (25 Nov 2026)

- The lesson bundle has **36/36** listening entries marked `reviewed_transcript` with non-empty
  `keyTerms`; **21/36** have direct `audioUrl` values and **15/36** remain page-only. Reviewed
  content does not imply in-app playability. See
  [`media-linked-vocabulary-audit.md`](media-linked-vocabulary-audit.md).
- The three Explore video records have reviewed caption tracks for tap-to-practice. This does not
  add in-app video playback to lesson sessions.
- The Relativsatz/Passiv modules became reachable after the module-selection fix; the 23 Nov
  finding below is historical.
- The writing beat was subsequently wired through `WritingRevisionLoop`; templated models and
  broader format/multi-round coverage remain open.

The unit-by-unit table and other counts below describe the 23 Nov audit state. Do not use them
as a current remediation list without checking the dated updates and current assets.

## Executive summary

> **UPDATE (WS02, 23 Nov 2026):** `s2-data` (Sport · U17-Passquoten) has been replaced by the new
> unit `s2-psy-attention` (Psychologie/Arbeitswissenschaft: Fokus, Unterbrechung, Gewissheitsgrade;
> wer/was-Relativsätze), closing the Psychologie=0 gap. All 27 remaining legacy units' EV/U-Youth/
> Swabian context frames were re-contextualised across 11 domains; the eight `c1x-*` units received
> real listening dialogues plus listening episodes (parity achieved, 36/36 units covered).
> Unit/deck/episode counts: 36/36/36 unchanged; bridges 28→27 (s2-data bridge removed, no c1x book
> bridges added — lesson mappings could not be verified without the physical books, so none were invented).

The repository holds a substantial but **unevenly integrated** content system. The headline
findings a serious C1 learner would notice:

1. **There are 36 curriculum units, not 35** (`c1_repo_bundle.json`, unit array from line 11;
   `RepoBundleLoader.kt:238-369`). Eight are newer `c1x-*` units; 28 are legacy `s*`-units.
2. **Domain skew is real but must be measured two ways.** All 28 legacy units share an
   automotive/football/Swabian *context frame* (28/36 = 77.8%, confirming the 73–82% claim for
   framing). By *primary reading topic* the strict Sport+Auto share is 16/36 = 44.4% (66.7% with
   broad "everyday" grouping) — the 73–82% figure is overstated for primary topic.
   **Psychologie and Umwelt are absent (0 units)**; Kultur/Medien, Technologie, interdisciplinary
   coverage are 1 unit each.
3. **Historical finding (closed after this audit): the two grammar modules were not reachable in the UI.**
   `C1CurriculumRepository.getModuleForPillar()` (`C1CurriculumRepository.kt:172-173`) and
   `VisualSessionBeat` (`VisualSessionBeat.kt:263-265`) resolve by `first { pillar == … }`, so only
   the first SATZGEFUEGE module (`mod_satzgefuege`) rendered at audit time. A later selection
   fix made `mod_relativsatz` and `mod_passiv` reachable; see the integration/controller change log.
4. **Several high-quality assets are loaded but never shown to learners.** The 10 Goethe speaking
   scenarios (`getGoetheSpeakingScenarios()` has zero consumers), 15 mediation tasks (scheduled as
   beats but gated out at `VisualSessionBeat.kt:392-393`), the 16 immersion missions' comprehension
   fields, and all visual-module checkpoint results.
5. **Writing quality is undercut by templating, not by incorrect German.** 15/26 writing models open
   with "Angesichts"; 20/26 use "Zwar … allerdings". The blind two-round UI issue noted at audit
   time was later closed by wiring the beat through `WritingRevisionLoop`; template repetition and
   broader format/multi-round coverage remain open.
6. **Historical finding for immersion missions:** all 10
   `authenticMissions` have empty `audioUrl` and self-declared AI-fictional transcripts; real audio
   existed only via 7 live RSS feeds in this audit. Two `externalUrl`s were YouTube *search* pages,
   not audio. This concerns the immersion-mission dataset, not the subsequently curated 36 lesson
   listening entries; see the current media audit for their playback coverage.
7. **No incorrect German was found in the sampled prose.** The dominant defects are design,
   authenticity, integration and repetition — not linguistic correctness. This is a crucial
   distinction for remediation priority.

## Existing content inventory (verified)

All 19 JSON asset files are referenced by production Kotlin — none is orphaned:
- `c1_repo_bundle.json` → `RepoBundleLoader.kt:78` (+ `GermanLearningResourceDiscovery.kt:319`)
- `c1_content_sources.json` → `GermanLearningResourceDiscovery.kt:264`
- `c1_personalized_library.json` → `PersonalizedLibraryLoader.kt:110`
- `c1_precision_tasks.json` → `PrecisionTaskLoader.kt:14`
- `de_frequency_ranks.json` → `DiagnosticController.kt:240`, `VocabularyFrequencyRanker.kt:13`
- 12 year/expansion assets → `YearExpansionLoader.kt:58-70`

Counts at the 23 Nov audit snapshot: 36 units + 36 visual decks; 42 personalized exercises; 83 comprehension questions;
10 conversations; 15 mediation tasks; 12 track roleplays; 6 reading passages in
`c1_reading_passages.json` plus 36 unit readings; 10 authentic listening missions; 16 immersion
missions; 7 live podcast feeds; 26 writing prompts; 10 Goethe speaking scenarios; 32 pack exercises;
10 new-domain families/exercises. See `docs/content/content-audit.md` for the baseline inventory.
These are historical source-read counts; later dated curation notes and current assets supersede
them for media/playback status.

Dead data *inside* `c1_repo_bundle.json` (parsed nowhere): `contentProvenance` on all units,
root `contextLabels`, `skillCategoryMeta`, `errorCategoryLabels`, root `speakingPrompts` (12 —
superseded by 24 standalone prompts) and `assessmentBank` (12 — superseded by standalone asset).
Stale "28 units" comments remain at `RepoBundleLoader.kt:145,237` and `DiagnosticController.kt:1238`.

## Unit-by-unit audit (all 36)

Legend: domain abbreviations — Auto, Sport, Allg (Alltag), Wirt (Wirtschaft/Beruf), Pol, Wiss,
Ges, Bild, Kult (Kultur/Medien), Tech, Inter, Bez (Beziehungen/Kommunikation).
"Ex" = exercise count (main MC + readingQuestions + 5 productive tasks + deck checks + media quizzes).
All 36 units carry non-empty reading/listening/speaking/writing/interaction/transfer fields;
the 8 `c1x-*` units have **stub listening** (121–202 chars, bare A/B dialogue, e.g. bundle:2817),
no `lessonListeningEpisodes` entry and no book bridge.

| ID (bundle line) | St | Domain / topic | Grammar target | Ex | Disposition + reason |
|---|---|---|---|---|---|
| s0-profile (~31) | 0 | Bez · Sprachbiografie | um … zu vs damit | 13 | REFINE — strong text; ENGINEERING/COACHING/SOCIAL contexts force EV/U13/Swabian into a goals lesson |
| s0-diagnose (~130) | 0 | Wirt · Pflege-Übergabe | Konjunktiv I in Fremdurteilen | 13 | KEEP — genuine workplace domain, accurate Konjunktiv I model |
| s0-repair (~230) | 1 | Auto · Fahrdynamiklabor | indirekte Fragen, Verständnis bestätigen | 13 | REWRITE — good pragmatics; reading Auto + listening football; switch listening to neutral service |
| s0-retrieve (~330) | 1 | Sport · U13-Trainer | dass-Satz Verbendstellung | 13 | REFINE — pedagogy sound; replace football frame with university/workplace recall |
| s2-data (~430) | 2 | Sport · U17-Passquoten | Partizipialattribute, allerdings/zumal | 13 | REPLACE — superseded by c1x-data-evidence/c1x-data-percent in academic/business domains |
| s4-challenge (~530) | 2 | Sport · U19-Taktikbericht | Präsuppositionen, Alternativursachen | 13 | REWRITE — excellent critical thinking, entirely football; re-contextualise to media/politics |
| s5-nuance (~630) | 2 | Pol · Bahnpaket-Debatte | Litotes, epistemische Modalverben | 13 | REFINE — C1 reading genuine; `expressions` are 3-sentence dialect explanations, not Redemittel |
| s4-argument (~756) | 3 | Sport · Kleinfeldspiele-Stellungnahme | Konzession, Konjunktiv II | 15 | KEEP — best argument model; unique media quiz; sport legitimate here |
| s4-present (~855) | 3 | Auto · EV-Sicherheitskonzept | Partizipialattribute vs Relativsätze | 13 | REWRITE — transferable lay-explanation skill; swap Prüfstand frame for policy/health |
| s5-revise (~985) | 3 | Wiss · Doktorandin, Stil | Referenz, Nominal- vs Verbalstil | 13 | KEEP — "Inhaltlich stark, stilistisch nicht einreichbar" is authentic C1 register |
| s2-register (~1070) | 4 | Auto · Qualitätsingenieurin | formell/informell | 13 | REWRITE — good aim; all three contexts ECU/TCU/Zulieferer |
| s3-negotiate (~1170) | 4 | Allg · Mieterversammlung | wenn/falls/sofern, Konjunktiv II | 13 | KEEP — non-automotive, authentic housing pragmatics |
| s3-disagree (~1270) | 4 | Sport · U14-Elternwunsch | Konjunktiv I distanzierte Wiedergabe | 13 | REFINE — natural dialogue; football primary + Auto listening |
| s3-deescalate (~1398) | 4 | Sport · U15-Spielzeit | vorangestellte dass-/ob-Sätze | 13 | REWRITE — invented Swabian orthography, self-disclaimed "nicht regional validiert" |
| s3-agree (~1501) | 4 | Sport · Vereinsheim | Passiv verdeckt Zuständigkeit | 13 | REWRITE — same unvalidated pseudo-dialect |
| s5-spontaneous (~1603) | 4 | Sport · U15-Eltern | Kohäsion, Denkzeit gewinnen | 13 | REFINE — good scaffolding; synthetic dialect annotation |
| s2-summarise (~1708) | 5 | Auto · Rekuperationsstufe | Nominalisierung ohne Aussageverstärkung | 13 | REWRITE — strong evidence discipline; automotive-only + pseudo-dialect |
| s2-mediate (~1810) | 5 | Auto · TCU vs ECU | Konjunktiv I, neutrale Wiedergabe | 13 | KEEP content / REWRITE frame — excellent neutral paraphrase; 100% automotive |
| s4-ethics (~1912) | 5 | Inter · Softwarefirma, Datenschutz | konzessive + konditionale Zielkonflikte | 12 | KEEP — rare interdisciplinary C1 text, idiomatic |
| s5-facilitate (~2003) | 5 | Ges · Bürgergespräch | Konjunktiv I, Protokoll | 12 | KEEP — strong civic domain; listening reverts to football |
| s6-general (~2095) | 6 | Pol · Nahverkehrsticket | Passiversatzformen, Relativadverbien | 12 | KEEP — political/public domain |
| s6-specialist (~2185) | 6 | Auto · Hybridantrieb-Review | Partizipialattribute, Evidenzgrenzen | 12 | REWRITE — method transferable; content pure automotive |
| s6-retention (~2277) | 6 | Sport · U12 Rondo | Modalpartikeln | 12 | REWRITE — football-only + synthetic dialect |
| s6-checkpoint (~2368) | 6 | Bild · Hochschule, Rückmeldebericht | indem-Satz, Maßnahmenplan | 12 | KEEP — meta-learning capstone in education setting |
| s1-explain (~2440) | 1 | Allg · WG, elektronisches Rezept | Temporalsätze | 12 | KEEP — everyday but not auto/sport |
| s1-justify (~2500) | 1 | Wirt · Miete vs Eigentum | Konjunktiv II hypothetical | 12 | KEEP — economic decision-making |
| s1-uncertainty (~2580) | 1 | Auto · Hybrid-Rucken | Konjunktiv II epistemisch | 12 | REWRITE — high-value modality; evidence grid all ECU/TCU |
| s1-feedback (~2660) | 1 | Tech · Sprintdemo | als vs immer wenn | 12 | KEEP — modern workplace, nuanced |
| c1x-data-evidence (2799) | 2 | Wiss · Bibliotheksjahresbericht | könnte, während | 12 | KEEP — listening was curated after this audit; book bridge remains unverified |
| c1x-summarise-attribution (2870) | 2 | Kult · Lokalzeitung, Radstreifen | Konjunktiv I, Quellenzuordnung | 12 | KEEP — fills Media/Politics; listening was curated after this audit |
| c1x-explain-passive (2950) | 1 | Allg · Wohngeld-Bescheid | sich lassen + Inf, sein + zu + Inf | 12 | REFINE — correct contrast; didactic reading |
| c1x-argument-concession (3040) | 4 | Pol · Podium Tempolimit | obwohl vs trotzdem, zwar … allerdings | 12 | KEEP — politics/science debate; meta-framing textbook-like |
| c1x-explain-participles (3120) | 2 | Allg · Bauordnungsamt | Partizip I vs II im Attribut | 12 | REFINE — extreme parsing puzzle, artificial complexity accepted as drill |
| c1x-mediate-health (3200) | 5 | Ges · Nachbar nach Knie-OP | indirekte Fragen, Zusage vs Möglichkeit | 12 | KEEP — only true private-person mediation unit |
| c1x-revise-cohesion (3290) | 5 | Bild · Schreibberatung | Pronomenbezüge auflösen | 12 | KEEP — good academic-writing domain |
| c1x-data-percent (3370) | 2 | Wirt · Quartalsbericht | von … auf, Prozent vs Prozentpunkte | 12 | KEEP — high-value numeracy, clean examples |

## Verified domain distribution

Two measures, both reported (they answer different questions):

**Context-framing measure — 77.8% at audit time.** All 28 legacy `s*` units carry the identical
6-track context map (ENGINEERING = EV/ECU/TCU/Fahrdynamik/FMEA; COACHING = U11–U15 football;
SOCIAL = Swabian/Verein — e.g. bundle:19-24, `RepoBundleLoader.kt:251-254`). 28/36 = 77.8%.
The 8 `c1x-*` units had generic placeholders in those tracks at audit time.

**Primary reading-topic measure — skew smaller:**

| Domain | Units | % | Domain | Units | % |
|---|---|---|---|---|---|
| Sport (Fußball) | 9 | 25.0 | Gesellschaft | 2 | 5.6 |
| Automotive | 7 | 19.4 | Bildung | 2 | 5.6 |
| Alltag | 4 | 11.1 | Beziehungen/Kommunikation | 1 | 2.8 |
| Wirtschaft/Beruf | 3 | 8.3 | Kultur/Medien | 1 | 2.8 |
| Politik | 3 | 8.3 | Technologie | 1 | 2.8 |
| Wissenschaft | 2 | 5.6 | Interdisziplinär | 1 | 2.8 |
| Psychologie | 0 | 0 | Umwelt | 0 | 0 |

Strict Sport+Auto = 44.4%; +Alltag = 55.6%; broad "everyday" grouping = 66.7%.
The expansion layer only partially helps: `c1_new_domain_scenarios.json` adds 10 families with
domains including ACADEMIC_RESEARCH/INTERCULTURAL_MOBILITY, but 3 of 6 `c1_reading_passages.json`
entries are still automotive (`rp_academic_01` 800-Volt, `rp_business_03` E-Hybrid,
`yr_digital_08` automatisiertes Fahren).

## Grammar audit — all 16 topics

Key: E explanation · V visual module/diagram · X examples · Q exercises · P production ·
F feedback/key · R retrieval/transfer · U UI integration. ✓ present · ◐ partial · ✗ absent.

| # | Topic | E | V | X | Q | P | F | R | U | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | Word order | ✓ | ◐ | ✓ | ✓ | ◐ | ✓ | ◐ | ✓ | COMPLETE |
| 2 | Nebensätze | ✓ | ◐ | ✓ | ✓ | ◐ | ✓ | ◐ | ◐ | PARTIAL |
| 3 | Relativsätze | ✓ | ◐ | ✓ | ✓ | ◐ | ✓ | ◐ | **✗ dead** | PARTIAL |
| 4 | Konjunktiv I | ✓ | ◐ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | COMPLETE |
| 5 | Konjunktiv II | ✓ | ◐ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | COMPLETE |
| 6 | Passiv | ✓ | ✓ | ✓ | ◐ | ◐ | **✗** | ◐ | **✗ dead** | PARTIAL |
| 7 | Nominalisierung | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | COMPLETE |
| 8 | Partizipialkonstruktionen | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | COMPLETE |
| 9 | Präpositionen | ✓ | ✗ | ✓ | ✓ | ✓ | ✓ | ◐ | ◐ | PARTIAL |
| 10 | Verben mit Präpositionen | ✓ | ◐ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | COMPLETE |
| 11 | Adjektivdeklination | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | **MISSING** |
| 12 | Konnektoren | ✓ | ◐ | ✓ | ✓ | ✓ | ✓ | ◐ | ◐ | PARTIAL |
| 13 | Temporale Strukturen | ✓ | ◐ | ✓ | ✓ | ◐ | ✓ | ◐ | ◐ | PARTIAL |
| 14 | Kausale Strukturen | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | COMPLETE |
| 15 | Modal expressions | ✓ | ◐ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | COMPLETE |
| 16 | Idiomatic constructions | ✓ | ✗ | ✓ | ✓ | ✓ | ✓ | ✓ | ◐ | PARTIAL |

Evidence notes and module architecture:
- `C1VisualModulesData.kt` holds exactly **8 modules / 16 slides / 7 checkpoints**. Newest:
  `mod_relativsatz` (lines 319-366, checkpoint 342-347) and `mod_passiv` (367-408, **no checkpoint**).
- Only 4 of 8 diagram types render real slide sentences: NOMINAL_TRANSFORM_FLOW
  (`VisualInfographics.kt:304-373`), PARTICIPLE_UNPACK_TREE (`:475-517`), plus schematic
  SENTENCE_BRACKET_ARCH (`:376-405`, ignores its `rule` parameter). KONJUNKTIV_SPECTRUM
  (`:429-452`), MODAL_PARTICLE_MATRIX (`:520-549`, hardcoded ja/doch/halt/etwa ≠ slide content),
  ARGUMENT_PYRAMID (`:569-602`), COLLOCATION_NETWORK (`:605-635`), TEKAMOLO_PIPELINE (`:638-649`)
  are decorative/hardcoded.
- **Integration defect:** `getModuleForPillar()` (`C1CurriculumRepository.kt:172-173`) and
  `VisualSessionBeat.kt:263-265` use `first { pillar == … }`. All three SATZGEFUEGE modules share a
  pillar → only `mod_satzgefuege` renders. `getAllModules()` (`:167`) has no UI caller.
- **Checkpoint evidence loss:** `VisualLessonDeck` displays feedback (`VisualLessonDeck.kt:342-352`)
  but its only call site (`VisualSessionBeat.kt:938`) omits `onCheckpoint` (default no-op at `:95`);
  `DiagnosticController.recordVisualCheckpoint()` (`:2882`) has no callers. No module's checkpoint
  answers feed mastery or SRS.
- Rich unlabelled coverage exists in `c1_year_chunks_probes.json` (104 cards/116 probes),
  `c1_precision_tasks.json`, and per-unit `grammar`/`microCheck`/`clausePuzzle` fields — merged into
  live pools at `C1CurriculumRepository.kt:40-54`, but not topic-labelled or transfer-tracked.

## Speaking audit

Inventory (source-read): 10 Goethe scenarios (`c1_year_speaking_scenarios.json`); 8+8+6 pack
exercises (`c1_year_scenarios_pack1/2/3.json`); 10 new-domain families/exercises
(`c1_new_domain_scenarios.json`); 15 mediation tasks, 12 track roleplays, 10 conversations,
12 speakingPrompts in `c1_repo_bundle.json:10080+` (the bundle's own 12 `speakingPrompts` are dead).

**Template duplication — confirmed severe.** `goethe_t1_01` and `goethe_t1_02` share
"Einleitung … ‚Angesichts…‘", "Konzession: ‚Zwar… allerdings‘", "Fazit: ‚Unter dem Strich…‘",
identical 0.2×5 rubric weights and near-identical model skeletons (JSON lines 7-14/36 vs 44-51/73).
All five T2 models use "Zwar … allerdings" + "Wäre es denkbar" + "Rechnung tragen".

**Strengths:** pack exercises have real spontaneity (`SPONTANEOUS_SPEAKING` beat, time-pressure
tasks), explicit `subRegister` in all 32, and follow-up questions in the 10 Goethe scenarios
(4 each). The 15 mediation tasks are the best-written assets (source/recipient/pitfalls/model,
e.g. `med_1` BauGB→neighbour, `med_8` English safety report→works council).

**Integration defects (critical):**
- Goethe scenarios **unreachable**: loaded (`YearExpansionLoader.kt:90,469-497`), exposed
  (`C1CurriculumRepository.kt:125-129`), but `getGoetheSpeakingScenarios()` has zero consumers.
- Mediation tasks **scheduled but not rendered**: `StintSequenceOptimizer.kt:620-645` creates a
  mediation beat, but `VisualSessionBeat.kt:392-393` content gate ignores `mediationScenario`
  ("Dieser Schritt ist noch nicht bereit"); `renderVisualSituationBeat` (`:1599-1647`) is generic;
  `VisualMediationFunnelCard` (`VisualStoryLearningComponents.kt:1069`) has no callers.
- Pack exercises **are reachable** (`PersonalizedLibraryLoader.kt:33-38` →
  `DiagnosticController.kt:1319-1321` → `StintSequenceOptimizer.kt:314-378` →
  `VisualSessionBeat.kt:273-276,943-980`).
- `SpeakHomeScreen` reads **no** JSON scenario asset — hardcoded personas, drill, listening turns
  and 2 hardcoded simulation scenarios only.
- Unexpected developments exist only in hardcoded `DiscussionSimulationEngine.kt:71,87,104,115`.

## Writing audit

`c1_year_writing_prompts.json` has 26 prompts: 20 Goethe T1/T2 (writingType inferred at load,
`YearExpansionLoader.kt:499-505,515`) + 6 functional types with explicit writingType
(FORUMSBEITRAG, EROERTERUNG, KOMMENTAR, WISSENSCHAFTLICHE_STELLUNGNAHME, FORMELLE_ANFRAGE,
ARGUMENTATIVER_GASTBEITRAG). The 6 functional types have **truncated model texts**
("KI-generierter Musterabschnitt, kein vollständiger 300-Wörter-Text", JSON:548) and only 3+2
collocations vs 6–11+2–5 in the Goethe prompts.

**The full loop exists but is dead from the UI:** `WritingRevisionLoop.kt:55-163` (rounds,
deltas, honest MAX_ROUNDS_REACHED) → `DiagnosticController.kt:437-468` → revision-aware evaluator
`GeminiC1Service.kt:592-655` (previous draft/scores/next step/addressedPreviousFeedback). No UI
caller. The UI path (`VisualSessionBeat.kt:1286-1468`) calls only
`GeminiC1Service.evaluateAndUpgradeWriting` (`:963-1063`) with no prior-context — round 2 is
re-scored blind and "addressedPreviousFeedback" is never checked. No explicit PLAN stage.

**Templating:** 15/26 models open "Angesichts"; 11 T1 models repeat
"Angesichts der X lässt sich Y nicht von der Hand weisen – doch …" (JSON:22, :342);
15/26 "Unter dem Strich"; 20/26 "Zwar … allerdings". Same collocations recycled in speaking models.

## Reading audit

`c1_reading_passages.json`: 6 passages, all comprehension-complete (6 tasks each across
GLOBAL_UNDERSTANDING, DETAIL_COMPREHENSION, IMPLICIT_MEANING, VOCABULARY_IN_CONTEXT,
TEXT_STRUCTURE, CROSS_TEXT_SYNTHESIS). Verified actual word counts equal declared: 628, 657, 626,
615, 627, 649 — **600–1000 claim verified**. Plus 36 unit readings (610–857 words, mean 714).
Total pool = 42 passages.

All sources self-declare "KI-generiert, fiktiv" — honest but **zero authentic publisher text**.
Language quality is genuinely good (e.g. `rp_culture_05`: "Man muss dem Regisseur eines lassen:
Er scheut den Konflikt mit dem Publikum nicht…"; hedged science in `rp_academic_01`).
UI: `C1CurriculumRepository.kt:134-138` merges units + 6; `StintSequenceOptimizer.kt:251-265`;
`VisualSessionBeat.kt:814-935` renders with word count/source, tap-gloss, retrieval mode and
records first-choice results (`:851`).

## Listening audit

**No bundled audio.** 10 `authenticMissions` in `c1_year_authentic_missions.json` have **all
`audioUrl` empty**, `authenticityVerified: false`, `publishedAt: 0`; only publisher landing pages.
16 immersion missions (`c1_year_media_audit.json:91+`, `c1_year_scenarios_pack2.json:896+`) likewise
store no audio. All 10 `transcriptDe` are self-declared "KI-generierter, fiktiver Übungskontext.
Kein Transkript einer veröffentlichten oder aktuellen Folge" (~740–1070 chars) — short fabricated
scripts, not episode transcripts. `YearExpansionLoader.kt:433-437` correctly stamps probes
`isAiGenerated = true` with honest `sourceResourceAccessNote`.

**Real audio exists only via RSS**: `PodcastRssClient.kt:39-92` has 7 live feeds (moove,
schlusskonferenz, SWR2, Tagesschau, DLF, NDR, BR; verified 2026-11-22) with playback in
`PodcastTranscriptPlayer.kt:94-104,220-228,277-300`, publisher-transcript-only path
(`PodcastTranscriptRepository.kt:7-24`, rejects HTML pages) and device probe
(`PodcastPlaybackProbeTest.kt:33-68`). Old hosts returning 404 are documented at
`PodcastRssClient.kt:44,51`.

**Defects:** `auth_bloch_06` and `auth_manuthiele_07` use YouTube *search* URLs as `externalUrl`
(JSON:370,441) — not audio. All 10 mission cards print "ECHTES HÖRVERSTEHEN"
(`VisualSessionBeat.kt:1720`) while supplying no audio, overstating the asset. Comprehension fields
of the 16 immersion missions (`checkQuestionDe`, `activeReactionPromptDe`,
`sampleSovereignReactionDe`) have **no UI consumer**. Segment fields (`segmentStartSec/EndSec`)
are unused; the player always takes `episodes.firstOrNull()` (`PodcastTranscriptPlayer.kt:106`).
`c1_content_sources.json` feed ids don't match mission `podcastFeedId`s — unknown ids fail loudly
(`PodcastRssClient.kt:94-97`), which is good behaviour but shows the two asset sets aren't
cross-referenced.

## Integration and functionality audit

- **Loaded and rendered:** all 36 units on Roadmap (`DiagnosticController.kt:1240-1313` →
  `RoadmapPathScreen.kt:82-85,114-130,183-194`); unit decks/readings in `VisualSessionBeat.kt:386,586,814`;
  6 reading passages in `:814-935`; 32 pack exercises via personalized library → beats;
  RSS podcast playback; 4 writing prompt fields visible in the writing beat (`:1323-1326,1461-1465`).
- **Loaded but unreachable / gated out at audit time:** Goethe speaking scenarios; mediation tasks;
  Relativsatz/Passiv modules (subsequently made reachable); visual checkpoint answers (never recorded);
  immersion-mission comprehension fields; bundle `contentProvenance`/`speakingPrompts`/`assessmentBank`.
- **Structural asymmetry at audit time:** 36/36 decks but only 28 listening episodes, 28 book bridges,
  1 video (`s4-argument`). Later curation brought lesson entries to 36/36; 15 still lack direct
  audio and the 8 `c1x-*` units still have no verified book bridge.

## Critical quality risks (priority order)

1. **P0 (remaining, not re-audited here)** — High-quality assets may remain invisible to learners
   (Goethe speaking, mediation, checkpoint evidence). The two grammar modules were made reachable
   after this audit.
2. **P0** — Domain framing: 77.8% automotive/football/Swabian context; Psychology and Environment
   entirely absent.
3. **P0** — Invented Swabian orthography presented as listening input in ≥8 units, self-disclaimed
   as unvalidated. Remove or replace with genuine standard-language audio tasks.
4. **P1** — Template duplication in speaking (Goethe T1/T2), writing ("Angesichts"/"Zwar…allerdings")
   and the repeating named-protagonist narrative template across legacy units.
5. **P1 (audit-time finding)** — Immersion missions had empty audio and fictional transcripts; two
   YouTube search URLs were reported as sources. This is separate from the 36 curated lesson entries
   and requires a fresh check before being treated as current.
6. **P1 (remaining)** — Writing models repeat templates; the revision-loop wiring was fixed after
   this audit, while broader format and multi-round coverage remain open.
7. **P2 (remaining)** — 15 of 36 lesson entries are page-only without direct audio; 8 `c1x-*` units
   still have no verified book bridge. See the current media-linked vocabulary audit.

## Prioritized remediation (maps to the execution prompts)

| Workstream | Scope | Depends on |
|---|---|---|
| 02 Curriculum reconstruction | dispositions above; domain rebalance; integrate `c1_new_domain_scenarios.json`; lesson listening was curated after this audit | this audit |
| 03 Grammar (16 modules) | add Adjektivdeklination; add Passiv checkpoint; record checkpoint evidence; replace decorative diagrams with slide-driven ones (Relativsatz/Passiv reachability was fixed after this audit) | 02; loader/session UI changes |
| 04 Speaking | break Goethe template duplication; make scenarios+mediation reachable in SpeakHomeScreen; add follow-ups to pack exercises | 02; UI integration |
| 05 Writing | full genre support; replace truncated models; diversify openings; verify broader format and multi-round coverage (`WritingRevisionLoop` was wired after this audit) | 02; MainViewModel/VisualSessionBeat |
| 06 Reading | diversify beyond 3 automotive passages; add authentic licensed sources where lawful; keep 600–1000 range | 02; source decisions |
| 07 Listening | verify direct URLs for the 15 page-only lesson entries; audit immersion-mission search URLs/labels separately; cross-reference feed ids; use segment fields | 02; RSS client |
| 08 Integration | connect reading→vocab→grammar→speaking/writing transfer; verify adaptive evidence | 02–07 |
| 09 QA | re-run this audit against final state; full tests; learner-facing verification | all |

## Dependencies and blockers

- **Owner decisions:** whether to license authentic audio/text (needed for §30 authenticity);
  whether the product is a C1 mastery app (per master instruction) — so no Goethe-specific mock exams,
  scoring or exam audio should be built; no paid AI key is available for evaluator-accuracy work.
- **Technical:** module selection is by pillar (not by topic) — adding topic-labelled modules
  requires a selector/schema change in `C1CurriculumRepository`/`DiagnosticController`/`VisualSessionBeat`.
- **Device:** real-device verification remains out of scope for this audit.

## Recommended execution sequence and completion criteria

Run workstreams 02→03→04→05→06→07→08→09 sequentially, inspecting changes after each.
A workstream is complete only when: (a) assets are modified in the repo, (b) schemas validate,
(c) the learner-facing path is verified by code inspection or test, (d) docs are updated, and
(e) the remediation tracker records what remains. No workstream may declare COMPLETE on asset
counts alone. See `docs/qa/master-spec-traceability.md` for spec-level status and
`docs/content/content-audit.md` for the pre-overhaul baseline inventory.

## Current-state reconciliation — 26 Nov 2026 corpus sweep

The unit-by-unit tables and findings above are a **23 Nov 2026 snapshot of a 36-unit corpus**, not a review of today's 46-unit bundle. The later asset now contains 46 unique units and 46 unique reading texts, 46 linked visual decks, 46 listening entries, 42 active vocabulary expressions and 12 six-part assessment tasks.

The 26 Nov structural sweep is recorded separately in `docs/content/german-c1-corpus-integrity-sweep-2026-11-26.md`. It repaired missing source labels, a mismatched controlled grammar exercise, obvious German spelling errors, a misspelled attention-lesson term and a visual micro-check whose field name did not match the loader. It also validates structural completeness of the three-step visual decks. These repairs do not retrospectively validate every unit.

The 46 reading passages are declared in the asset provenance fields to be AI-generated original text. Thirty-six are described as not externally certified; ten are described as original AI-generated text based on facts from an SWR programme and also not externally certified. They should not be presented as publisher-authored articles. Source pairing for podcasts does not change the provenance of a reading passage.

**Current editorial status remains open:** all 46 units are pending across seven audit dimensions. Grammar, idiomatic naturalness, difficulty calibration, redundancy, factual/source semantics, answer validity, progression and pedagogical value need a named reviewer and evidence per unit. The earlier 36-unit audit cannot serve as sign-off for the 46-unit corpus. The 110 AI-evaluation cases remain unreviewed. Do not convert the structural checks into a claim of linguistic or educational validation.

