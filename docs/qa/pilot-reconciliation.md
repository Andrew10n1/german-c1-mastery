# FUNino Pilot (`s4-argument`): Remediation & 30-Item Reconciliation

- **Branch:** `pilot/funino-remediation` (branched from `origin/redesign/screens` @ `b5feba4`)
- **Scope:** FUNino pilot (`s4-argument`) remediation and JVM/Robolectric verification only. Unit rollout (`#27`) and media-pipeline automation (`#24`) remain **FROZEN**. Physical-device runtime checks and installable signed APK verification remain **PENDING-DEVICE**.

> Skipped (`BEAT_SCREENSHOTS`-gated in non-screenshot runs) and `@Ignore`d tests (`11` pre-existing in `MigrationChainTest`, `VibeIconSetTest`, `MainActivityNavigationTest`, `CoachHomeScreenTest`) are never counted as passed.

---

## 1. Remediations Implemented on This Branch

1. **Clause Snap Puzzle Presentation & Safeguard (`#6`, `#8`)**
   - Shuffled `s4-argument` `clausePuzzle.tiles` in `app/src/main/assets/c1_repo_bundle.json` so tiles no longer start in solved `targetOrder`.
   - Added `stableNonSolvedTileIndices(puzzle)` in `app/src/main/java/com/example/ui/components/ImprintRepoDiagrams.kt` so `InteractiveClauseSnapCard` never displays a solved pool even if upstream content supplies `tiles == targetOrder`.
   - Fixed wrong-answer feedback in `InteractiveClauseSnapCard`: renders `palette.warningRed` and `Icons.Rounded.Cancel` (`puzzle_feedback_icon_wrong`) on mismatch instead of reusing the success `CheckCircle`, while keeping `Icons.Rounded.CheckCircle` (`puzzle_feedback_icon_solved`) for exact matches.
   - **Preserved pilot contract:** `"Weiter zum Wortschatz"` remains enabled before puzzle solve (`BeatPilotStageShotTest.deckAndVocabStages`).

2. **All 7 Named Reusable Lesson Component Roles (`#10`)**
   - Created `app/src/main/java/com/example/ui/components/LessonRoleComponents.kt` and wired cross-screen usage:

   | Named role | Underlying component(s) | Active call sites | Test proof |
   |---|---|---|---|
   | `ConceptVisual` | `ImprintMentalModelCanvas`, `VisualConceptInfographic` | `UnitVisualLearningExperience.kt`, `VisualLessonDeck.kt`, `LessonSummaryVisual` | `ReusableLessonRolesTest` |
   | `SentenceBuilder` | `InteractiveClauseSnapCard` | `VisualSessionBeat.kt` (`pilotStage == 0`) | `ReusableLessonRolesTest`, `BeatCardScreenshotTest` |
   | `SentenceTransformation` | `SentenceSurgeryVisualCard` | `UnitVisualLearningExperience.kt` | `ReusableLessonRolesTest`, `BeatCardScreenshotTest.sentenceSurgeryRoleColors` |
   | `GrammarHighlight` + `GrammarRoleLegend` | `roleHighlightedSentence`, phrase highlight, role legend pills | `ImprintRepoDiagrams.kt` (`SentenceSurgeryVisualCard`), `VisualLessonDeck.kt` (`ExampleStage`) | `ReusableLessonRolesTest`, `BeatCardScreenshotTest.sentenceSurgeryRoleColors` |
   | `InteractiveExercise` | Shared MC question + explanation/feedback renderer | `UnitVisualLearningExperience.kt`, `VisualLessonDeck.kt` (`CheckStage`), `VisualSessionBeat.kt` (reading `questionBlock`, `PilotMediaQuizCard`, `MediaProbeCard`) | `ReusableLessonRolesTest`, `BeatPilotStageShotTest` |
   | `ReadingContext` | Shared passage + `TappableGermanText` + `ReadingHighlights` surface | `VisualSessionBeat.kt` (pilot/long reading beat), `ArticleReader.kt` (`ArticleReaderOverlay`) | `ReusableLessonRolesTest`, `BeatPilotStageShotTest.pilotHighlightedWordTapOpensCuratedGloss` |
   | `LessonSummaryVisual` | `ConceptVisual` summary diagram + recall bullet card | `UnitVisualLearningExperience.kt`, `VisualSessionBeat.kt` (`pilotStage == 5` recall) | `ReusableLessonRolesTest`, `BeatPilotStageShotTest.readingRetrievalAndRecallCompletion` |

3. **Reading Annotation Precision (`#11`)**
   - Upgraded `BeatPilotStageShotTest.pilotHighlightedWordTapOpensCuratedGloss` to use `SemanticsActions.GetTextLayoutResult` and tap exact glyph-center coordinates of `spans.take(2)` plus negative control `"Die"` at offset `0`.
   - Verifies both exact `onWordTapped(word, sentence, title, null)` forwarding and exclusive curated gloss card expansion (`pilot_gloss_explanation_$expectedIndex`) while leaving glosses closed on unmarked words.

4. **File-Backed Persistence & Integrated Weakness-Driven Review (`#18`, `#20`, `#22`, `#23`)**
   - Added `PilotSessionRetentionTest.file-backed Room persistence survives database close and cold reopen for s4-argument` using `Room.databaseBuilder` over a disk SQLite file, closing and cold-reopening `AppDatabase` + `DiagnosticController` to verify stage checkpoints, `MEDIA_COMPREHENSION` observations, and saved `s4-argument` vocabulary persist.
   - Added `PilotSessionRetentionTest.integrated s4-argument media mistakes and saved FUNino vocabulary surface in remediation and due queue` proving listening/video wrong-first-choice outcomes surface `C1SkillDomain.LISTENING` via `AdaptiveRemediationPlanner` and a due/lapsed saved FUNino word outranks unseen vocabulary in `DiagnosticController`.

5. **Dead Code Cleanup & Conditional Native Build Guard (`#29`)**
   - Removed unused duplicate files `app/src/main/java/com/example/ui/components/VisualGrammarDiagrams.kt` and `app/src/main/java/com/example/ui/components/ImprintVisualComponents.kt`.
   - Updated component inventory in `docs/visuals/themes-and-visuals.md`.
   - Guarded `externalNativeBuild` in `app/build.gradle.kts` with `if (file("src/main/cpp/whisper.cpp/CMakeLists.txt").exists())` so local/container Gradle runs without NDK/whisper clone while CI workflows cloning `whisper.cpp` still compile native code.

---

## 2. Verification Evidence on `pilot/funino-remediation`

All checks below ran after the final Kotlin and asset edits on `pilot/funino-remediation`:

| Check | Command | Observed result |
|---|---|---|
| Screenshot & visual proof suite | `BEAT_SCREENSHOTS=1 gradle :app:testDebugUnitTest --tests "com.example.ui.screens.BeatPilotStageShotTest" --tests "com.example.ui.screens.BeatCardScreenshotTest" --tests "com.example.ui.theme.LauncherIconRenderTest"` | **19 passed, 0 failed, 0 skipped** (`BeatCardScreenshotTest` 9/9, `BeatPilotStageShotTest` 9/9, `LauncherIconRenderTest` 1/1) |
| Full JVM + Robolectric unit suite | `gradle :app:testDebugUnitTest` | **362 total: 332 passed, 0 failed, 30 skipped** (`19` `BEAT_SCREENSHOTS`-gated that passed above + `11` pre-existing `@Ignore`: `MigrationChainTest` 7, `VibeIconSetTest` 2, `MainActivityNavigationTest` 1, `CoachHomeScreenTest` 1) |
| Android Lint | `gradle :app:lintDebug` | **0 errors, 112 warnings** (`app/build/reports/lint-results-debug.xml`) |
| Frame visual inspection | Rendered in `app/build/screenshots/` | Inspected `pilot_03_puzzle.png`, `pilot_03_puzzle_solved.png`, `pilot_05_quiz_wrong.png`, `pilot_07_reading_gloss.png`: shuffled initial tiles, distinct feedback icons/colors, and inline gloss expansion verified without clipping |

---

## 3. Reconciled 30-Item Pilot Checklist Status

| # | Item | Status | Evidence / Remaining blocker |
|---|---|---|---|
| 1–2 | Foundation: content audit, pilot topic | VERIFIED-JVM | Baseline unchanged |
| 3 | Visual lessons | VERIFIED-JVM | `VisualLessonDeck` + deck screenshots green (`BeatCardScreenshotTest`, `BeatPilotStageShotTest`) |
| 4 | Session engine | PENDING-DEVICE | Continuous JVM pilot engine passes; physical-device session run pending under `#26` |
| 5 | Navigation | PENDING-DEVICE | Stage progression (`0 -> 6`) passes on JVM (`BeatPilotStageShotTest`); physical-device run pending under `#26` |
| 6 | Diagrams | VERIFIED-JVM | Shuffled `s4-argument` tiles + `stableNonSolvedTileIndices` safeguard + wrong-answer `Cancel` icon verified (`pilot_03_puzzle.png`, `pilot_03_puzzle_solved.png`) |
| 7 | Teaching layouts | VERIFIED-JVM | All pilot & deck frames green on Robolectric native graphics |
| 8 | Transformations | VERIFIED-JVM | Wrong/solved puzzle states, `SentenceTransformation` surgery role colors, and `SentenceBuilder` interaction all green on JVM; device touch check under `#26` |
| 9 | Grammar colours/legend | VERIFIED-JVM | `GrammarHighlight` + `GrammarRoleLegend` green (`surgery_00_role_colors.png`) |
| 10 | Reusable components | VERIFIED-JVM | All 7 named roles implemented in `LessonRoleComponents.kt`, cross-screen wired, and green in `ReusableLessonRolesTest` |
| 11 | Reading annotations | VERIFIED-JVM | Exact glyph-center tap test (`pilotHighlightedWordTapOpensCuratedGloss`), `ReadingContext` cross-screen reuse, `pilot_07_reading_gloss.png` green |
| 12 | Recall/summary | VERIFIED-JVM | Free-recall gate before `LessonSummaryVisual` reveal verified in `readingRetrievalAndRecallCompletion` & `pilot_08_recall.png` |
| 13 | UI polish | PENDING-DEVICE | Frame audit green on JVM; physical phone inspection & TalkBack pending under `#26` |
| 14–17 | Connected resources | VERIFIED-CONTENT / PENDING-DEVICE | Content baseline unchanged; real-device external playback pending under `#26` |
| 18 | Vocabulary | PENDING-DEVICE | Saved-word + FUNino SRS tests green (`PilotSessionRetentionTest`); device lookup/review session pending under `#26` |
| 19 | Content alignment | VERIFIED-CONTENT | Baseline audit unchanged |
| 20 | Media quizzes | PENDING-DEVICE | First-choice-once & wrong-answer feedback green (`pilotMediaQuizReportsFirstChoiceOnce`, `pilot_05_quiz_wrong.png`); device check pending under `#26` |
| 21 | Continuous session | PENDING-DEVICE | Full `s4-argument` walk passes on JVM (`pilotUnitSessionS4Argument`); real-device uninterrupted session pending under `#26` |
| 22 | Persistence | VERIFIED-JVM / PENDING-DEVICE | File-backed SQLite cold-reopen passes in `PilotSessionRetentionTest`; OS force-stop on physical phone pending under `#26` |
| 23 | Weakness-driven review | VERIFIED-JVM | Integrated media-mistake -> `AdaptiveRemediationPlanner` + due FUNino SRS queue test green in `PilotSessionRetentionTest` |
| 24 | Media pipeline | FROZEN | Frozen by scope agreement |
| 25 | Quality checks | VERIFIED-JVM | `332 + 19 = 351` distinct JVM checks green, `0` failed, `11` pre-existing `@Ignore`; `lintDebug` `0` errors |
| 26 | Android pilot | PENDING-DEVICE | No physical device run performed in this environment |
| 27 | Rollout to 36 units | FROZEN | Frozen until pilot acceptance |
| 28 | Regression | VERIFIED-JVM (PILOT SCOPE) | Full unit + screenshot suites green (`351` executed, `0` failed); `11` `@Ignore` tests remain skipped (`MigrationChainTest` schemas + paused redesign specs) |
| 29 | Cleanup | VERIFIED-JVM | Unused `VisualGrammarDiagrams.kt` & `ImprintVisualComponents.kt` removed, puzzle bugs fixed, docs synced |
| 30 | APK release | PENDING-DEVICE | Release APK signing/install on physical phone pending under `#26`/`#30` |
