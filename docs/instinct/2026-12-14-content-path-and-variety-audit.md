# Content path and exercise variety audit (14 Dec 2026)

Branch `claude/par-3-fresh-content`, base main `313670165`. Read-only tracing by code reading in a cloud session with no Android SDK.
Labels: **V** = verified by reading the cited code or counting files; **I** = inferred, not run; **U** = unverified on a device.
Nothing here was run on an emulator.

## 1. Question: does fresh content flow from the background into daily sessions, driven by need?

### The path as it exists (V)

1. `ResourceHarvestWorker` (`app/.../work/ResourceHarvestWorker.kt`, every 12 h, UNMETERED + battery not low, enqueued from
   `MainViewModel` line ~835) discovers feed resources, lets `ResourceHarvestPlanner.select` pick up to 8, and fetches each through
   `NativeArticleRepository.loadWithCache`. That writes the body to Room table `cached_article_bodies`.
2. `MainViewModel.warmLiveTextPool` (run at every app start, `launchStartupJobs`) reads the newest 60 cached URLs (DAO orders by
   `fetchedAt DESC`), builds `RealTextAttachment`s ("artikel:" + url), adds bundled Lesetexte and in-memory media transcripts, and calls
   `LiveTextPool.updateRanked`.
3. `updateRanked` vets (`ResourceVetter`), drops fingerprints practised in the last days, ranks with `ResourceRoiRanker` using
   learner signals (open error-journal counts per category, accuracy per exercise kind, comfort band, interests, listening day,
   informal-speech weak spot, per-source accuracy zone) and keeps the order.
4. `DiagnosticController.buildMasterControlState` reads `LiveTextPool.attachmentFor(today)` into the planner input;
   `StintSequenceOptimizer` stamps it on the reading beat, else the first media beat, else beat 0 (`chooseTextBeatIndex`).
   The plan flow re-runs on Room changes and at least every 5 minutes (`MainViewModel` tick), so a pool filled after the first build
   reaches the plan on a later rebuild (I: not timed).
5. The session card (`SessionTextOfDay`) draws exercises from the text through `LiveTextPool.exercisesFor`, and
   `LiveTextPool.next` offers the next-best text for continued practice ("extra exercises").

So the claim "fetched articles reach the daily session" is **already true for articles** (V by code). The earlier worker comment is accurate.

### Where it breaks or is only partly wired

| # | Finding | Evidence | Status |
|---|---|---|---|
| 1 | The grammar due queue ("Grammatik fällig", `GrammarDueQueue`) feeds the daily probe but was **not** a signal in text ranking. The ranker's need came from journal counts and accuracy only. | `LearnerTextSignals` had no grammar field; `MainViewModel.warmLiveTextPool` built it without one. | V. Fixed behind a flag, see 3. |
| 2 | Background fetching is not need-aware: `select` orders by interest match, then feed round-robin. The worker passes only the home-region topic. Need only acts after fetching (ranking). Titles carry too little to predict exercise yield before the body is fetched. | `ResourceHarvestWorker.doWork`, `ResourceHarvestPlanner.select`. | V. Partly fixed (source accuracy zone), see 3. A yield-aware fetch is not possible without fetching. |
| 3 | **Listening weakness cannot be served by the background worker.** The worker only fetches articles. Video and podcast transcripts (the only listening-ranked material, `LISTENING_BONUS`) live in `LiveTextPool.mediaTexts`, an in-memory list filled only by foreground jobs `harvestPodcastTranscripts` / `harvestVideoTranscripts`, and lost on process death. | `LiveTextPool.addMediaTexts`, `MainViewModel` lines ~1601-1662. | V. **Not fixed**: needs a persistence table (Room migration), a high-risk change I did not attempt without a compiler. |
| 4 | Fresh bodies are short-lived: `loadWithCache` treats bodies older than 24 h as stale and every successful save runs `pruneOlderThan(24 h)`. A harvested text the learner does not reach within about a day can disappear at the next save. | `NativeArticleRepository.loadWithCache`, `CachedArticleDao`. | V. Judged acceptable ("fresh" is the point); stated so nobody expects a growing library. |
| 5 | `warmLiveTextPool` returns early when the frequency list fails to load, so the pool stays empty. | `if (ranks.isEmpty()) return@runCatching`. | V. Failure mode, no evidence it happens. |
| 6 | Pool rebuild happens at app start and after foreground harvests, never when the worker finishes. A worker run while the app is open shows on the next start. | worker has no pool access. | V. Minor. |
| 7 | The ranker only judges three kinds (GAP, CONNECTOR, PREPOSITION); WORD_ORDER is never offered on the card. | `RANKED_KINDS`, `DefaultSessionExercisePicker`. | V. |
| 8 | Only fresh **articles** gain from the feed; transcripts depend on caption endpoints that "often answer empty" (code comment). | `harvestVideoTranscripts`. | V (comment), I (frequency). |
| 9 | No test covered the chain cache -> candidate -> pool -> today's text, nor grammar-due or source-zone ordering. | `ResourcePipelineTest`, `LiveTextPoolTest` cover the parts only. | V. Added, see 3. |

## 2. Exercise variety: counts and thin skills

### Beat and exercise types (V, counted from enums)

- `DailyBeatType`: 9 (probe burst, production, blind listening, spontaneous speaking, native media, SRS vocab, textbook blueprint, live transfer, delayed transfer; the last two share a label). The session UI maps them onto 7 visual beat types plus `UNKNOWN` (`VisualBeatTypes.kt`).
- Rule-made exercises on real text: 4 kinds (`ArticleExerciseKind`), only 3 of them rendered on the daily card.
- Other exercise families visible in assets/code: placement items, precision tasks, quiz probes, cloze banks, dictation, pronunciation (aussprache), Goethe-format mocks (hidden since 7 Dec behind `Feature.EXAMS`), writing and speaking prompts.

### Content banks under `app/src/main/assets` (V, counted by script on 14 Dec; counts are top-level list lengths)

| Skill | Banks and counts |
|---|---|
| Vocabulary | 4,266 `vocabCards` in 31 `c1_vocab_ext_*` files; 891 alltag expressions; 30 synonym/antonym entries |
| Grammar / cloze | 4,613 cloze items in 18 `c1_cloze_*` files (Passiv 300, Präp+Dativ 150, Konnektoren 105, Verb+Adverb 150, Nominalisierung and Wikipedia sets 2,256, Tatoeba/Wiktionary/Umgangssprache 1,627, Wikinews 25); `c1_grammar_bank` 52 topics. The grammar pattern catalog has 16 patterns (V), of which 5 connector, 2 Präposition |
| Reading | 46 real reading items + 46 authentic reading units, 9 Lesetexte, 15 reading passages (8+4+4), Lesen Teil banks 32-191 items each (proto, Wikipedia-sourced), 5 real model texts for writing |
| Listening | 39 hoeren passages with audio (about 39 MB), 75 Hörbuch files (27 MB), 54 spoken clips, 33 dictation clips, 30 Prüfungsformat episodes, only 4 Umgangssprache clips (`c1_hoeren_umgang_clips`), 3 video transcripts, 2 podcast catalogue files; live podcast feeds come from `feed_registry.json` |
| Speaking | 100 speaking prompts, 62 field prompts, 33 scenarios, 20 partner tasks, 12 Vortrag topics, 20 Bundestag proto items, 7 owned dialogue briefs |
| Writing | 73 year prompts, 45 Instinct tasks, 28 Teil-2 tasks, 4 Redemittel files |
| Pronunciation | 201 Wortschnitte/Wiktionary proto items (21+80+100) |

### Which skills are thin (I, from the counts and the owner's stated weak spot)

- **Informal, fast spoken German** (the owner's stated weak spot, 12 Dec): bundled audio is 4 clips (V). Real coverage depends on live podcast/video transcripts, which are in-memory only and often empty (finding 3, 8). This is the thinnest and the one the fresh-content path cannot yet help in the background.
- **Grammar variety**: cloze items are plentiful (4.6k) but built from a few rule templates (Passiv, Präp+Dativ, Nominalisierung, Adjektiv-Nomen). Konjunktiv II, Funktionsverbgefüge, Partizipialattribut and Zustandspassiv have catalog entries or none but little dedicated cloze (V for the file list; the depth per pattern was not counted).
- **Reading comprehension formats**: the Lesen banks are labelled `proto` and Wikipedia-sourced; Goethe Lesen Teil 4 and Sprachbausteine lack a real source (CLAUDE.md, V).
- **Daily card exercise kinds**: 3 kinds, multiple choice only (V). No free production on the card.
- Not referenced by literal file name in Kotlin/Gradle/Python: `c1_modellsatz_mock_04..06`, `c1_real_reading_items`, `c1_umgangssprache_paare_010` (V for the grep; they might be loaded by pattern, I). Worth a check by the owner.

Editorial note: counts show quantity only. Whether the German in these banks is correct or pedagogically good was not assessed (AGENTS.md: structural checks do not establish language quality).

## 3. What changed on this branch

Behind `Feature.NEED_BASED_CONTENT` (hidden section, **default off**, because it changes which text is shown and the gate asks for an RC smoke on the exact commit, which was not run):

1. `LearnerTextSignals.dueGrammarKinds` and `ResourceRoiRanker.need`: each due grammar pattern adds `DUE_GRAMMAR_WEIGHT` (1.0) to the need of the kind that practises it (`konnektor_*` -> CONNECTOR, `praep_*` -> PREPOSITION, else GAP). Journal and accuracy factors apply unchanged. With the flag off the signal is empty and the need is byte-for-byte what it was.
2. `ResourceHarvestPlanner.select(sourceAccuracy)`: after interest match, sources in the learner's productive accuracy zone are fetched first, unknown next, too easy / too hard last. Used by both the worker and the foreground harvest. Empty map keeps the old order.
3. `FreshContentWiring` (app): one place for cache-row -> candidate, paragraph capping, and the flag-gated signals. `MainViewModel` and the worker call it.
4. Tests: `app/src/test/java/com/example/FreshContentPathTest.kt` (fixtures only, no network): harvested row in an in-memory Room DB reaches `LiveTextPool.attachmentFor` and yields exercises; due connector vs. Präposition decides which of two harvested texts wins; need arithmetic; pattern-to-kind map; flag off means no new evidence; harvest order by source zone.

Not changed: persistence of transcripts for the worker (finding 3), WORD_ORDER on the card, the 24 h cache TTL.
