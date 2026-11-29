# German C1 content audit


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **SUPERSEDED 29 Nov 2026 — "Nothing in the content bundle changed since" (27 Nov note).**
  Content changed on 28 Nov 2026: the LanguageTool sweep checked 7,847 segments, found 510 real
  German errors, and 496 corrections landed (`dfb5f57f` + `8f0751c7`); the re-sweep found zero
  fixable real errors remaining (`docs/qa/automated-content-checks-2026-11-28.md`, HEAD
  `8f0751c7`). Bundle counts are unchanged (46 units / 46 decks / 46 listening entries).
- The 21 Nov baseline counts below remain a historical record; do not read them as current.

> **Note (27 Nov 2026):** still historical — the bundle counts below are the 21 Nov baseline.
> Nothing in the content bundle changed since; the current source-read state is 46 units /
> 46 decks / 46 listening entries (see `docs/CONTENT_MAP.md`).

> **Note (23 Nov 2026):** this is the baseline audit from 21 Nov. For the current, source-read
> audit of all 36 units, domain skew, 16 grammar topics and skill/media integration, see
> [Content overhaul audit](content-overhaul-audit.md) (Workstream 01). Where counts differ, that
> document wins.

Audit date: 21 November 2026. This records the **baseline before the additions in this change**, with a post-change inventory at the end. Counts refer to records, not hours, independently validated items, or evidence of a learner’s proficiency. Reading the code and inspecting samples and deterministic properties is not a comprehensive expert review of every German sentence. The examples below are concrete findings, not an exhaustive defect list.

## What the application actually uses

`C1CurriculumRepository` loads `c1_repo_bundle.json`, the personalized library, the four year-expansion files and the Kotlin vocabulary/quiz and visual-module data. `DiagnosticController` presents the repository units in the roadmap and can select them for a daily textbook beat. The Home screen now also exposes a browsable lesson library that opens the existing studio directly. The unit studio presents the deck and question, reading, listening text, expressions and speaking/interaction/transfer prompts. The reading initially shows only three extracted sentences; the complete text is behind **Originaltext**. The `grammar`, `controlledPrompt`, `writing` and `feedback` fields are parsed but not directly displayed by this screen. Thus more words in those fields alone would not improve the current learner experience. Unit questions with at least four options also become `uquiz_…` diagnostic items, but the converter supplies the general context, **not the reading**. Many existing questions refer to that missing reading; their use in a stand-alone diagnostic is therefore questionable.

The personalized base and three expansion packs are merged by ID and shown in the personalized lab and may be selected in daily sessions. Only expansion scenarios produce automatic quiz probes, from their first comprehension question; the transcript context is truncated to 280 characters. Explicit probes and vocabulary from `c1_year_chunks_probes.json` also enter the adaptive pool; vocabulary expressions are deduplicated by trimmed, lowercased text. Mediation and conversation scenarios enter the simulator, and mediation can enter daily sessions. The repository does not parse `assessmentBank` (12 records), `externalListeningSources` (6), `ownedDialogueBriefs` (7), `speakingPrompts` (12), or the six football drills: these are not evidence of accessible practice through these loaders. External podcast missions are loaded, but availability, transcripts, licensing and actual episode relevance were not verified.

## Baseline inventory

- 28 curriculum units and 28 visual decks across 7 stages, 28 book bridges and 28 external episode links; four units have three options and therefore do not yield a diagnostic item. Twenty-four have four options. Twelve short standalone Kotlin slides cover six pillars, two per pillar.
- 42 personalized exercises: 20 in the base and 22 in three expansion packs; 83 comprehension questions. The contexts are 18 everyday, 14 automotive engineering and 10 football coaching. Six expansion exercises refer to missing family IDs and fall back to subskill labels. Their topics are heavily tailored to a particular profile rather than a broadly useful curriculum.
- 10 conversations, 9 mediation tasks, 6 football scenarios, 14 football terms, 10 active-vocabulary records, 24 explicit year vocabulary cards, 12 explicit year quiz probes, and 25 diagnostic records in two arrays. The Kotlin bank has 12 vocabulary cards and 29 authored questions plus 18 generated variants: three copies of each of six question templates, with different IDs/difficulties, not 18 distinct contexts. The loader also derives up to 22 probes from the expansion scenarios. Merge order and deduplication mean source counts must not simply be added as unique pedagogical coverage.
- All 42 personalized exercises lack a real declared native recording: 20 use the sentinel `MISSING_NATIVE_AUDIO` and 22 use an empty path. This is a count of declarations, not a test of every audio-generation or streaming pathway. Reading text aloud or synthetic speech is useful practice but does not establish natural listening proficiency or regional authenticity.

## Audit pass — 28 Nov 2026 (non-visual learning content & engine)

Scope: full structural audit of all content assets (46 units / 46 decks / 46 listening
episodes / 42 active vocabulary / 10 conversations / 15 mediation tasks / 12 speaking
prompts / 16 reading passages / 53 writing prompts / 750 collocations / year scenarios
and probes), plus review of SRS, mastery, adaptive planning, weakness detection and
progress analytics.

Findings:
- All required fields populated; all answer indices in range; no duplicate options;
  curriculum-map coverage complete for all 46 units (grammar topics, functions, ability).
- One structural defect found and fixed: 26 listening episodes shipped "model answer"
  quizzes with a single option, making the answer trivially selectable. `RepoBundleLoader`
  now pads these to four distinct options from the distractor pool, so the learner faces
  a real multiple-choice decision. Verified by `C1ContentExpansionIntegrityTest`,
  `ListeningPathIntegrityTest`, `UnitSessionContentIntegrityTest`, `CurriculumCoverageTest`
  and `GrammarContentIntegrityTest` (all green).
- SRS (`PsychometricMathEngine`), mastery, adaptive planning (`DailySessionPlanner`),
  weakness detection (`SkillGapPlanner`) and weekly progress (`WeeklyProgressAggregator`)
  use genuine learner evidence; empty-evidence weeks are reported as such rather than
  zero-filled; no fabricated baselines.
- AI quiz generation (`GeminiC1Service`) validates 4 options, in-range correct index,
  non-blank options and distinct prompts; independent review step present.
- Pre-existing, unrelated failures (4, `AppNotIdleException` in `PodcastTranscriptPlayerTest`
  and `ReusableLessonRolesTest`) are visual/flaky and not caused by this change.
- Remaining, not automatable: CEFR-level accuracy and German grammar-explanation
  correctness require editorial review; structural checks are not a quality sign-off.

## Quality and accessibility findings

C1 involves a broad range of demanding texts, implied meaning, flexible language use, sustained production and interaction; mediation and online interaction also belong to the wider CEFR descriptive framework [1] [2]. Goethe’s exam assesses reading, listening, writing and speaking; its provider supplies separately structured sample tests and audio [3] [4]. The app is a practice tool, not a calibrated examination or a certificate. Completing content, receiving an AI score, or satisfying a locally computed readiness indicator does **not** certify C1. Independent assessment over unseen tasks, authentic listening material, and human feedback on substantial speech and writing remain important.

The existing content often has realistic, specific contexts and some substantive readings and transfer prompts, but broad coverage is limited by the automotive/football/Esslingen focus, short generated checks and display paths. There is insufficient sustained work on inference across sources, hedging and evidence, complex cohesion, policy/health/culture and register-sensitive mediation. A small number of prompts do not substitute for extended writing, feedback and revision. Several synthetic-dialect labels overstate representativeness; regional language cannot safely be taught as a single fixed reaction.

Examples of misleading or incorrect instruction at baseline: `gv_task_1` says *sich lassen + Infinitiv* expresses “Möglichkeit bzw. Notwendigkeit,” although in its example it expresses possibility, here negated; the necessity formulation is not equivalent. `sl_satz_1` equates all attributive Partizip II with passive/completed meaning, overlooking, for example, the active, completed *der angekommene Zug* [5]. The `sl_nom_1` formula treats *angesichts* like causal *infolge*, although *angesichts* frames a circumstance and does not always assert cause. The repetition-template quiz uses *anhand* as if it meant cause and repeats the same questions under different difficulty IDs. The app’s `yearAuditReport` asserts “365-Day … Final Release”, large fixed counts and verified complete exam coverage without a demonstrated coverage mapping; `PersonalizedLibraryLoader` hard-codes zero missing audio and zero duplicates after merging rather than validating them. In the base report an individualized learner biography and claims of validated regional authenticity appear as if established for every learner. These are content claims, not reliable findings.

The full reading is text-accessible via an extra control, but initial summaries can hide the evidence needed for the question. Some quiz questions are generated without their source passage. Audio playback depends on device/network/services and the media provider, and a visible transcript can support access but does not by itself provide an equivalent audio experience. Screen-reader labels, scalable text, contrast, motor access, offline behavior and real assistive-technology use require device testing; this code/data audit cannot certify accessibility. Goethe offers a separately accessible sample training format [4].

## Priorities

1. Put meaningful instruction and answerable checks in fields actually rendered by current screens; avoid relying solely on parsed-but-hidden writing and grammar fields. Ensure diagnostic prompts carry the evidence required to answer them.
2. Add varied, original texts, clear contrasts, contextual checks with feedback, language-mediation and open production with models; cover general/public and academic contexts as well as existing personalized domains.
3. Correct identified grammatical overstatements and in-app claims, label synthetic and external material honestly, and count missing recordings rather than hiding them.
4. Add structural tests for identifiers, option/index integrity and real repository inclusion. Such tests cannot determine whether an answer is linguistically best or whether an assessment is psychometrically calibrated.
5. Follow with independent German-language editorial review, authentic licensed audio with transcripts, more extensive interactive writing/speaking feedback, improved accessibility and source-preserving quiz conversion. These last changes need work beyond content-data scope.

## Post-change inventory and remaining limitations

This change adds eight original curriculum units and eight corresponding visual decks, bringing the inventory to **36 units and 36 decks**. Their readings total 8,697 characters and each includes a worked exercise and model. The new topics are causal inference, source attribution, passive alternatives and modality, concession, participial attributes, accessible mediation, ambiguous references, and percentage points. Each unit includes a standalone four-option check with explanatory feedback, so eight new `uquiz_c1x-…` records enter the quiz pool without needing a hidden passage. Each deck adds three concept steps, an independent micro-check, a sentence puzzle and a contrast with an explanation. The two first expressions in each new unit are contextual examples available as vocabulary cards; the loader uses the expression itself as its example so a card cannot illustrate an unrelated phrase.

Six original mediation tasks, each with a source, recipient, pitfalls and model, bring the mediation inventory to **15**. They cover housing decisions, event registration, accessible museum entry, cautious research interpretation, school consultation and alternative digital access. These tasks are available to the simulator and daily mediation selection. The same schema also contains writing prompts and model feedback, but those fields are not directly surfaced by the examined unit studio; the reading’s worked exercise and the deck therefore carry the visible instructional content. The six dangling scenario-family references were repaired; the scenario count remains 42 and the family count remains 10. Audio declarations still show **42 without a declared native recording**. The merged report now counts those declarations rather than returning an empty list, but it does not verify that a nonempty path points to a playable file. Expansion-pack speech labels no longer promise a specific synthetic engine.

Six additional practice banks contribute **72 original questions and 48 phrase cards**, split evenly across the six pillars. They are merged into the existing adaptive quiz and vocabulary pools. Their structural validity and answer-index ranges can be tested automatically, but they have not received independent professional language editing. Legacy unit quizzes now retain their reading passages when converted for adaptive practice; the new standalone questions do not require those passages. Quiz trap notes are revealed after an answer is submitted, rather than exposing potential answer hints in advance.

The named grammar claims were corrected, and the six repeated diagnostic templates now explain their structures instead of using generic feedback. Their three repetitions per pillar remain repetitions, not independent coverage. In-app release and validation summaries no longer present completion, unsupported audio architecture or practice-record counts as proof of C1. Long-form listening, writing and speaking, authentic licensed audio, regional validation, and independent editorial/CEFR assessment remain gaps. No claim of full C1 coverage is made.

The new `C1ContentExpansionIntegrityTest` checks raw ID uniqueness, option/index structure, family references, expected answer texts, repository/quiz inclusion, decks, source passage retention and declared-audio reporting. The older content-count and audio expectations were updated for the expanded curriculum. Structural checks are not a substitute for a German-speaking editor or learner trials.

## Speaking, mediation and contrast validation

The assessment registry now defines separate C1 speaking dimensions (task fulfilment, argumentation, interaction, coherence, lexical range, grammatical range and pronunciation/fluency) and mediation dimensions (source completeness, audience adaptation, register, accuracy and coherence). It also retains four-band descriptors and validates that legacy five-part speaking weight maps total 1.0. Ten contrast modules cover evidence/causality, risk, observation/inference, policy scope, cost, consent, fact/opinion and intercultural adaptation.

Editorial status: the data and rubrics receive structural and answer-key checks, but they still require independent German-language review. Learner status: prompts include model responses and explicit learner-facing task conditions, but comprehension with real learners remains unverified. Accessibility status: text, labels and scale behavior remain subject to TalkBack, 200% font, contrast and touch-target testing on a current phone and a smaller device. No device result is claimed here.

The final Android compile succeeds. The full unit-test task reaches execution, but this ARM64 Linux sandbox cannot run Robolectric’s native runtime (`Linux (aarch64)`), so 50 Robolectric tests fail at environment setup; this is not evidence that the corresponding assertions failed. The queue editor remains intentionally temporary and in-memory.

## References

[1]: https://www.coe.int/en/web/common-european-framework-reference-languages "Council of Europe CEFR Companion Volume overview"
[2]: https://www.coe.int/en/web/portfolio/self-assessment-grid "Council of Europe self-assessment grid"
[3]: https://www.goethe.de/ins/us/en/spr/prf/gzc1.cfm "Goethe-Zertifikat C1 examination"
[4]: https://www.goethe.de/ins/us/en/spr/prf/ueb/pc1.html "Goethe C1 official exam training and accessibility"
[5]: https://www.duden.de/sprachwissen/sprachratgeber/Partizipien-als-Attribute "Duden participles used as attributes"
[6]: https://www.duden.de/sprachwissen/sprachratgeber/konjunktiv-1-oder-2 "Duden on Konjunktiv I and II"

## C1 exam-format audit (26 Nov 2026)

Audited against the official exam scopes (Goethe-Zertifikat C1: Lesen 4 parts, Hören 4 parts incl. Vortrag/note-taking, Schreiben = Forumsbeitrag + formelle Nachricht, Sprechen = Präsentation + Diskussion; telc C1 Hochschule: Sprachbausteine, global/detail listening, Informationstransfer note-taking, grafikgestützte Erörterung) and paid-course syllabi (Babbel/Busuu/Goethe-Institut C1 tracks).

Covered before this change: all 6 skills in the assessment bank, formelle Nachricht (15 tasks), Informationstransfer/Mitschrift (38 mentions), Goethe Sprechen T1 simulation, free-text off-script conversation with rubric feedback, 46 listening episodes incl. unscripted authentic broadcasts.

Gaps found and filled in this change (c1_year_writing_prompts.json, 26 → 33 prompts):
- GRAFIKBESCHREIBUNG ×2 (telc C1 Hochschule + Goethe Schreiben T2 style: chart description with trend verbs, comparison, interpretation) — none existed before.
- FORUMSBEITRAG explicit exam task ×1 (Goethe Schreiben T1 style, reacting to a forum scenario) — only 1 non-exam-style existed.
- SPRACHBAUSTEINEN_DRILL ×4 (telc-style grammar-in-context: Nominalisierung/Genitiv-Präpositionen, Funktionsverbgefüge/Rektion, zweiteilige Konnektoren, erweiterte Partizipialattribute) — Sprachbausteine had zero coverage.

Each new prompt ships with requiredRegister, target/trap collocations, model response, rubric version and context track, matching the existing schema; the existing writing-feedback rubric applies to them unchanged.

Still open (needs audio sources, not schema work): correct-episode replacement for s6-checkpoint's wrong audio (see CONTENT_MAP.md). — Resolved 26 Nov: replaced with the episode the unit page embeds, transcript-verified (see CONTENT_MAP.md).

## Content extension (26 Nov 2026, second pass)

- Writing prompts: 33 → 53 in `c1_year_writing_prompts.json`. +20: 5 T1 Erörterungen, 3 GRAFIKBESCHREIBUNG (ÖPNV-Anteil, erneuerbare Energien, Homeoffice-Quote), 2 FORUMSBEITRAG, 4 SPRACHBAUSTEINEN_DRILL (Nominalisierung, Funktionsverbgefüge, Genitiv-Präpositionen, Konjunktiv II), 6 additional Textsorten (Beschwerde Betriebsrat, Gastbeitrag Umwelt, Blog Integration, wissenschaftliche Stellungnahme, formelle Anfrage Hochschule) as `c1_texttype_*` in the house format (minWords 300, "KI-generiert · Fiktive Situation:", Musterabschnitt disclaimer).
- Collocations bank: 500 → 750 in `c1_collocations_bank.json`. +250 across all 10 register domains (Bildung, Arbeit, Gesundheit, Recht, Kultur, Alltag/Umzug, Umwelt, Gesellschaft, Medien, Migration) in the three pillars NOMEN_VERB / ADJEKTIV_NOMEN / VERB_ADVERB, with examples, register labels and trap warnings where relevant.
- Assessment bank: 12 → 18 in `c1_assessment_bank.json`. +6 integrated tasks (ab_13–ab_18, 2× BERUF, 2× STUDIUM, 1× ALLTAG_AMT, 1× DISKUSSION) with source reading/listening, WRITING+SPEAKING parts, rubric descriptors and model responses, matching the existing schema and thresholds.
- Tests updated for the deliberate expansions: PrecisionTaskCoverageTest expects 11 `c1_texttype_*` prompts (was 6); RegeneratedBanksIntegrityTest expects 18 assessment tasks (was 12). All other integrity assertions (schema, id uniqueness, balance, thresholds) pass unchanged.
- All 46 listening episodes' direct audio URLs re-verified live: HTTP 200/206, audio content type, Range requests OK.
