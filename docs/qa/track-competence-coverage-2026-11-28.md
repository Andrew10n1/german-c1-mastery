# Track → Competence Coverage Mapping — German C1 Mastery

- **Date:** 28 November 2026
- **Base HEAD:** `a1a4e36c` (`a1a4e36cdf7f299a34b7297530fc6b5a63ec3baa`, verified live on `main` via `list_commits` before any file was read; commit message: "Delete uppercase CREDITS.md (AAPT2 rejects uppercase res/ filenames); lowercase credits.md is the live file")
- **Repo:** `Andrew10n1/german-c1-mastery`, branch `main`
- **Scope:** the 8 learning tracks (§13 Reading, §14 Vocabulary, §15 Listening, §16 Speaking, §17 Writing, §18 Grammar, §19 Discussion, §20 Situational Simulation) mapped to the 10 `C1SkillDomain` dimensions rendered in the Coach Lernprofil.
- **Method:** live-code evidence only. Every mapping below cites a file and line number read at the base HEAD. Strength is judged by the mechanism, not by the track's name:
  - **● STRONG** — a dedicated beat type / engine / prompt carrying that skill, plus a visual stamp and a scored-evidence path.
  - **◐ MODERATE** — a skill-tagged production prompt inside a lesson stage, or a dedicated engine, but no planner slot of its own and/or no visual stamp.
  - **○ WEAK** — incidental coverage only: a payload field, a pillar inference, or an unscored script line. No skill tag, no stamp, no dedicated slot.
  - **— NONE** — no code path found in the files read.
- **What this document does NOT claim:** no teacher validation, no device verification, and no learner-outcome validation exist for any mapping here — all three are recorded as open (see §5). Scores, if any are ever attached to these mappings, would need scored `LearningObservationEntity` rows; the producers of those rows were not traced in this pass (see gap G8).

## 0. The dimension set (the thing being covered)

The ten dimensions are the `C1SkillDomain` enum, `app/src/main/java/com/example/domain/model/C1Models.kt:63-74`:

| id | labelDe | enum line |
|---|---|---|
| LISTENING | Hörverstehen | `C1Models.kt:64` |
| READING | Leseverstehen | `C1Models.kt:65` |
| SPEAKING | Sprechen | `C1Models.kt:66` |
| WRITING | Schreiben | `C1Models.kt:67` |
| GRAMMAR | Grammatik | `C1Models.kt:68` |
| VOCABULARY | Wortschatz | `C1Models.kt:69` |
| PRAGMATICS | Pragmatik | `C1Models.kt:70` |
| TRANSFER | Transfer | `C1Models.kt:71` |
| COLLOCATIONS | Kollokationen | `C1Models.kt:72` |
| RETENTION | Verzögerter Abruf | `C1Models.kt:73` |

The Coach Lernprofil renders one row per skill from `skillEvidence` (`app/src/main/java/com/example/ui/screens/CoachHubScreen.kt:189-202`, header `DEIN LERNPROFIL` at `:189`, `skillEvidence.forEach` at `:202`; first-run empty state at `:192-201`). The evidence behind those rows is summarised per skill over all ten entries by `AdaptiveRemediationPlanner.summarize` (`app/src/main/java/com/example/domain/engine/AdaptiveRemediationPlanner.kt:160-168`, `C1SkillDomain.entries.map` at `:170`). Exit-competency phrasing per skill exists for all ten (`C1Models.kt:383-393`, `exitCompetencyLabelDe`).

Two structural facts shape the whole map and are worth stating up front:

1. **The pillar taxonomy does not cover all ten dimensions.** `C1Taxonomy.skillFor` (`app/src/main/java/com/example/domain/engine/C1Taxonomy.kt:15-22`) maps the six `C1Pillar`s to only four skills: NOMINALISIERUNG / SATZGEFUEGE / KONJUNKTIV → GRAMMAR, NOMEN_VERB → VOCABULARY, MODALPARTIKELN → PRAGMATICS, RHETORIK → SPEAKING. READING, LISTENING, WRITING, TRANSFER, COLLOCATIONS and RETENTION have **no pillar counterpart** — any coverage of them must come from beat payloads or skill-tagged prompts, never from pillar inference.
2. **The planner has no profile for three dimensions.** `DailySessionPlanner.profileForSkill` (`app/src/main/java/com/example/domain/engine/DailySessionPlanner.kt:208-216`) maps READING, LISTENING, SPEAKING, WRITING, GRAMMAR/VOCABULARY (→ SPRACHGEFUEHL) and PRAGMATICS/TRANSFER (→ IMMERSION); COLLOCATIONS and RETENTION fall through to the caller-supplied fallback (`else -> fallback`, `:215`). The same shape recurs in the session generator (`app/src/main/java/com/example/domain/engine/StintSequenceOptimizer.kt:1205-1212`: GRAMMAR/VOCABULARY → SPRACHGEFUEHL, everything else → IMMERSION). Only four skills get an "unmeasured" planning bonus when no evidence exists: `SkillGapPlanner.CORE_SKILLS` is exactly LISTENING, READING, SPEAKING, WRITING (`app/src/main/java/com/example/domain/engine/SkillGapPlanner.kt:47-49`); the other six get a zero bonus when unmeasured (`SkillGapPlanner.kt:53-81`, `if (skill in CORE_SKILLS) UNMEASURED_BONUS else 0f`).

The session loop itself is seven phases, not eight tracks: DISCOVER → INPUT → LANGUAGE → LISTEN → PRODUCE → REFINE → RETAIN (`DailySessionPlanner.kt:16-27`, `SessionPhase`). The nine beat types that carry the tracks are `DailyBeatType` (`app/src/main/java/com/example/domain/engine/DiagnosticStateModels.kt:175-185`): ADAPTIVE_PROBE_BURST, ADAPTIVE_PRODUCTION, BLIND_LISTENING_SCENE, SPONTANEOUS_SPEAKING, NATIVE_MEDIA_IMMERSION, SRS_VOCAB_BURST, TEXTBOOK_VISUAL_BLUEPRINT, LIVE_TACTICAL_TRANSFER, DELAYED_TRANSFER. There is **no single "track" enum for §13–§20 in code**; tracks are identified here by the beat types, engines and screens that implement them, as cited per track.

## 1. Summary table (track × dimension)

● STRONG · ◐ MODERATE · ○ WEAK · — NONE (no code path found in the files read)

| Track | LISTENING | READING | SPEAKING | WRITING | GRAMMAR | VOCABULARY | PRAGMATICS | TRANSFER | COLLOCATIONS | RETENTION |
|---|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| §13 Reading | — | ● | — | — | ○ | ○ | — | — | — | — |
| §14 Vocabulary | — | — | — | — | ○ | ● | — | — | ◐ | ○ |
| §15 Listening | ● | — | ○ | — | — | ○ | ○ | — | ○ | — |
| §16 Speaking | — | — | ● | — | ○ | — | ◐ | — | — | — |
| §17 Writing | — | — | — | ● | ◐ | ○ | ○ | — | ○ | — |
| §18 Grammar | — | ○ | ○ | ○ | ● | ◐ | ○ | — | — | — |
| §19 Discussion | — | — | ● | — | — | — | ◐ | ○ | — | — |
| §20 Simulation | — | ○ | ● | ○ | — | — | ◐ | ◐ | — | — |

Reading the table by dimension (strongest coverage first):

- **LISTENING** — strong only in §15. Nothing else teaches it.
- **READING** — strong only in §13 (and inside the two authentic-lesson engines, which are cross-track, see §3).
- **SPEAKING** — strong in §16, §19, §20. The best-covered dimension.
- **WRITING** — strong only in §17.
- **GRAMMAR** — strong only in §18.
- **VOCABULARY** — strong only in §14.
- **PRAGMATICS** — no STRONG anywhere; moderate in §16, §19, §20; weak in §15, §17, §18.
- **TRANSFER** — no STRONG anywhere; moderate only in §20; weak in §19; otherwise carried by two gated session beats, not by any track.
- **COLLOCATIONS** — no STRONG anywhere; moderate only in §14; weak in §15, §17; no dedicated producer, profile, or taxonomy mapping.
- **RETENTION** — no STRONG or MODERATE anywhere as a track; weak only in §14, and only via the authentic-lesson retain stage and the remediation planner (see §4, gaps G2/G8).

## 2. Per-track evidence

### §13 — Reading

**Covered: READING ●, GRAMMAR ○, VOCABULARY ○. Not covered: everything else.**

- **READING ●** — The session generator adds a dedicated reading candidate: `beat_reading_…`, beat type `TEXTBOOK_VISUAL_BLUEPRINT`, carrying a `readingPassage` (`StintSequenceOptimizer.kt:390-402`, id at `:392`). Passages come from the curriculum: every repo unit converts to a passage (`app/src/main/java/com/example/domain/model/UnitReadingPassage.kt:4`, `RepoCurriculumUnit.asReadingPassage()`), plus year-expansion passages (`app/src/main/java/com/example/data/curriculum/C1CurriculumRepository.kt:141-143`, `getReadingPassages()`). A passage carries comprehension tasks (`app/src/main/java/com/example/domain/model/YearReleaseModels.kt:123-133`, `C1ReadingPassage.comprehensionTasks`, `ReadingComprehensionTask` at `:116-121`). The reading visual is `ArgumentMap` / text-structure rendering (`app/src/main/java/com/example/ui/components/visuallearning/ReadingStructure.kt:208`, `ArgumentMap`; `paragraphsFromText` at `:470`; `argumentMapForPassage` in `app/src/main/java/com/example/ui/components/visuallearning/DiscourseMarkers.kt:214`).
- **Honest limitation (gap G6):** the `beat_reading_` candidate carries **no skill-tagged `AdaptiveProductionPrompt`** — its READING coverage is payload-typed (`readingPassage`), not skill-tagged. Skill-tagged READING prompts exist only inside the authentic-lesson engines: `AuthenticLessonEngine` input stage, `prompt(1, C1SkillDomain.READING, …)` (`app/src/main/java/com/example/domain/engine/AuthenticLessonEngine.kt:210`), and `AuthenticArticleLessonEngine` understand stage, `skill = C1SkillDomain.READING` (`app/src/main/java/com/example/domain/engine/AuthenticArticleLessonEngine.kt:210`). Session-level evidence attribution for READING therefore rests on beat type + passage payload, not on a prompt skill tag.
- **VOCABULARY ○** — units carry `expressions` and `readingGlosses` (`app/src/main/java/com/example/domain/model/RepoModels.kt:271-290`, `RepoUnitContent`), and the article lesson's refine stage reuses words the learner saved while reading (`AuthenticArticleLessonEngine.kt:315`, VOCABULARY prompt). Incidental to reading; no vocabulary task is scored as part of the reading beat.
- **GRAMMAR ○** — the same `TEXTBOOK_VISUAL_BLUEPRINT` beat type is shared with §18, and the authentic-lesson language stage extracts sentence patterns from the reading context (`AuthenticLessonEngine.kt:220`, GRAMMAR prompt). The reading beat itself teaches no grammar.
- **Not covered:** LISTENING, SPEAKING, WRITING, PRAGMATICS, TRANSFER, COLLOCATIONS, RETENTION — no code path in the files read.

### §14 — Vocabulary

**Covered: VOCABULARY ●, COLLOCATIONS ◐, RETENTION ○, GRAMMAR ○. Not covered: everything else.**

- **VOCABULARY ●** — Dedicated beat: `beat_srs_…`, `SRS_VOCAB_BURST`, carrying real `srsCards` (`StintSequenceOptimizer.kt:614`, candidate block `:578-634`; title "Lokaler SRS-Satzrahmen-Anker (… Kollokationen)"). Due SRS ratio is the only skill-specific term in the planner's primary-skill score (`DailySessionPlanner.kt:189`, `if (skill == C1SkillDomain.VOCABULARY) input.dueSrsRatio`). Cards are `C1VocabCard`s (`C1CurriculumRepository.kt:195`, `getAllVocabCards()`). Visual stamp `SEMANTIC_MAP` fires only when the burst carries real cards (`StintSequenceOptimizer.kt:1493-1495`, `visualSupportFor`), rendered by `SemanticMap` (`app/src/main/java/com/example/ui/components/visuallearning/VocabularyMaps.kt:195`) and `WordFormation` (`:615`, morpheme data in `app/src/main/java/com/example/ui/components/visuallearning/WordFormationTable.kt`).
- **COLLOCATIONS ◐** — The SRS beat is framed as collocation frames, not word lists ("Keine Wortlisten", `StintSequenceOptimizer.kt:618` controller reason; adaptation demands a full sentence per card with case government, `:598-605`). `CollocationWeb` renders collocation networks (`VocabularyMaps.kt:463`; builders `collocationCardsFor` / `collocationWebFor` / `semanticMapFor` in `app/src/main/java/com/example/ui/components/visuallearning/VocabularySources.kt:86,103,162`). Listening missions and writing prompts also carry collocation lists (see §15/§17), so collocation *content* exists — but no COLLOCATIONS skill tag, profile, or taxonomy mapping exists (gap G1). ◐, not ●.
- **RETENTION ○** — SRS retrievability drives the beat's EVPM and adaptation ("AUTO-MOD: VERGESSENS-KANTE", `StintSequenceOptimizer.kt:598-605`), and `DELAYED_RECALL` task types map to RETENTION in the remediation planner (`AdaptiveRemediationPlanner.kt:151`). But the SRS beat itself carries no RETENTION skill tag and no RETENTION visual stamp; retention evidence depends on delayed observations, not on the vocabulary track.
- **GRAMMAR ○** — The SRS adaptation explicitly checks case government and Funktionsverb use when a card is flipped (`StintSequenceOptimizer.kt:603-605`), and the NOMEN_VERB pillar maps to VOCABULARY, not GRAMMAR, in the taxonomy (`C1Taxonomy.kt:15-22`). Grammar is exercised inside vocabulary recall, never taught by it.
- **Not covered:** LISTENING, READING, SPEAKING, WRITING, PRAGMATICS, TRANSFER.

### §15 — Listening

**Covered: LISTENING ●, SPEAKING ○, VOCABULARY ○, PRAGMATICS ○, COLLOCATIONS ○. Not covered: READING, WRITING, GRAMMAR, TRANSFER, RETENTION.**

- **LISTENING ●** — Three independent mechanisms: (1) blind-listening candidate `beat_listen_…`, `BLIND_LISTENING_SCENE`, built from a personalised exercise with connected-speech reductions (`StintSequenceOptimizer.kt:471`, block `:450-488`); (2) authentic-listening candidate `beat_auth_listening_…`, `NATIVE_MEDIA_IMMERSION`, carrying an `AuthenticListeningMission` (`StintSequenceOptimizer.kt:409`, block `:404-421`); (3) media-immersion candidate for broadcast/podcast/book (`StintSequenceOptimizer.kt:537-577`). Missions carry transcript, comprehension probes, spoken-features notes and key collocations (`YearReleaseModels.kt:54-89`, `AuthenticListeningMission`: `comprehensionProbes` `:75`, `transcriptDe` `:78`, `spokenFeaturesNoteDe` `:74`, `keyCollocationsToCatch` `:73`). Visual stamp `LISTENING_FOCUS` (`StintSequenceOptimizer.kt:1473-1478`), rendered by `ListeningFocusCard` (`app/src/main/java/com/example/ui/components/visuallearning/ListeningSupport.kt:268`; mission→data builder `listeningSupportFromMission` at `:132`). Listening also has its own weekly profile (`DailySessionPlanner.kt:30-38`, `LISTENING`; Tuesday in `forWeekday`, `:41-51`) and phase budget (11 min LISTEN, `:154-157`).
- **SPEAKING ○** — Listening is deliberately paired with speaking: the session reorderer prefers a `SPONTANEOUS_SPEAKING` beat immediately after a `BLIND_LISTENING_SCENE` on the same exercise (`StintSequenceOptimizer.kt:1574-1588`), and missions carry a `speakingReactionPromptDe` (`YearReleaseModels.kt:76`). The speaking is a follow-on, not a listening-track deliverable.
- **VOCABULARY ○ / COLLOCATIONS ○** — `keyCollocationsToCatch` on every mission (`YearReleaseModels.kt:73`); the authentic-lesson listen stage is followed by a vocabulary refine stage (`AuthenticArticleLessonEngine.kt:315`).
- **PRAGMATICS ○** — `spokenFeaturesNoteDe` (`YearReleaseModels.kt:74`) is the only pragmatics-bearing listening payload in the files read; it is a note, not a scored task.
- **Not covered:** READING, WRITING, GRAMMAR, TRANSFER, RETENTION.

### §16 — Speaking

**Covered: SPEAKING ●, PRAGMATICS ◐, GRAMMAR ○. Not covered: LISTENING, READING, WRITING, VOCABULARY, TRANSFER, COLLOCATIONS, RETENTION.**

- **SPEAKING ●** — The most redundant coverage in the app: spontaneous-speaking candidate `beat_speak_…` (`StintSequenceOptimizer.kt:500`, block `:490-517`, "Frei reagieren + Register-Regler"); source-grounded DISCOVER prediction with a SPEAKING prompt (`StintSequenceOptimizer.kt:191,210`); a pronunciation prompt attached to speaking beats, skill SPEAKING (`StintSequenceOptimizer.kt:815`); controlled-precision prompt, skill SPEAKING (`StintSequenceOptimizer.kt:696`); Goethe speaking scenarios (`YearReleaseModels.kt:101-114`, `GoetheSpeakingScenario`, incl. `rubricWeights`); speaking prompt specs with IPA focus words (`YearReleaseModels.kt:158-167`, `C1SpeakingPromptSpec`). Visual stamp `SPEAKING_SCAFFOLD` (`StintSequenceOptimizer.kt:1487-1492`), rendered by `SpeakingScaffoldCard` (`app/src/main/java/com/example/ui/components/visuallearning/SpeakingScaffold.kt:274`; prompt→data builder `speakingScaffoldFromPrompt` at `:141`). Own weekly profile and the largest PRODUCE budget (13 min, `DailySessionPlanner.kt:158-161`).
- **PRAGMATICS ◐** — Register control is built into the speaking adaptation ("Register-Regler", `StintSequenceOptimizer.kt:500-517` controller reason) and the scaffold's conversation stages (`SpeakingScaffold.kt:82-96`, `conversationStages` / `defaultStarters`). No PRAGMATICS skill tag is attached to any speaking prompt in the files read, so ◐, not ●.
- **GRAMMAR ○** — The F2 precision/reformulation beat (`StintSequenceOptimizer.kt:680-744`) makes the learner produce freely, compare against a model and reformulate; its objective is the unit's grammar (`targetObjectiveDe = …content.grammar`, `:712-720` context). Grammar is the *standard* for the reformulation, not the taught object.
- **Not covered:** LISTENING, READING, WRITING, VOCABULARY, TRANSFER, COLLOCATIONS, RETENTION. (Listening→speaking pairing in §15 is the only bridge, and it runs in the other direction.)

### §17 — Writing

**Covered: WRITING ●, GRAMMAR ◐, VOCABULARY ○, PRAGMATICS ○, COLLOCATIONS ○. Not covered: LISTENING, READING, SPEAKING, TRANSFER, RETENTION.**

- **WRITING ●** — Dedicated writing-cycle candidate `beat_writing_…`, `ADAPTIVE_PRODUCTION`, carrying a `WritingPromptSpec` (`StintSequenceOptimizer.kt:370`, block `:367-389`; "Unabhängig entwerfen, bewerten lassen, Fehlerklasse wiederholen und neu schreiben"). Prompts carry topic, required register, minimum words, model response and rubric version (`YearReleaseModels.kt:135-150`, `WritingPromptSpec`). Visual stamp `ARGUMENT_MAP` fires for any beat carrying a writing prompt or a WRITING production prompt (`StintSequenceOptimizer.kt:1479-1482`), rendered by `WritingArgumentPlanner` (`app/src/main/java/com/example/ui/components/visuallearning/WritingStructure.kt:264`; prompt→data builders at `:165,210`). Own weekly profile and 12-min PRODUCE budget (`DailySessionPlanner.kt:162-165`). The authentic-lesson refine stage is also a WRITING prompt (`AuthenticLessonEngine.kt:250`).
- **GRAMMAR ◐** — Writing feedback is structured by rubric dimensions (`WritingStructure.kt:110-123`, `rubricDimensionIds` / `rubricDimensionsFromScores`) and transformations (`C1Models.kt:224-230`, `WritingTransformation`), and the F2 unit-writing prompt's objective is the unit's grammar (`StintSequenceOptimizer.kt:712`). Grammar is assessed through writing, not taught by the writing track alone.
- **VOCABULARY ○ / COLLOCATIONS ○** — Prompts carry `targetCollocations` and `trapCollocations` (`YearReleaseModels.kt:143-144`). The learner must *use* them; there is no collocation teaching step inside the writing beat.
- **PRAGMATICS ○** — `requiredRegister` (`YearReleaseModels.kt:140`) is register control, i.e. pragmatics by another name — but it is a prompt field, never a PRAGMATICS skill tag or score.
- **Not covered:** LISTENING, READING, SPEAKING, TRANSFER, RETENTION.

### §18 — Grammar

**Covered: GRAMMAR ●, VOCABULARY ◐, READING ○, SPEAKING ○, WRITING ○, PRAGMATICS ○. Not covered: LISTENING, TRANSFER, COLLOCATIONS, RETENTION.**

- **GRAMMAR ●** — Textbook visual-blueprint candidate from a prioritised repo unit (`StintSequenceOptimizer.kt:635-680`), carrying `repoUnit`; quiz probes are pillar-mapped `C1QuizItem`s (`C1CurriculumRepository.kt:197`, `getAllQuizItems()`; `C1Models.kt:185-203`, incl. nullable `assessedSkillId` at `:200`). The pillar→skill fallback for quiz evidence is GRAMMAR by default (`AdaptiveRemediationPlanner.kt:152-156`, `QUIZ` → NOMEN_VERB→VOCABULARY, MODALPARTIKELN→PRAGMATICS, else GRAMMAR). Visual diagrams for all nine diagram types (`C1Models.kt:122-132`, `VisualDiagramType`), rendered by `SentenceDiagram` / `ClauseStructure` / `TransformationCompare` (`app/src/main/java/com/example/ui/components/visuallearning/GrammarDiagrams.kt:239,508,590`) and `SentenceBuilder` (`app/src/main/java/com/example/ui/components/visuallearning/SentenceBuilder.kt:134`). Own weekly profile via SPRACHGEFUEHL (`DailySessionPlanner.kt:202`, GRAMMAR→SPRACHGEFUEHL; LANGUAGE budget 9 min, `:166-169`).
- **Conditional stamp (gap G9):** `GRAMMAR_DIAGRAM` is stamped **only** when the unit carries a structured `UnitVisualDeck` (`StintSequenceOptimizer.kt:1470-1472`; deck field `RepoModels.kt:301`, `visualDeck: UnitVisualDeck?`). A blueprint beat without a deck stamps nothing — the generator's own comment says so (`StintSequenceOptimizer.kt:1447-1468`). Grammar coverage is therefore strong as a *beat*, conditional as a *visual*.
- **VOCABULARY ◐** — The six pillars include NOMEN_VERB, which the taxonomy maps to VOCABULARY (`C1Taxonomy.kt:15-22`), so grammar units on that pillar are vocabulary units by skill. The F2 precision beat also works from unit content (`StintSequenceOptimizer.kt:680-744`).
- **READING ○ / SPEAKING ○ / WRITING ○** — Every unit carries all of these as content fields (`RepoModels.kt:270-290`, `RepoUnitContent.reading`, `.speaking`, `.writing`, `.controlledPrompt` at `:278`, `.writing` at `:282`); F2 surfaces them as skill-tagged SPEAKING (`:696`) and WRITING (`:712`) prompts. The unit is the shared substrate; the grammar track reuses it rather than owning these skills.
- **PRAGMATICS ○** — MODALPARTIKELN pillar → PRAGMATICS (`C1Taxonomy.kt:15-22`); grammar units on that pillar are pragmatics units by skill.
- **Not covered:** LISTENING, TRANSFER, COLLOCATIONS, RETENTION.

### §19 — Discussion

**Covered: SPEAKING ●, PRAGMATICS ◐, TRANSFER ○. Not covered: LISTENING, READING, WRITING, GRAMMAR, VOCABULARY, COLLOCATIONS, RETENTION.**

- **SPEAKING ●** — 10 curated multi-perspective topics (`app/src/main/java/com/example/domain/engine/DiscussionSimulationEngine.kt:23-89`, `DiscussionEngine.topics`; ids ai, mobility, education, work, medien, gesundheit, klima, stadtland, sprache, konsum), 11 argument moves (`:4-16`, `ArgumentMove`: COUNTER, CONCEDE, QUALIFY, INTERRUPT, SUMMARIZE, RECONSIDER, …) with starter stems (`:76`, `moveStems`). The producer selects deterministically, skips completed topics, and builds a `SPONTANEOUS_SPEAKING` beat carrying the topic plus one SPEAKING production prompt whose context is the topic's own curated perspectives (`app/src/main/java/com/example/domain/engine/DiscussionBeatProducer.kt:59-98`; prompt skill SPEAKING, context = perspectives). Visual stamp `DISCUSSION_MAP` (`StintSequenceOptimizer.kt:1486`; `VisualSupportKind.DISCUSSION_MAP`, `DiagnosticStateModels.kt:164-173`), rendered by `DiscussionMapCard` (`app/src/main/java/com/example/ui/components/visuallearning/DiscussionMap.kt:99`; builder `discussionMapFromTopic` at `:80`).
- **No guaranteed slot (gap G10):** the discussion beat is "an ordinary EVPM candidate: it competes with the other speaking beats, wins no guaranteed slot, and is stamped DISCUSSION_MAP" (`DiscussionBeatProducer.kt` header comment; wired in `StintSequenceOptimizer.kt:518-536`). A session may contain no discussion at all.
- **PRAGMATICS ◐** — Counter-argument and concession moves *are* pragmatic acts (CONCEDE "Zugegebenermaßen …", INTERRUPT "Entschuldige, kurz dazwischen …"), and the beat's adaptation constraint forces a counter-position with a counter-argument or concession move (`DiscussionBeatProducer.kt:74-77`). But no PRAGMATICS skill tag is attached to the discussion prompt, so ◐.
- **TRANSFER ○** — Arguing a position the learner does not hold is transfer in the ordinary sense, but the beat carries no TRANSFER tag, no transfer task, and no delayed-transfer staging. ○ at most.
- **Not covered:** LISTENING, READING, WRITING, GRAMMAR, VOCABULARY, COLLOCATIONS, RETENTION. A discussion is spoken from curated text the learner reads to prepare — that preparatory reading is not a reading task (no passage, no comprehension check).

### §20 — Situational Simulation

**Covered: SPEAKING ●, PRAGMATICS ◐, TRANSFER ◐, READING ○, WRITING ○. Not covered: LISTENING, GRAMMAR, VOCABULARY, COLLOCATIONS, RETENTION.**

- **SPEAKING ●** — 11 scripted scenarios (`DiscussionSimulationEngine.kt:124-260`, `SimulationEngine.scenarios`; each a `SimulationScenario` with character, goal and follow-ups, `:106-114`), delivered as deterministic 4-turn scripts (`:326-334`, `turns()`), wired into the speaking home screen (`app/src/main/java/com/example/ui/screens/SpeakHomeScreen.kt:826-835`, scenario picker + scripted turns), plus 8 quick-reply drills scored against natural reply stems (`DiscussionSimulationEngine.kt:268-…`, `quickReplyDrills`; `checkQuickReply` at `:321-323`, wired at `SpeakHomeScreen.kt:316-341`). The situations are the pragmatic core of the track: authority complaint, job interview salary, landlord defect, smalltalk, IT support.
- **PRAGMATICS ◐** — Every scenario goal is a pragmatic outcome (get a deadline extension, stay factual under attack, hold smalltalk), and every drill carries a `registerNoteDe`. But register is advisory text; no PRAGMATICS skill tag or score is attached to a simulation turn in the files read.
- **TRANSFER ◐** — Unexpected developments mid-script (`SimulationScenario` / `SimulationTurn.unexpectedDevelopmentDe`, `DiscussionSimulationEngine.kt:116-121`) force unscripted reaction in a new role, and the remediation planner's `SPEAKING_TRANSFER` step type exists for this (`C1Models.kt:152-158`, `RemediationStepType.SPEAKING_TRANSFER`; planner step at `AdaptiveRemediationPlanner.kt:104`). Still ◐: no TRANSFER skill tag on any simulation object.
- **READING ○** — The simulation is text-scripted: the learner *reads* the character's lines to play (`SpeakHomeScreen.kt:826-835`). That is reading as a precondition, not a reading task — no passage, no comprehension check. ○ with that caveat, and it is the weakest ○ in this document.
- **WRITING ○** — One scripted beat asks the learner to produce a short written note (scenario `kollege_nicht_verstanden`: the unexpected development asks for a note in the group chat, `DiscussionSimulationEngine.kt:161-171`). Unscored, inside a speaking simulation. ○ at most.
- **Not covered — and the important one:** **LISTENING —.** Simulation turns are text (`characterLineDe`); no audio mission, transcript, or listening probe is attached to any scenario in the files read. A track built on spoken interaction therefore contributes *no* listening coverage as coded (gap G7). Also not covered: GRAMMAR, VOCABULARY, COLLOCATIONS, RETENTION.
- **Wiring note:** unlike §19, the simulation engine is *not* a session-generator candidate — no `SimulationEngine.scenarios` reference appears in `StintSequenceOptimizer.kt`, and the only production call sites found are `SpeakHomeScreen.kt` (picker/drills). §20 lives beside the daily session, not inside it. The transfer beats that *do* enter sessions are the generic ones: `LIVE_TACTICAL_TRANSFER` (football/mediation, `StintSequenceOptimizer.kt:758,786`) and `DELAYED_TRANSFER` (candidate H, `:428`), neither of which carries a `SimulationScenario`.

## 3. Cross-track machinery (not a track, but it changes the map)

- **Authentic lessons (listening + article).** Both engines build a full 7-phase lesson whose stages are skill-tagged prompts: `AuthenticLessonEngine` — DISCOVER/SPEAKING (`:200`), INPUT/READING (`:210`), LANGUAGE/GRAMMAR (`:220`), LISTEN/LISTENING (`:230`), PRODUCE/SPEAKING (`:240`), REFINE/WRITING (`:250`), RETAIN/RETENTION (`:260`); `AuthenticArticleLessonEngine` — SPEAKING (`:184`), READING (`:210`), LISTENING (`:248`), SPEAKING (`:282`), VOCABULARY (`:315`). These are the **only** code paths found that tag RETENTION, and the article engine is the only one that tags VOCABULARY inside a lesson (not an SRS beat). They are cross-track: they cover six skills in one lesson, which is why no single §13–§20 track can claim RETENTION.
- **Exam simulation.** `ExamSimulationEngine` assembles a Goethe-C1 mock in four sections — LESEN / HÖREN / SCHREIBEN / SPRECHEN, each weighted 0.25 (`app/src/main/java/com/example/domain/engine/ExamSimulationEngine.kt:28-39`, `SectionKind` / `sectionWeights`). It is an assessment assembly, not a learning track: it reuses reading passages, listening missions, writing prompts and speaking scenarios the other tracks produce. It covers the four core skills and none of the other six.
- **Remediation / transfer machinery.** `AdaptiveRemediationPlan` steps run DIAGNOSTIC_PROBE → CORE_THEORY → VISUAL_APPLICATION → SPEAKING_TRANSFER → DELAYED_PROBE (`C1Models.kt:152-158`; planner `AdaptiveRemediationPlanner.kt:50-126`), and the delayed-transfer candidate H fires only when an adaptive task is in `DELAYED_TRANSFER` / `WEEKLY_TRANSFER` stage *and* a remediation plan exists (`StintSequenceOptimizer.kt:422-449`, id `:428`). TRANSFER coverage is therefore conditional on the learner already being in remediation — it is not a standing track offer.
- **Visual rendering.** Every beat type resolves to a visual beat type (`app/src/main/java/com/example/ui/screens/VisualSessionBeat.kt:450-461`, `resolveVisualBeatType`), but the *support stamp* is narrower: six `VisualSupportKind`s (`DiagnosticStateModels.kt:164-173`) stamped only when the beat carries renderable structured data (`StintSequenceOptimizer.kt:1469-1499`). The LANGUAGE beat (collocations inside prompt text) and the probe-burst beat (incl. the RETENTION stage) deliberately stamp nothing (`StintSequenceOptimizer.kt:1447-1468`, doc comment). The article-practice icon map also falls back to a generic quiz icon for PRAGMATICS, TRANSFER, COLLOCATIONS and RETENTION (`VisualSessionBeat.kt:1572-1582`, `else -> AppIcon.QUIZ`).
- **Visual-learning library.** 11 files under `app/src/main/java/com/example/ui/components/visuallearning/`: `DiscourseMarkers.kt` (argument maps from passages, `:214`), `DiscussionMap.kt` (`:80,99`), `GrammarDiagrams.kt` (`:239,508,590`), `ListeningSupport.kt` (`:132,268`), `ReadingStructure.kt` (`:208,470`), `SentenceBuilder.kt` (`:134`), `SpeakingScaffold.kt` (`:141,274`), `VocabularyMaps.kt` (`:195,463,615`), `VocabularySources.kt` (`:86,103,162,228`), `WordFormationTable.kt` (vetted morpheme splits, no glosses stored), `WritingStructure.kt` (`:110,165,210,264`). The library has a component for every STRONG track skill — and none for TRANSFER, COLLOCATIONS-as-a-skill, or RETENTION.

## 4. Gaps

Ordered by severity (weakest coverage first).

- **G1 — COLLOCATIONS has no owner.** No track, no profile (`DailySessionPlanner.kt:208-216` falls through to fallback), no pillar (`C1Taxonomy.kt:15-22`), and no task-type mapping (`AdaptiveRemediationPlanner.kt:141-156` has no COLLOCATIONS branch — a `QUIZ` on the NOMEN_VERB pillar lands in VOCABULARY, everything else in GRAMMAR). The only way COLLOCATIONS evidence reaches the Lernprofil is passthrough: `summarize` accepts an observation whose `skillId` already reads `COLLOCATIONS` (`AdaptiveRemediationPlanner.kt:160-168`). Content exists (SRS frames, `CollocationWeb`, mission `keyCollocationsToCatch`, prompt `targetCollocations`), but no code path *teaches or scores* collocations as a dimension. It is the dimension most likely to show "noch keine Daten" in the Lernprofil forever.
- **G2 — RETENTION has no track.** Its only producers are the authentic-lesson retain stage (`AuthenticLessonEngine.kt:260`), the `DELAYED_RECALL` task type (`AdaptiveRemediationPlanner.kt:151`), and SRS retrievability as an EVPM input (`StintSequenceOptimizer.kt:598-605`). No profile, no visual stamp (a RETENTION prompt on an `ADAPTIVE_PROBE_BURST` beat stamps nothing, `StintSequenceOptimizer.kt:1469-1499`), no visual-learning component. Delayed recall is the app's stated exit competency for RETENTION (`C1Models.kt:393`), yet no track is accountable for it.
- **G3 — TRANSFER is conditional, not standing.** Its only session entries are candidate H (gated on an adaptive task already being in a transfer stage *and* a remediation plan existing, `StintSequenceOptimizer.kt:422-449`) and candidate G (`LIVE_TACTICAL_TRANSFER`, `:745-830`), neither of which carries a TRANSFER skill tag on the beat — transfer is implied by beat type. The planner maps TRANSFER to IMMERSION only as a fallback (`DailySessionPlanner.kt:214`). A learner never in remediation may never see a transfer beat.
- **G4 — PRAGMATICS has no STRONG anywhere.** It is exercised as a side effect of §16/§19/§20 (register, moves, situations) and via the MODALPARTIKELN pillar, but no prompt, beat, or score in the files read is tagged PRAGMATICS. The IMMERSION weekly profile maps to PRAGMATICS (`DailySessionPlanner.kt:203`), which is a scheduling claim, not teaching.
- **G5 — The Lernprofil promises ten rows; the planner only prioritises four.** `SkillGapPlanner.CORE_SKILLS` (LISTENING, READING, SPEAKING, WRITING) are the only skills that earn an unmeasured-evidence bonus (`SkillGapPlanner.kt:47-49,53-81`). GRAMMAR, VOCABULARY, PRAGMATICS, TRANSFER, COLLOCATIONS and RETENTION get a zero bonus until scored evidence exists — and for G1/G2 that evidence has no producer. The profile can therefore display a dimension the planner will never prioritise.
- **G6 — The reading beat is not skill-tagged.** `beat_reading_` carries a passage but no `AdaptiveProductionPrompt` with skill READING (`StintSequenceOptimizer.kt:390-402`). Any per-skill evidence attribution that reads prompt skills will miss session reading; only the authentic-lesson stages tag READING (`AuthenticLessonEngine.kt:210`, `AuthenticArticleLessonEngine.kt:210`).
- **G7 — §20 teaches no listening.** Simulation turns are text (`DiscussionSimulationEngine.kt:106-121,326-334`). A learner can complete every simulation without hearing a word of German. Listening evidence for a simulation-heavy learner must come from §15, and nothing in code routes it there.
- **G8 — Scored-evidence producers not traced (open, not a finding).** This mapping establishes what is *taught*; whether each skill-tagged prompt actually produces a scored `LearningObservationEntity` (and hence a Lernprofil row) depends on the assessment/recording call sites, which were not traced in this pass. In particular, no producer was observed setting `C1QuizItem.assessedSkillId` (`C1Models.kt:200`, nullable, default null). Until those call sites are mapped, every ● above should be read as "taught and stampable", not "measured".
- **G9 — Grammar visuals are conditional on decks.** `GRAMMAR_DIAGRAM` requires a `UnitVisualDeck` on the unit (`StintSequenceOptimizer.kt:1470-1472`; `RepoModels.kt:301`). Units without a deck produce a blueprint beat with no visual support. Deck coverage per unit was not counted here.
- **G10 — Discussion has no guaranteed slot.** The §19 beat is an ordinary EVPM candidate (`StintSequenceOptimizer.kt:518-536`); a session can contain zero discussion. Its SPEAKING ● is per-beat, not per-session.

## 5. Open validation (explicitly not claimed)

- **Teacher validation:** none. No teacher-review artefact was read or relied on (teacher-review material is out of scope for this worker), and nothing here is a teacher judgement.
- **Device verification:** none. No rendered screen, no on-device pass, no screenshot was used as evidence; all citations are source files at the base HEAD.
- **Learner-outcome validation:** none. No learner data, no scores, no A/B or retention figures were consulted. Coverage here means "the code contains a mechanism for this skill", not "learners acquire this skill".
- **Counts not independently tallied:** topic/scenario/drill counts (10 / 11 / 8) were counted from the fetched file text; unit/deck counts and `LearningObservationEntity` producer sites were not counted and are not claimed.
- **Spec sections as labels only:** "§13"–"§20" are the track labels supplied with this task; this document does not verify them against the master spec — that is traceability work, not coverage work.

## 6. Evidence files relied on (all read live at HEAD `a1a4e36c`)

- `app/src/main/java/com/example/domain/model/C1Models.kt` — `C1SkillDomain` (63-74), `VisualDiagramType` (122-132), `C1QuizItem.assessedSkillId` (200), `WritingTransformation` (224-230), `RemediationStepType` (152-158), `exitCompetencyLabelDe` (383-393)
- `app/src/main/java/com/example/domain/engine/C1Taxonomy.kt` — pillar→skill map (15-22)
- `app/src/main/java/com/example/domain/engine/DiagnosticStateModels.kt` — `VisualSupportKind` (164-173), `DailyBeatType` (175-185), `DailySessionBeat.discussionTopic` (310)
- `app/src/main/java/com/example/domain/engine/DailySessionPlanner.kt` — `SessionPhase` (16-27), `SessionProfile` (30-38), `forWeekday` (41-51), `PROFILE_BUDGETS` (148-175), `primarySkill` (181-195), `weeklySkillFor` (197-205), `profileForSkill` (208-216)
- `app/src/main/java/com/example/domain/engine/StintSequenceOptimizer.kt` — `buildOptimalStint` candidates (58-830; writing 367-389, reading 390-402, listening 404-421, transfer H 422-449, blind listening / speaking 450-517, discussion 518-536, media 537-577, SRS 578-634, blueprint 635-680, precision F2 680-744, tactical/mediation G 745-830, pronunciation prompt 815), `visualSupportFor` (1469-1499), `naturalPhase` (1500-1510), skill→profile fallback (1205-1212), listen→speak pairing (1574-1588)
- `app/src/main/java/com/example/domain/engine/DiscussionBeatProducer.kt` — producer, deterministic selection, SPEAKING prompt (whole file, 99 lines)
- `app/src/main/java/com/example/domain/engine/DiscussionSimulationEngine.kt` — `ArgumentMove` (4-16), `DiscussionTopic` (20), `DiscussionEngine.topics` (23-89), `SimulationScenario` (106-114), `SimulationEngine.scenarios` (124-260), `quickReplyDrills` (268-…), `checkQuickReply` (321-323), `turns` (326-334)
- `app/src/main/java/com/example/domain/engine/AuthenticLessonEngine.kt` — 7 skill-tagged stages (180-266; prompts at 200, 210, 220, 230, 240, 250, 260)
- `app/src/main/java/com/example/domain/engine/AuthenticArticleLessonEngine.kt` — skill-tagged stages (184, 210, 248, 282, 315)
- `app/src/main/java/com/example/domain/engine/ExamSimulationEngine.kt` — `SectionKind` / weights (28-39)
- `app/src/main/java/com/example/domain/engine/SkillGapPlanner.kt` — `CORE_SKILLS` (47-49), `gaps` (53-81)
- `app/src/main/java/com/example/domain/engine/AdaptiveRemediationPlanner.kt` — `skillFor` (141-156), `summarize` (160-248), remediation objectives (275-284, 313-320)
- `app/src/main/java/com/example/domain/model/YearReleaseModels.kt` — `AuthenticListeningMission` (54-89), `GoetheSpeakingScenario` (101-114), `C1ReadingPassage` (123-133), `WritingPromptSpec` (135-150), `C1SpeakingPromptSpec` (158-167)
- `app/src/main/java/com/example/domain/model/RepoModels.kt` — `RepoUnitContent` (270-290), `RepoCurriculumUnit.visualDeck` (291-301)
- `app/src/main/java/com/example/domain/model/UnitReadingPassage.kt` — `asReadingPassage` (4)
- `app/src/main/java/com/example/data/curriculum/C1CurriculumRepository.kt` — `getAllRepoUnits` (103), `getAuthenticListeningMissions` (126), `getWritingPrompts` (138), `getReadingPassages` (141-143), `getAllVocabCards` (195), `getAllQuizItems` (197)
- `app/src/main/java/com/example/ui/screens/CoachHubScreen.kt` — Lernprofil (189-202)
- `app/src/main/java/com/example/ui/screens/VisualSessionBeat.kt` — `resolveVisualBeatType` (450-461), `articlePracticeIcon` (1572-1582), visual render branches (1460, 1752, 2025, 2035, 2091, 2300)
- `app/src/main/java/com/example/ui/screens/SpeakHomeScreen.kt` — simulation picker + drills (316-341, 826-835)
- `app/src/main/java/com/example/ui/components/visuallearning/` (11 files) — `DiscourseMarkers.kt:214`, `DiscussionMap.kt:80,99`, `GrammarDiagrams.kt:239,508,590`, `ListeningSupport.kt:132,268`, `ReadingStructure.kt:208,470`, `SentenceBuilder.kt:134`, `SpeakingScaffold.kt:141,274`, `VocabularyMaps.kt:195,463,615`, `VocabularySources.kt:86,103,162,228`, `WordFormationTable.kt` (vetted splits, no glosses), `WritingStructure.kt:110,165,210,264`
