# Feature review and accepted work order — 24 November 2026

Owner review of 24 reference-product features against the current app. This is the baseline for
what is done, what is partial, and what is deliberately parked. It complements MASTER-SPEC §47.

## Status inventory (owner's assessment)

| # | Feature | Status |
|---|---------|--------|
| 1 | Imprint visual teaching cards | PARTIAL — card/diagram components exist; article-specific visuals that teach the concept are not established. More artwork alone does not settle this. |
| 2 | ELSA diagnostic | IMPLEMENTED — progressive assessment inside sessions, no forced entry wizard. |
| 3 | Fluently correction after speaking | IMPLEMENTED — after-turn feedback and reformulation loop. |
| 4 | Langster tap-any-word | IMPLEMENTED — meaning sheet with explicit save. |
| 5 | Easy German / Seedlang record vs native | PARTIAL — shadowing compares against Gemini TTS, not the native podcast audio. |
| 6 | Lingvist frequency-based vocab | IMPLEMENTED — frequency ranking + SRS. |
| 7 | Deepstash collections | MISSING — saved vocabulary is still one flat list. |
| 8 | Lingvist minimal stats + graduation | PARTIAL — evidence-based skill stats exist; no lightweight module-graduation view. |
| 9 | Mural one-tap speaking | IMPLEMENTED from Heute. |
| 10 | Busuu community corrections | PARKED — needs other users. Keep parked. |
| 11 | ELSA articulation coaching | IMPLEMENTED — tongue/lip tips for German sounds. |
| 12 | Mural word revisit | PARTIAL — saved words enter SRS, but are not deliberately reused by the speaking partner. |
| 13 | Headway short themed paths | MISSING — no completable 5-day mini-paths. |
| 14 | Busuu finish-date projection | MISSING — no adjustable estimate of when a module will be finished. |
| 15 | Busuu module milestone checks | MISSING — full mock exam exists; short module checks do not. |
| 16 | Seedlang tappable transcripts | IMPLEMENTED — synced words and seeking. |
| 17 | Fluently scenario picker | IMPLEMENTED. |
| 18 | Highlight-to-flashcard | IMPLEMENTED — save a phrase with its sentence. |
| 19 | Lingvist controller transparency | PARTIAL — explains adaptations afterward, not clearly why it placed the learner here. |
| 20 | Home-screen widget | IMPLEMENTED, even though originally parked. |

## Accepted work order (owner's recommendation)

1. **Finish the teaching visuals.** A diagram must help the learner understand the actual source,
   not just make the screen prettier.
2. **Use native podcast segments for listen → record → compare.**
3. **Make speaking conversations naturally reuse saved / failed words.**
4. **Explain the controller's choices:** "You're practising this because…", backed by real evidence.
5. **Add short workplace-themed paths**, e.g. disagreeing in a meeting, explaining a fault.

Later, in this order: finish-date estimates, collections, short module checks.

## Implementation status (24 Nov 2026, Instinct)

Priorities 1–5 were implemented in the owner's order:

1. **Teaching visuals** — `SourceInsightExtractor` + `SourceInsightVisual` replace blank-prompt genre
   cards with labelled nodes grounded in the real source title, source role and objective (and a
   verbatim first body sentence when available). Provenance is explicit; no fabricated thesis.
2. **Native shadowing** — `NativeShadowingCard` plays a real RSS episode cue, records, and scores
   honest text coverage (`ShadowingCoverageScorer`). No acoustic/waveform similarity is claimed.
   Existing Gemini-TTS deck remains as a labelled fallback.
3. **Word reuse** — `SpeakingWordReuse.buildHint` injects a bounded list of the learner's saved
   words and failed `correctForm` values into the live conversation system instruction, as
   untrusted data, via the existing `scenarioContextHint` seam.
4. **Controller transparency** — inline "Warum diese Empfehlung?" on Heute (decision feed) and
   "Warum dieser Schritt?" in-session (`controllerReason`). Hardcoded-English rationale branches
   are deliberately not surfaced.
5. **Themed paths** — `ThemedMiniPathCatalog` (two 5-day workplace paths) and `MiniPathCard`, with
   completion derived from existing repo four-step progress and story-arc progress.

Verification: `:app:testDebugUnitTest` — **532 tests, 0 failures, 0 errors, 46 skipped**.
Added `SourceInsightExtractorTest`, `FeatureReviewLogicTest`.

Later items — all implemented (25 Nov 2026, Instinct):

1. **Finish-date estimate** — `FinishDateEstimator` predicts completion of the current units from
   dated active-day evidence, with an explicit `InsufficientData` state and a basis line stating it
   is a tempo estimate, "keine Aussage über dein Sprachniveau oder eine Prüfung". Rendered as a card
   in Coach → Lernplan. No C1 promise, no invented percentage.
2. **Collections** — `SavedVocabularyGrouping` groups the saved-word list by source, register or
   practice status via `SegmentedPillMenu`; no persistence change, no fake mastery stage, and all
   existing save/rate/remove behavior and strings preserved.
3. **Short module checks** — `ModuleCheckEngine` assembles tasks from a module's own slide checkpoint
   and pillar quiz probes; `ModuleCheckCard` records first-choice answers through the existing quiz/
   checkpoint callbacks and shows neutral feedback. No Goethe/exam wording, no fake score, no repo-unit
   step credit. Hosted inline in Üben.

Verification: `:app:testDebugUnitTest` — **537 tests, 0 failures, 0 errors, 46 skipped**
(added `LaterItemsLogicTest`; also fixed a pre-existing UTC-vs-local epoch-day test flake that
surfaced on the 25 Nov date rollover).

Item 10 (Busuu community corrections) remains parked — it needs other users.

## Guardrails the owner stated explicitly

- Finish-date estimates must **predict completion**, not promise C1 mastery by a date.
- Module checks must test **real ability**, not introduce more exam prep.
- Busuu community corrections stay **parked** — they need other users.

## Traceability mapping

| Work order item | MASTER-SPEC / traceability |
|-----------------|----------------------------|
| 1 Teaching visuals | §21 Visual learning system, §13 Reading engine, §47.11 shared components |
| 2 Native shadowing | §15 Listening engine, §16 Speaking engine |
| 3 Word reuse in speaking | §14 Vocabulary engine, §16 Speaking engine |
| 4 Controller transparency | §4 Core learning engine, §23 Adaptive learner model, §47.7 Coach |
| 5 Short themed paths | §19 Discussion engine, §20 Situational simulation, §47.5 Entdecken |
| Later: estimates / collections / checks | §24 Progress system, §47.10 Profil library, §7.15–7.20 debrief |
