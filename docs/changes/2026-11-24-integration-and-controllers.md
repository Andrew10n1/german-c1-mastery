# Change log, 24 November 2026 (Europe/Berlin): integration gaps, controllers, TTS fallback

## Implemented, build-verified, not device-verified

### Controller split + "UI renders state, not logic" (§34/§35)
- New `domain/engine/SessionController.kt`: owns the session state machine previously held in
  `SessionPlayerScreen` — active beat, completed/skipped ids, pause/hint, idempotent
  `completeBeat()`/`skipBeat()`, ETA. Plain Kotlin, unit-testable without Compose.
- New `domain/engine/FlowController.kt`: pure transition logic (`nextBeatId`,
  `validateTransition`, `isStintDone`, `etaMinutes`).
- New `domain/engine/ActivityController.kt`: interface for session lifecycle side effects.
- `SessionPlayerScreen` now delegates to the controllers and renders state only. `DuInsights`
  and `StoryRoute` already delegated their decisions to `ProficiencyTrendEngine` /
  `StoryAdvancePolicy` respectively; residual stage-state in `VisualSessionBeat` remains.

### Writing revision loop wired into the UI (§17)
- `MainViewModel.evaluateWriting` now routes round 1 through
  `diagnosticController.submitWritingDraft()` (`WritingRevisionLoop.firstRound`) and revisions
  through `submitWritingRevision()` (`revisionRound`), with tracked `WritingRevisionRound`
  state and per-prompt reset. Previously the first round used the blind one-shot evaluator and
  revisions used a synthetic dummy round.

### Grammar modules reachable (§18)
- `C1CurriculumRepository.getModuleForPillar` rotates deterministically across all modules of a
  pillar; `VisualSessionBeat` falls back to `getModulesForPillar` selected by beat-id hash.
  `mod_relativsatz` and `mod_passiv` (both SATZGEFUEGE) are no longer shadowed by
  `mod_satzgefuege`.

### Media honesty + feed-id safety (§11)
- `PodcastRssClient.feedForId` is nullable with a strict `requireFeedForId` variant; unknown or
  empty mission feed ids fail honestly via `Result.failure` instead of an uncaught exception.
  `LiveMediaIntegrityTest` updated to use the strict variant.
- `VisualSessionBeat` "ECHTES HÖRVERSTEHEN" badge only renders when `authenticityVerified &&
  audioUrl.isNotBlank()`; otherwise "HÖRVERSTEHEN (externer Feed)" plus a no-audio note.
- Mediation beats: `beatHasRenderableContent` now accepts `mediationScenario`, and
  `renderVisualSituationBeat` renders the mediation source/recipient/pitfalls/model card.

### TTS model fallback (§16/§36)
- `GeminiApiClient` adds `TTS_MODEL_FALLBACK` (`gemini-3.5-flash-tts`), `ttsFallbackChain()`,
  and `generateSpeechWithModel()`; `generateSpeech()` retries on 503/429 across the chain,
  mirroring the text fallback.

## Verification
- `:app:compileDebugKotlin` — BUILD SUCCESSFUL.
- `:app:testDebugUnitTest` — BUILD SUCCESSFUL: 500 tests, 0 failures, 0 errors, 46 skipped.
- `:app:assembleDebug` — reaches `:app:validateSigningDebug` then fails only because
  `debug.keystore` is absent at repo root (pre-existing signing prerequisite documented in
  README). Provide the debug/production keystore to assemble the APK.
- Compile errors encountered and fixed during the pass: nullable `String?.takeIf`, wrong
  package import for `DailySessionBeat`, declaration order of `sessionStartedAtMs`, nullable
  `activeBeatHint().ifBlank`, and the test's reliance on the previously non-null `feedForId`.

## Not done (remaining scope)
- Production signing keystore; real-device QA (§40); TTS still needs a live key to run.
- Authentic licensed reading/audio content; P0 mediation-T2 module, formal writing templates,
  authentic long-form reading, mock-exam audio; domain rebalance; accessibility/calibration
  on device. See `docs/qa/master-spec-traceability.md` for authoritative status.
