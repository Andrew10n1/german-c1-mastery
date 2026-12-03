# Lane H: six new Sonare features (engines + tests)

Date: 2 December 2026 (Instinct, lane H "new features" assignment via main agent)

Branch: `feat/lane-h-new-features`, cut from `feat/editorial-local`. No push to
`main`; the integrator merges. Each feature is a new self-contained package in
`:domain-engine` plus JUnit tests in `:app`; no files from other lanes (A–D)
were touched, so merges should be conflict-free.

## What was built

1. **Fehler-Journal** (`domain.errorjournal`): a personal mistake notebook that
   merges recurring mistakes across skills (writing, speaking, quiz, …) into
   durable records with frequency, cross-skill spread, recency-weighted
   priority, a 3-in-a-row mastery streak and a ranked digest. Killing
   fossilized errors is the core C1 job; nothing persisted mistakes across
   skills before.
2. **Wort-Sichtungen** (`domain.wordsightings`): matches saved vocabulary
   against authentic feed items and returns fresh real-press sentences
   containing the learner's words — whole-word matching (no compound false
   positives), per-word limits, source-diversity preference, newest-first
   digest.
3. **Diktat-Modus** (`domain.dictation`): word-aligned dictation scoring
   (Levenshtein over the word sequence) with case/punctuation tolerance and an
   opt-in umlaut/ß-tolerant mode for foreign keyboards; per-word
   correct/wrong/missing/extra feedback.
4. **Register-Leiter** (`domain.registerladder`): 12 authored ladders mapping
   everyday concepts to colloquial/neutral/formal German with usage notes,
   plus deterministic quiz generation. Register control is what separates B2
   from C1.
5. **SRS-Prognose** (`domain.reviewforecast`): a 7-day review-load forecast
   from any list of due timestamps, with per-day overload flags and a
   suggested daily pace.
6. **Wochen-Brief** (`domain.weeklyletter`): a weekly coach letter in German
   — a deterministic offline template (works without an API key) plus the
   self-contained AI prompt for the Gemini path. Every number comes from the
   caller; the template and the prompt both forbid inventing figures.

## Evidence

- All six engines: unit-tested (new test classes listed below); CI gate runs
  via `workflow_dispatch` on `ci.yml` for this branch (pushes to feature
  branches do not auto-trigger CI).
- Run 46974437162 (chunk 1, commit bb73f196): GREEN — `:domain-engine`
  compiled, full `:app` unit suite passed incl. `ErrorJournalEngineTest`.
- Run 46975434764 (tip 0b55cb5b): FAILED at `:app:compileDebugUnitTestKotlin`
  — `DictationScorer.normalize` default-parameter bug; fixed in 85d8c03c.
- Run 46976202448 (85d8c03c): GREEN — `:domain-engine:compileDebugKotlin`.
- Run 46976635221 (tip 91ef11f0): shards 1+2 GREEN (`RegisterLadderTest`,
  `ErrorJournalEngineTest` executed); shard 3 aborted on a Maven Central
  HTTP 429 rate limit in the Robolectric pre-fetch step (infrastructure, no
  test ran).
- Run 46978326138 (91ef11f0): shard 3 executed and exposed three wrong word
  counts in `DictationScorerTest` expectations (engine behaviour correct);
  fixed in c162a4d2. `ReviewForecastEngineTest`, `WeeklyLetterComposerTest`
  and `WordSightingsEngineTest` passed in this run.
- Run 46979538428 (c162a4d2): FULLY GREEN — all three shards, every new test
  class compiled and executed. Final proof for chunks 1–6.
- Compiled: `:domain-engine` and `:app` test compilation green in CI (runs
  above). Locally nothing was compiled (free-tools lane, no local SDK) —
  honest status per Andrew's "done means compiled, tested and checked" rule.
- Not in scope: UI surfaces, wiring into Heute/Fortschritt, persistence of
  the journal (Room). Those cross into lanes A–C territory and are handed to
  the integrator as follow-ups.

## Test classes added

- `ErrorJournalEngineTest` (9 tests)
- `WordSightingsEngineTest` (9 tests)
- `DictationScorerTest` (8 tests)
- `RegisterLadderTest` (8 tests)
- `ReviewForecastEngineTest` (5 tests)
- `WeeklyLetterComposerTest` (6 tests)

---

## Phase 2 — UI, persistence, wiring (2 Dec 2026, Instinct)

Andrew's follow-up after the engine phase: the features must be usable in the
app, not just engines. Same rules: new self-contained files, daylight look,
no mascot/lime/error wording, 48dp targets, DataStore instead of a Room
migration, minimal edits to other lanes' files.

### Chunks

- **Chunk 7** (e7c3cbd0) — persistence: `ErrorJournalStore`
  (`app/src/main/java/com/example/data/settings/`), Preferences DataStore with
  JSON encoding (org.json, no Room migration), plus `ErrorJournalStoreTest`.
  CI run 46981008554: GREEN.
- **Chunk 8** (fe75c17e) — `LaneHChrome.kt` (shared daylight scaffold, reuses
  the internal chrome of `ProfileDaylight.kt`), `FehlerJournalScreen.kt`,
  `WortSichtungenScreen.kt`, 2 Robolectric test classes. CI run 46982332648.
- **Chunk 9** (3d9cba35) — `DiktatScreen.kt` (type-the-dictation flow with
  umlaut-tolerant toggle), `RegisterLeiterScreen.kt` (browse + quiz mode),
  2 Robolectric test classes. CI run 46982343844.
- **Chunk 10** (2db3290d) — `ReviewForecastScreen.kt`, `WochenBriefScreen.kt`,
  2 Robolectric test classes. CI run 46982350597.
- **Chunk 11** (f12b06c4) — wiring: all six features reachable from a new
  "Werkzeuge" section in Fortschritt. CI run 46982362961.

### Edits to other lanes' files (chunk 11, each kept minimal)

- `NavigationRoutes.kt`: +6 route constants only.
- `FortschrittScreen.kt`: +`onOpenTool: (String) -> Unit = {}` param, +one
  "Werkzeuge" `DsCard` (six 48dp rows) and its private row composable.
- `MainActivity.kt`: +6 `composable(...)` NavHost blocks and
  `onOpenTool = { openSubScreen(it) }` on the Fortschritt call. Data comes
  from existing `MainViewModel` state (savedWords, exploreState, dailyActivity)
  plus the new ErrorJournal DataStore; nothing else changed.
- `WeeklyLetterComposer.kt` (own lane file): blank learner name renders a
  neutral greeting.
- `DiktatScreen.kt` (own lane file): honest empty state when no saved word
  has a usable dictation sentence yet.

### Phase-2 status

- Compiled/tested: chunk 7 GREEN (46981008554). Chunks 8–11 verified by the
  runs listed above; results recorded as they land.
- Unverified: on-device behaviour (no emulator in this lane, per assignment).

### Phase-2 CI ledger (3 Dec 2026, Instinct)

All six features are wired (Fortschritt > Werkzeuge) and compile in CI. A fully
green full-suite run on the branch tip has NOT been obtained yet.

- Chunk 7 (e7c3cbd0): run 46981008554 GREEN.
- Chunk 8 (fe75c17e): run 46982332648 (Maven 429 infra), 46989803143 and
  46993100852 (shard 3: StudioAndBibliothekTest, WortSichtungenScreenTest
  AppNotIdle). Shards 1+2 green in the last one.
- Chunk 9: run 46982343844 (test bugs, fixed), 46986409382 (shard 1 429),
  46995879678 (shards 2+3 green, shard 1 Gradle test timeout in
  ArticleReaderInteractionTest).
- Chunk 10: run 47002593729 (shards 1+2 green, shard 3 AppNotIdle on
  ReviewForecastScreenTest).
- Chunk 11 compile error (misplaced @Composable) fixed in d6dd79ff.
- Tip runs: 46986418942 (shards 1+2 green, shard 3 AppNotIdle on
  RegisterLeiterScreenTest), 47004755427 (shard 3 hung, cancelled),
  47013653244 at 6ecac8cf (shard 2 green, shard 3 AppNotIdle on
  RegisterLeiterScreenTest, shard 1 pending at time of writing).
- 6ecac8cf: Lane H UI tests moved to createAndroidComposeRule<ComponentActivity>().
- Open issue: Robolectric AppNotIdle (60 s) on Lane H screen tests in shard 3;
  each such class passed in another run. Not resolved.
- Temp CI refs lane-h-ci-chunk8/9/10 deleted.

### Final proof (3 Dec 2026, Instinct)

- Run 47017280989 at 0a4e65be (feat/lane-h-new-features = origin/main merged +
  Register-Leiter browse paged in groups of 4): FULLY GREEN. All three unit
  shards, script checks and androidTest compile succeeded. This is the first
  fully green full-suite run for the phase-2 UI, persistence and wiring.
- Fix that cleared the shard-3 AppNotIdle failures: smaller Register-Leiter
  browse tree (pages of 4 ladders) on top of the ComponentActivity test rule.
- Unverified: on-device behaviour (no emulator in this lane).

### Audit fix chunk 12: Fehler-Journal write path (3 Dec 2026, Instinct)

- Audit item 1: nothing called record()/markCorrect(). Fixed:
  - New app/src/main/java/com/example/ui/MainViewModelJournal.kt: extension
    helpers journalMistake(category, skill, wrong, correct, context) and
    journalCorrectForm(correct); both ignore blank/identical pairs and run on
    IO with runCatching.
  - Hooked into real mistake sources (other-lane files, minimal edits):
    - MainViewModel.kt: puzzle wrong answer (WORD_ORDER/QUIZ); pilot recall
      first choice (correct: journalCorrectForm, wrong: WORD_CHOICE/QUIZ);
      pilot context first choice (correct: journalCorrectForm, wrong:
      REGISTER/QUIZ).
    - MainViewModelWriting.kt: writing transformations with
      originalValidity == INCORRECT (GRAMMAR/WRITING). Note: the current flow
      passes transformations = emptyList(), so this hook only fires once the
      upstream analysis supplies original/upgraded pairs.
  - Speaking deliberately NOT hooked: SituationAiFeedback and the spontaneous
    evaluation expose no structured wrong/correct pair (only
    upgradedResponseDe/strengthsDe), so there is no honest wrongForm to record.
  - Dictation misses: wired in chunk 13 (audit item 2 ordering).
- Store hardening (ErrorJournalStore.kt): atomic read-merge-write inside
  dataStore.edit via a private update(); decode wrapped in runCatching and
  individual bad records skipped; mastered records are never evicted (active
  records capped at 200 by recency).
- Tests (ErrorJournalStoreTest): corrupt payload decodes empty, bad record
  skipped; cap keeps mastered records; markCorrectForm retires after
  MASTERY_STREAK; 20 concurrent records all kept.
- UNCOMPILED locally; CI proof: see run ids in the report thread.

### Audit fix chunk 13: Diktat audio, case scoring, journal feed (3 Dec 2026, Instinct)

- Audit item 2:
  - Audio: DiktatScreen gained an onPlayAudio callback and a "Satz anhören"
    button (testTag diktat-play); MainActivity wires it to
    viewModel.speakGermanWord(reference) (app German TTS, DialogueTtsController
    speaks arbitrary text). The reference sentence is real: a saved word's
    exampleDe/contextSentence (>= 4 words), no invented content. TTS is viable,
    so the Werkzeuge entry stays visible.
  - Capitalization scored: DictationScorer.Options(caseSensitive) (default
    false; the Diktat surface always passes true). Case-only differences align
    as the new DictationWordStatus.CASE, count as mistakes, and break perfect.
    Punctuation stays ignored; umlaut tolerance composes with case scoring.
  - Partial credit: unchanged (Levenshtein word alignment, score =
    correct/reference words).
  - Long sentences wrap: word feedback now uses FlowRow.
  - Misses feed the journal: new onMiss(wrong, correct) callback per
    WRONG/CASE/MISSING word ("(fehlt)" for missing); MainActivity records them
    as SPELLING/LISTENING via journalMistake with the sentence as context.
  - Subtitle updated: "Satzzeichen zählen nicht; Groß- und Kleinschreibung zählt."
- Other-lane file edits: MainActivity.kt (Diktat composable wiring + import of
  the journalMistake extension).
- Tests: DictationScorerTest +4 (CASE scoring, punctuation still ignored,
  umlaut+case fold, default stays case-insensitive); DiktatScreenTest updated
  (perfect test now keeps reference capitalization) +3 (lowercase noun loses
  points, play button invokes callback, misses reported for the journal).
- UNCOMPILED locally; CI proof pending.

### Audit fix chunk 14: Wochen-Brief real inputs (3 Dec 2026, Instinct)

- Audit item 3. The letter context in MainActivity now uses real data:
  - sessionsCompleted: distinct session ids among this week's learning
    observations (scored evidence), not summed daily-activity events.
  - minutesLearned: summed estimatedMinutes of authentic lesson stages with
    status COMPLETED and completedAt inside this week (was hardcoded 0). The
    MainViewModel exposes authenticLessonStages read-only for this.
  - wordsSaved: saved words with createdAt inside this week (was all-time
    total).
  - mistakesNew: journal records with firstSeenEpochSec inside this week (was
    all open records ever).
  - mistakesMastered: unchanged (current mastered count; the record model has
    no masteredAt timestamp).
  - nextWeekFocus: new WeeklyLetterFocus.choose picks from real signals (top
    mistake theme, no-session re-entry, due saved-word reviews) instead of a
    hardcoded line.
  - learnerName: the app stores no learner name anywhere (checked settings,
    profile, onboarding), so the greeting stays the name-free "Hallo," rather
    than inventing one.
- Other-lane file edits: MainViewModel.kt (+authenticLessonStages StateFlow),
  MainActivity.kt (Wochen-Brief wiring block).
- Tests: WeeklyLetterFocusTest (4 cases).
- UNCOMPILED locally; CI proof pending.

### Audit fix chunk 15: Wort-Sichtungen inflection, full text, dates, links (3 Dec 2026, Instinct)

- Audit item 4:
  - Inflected forms: new GermanInflection (wordsightings package) generates
    regular surface forms: conjugated verbs (incl. separable prefixes both
    attached and split, regular past, participles), noun plurals (incl.
    umlaut plurals Haus->Häuser with diphthong handling), declined
    adjectives. Irregular stems (ging, kam) are documented as not generated;
    they still come from the saved word's form list. The engine expands every
    saved word through it and matches with one combined alternation regex per
    word (word boundaries unchanged; matchedForm is now the surface form as
    it appears in the text).
  - Full text: MainActivity now loads the cached article body per feed item
    (CachedArticleDao, keyed by URL) and falls back to
    title/summary/context when no body was fetched yet.
  - 1970 date: items whose publishedAt fails to parse keep publishedEpochSec
    0 and the screen renders no date at all.
  - Source link: FeedItem/WordSighting carry sourceUrl; the screen renders
    "Quelle öffnen" and opens the original item via LocalUriHandler.
- Other-lane file edits: MainActivity.kt (Wort-Sichtungen wiring block).
- Tests: GermanInflectionTest (7), WordSightingsEngineTest +7 (separable
  verb, participle, umlaut plural, declined adjective, boundary guard, url
  propagation), WortSichtungenScreenTest +2 (no 1970 date, source link).
- UNCOMPILED locally; CI proof pending.

### Audit fix chunk 16: SRS-Prognose label, real capacity, review link (3 Dec 2026, Instinct)

- Audit item 5:
  - Label: subtitle and the Heute card now say explicitly these are reviews
    of the saved words ("Fällige Wiederholungen deiner gespeicherten Wörter",
    "HEUTE · GESPEICHERTE WÖRTER").
  - Capacity: new ReviewForecastEngine.suggestDailyCapacity derives the daily
    capacity from the learner's own review history (median reviews per active
    day over the last 14 days from srs_card_state.lastReviewedAt, clamped to
    5..100, DEFAULT_DAILY_CAPACITY fallback when history is thin). MainActivity
    passes it into forecast; the overload callout names the capacity used.
    ReviewForecast carries dailyCapacity.
  - Link: "Wiederholungen starten" button (when something is due today) opens
    the saved-word review in the profile screen (ROUTE_PROFILE, where
    SavedWordsCard grades due words).
- Other-lane file edits: MainActivity.kt (SRS-Prognose wiring block).
- Tests: ReviewForecastEngineTest +5 (fallback, median, clamping, window,
  capacity carried), ReviewForecastScreenTest +2/-updated (start button shows
  and invokes callback, hidden on quiet week, overload text names capacity).
- UNCOMPILED locally; CI proof pending.

### Audit fix chunk 17: Register-Leiter weak ladders + machine-reviewed marker (3 Dec 2026, Instinct)

- Audit item 6:
  - Weak ladders replaced with strong full-spread triples: meinen/sagen ->
    kriegen/bekommen/erhalten; Ärger/Problem -> futtern/essen/speisen;
    sich treffen (colloquial = neutral) -> abkratzen/sterben/versterben.
    Entry count stays 12, so quiz flow and paged browsing are unchanged.
  - Machine-reviewed marker: RegisterLadder.CONTENT_REVIEW_NOTE ("Inhalt
    maschinell erstellt und geprüft (Instinct), 3. Dez 2026.") is rendered at
    the bottom of the screen in both browse and quiz mode
    (testTag register-review-note).
- No other-lane file edits.
- Tests: RegisterLadderTest updated (all entries now full spread) +3
  (replacement triples, weak ids gone, marker text),
  RegisterLeiterScreenTest +1 (note visible in both modes).
- UNCOMPILED locally; CI proof pending.

### Test isolation fix: ErrorJournalStoreTest DataStore lifecycle (3 Dec 2026, Instinct)

- Root cause of the Lane K merge run 47050947922 shard-2 failures (7 tests:
  ErrorJournalStoreTest "record persists across store instances" +
  DiktatScreenTest x6 Compose-never-idle as fork-mate starvation): the test
  leaked DataStore instances. Releasing a DataStore file is asynchronous;
  the roundtrip test cancelled the first scope but did not join it, and the
  shared newStore helper never cancelled anything. Order-dependent, so it
  passed on main/shard 1 and broke when K's tests re-sorted the shards.
  This also explains the earlier one-off flakes in WortSichtungenScreenTest,
  ReviewForecastScreenTest and RegisterLeiterScreenTest (same fork
  collateral; those screens and DiktatScreen use no DataStore at all -
  verified by grep, they take plain parameters).
- Fix: every test store gets its own SupervisorJob scope, tearDown
  cancelAndJoins all of them, and the roundtrip test cancelAndJoins the
  first scope before reopening the file.

## DiktatScreenTest idle hang: root cause and fix (3 Dec 2026, Instinct)

Lane K merge run 47056420744 shard 2: all six DiktatScreenTest tests failed with AppNotIdleException at `compose.setContent`. Bisected with a temporary single-fork CI job (removed): the hang needs `MainActivityNavigationTest`, then a `SpeechPipelineE2eTest` test that constructs `GermanSpeechRecognizerController` (Compose `mutableStateOf` fields written outside a composition), then any later compose test in the same fork. Runs: 47061715387 (green without MainActivityNavigation), 47063119749, 47065951742 (green), 47067368863 and 47068843664 (hung), 47070471024 (per-method matrix: only controller-using tests hang), 47072145518 (green with fix). Fix: SpeechPipelineE2eTest builds and drives the controller inside `Snapshot.withMutableSnapshot`. No production code or other lanes' files changed.

## 3 Dec 2026 (Instinct): layout tune
- Wochen-Brief title is now "Dein Wochenbrief" with "KW nn · ..." as the subtitle; hero is a drawn glowing letter page (LaneHHero.BRIEF).
- Werkzeuge card extracted to `FortschrittWerkzeugeCard` (internal) so LaneHShotTest renders it alone (lane_h_werkzeuge).
