# Unit-test skip audit — 2026-11-27

Source: :app:testDebugUnitTest XML results from targeted execution of all screenshot-gated test classes. The full-suite run reached its configured five-minute test-task timeout before Gradle finalized all XML results.

## Classification

All 72 remaining skips are environment-dependent screenshot checks. Seventy-one report screenshot workflow only because BEAT_SCREENSHOTS is unset; LauncherIconRenderTest.renderAllLauncherIcons also assumes that screenshot environment. These tests are not counted as passing coverage and should run in the screenshot workflow. The four formerly ignored unit tests were re-enabled and passed in targeted execution: navigation (1), Coach home (1), app icon set (2).

## Skipped tests

| Test class | Skipped test methods | Reason |
|---|---|---|
| com.example.ui.screens.BeatCardScreenshotTest | interactiveClauseSnapNeverRendersSolvedOrderWhenInputMatchesTarget, listeningCardOnlineAndOffline, pilotUnitSessionS4Argument, readingC1xReviseCohesion, readingS0ProfileFourQuestions, readingS6Retention, readingUnitFallbackWithoutPassage, sentenceSurgeryRoleColors, visualLessonDeck | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.BeatPilotStageShotTest | deckAndVocabStages, everyFreshQueueBeatRendersContentOrHonestEmptyState, freshInstallSessionPlayerRendersBeatContent, highlightedWordTapKeepsWordLookupIntact, mediaStagesIntoReading, pilotFinishedFlowReopensAtRecall, pilotHighlightedWordTapOpensCuratedGloss, pilotListeningStepShowsSpeakingInteractionTransferCards, pilotListeningStepShowsUnitDialogue, pilotMediaQuizReportsFirstChoiceOnce, pilotPuzzleNonSolvedOrderStableAndWrongIcon, pilotResumeStartsAtReachedStage, pilotStageAdvanceCheckpoints, readingRetrievalAndRecallCompletion, returningUserSessionPlayerRendersBeatContent | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.DomainHeroShotTest | heroBandRendersWithHeadlineAndBadge | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.DomainHeroWideShotTest | heroBandRendersAtWideWidth | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.ExploreTabsShotTest | tabsAndCompletedTab | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.FocusStageVisualShotTest | phoneRendersStageComponents, sceneBackdropRendersWithMotif | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.HomeAndDockShotTest | dockKeepsCoachSelectedOnRoadmap, homeScoreTilesWithoutEvidenceShowOffen | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.HomeToSessionNavigationTest | firstInstallStartOpensSessionThroughNavHost | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.QuellenKarteShotTest | quellenCardRendersAndOpensASource | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.RealContentNarrowShotTest | homeFreshNarrow, homeReturningNarrow | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.RealContentShotTest | freshStartButtonFiresCallback, freshStartDestinationRendersRealSession, homeFresh, homeReturning | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.RealContentWideShotTest | homeFreshWide, homeReturningWide | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.RedesignShotTest | dailyGoalFractionClamps, dockAndSectionHeader, homeFreshNoQueue, homeGoalReached, homeSessionPathInProgress | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.ScreenCoverageNarrowShotTest | coachNarrow, fortschrittNarrow, profileNarrow, uebenNarrow | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.ScreenCoverageShotTest | coach, fortschritt, profile, ueben | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.ScreenCoverageVoiceExploreTest | entdeckenRealState, sprechenRealState | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.ScreenCoverageWideShotTest | coachWide, fortschrittWide, profileWide, uebenWide | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.SessionPlayerIndexLabelTest | firstBeatShowsFirstStep, lastBeatShowsLastStep, middleBeatShowsMiddleStep | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.SourceGenreVisualShotTest | argumentMap, articlePracticeCardWithGenreAid, causeChain, colloquialChunks, fiveWGrid | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.screens.VocabularyProductionScreenshotTest | delayedRecallStartsWithoutTargetOrOldAnswer, vocabularyDraftRestoresAndCuedRecallHidesTarget, vocabularyIndependentProductionSurface | BEAT_SCREENSHOTS is unset; screenshot workflow only. |
| com.example.ui.theme.LauncherIconRenderTest | renderAllLauncherIcons | Launcher rendering requires screenshot workflow environment. |
