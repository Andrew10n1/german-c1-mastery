# Content and learning-engine audit (12 Dec 2026)

Read-only audit of `main` @ `7f172bef`. Scope: content quality and C1 coverage, FSRS scheduler and
personaliser, exercise generation, and how the daily session targets the learner's weaknesses.
Listening feeds and the daily-session UI are owned by other threads and are left out. The 11 Dec
content audit (`claude/content-audit-500479`) already inventories content provenance; this report
builds on it rather than repeating it. File:line refs are against `7f172bef`.

## Ranked findings (impact on learning per effort)

### 1. Critical: production mistakes never resolve, so the planner is stuck in "repair mode"
- Writing feedback (`DiagnosticController.kt:2090-2108`, up to 2 per submission), situation speaking
  (`:2182-2199`, any score < 78) and spontaneous speaking (`:2600-2631`, any dimension < 82, i.e.
  almost always) write `mistake_ledger` rows keyed `writing_*`, `sit_*`, `pf_*`.
- Only `quiz_*`, `pilot_*` and `vocab_*` keys have a resolve path (`:1568`, `:2408-2522`,
  `DiagnosticRecording.kt:377`). Nothing ever resolves the other three, and nothing expires them.
- Every downstream gate uses "any unresolved mistake": the Discover beat is never built
  (`StintSequenceOptimizer.kt:207`), the weekly rhythm bonus is switched off (`:973-981`), the
  authentic lesson journey is forced into acute mode (`:1003`), the repair probe always leads with
  EVPM `26.5 + 5.2 * n` growing without bound (`:312`), and the planner's weakness score saturates
  at 9 mistakes (`:1311-1314`).
- Result: after one written text or one speaking turn, every later session looks like a repair day,
  forever. Weakness targeting stops discriminating because everything is "weak".
- Fix (implemented on this branch): (a) a correct answer to a quiz item of the same error archetype
  counts as a repair pass for the oldest open production mistake of that archetype (same 1-or-2-pass
  rule as quiz mistakes); (b) the planner only treats mistakes seen in the last 21 days as active.
  Rows stay in the ledger; the Fehler views are unchanged.

### 2. High: the "FSRS" scheduler reviews known cards about 3.5x more often than FSRS would
- `FsrsScheduler.kt:83-90` uses growth `e^0.5 * (11-D) * S^-0.5 * (e^(0.8(1-R)) - 1)`. FSRS-4.5's
  published defaults are `e^1.65 * (11-D) * S^-0.14 * (e^(1.05(1-R)) - 1)`.
- Simulated card answered "Gut" every time at 90 % retention: 21 reviews in two years
  (2.4, 3.7, 5.3, 7.1, 9.3 ... days) versus 6 with FSRS-4.5 (3.7, 14, 47, 140, 377 days).
  With 4,266 vocab cards this is the largest waste of daily minutes in the app.
- Lapses keep a flat 35 % of stability: a 100-day card forgotten once comes back in 35 days (FSRS
  post-lapse formula: about 7). Difficulty has no mean reversion, so a few "Nochmal" answers pin a
  card at D = 10 for good. Stability is capped at 120 days.
- The personaliser (`FsrsPersonalizer.kt`) can only scale these terms (±e^1.2), so it cannot reach
  the FSRS shape either.
- Fix (implemented on this branch; owner delegated the decision on 12 Dec, "take authority and ownership"):
  FSRS-4.5 transition with its published default parameters, mean-reverting difficulty, the FSRS
  post-lapse stability, 36,500-day stability cap (scheduled gap still capped at 365 days). Personaliser keeps its staged design on the new parameters;
  stored personalised weights from the old model are ignored (format version bump).

### 3. High: 3,924 real-sentence cloze items never reach the daily session
- Tatoeba / Wikipedia / Wikinews / UD cloze banks (`c1_cloze_*.json`, per-item licence) load only in
  the "Grammatik fällig" screen (`GrammarFaelligScreen.kt:64`).
- The daily probe and repair pool (`C1CurriculumRepository.kt:77-84`) is model probes, precision
  tasks, human-approved grammar items (near zero today) and the hard-coded quiz list: almost all
  model-written.
- Archetype repair actively prefers model items: `sortedByDescending { if (it.isAiGenerated) 2 else 1 }`
  (`StintSequenceOptimizer.kt:270,276`), against owner rule 1 ("prefer real, sourced material").
- Fix (implemented on this branch): real cloze joins the pool as `C1QuizItem`s with source credit
  (`sourceResourceTitle/Url`), and repair selection prefers real items over model ones.

### 4. Medium: two error stores that do not talk to each other
- `ErrorJournalStore` (DataStore; feeds `GrammarDueQueue` and the Fehler-Journal) and `mistake_ledger`
  (Room; feeds the planner) record different errors. The grammar-pattern FSRS queue
  (`GrammarDueQueue.kt`) is only visible on its own screen; nothing due there reaches the Tagesplan.
- Proposed slice: one due grammar pattern per session as a probe beat, drawn from real cloze of that
  pattern. Not started (touches the session player, which the UI thread is redesigning).

### 5. Medium: overdue cards after a break fall behind every new card
- With the recall floor on (default 0.7, `VocabularySrsRollout.kt:33`), scheduled cards below 70 %
  recall sort after new introductions (`SrsCardPrioritizer.kt:132-150`). After 1-2 weeks away most
  young cards drop below 70 % and are starved while new words keep entering; the backlog grows.
- The ordering came from the 4 Dec SHSVL model decision, so this needs an owner choice: keep, or
  put below-floor cards ahead of new cards when more than N are waiting.

### 6. Medium: C1 grammar coverage of real material is uneven
- Real cloze by pillar: Nominalisierung 971, Nomen-Verb 660, Adjektiv-Nomen 800, Modalpartikeln 893,
  Satzgefüge 450, Konjunktiv 150, **Verb-Adverb 0, Rhetorik 0**.
- Next pipeline run: UD German-GSD / Tatoeba cloze for Konjunktiv II and Verb-Adverb collocations
  (`scripts/build_grammar_cloze_ud.py` already exists); Rhetorik (Konnektoren, Redemittel) from
  Wikipedia argumentative sentences.

### 7. Medium (rule 1): vocab glosses still unlabelled
- 11 Dec gap B is still open: English glosses (and C001-C005 headwords) are machine-written, but no
  vocab UI shows "Bedeutung modellgeschätzt", and `exampleSource` is read by no UI. Small UI slice;
  left for coordination with the redesign thread.

### 8. Medium: speaking has no real sentence-level model speech
- All 162 speaking prompts, 33 scenarios, Teil 1/2 tasks and repair drills are model-drafted (labelled).
  Highest-ROI real option: sentence shadowing cut from the fresh news audio the feeds thread is wiring
  (reuse the Hörbuch shadowing screen). Depends on that thread.

### 9. Low
- `SkillGapPlanner.learnedGapWeight` is a process-global `@Volatile var` set per plan build; harmless
  today, a hidden coupling for tests.
- Earlier engine audit items (5 Dec) that remain: due/new invariant under the floor (now partly
  fixed), weekly rhythm is an EVPM nudge only.

## What this branch changes
1. `MistakeActivityPolicy` (domain-engine): 21-day active window for the planner and archetype-based
   repair for production mistakes. Unit tests.
2. FSRS-4.5 scheduler and personaliser re-base. Unit tests pin the published-defaults behaviour.
3. Real cloze in the daily quiz pool, real-first repair selection. Unit tests.

No UI strings change, so `tools/emulator/rc_walk.py` is untouched.
