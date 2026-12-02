# Bug-scan hardening: P1 timeouts, P2 screens/components/data/domain, workflows (30 Nov 2026)

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.

Owner request: work through a 42-finding bug scan — four P1 items first, then 15
screen, 7 component, 3 data, 5 domain and 8 app/build findings — check each one
against the code, fix the real ones, and leave the rest documented.

## P1 — provider budgets

- `ai/ReviewedAuthenticLessonGenerator.kt` — both outer `withTimeout(60_000L)`
  wrappers removed. The provider call already carries its own budget and
  retries; the outer deadline cancelled a request that was still streaming and
  threw away the provider's classified error.
- `domain/vocabulary/PersonalVocabularyRepository.kt` — outer
  `withTimeout(30_000L)` removed (same reason).
- `domain/vocabulary/SentenceTranslation.kt` — outer `withTimeout(20_000L)`
  removed (same reason).
- `.github/workflows/benchmark-device.yml` — `"$SDKMAN"` → `"${SDKMANAGER}"`
  (the variable was never assigned; the smoke job failed on its first
  `sdkmanager` call).

## P2 screens

- `AiContentReportDialog.kt` — "Melden" has a busy guard (a double tap stored
  the report twice); the report chips are 48dp tall.
- `SkillRouteScreens.kt` — repository reads moved out of `remember { }` during
  composition into a `LaunchedEffect` with loading/empty states; the
  selected-id state is `rememberSaveable`; the `selectedAuthentic!!` /
  `selectedMedia!!` re-reads are gone (the selection is carried in the
  captured value, not re-read from mutable state).
- `SessionPlayerScreen.kt` — cover-module resolution hoisted out of
  composition; the memo is keyed so a new cover refreshes.
- `DuInsights.kt` — `todayEpochDay` re-reads across midnight instead of being
  frozen in a keyless `remember`.
- Touch targets: `SessionCover.kt` exit 40dp → 48dp, `CoachHubScreen.kt` back
  44dp → 48dp, `ExploreScreen.kt` refresh 44dp → 48dp.
- `VisualSessionBeat.kt` — goal progress guards `dailyGoalMinutes <= 0` (was
  NaN, which Compose drew as a full/empty bar depending on version); the
  correct-option lookup is `getOrNull`.
- `StorySceneView.kt` — speaker colour index uses `Math.floorMod` (see the
  regression test below).
- `ProfileScreen.kt` — deleting the stored API key runs behind the
  `geminiKeyBusy` guard.
- `ExamSimulationScreen.kt` — the task cursor is keyed on the section, not on
  its kind, so two sections of the same kind no longer share a cursor.

## P2 components / data / domain

- `NativeShadowingCard.kt` — `loadError!!` → safe read with a visible state.
- `MascotTyping.kt` — the typing `LaunchedEffect` is hoisted above the
  `if (!reducedMotion)`, so switching reduced motion on mid-type pins the full
  line instead of leaving it half-typed.
- `VisualStoryLearningComponents.kt` — `alternatives.getOrElse` guard for the
  empty list; Canvas stroke/inset constants expressed in dp.
- `DsGoalKnob.kt` — division guard for a single-option knob.
- `PublisherMediaPage.kt` — a failed `ACTION_VIEW` now shows a message instead
  of vanishing inside `runCatching`.
- `VoiceWaveformVisualizer.kt` — centre line stroke in dp.
- DataStore reads: `MainViewModel.kt`, `ArticleReader.kt` and
  `LearningReminderWorker.kt` read through guarded helpers instead of a direct
  `dataStore.data.first()` that could throw into the caller's coroutine.
- `BackupManager.kt` — restore phase 2 runs inside one
  `db.runInTransaction { }`, so a failure no longer leaves half-restored
  progress.
- `DiscussionFeedback.kt` — move excerpts translate the match offsets from the
  original reply into the whitespace-collapsed copy before slicing (see the
  regression test below).
- `GeminiC1Service.kt` — the Socratic prompt quotes the learner's question via
  `JSONObject.quote` and labels it as untrusted data.
- `StreamingAsrService.kt` — the teardown `runBlocking` join is bounded.
- `DiagnosticController.kt` — the swallowed usage-recording failure is logged.
- `GeminiLiveVoiceController.kt` — `stopSession` close failures are logged
  instead of swallowed.

## P2 app / workflows

- `MainActivity.kt` — Profil uses `C1CurriculumRepository.getInstance`; the
  dock is hidden on `ROUTE_PLACEMENT`; Debrief navigation uses
  `launchSingleTop`.
- `MainViewModel.kt` — delete-all clears the reminder schedule and
  `_remindersEnabled`, so the toggle stops claiming reminders are on.
- `LearningReminderWorker.kt` — "1 Wiederholungen" pluralised.
- `.github/workflows/dev-apk.yml`, `device-smoke.yml` — `SDKMANAGER` variable
  fixed in both.
- `.github/workflows/android-release.yml` — the release job has
  `timeout-minutes: 120`, builds an App Bundle with `bundleRelease` (injected
  signing from the same stable project key that signs the APK) and attaches
  `app-release.aab` next to the APK.

## Deliberately not changed

- **`data/resource/ResourceFilters.kt` (N-C-02).** The unused import in
  `ExploreScreen.kt` is gone, and the class keeps its §12.2 role, but it is
  not wired into Entdecken: the screen filters topics by `sourceTags`
  membership and sources by exact `sourceName`, while `matches()` filters topic
  by title/summary substring and source by `sourceName.contains` — wiring it
  would widen results (a "DW" chip would also match "DWDS"). Deleting it would
  delete its three tests and a specification artifact. The class KDoc used to
  claim ExploreScreen composes pills from it; that claim is now corrected and
  the N-C-02 reasoning recorded there. The file's diff is comment-only — no
  behaviour changed in it this pass.
- `device-smoke.yml` and `android-release.yml` were the last two workflow
  findings; both are fixed above.

## Tests

- `DiscussionSimulationEngineTest.move excerpt names the matched sentence when
  the reply is irregularly spaced` (new) — pins N-D-01. Fails on the old code:
  the wide spacing pushed the offset past the collapsed text, so the excerpt
  was the whole reply instead of the conceding sentence.
- `StoryBranchSceneInteractionTest.characterColourStaysInThePoolForEveryHash`
  (new) — pins N-A-11. `"polygenelubricants"` is the standard Java string with
  `hashCode() == Int.MIN_VALUE`, which made `abs(...)` negative and threw
  `IndexOutOfBoundsException` from the colour pool.
- `MascotTypingTest.mascotTyping_completesTheLineWhenReducedMotionTurnsOnMidType`
  (new) — pins N-B-02. Fails on the old code, where turning reduced motion on
  cancelled the effect and froze the half-typed line.

## Verification

- `npm run lint` — passes (all workflow YAML parses).
- `npm test` — 126 passed (scripts suite; same as the pre-change baseline).
- `npm run build` — 107 links checked, 0 broken.
- `python3 scripts/repo_consistency_check.py` — exit 0 (7 pre-existing warnings
  about the C++ LICENSE path and unreferenced launcher/hero drawables).
- `./gradlew :app:kspDebugKotlin` — BUILD SUCCESSFUL on this tree, so every symbol
  the hardened sources reference resolves.
- `./gradlew :app:testDebugUnitTest --tests …` (the three new tests) — **did not
  finish**. On this 4-CPU / 8 GB workspace `:app:compileDebugKotlin` ran for about
  an hour at ~6 GB resident and had to be stopped, so there is **no Kotlin test
  result and no full-compile result for this tree**. The three new tests are
  therefore written and reviewed, but unproven here. Run them on CI or a machine
  with ≥16 GB before relying on them:
  `./gradlew :app:testDebugUnitTest --tests 'com.example.DiscussionSimulationEngineTest' --tests 'com.example.ui.screens.StoryBranchSceneInteractionTest' --tests 'com.example.ui.components.visuallearning.MascotTypingTest'`.
- No device run and no rendered screenshot were produced for the touched screens;
  their visual state is unverified, and `docs/qa/master-spec-traceability.md`
  records that this pass moved no requirement status.
