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
