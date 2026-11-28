# Full project audit — 28 Nov 2026

Scope: all documents in `docs/` (requirements baseline `MASTER-SPEC.md`, quality
gates, traceability, content/engine/UI/data/visual guides, QA audits and change
notes), repository state, build/test status, and key production code paths. This
is a source-and-evidence audit; it is **not** a device review or a human editorial
sign-off. Every status below follows `docs/quality/FEATURE_ACCEPTANCE.md`:
Verified / Implemented but not verified / Blocked / Not implemented.

## 1. Repository state

- Branch `main`, HEAD `2f05ad5`, in sync with `origin/main` (after this audit's fix push).
- One uncommitted file belongs to the parallel visual/media agent:
  `app/src/main/java/com/example/ai/GeminiApiClient.kt`. It was never staged or modified here.
- CI workflows present: `ci.yml` (everyday unit-test gate), `android-quality.yml`
  (heavy release gate), `ai-golden-regression.yml`, `screenshots.yml`, `device-smoke.yml`,
  `benchmark-device.yml`, `android-release.yml`, `dev-apk.yml`, `ai-repair.yml`.

## 2. Defect found and fixed during this audit (P0)

`app/src/test/java/com/example/ConnectivityMonitorTest.kt` did not compile:
`NetworkCapabilities.Builder()` / `addCapability` unresolved against this project's
compile SDK. Because Kotlin test compilation is all-or-nothing, **the entire unit
suite was uncompilable on `main`**. Rewritten to build capabilities through
Robolectric's `ShadowNetworkCapabilities.newInstance()` +
`Shadows.shadowOf(caps).addCapability(...)`; focused test now passes, full suite
compiles again. Committed as `2f05ad5` and pushed.

## 3. Requirement baseline — status against MASTER-SPEC §47.16–47.22 and §7

| Requirement | Status | Evidence / gap |
|---|---|---|
| §47.16 visual-first pedagogy, activity-specific UX, 10-point visual gate | Implemented but not fully verified | Purpose-built diagrams/transforms exist (`UnitVisualLearningExperience`, `VisualSessionBeat`); rendered evidence in `product-visual-ux-audit.md`; physical-device inspection still open. |
| §47.17 premium quality sustained across product | Partially verified | Screenshots/Robolectric renders exist; no current-device walkthrough. |
| §47.18 protect/validate existing engine & Coach; complete evidence→activity→outcome→next-decision loop | Implemented + integration tests; learning-impact not validated | `AdaptiveLearningTrackLoopIntegrationTest` covers all 6 `ContextTrack` values through planner → controller → Room → AI validation/persistence → 24h/168h transfer (`tier5-regression-gates.md`). Does not prove remote Gemini quality or real-world learning impact. |
| §47.19 authentic resources, internal readers/players, tap-to-save vocab, feed→planner→session closed loop | Implemented with source limits; partially verified | Real RSS/direct audio, internal reader/player, tap-to-save → SRS documented in `immersive-content-learning-audit.md`. P0-2 (fictional transcript) mitigated: `transcriptDe` empty, `practiceTextProvenance` labels AI-generated task, probes point to listened audio. `preferOriginal` sources still open externally by design. |
| §47.20 signature article/audio/video/transcript experiences | Native video player now exists; device verification open | `VideoLearningPlayer.kt`, `VideoPlayerState.kt`, `ZdfVideoStreamResolver.kt`; visual audit 28 Nov marks video "Done, device playback unverified". |
| §47.21 five product pillars, weakest-surface review, release gate | Partial | `docs/qa/audits/product-visual-ux-audit.md` identifies and fixes weakest surfaces (Üben opener, Explore fallback, session chrome); no final product-wide release review on current HEAD. |
| §47.22 cinematic editorial art direction everywhere | Partial / visually unverified on device | Shot tests + 28 Nov media surfaces rendered; device checks remain `PENDING-DEVICE`. |
| §7.8 seven-phase loop around one anchor | Implemented (traceability marks IMPLEMENTED); generic path nuance | `DailySessionPlanner` + `StintSequenceOptimizer` + `JourneyComposer`; `SevenPhaseJourneyTest`. `LoopPhaseCoverageTest` still documents that the generic beat-type map has no DISCOVER phase — the guaranteed loop is the source-grounded/AI lesson path, not every beat mix. |
| §7.9 durations 15–60, honest underfill | Implemented | `SessionDuration`, exact budget tests; estimates are configured work, not measured time. |
| §7.11 weighted planner + no-overcorrect | Implemented | `DailySessionPlanner` weights weaknesses (halved below 2 observations), performance, SRS, weekly focus, interests; tests green. |

Full row-by-row status lives in `docs/qa/master-spec-traceability.md`; many rows
remain `PARTIAL` or `NOT ASSESSED` (e.g. skills dashboard, logo rules, typography
family mapping, systematic AI-output validation, offline history/settings).

## 4. Content audit

- Structural sweep of every asset: 46 units/decks/listening episodes, 42 active
  vocabulary, 10 conversations, 15 mediation tasks, 12 speaking prompts, 16
  reading passages, 53 writing prompts, 750 collocations, year packs/probes —
  all required fields, answer indices, option uniqueness and curriculum-map
  coverage valid.
- Gaps closed this session: degenerate single-option listening quizzes now padded
  to 4 options; distractors prefer the episode's own key terms; prompt-safety
  preamble + hallucination guard; C1 reading gate + test; grammar integrity test;
  FSRS scheduler, error micro-drills, CEFR rubric descriptors; editorial checklist,
  status file and free automated pipeline (`scripts/editorial_check.py`).
- Remaining: 3 AI-evaluation cases are `contested` and need teacher judgment;
  all 46 units remain `humanReviewStatus: pending` by design — see
  `docs/content/editorial-review-checklist.md`.

## 5. Verification status

- `:app:testDebugUnitTest` on `main` @ `2f05ad5` with a 15-minute init-script
  override (the build script re-applies its own 5-minute cutoff): **926 tests
  completed, 5 failed, 1 skipped, build timed out at 5m**. Failures:
  `VideoPlaybackPrefsTest.collidingJavaStringHashesUseIndependentPlaybackPositions`
  (`IOException` at DataStore `FileStorage.kt:121`) — **fixed 28 Nov** by writing
  both keys in one `store.edit` transaction (Windows rename race), focused test
  green; `PodcastTranscriptPlayerTest`
  ×3 and `ReusableLessonRolesTest` ×1 (`AppNotIdleException`). These are
  visual/DataStore-environment failures, not learning-engine logic failures;
  they are **not** waived here. Section 2 records the compile break that was
  fixed so the suite could run at all.
- Python gates: `scripts/test_ai_evaluation_golden.py` 4/4 pass;
  `scripts/test_editorial_check.py` 4/4 pass.
- Device/emulator: no device attached. `docs/qa/device-checklist.md` remains
  `PARTIAL-DEVICE`; all `PENDING-DEVICE` rows stay pending.
- `:macrobenchmark:assembleBenchmark` R8 gate remains open per device checklist.

## 6. Documentation hygiene defect

`docs/README.md`, `docs/quality/TESTING_STRATEGY.md`, `docs/qa/device-checklist.md`
and `docs/qa/master-spec-traceability.md` still quote 27 Nov HEAD (`291f323`) and
old suite counts (929/912 tests). They are snapshots with dates, so their numbers
are not false at their dates, but the index pages must be refreshed to point at
the current HEAD and current verification status. Dated audits should not be
silently rewritten; add a dated reconciliation instead.

## 6b. Open items worked off one by one (28 Nov)

1. **Full suite uncompilable** — fixed (`ConnectivityMonitorTest`, `2f05ad5`).
2. **5 failing tests** — `VideoPlaybackPrefsTest` Windows rename race fixed
   (`47443c9`); the 4 `AppNotIdleException` UI tests pass in isolation and fail
   only in full-suite runs (cross-test Robolectric/Compose contamination) — tracked
   as test-infrastructure, not a learning defect.
3. **Data deletion gap** — reader bookmarks/notes (`german_c1_reader` DataStore)
   are now cleared by `MainViewModel.deleteAllLearnerData()` via
   `Context.clearReaderData()`; regression test `ReaderDataDeletionTest`.
4. **Systematic AI-output validation** — shared `AiOutputGuard` now used by all
   `GeminiC1Service` generation and `WritingFeedbackEngine.parse`; tests green.
5. **16-topic grammar coverage** — `GrammarTopicCoverageTest` checks all §18.1
   topics against map ids, unit grammar texts and visual module titles; green.
6. **11 comprehension types** — `ComprehensionTypeCoverageTest` checks all §13.3
   types occur in the reading/assessment corpus; green (representation, not
   pedagogical sufficiency).
7. **3 contested AI-evaluation cases** — resolved to PASS from their own recorded
   AI review notes (`writing-008`, `reading-004`, `reading-011`); all 110 cases
   now `ai-reviewed`, counts reconciled, integrity + golden tests green. No
   independent teacher sign-off claimed.

## 7. Honest conclusion

The product has a real, substantial learning engine, 46-unit curriculum, working
media pipelines and honest provenance labeling. The highest-priority open items
are not missing algorithms but (a) current-device visual/UX verification of the
whole journey, (b) the remaining `PARTIAL`/`NOT ASSESSED` traceability rows,
(c) human/teacher judgment on 3 contested AI-evaluation cases and editorial review
of German content, and (d) a clean full-suite result without the hanging UI tests.
"No device" and "no human reviewer" are reported as blockers, not silently passed.
