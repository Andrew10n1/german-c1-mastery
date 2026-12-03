package com.example.ui.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.domain.engine.ControllerDirective
import com.example.domain.engine.DirectiveActionType
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.ParetoSummary
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.domain.engine.PillarStatusTag
import com.example.domain.model.BatchValidationReport
import com.example.domain.model.C1Pillar
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContentAuditReport
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.ui.theme.GermanC1Theme
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CoachHomeScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @androidx.compose.ui.test.ExperimentalTestApi
    @org.junit.Before
    fun freezeClock() {
        // AmbientVibeBackdrop (inside every DsScreen) pumps an infinite drift
        // transition; with an auto-advancing clock the composition never goes
        // idle (2 Dec 2026, CI run 46815397225). Freeze and advance by hand.
        compose.mainClock.autoAdvance = false
    }

    @Test
    fun showsGreetingAndOneActionAndNoSpeakingLinkRow() {
        val controlState = controlState()
        val openedRoutes = mutableListOf<String>()

        compose.setContent {
            GermanC1Theme {
                CoachHomeScreen(
                    openSubScreen = { openedRoutes.add(it) },
                    controlState = controlState,
                    learningObservations = emptyList(),
                    onStartSession = {},
                    onOpenProfile = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        // 1 Dec 2026 redesign (owner refs): the cover kicker is the issue's
        // own line, no salutation — the greeting is intentionally gone.
        compose.onNodeWithText("Guten", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Hallo, Name").assertDoesNotExist()
        // 30 Nov 2026: Heute is one cover with one action; the Sprechen link row moved
        // to Studio (the dock navigates), so Heute no longer opens "speak" itself.
        compose.onNodeWithText("Sprechen").assertDoesNotExist()
        compose.onAllNodes(
            // 3 Dec 2026 empty-queue redesign (owner decision): "Jetzt
            // eintauchen · N Min" with a lead beat, "Jetzt entdecken" without.
            androidx.compose.ui.test.hasText("Jetzt eintauchen", substring = true) or
                androidx.compose.ui.test.hasText("Jetzt entdecken")
        ).assertCountEquals(1)
        compose.runOnIdle { assertEquals(emptyList<String>(), openedRoutes) }
    }

    @Test
    fun heuteNoLongerShowsThePillarRadarEvenWhenSnapshotsExist() {
        val snapshots = C1Pillar.entries.mapIndexed { index, pillar ->
            pillarSnapshot(pillar, mastery = 45f + index * 8f)
        }

        compose.setContent {
            GermanC1Theme {
                CoachHomeScreen(
                    openSubScreen = {},
                    controlState = controlState(pillarSnapshots = snapshots),
                    learningObservations = emptyList(),
                    onStartSession = {},
                    onOpenProfile = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        // 30 Nov 2026 (e114f0a7): the radar was removed from Heute.
        compose.onNodeWithText("Deine Säulen").assertDoesNotExist()
        compose.onNodeWithTag("c1RadarChart").assertDoesNotExist()
    }

    @Test
    fun hidesPillarRadarWhenSnapshotsAreUnmeasuredPriors() {
        // Day-1 seeding: all eight pillars exist with prior mastery and zero
        // attempts — the old gate (snapshots.isNotEmpty()) rendered an empty
        // octagon ringed with "—" badges. No evaluated data, no graph.
        val snapshots = C1Pillar.entries.mapIndexed { index, pillar ->
            pillarSnapshot(pillar, mastery = 45f + index * 8f, attemptsCount = 0)
        }

        compose.setContent {
            GermanC1Theme {
                CoachHomeScreen(
                    openSubScreen = {},
                    controlState = controlState(pillarSnapshots = snapshots, calibrated = false),
                    learningObservations = emptyList(),
                    onStartSession = {},
                    onOpenProfile = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        compose.onNodeWithTag("c1RadarChart").assertDoesNotExist()
        compose.onNodeWithText("Deine Säulen").assertDoesNotExist()
    }

    @Test
    fun heuteNoLongerShowsThePillarRadarWhenCalibratedWithoutAttempts() {
        // A completed placement writes measured mastery but leaves
        // attemptsCount at 0 — the radar must still render, with % labels.
        val snapshots = C1Pillar.entries.mapIndexed { index, pillar ->
            pillarSnapshot(pillar, mastery = 45f + index * 8f, attemptsCount = 0)
        }

        compose.setContent {
            GermanC1Theme {
                CoachHomeScreen(
                    openSubScreen = {},
                    controlState = controlState(pillarSnapshots = snapshots, calibrated = true),
                    learningObservations = emptyList(),
                    onStartSession = {},
                    onOpenProfile = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        compose.onNodeWithText("Deine Säulen").assertDoesNotExist()
        compose.onNodeWithTag("c1RadarChart").assertDoesNotExist()
    }

    @Test
    fun hidesPillarRadarWhenNoSnapshots() {
        compose.setContent {
            GermanC1Theme {
                CoachHomeScreen(
                    openSubScreen = {},
                    controlState = controlState(),
                    learningObservations = emptyList(),
                    onStartSession = {},
                    onOpenProfile = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        compose.onNodeWithTag("c1RadarChart").assertDoesNotExist()
        compose.onNodeWithText("Deine Säulen").assertDoesNotExist()
    }

    private fun pillarSnapshot(pillar: C1Pillar, mastery: Float, attemptsCount: Int = 12) = PillarDiagnosticSnapshot(
        pillar = pillar,
        mastery = mastery,
        confidenceSigma = 8f,
        targetDifficultyTier = 2,
        roiScore = 40f,
        roiSharePercent = 16,
        isParetoVital20 = false,
        urgencyScore = 20f,
        statusTag = PillarStatusTag.DEVELOPING,
        attemptsCount = attemptsCount,
        accuracyPercent = 70,
        visualSlidesCompleted = 0,
        unresolvedMistakesCount = 0,
        aiSlidesAddedCount = 0
    )

    private fun controlState(
        pillarSnapshots: List<PillarDiagnosticSnapshot> = emptyList(),
        calibrated: Boolean = false
    ) =
        MasterControlState(
        overallC1Index = 0f,
        cefrLevel = "",
        functionalC1ReadinessPercent = 0,
        examReadinessPercent = 0,
        selectedContextTrack = ContextTrack.GENERAL,
        strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
        cognitiveLoad = CognitiveLoadLevel.UNKNOWN,
        calibrated = calibrated,
        paretoSummary = ParetoSummary(
            vitalPillars = emptyList(),
            vitalGainSharePercent = 0,
            activeMistakesCount = 0,
            resolvedMistakesCount = 0,
            prunedItemsCount = 0,
            minutesSavedByPruning = 0,
            aiAddedContentCount = 0,
            headlineSummary = ""
        ),
        pillarSnapshots = pillarSnapshots,
        stagesRoadmap = emptyList(),
        prioritizedRepoUnits = emptyList(),
        personalizedLibrary = PersonalizedLibraryBundle(
            contentAudit = ContentAuditReport("", "", emptyList(), emptyList(), emptyList()),
            validationReport = BatchValidationReport(
                batchName = "",
                totalExercises = 0,
                scenarioFamiliesCount = 0,
                skillsCovered = emptyMap(),
                contextDistribution = emptyMap(),
                difficultyDistribution = emptyMap(),
                duplicatesDetected = 0,
                qualityChecksCompleted = emptyList(),
                missingAudioAssets = emptyList(),
                integrationStatus = ""
            ),
            scenarioFamilies = emptyList(),
            exercises = emptyList()
        ),
        prioritizedPersonalizedExercises = emptyList(),
        conversations = emptyList(),
        mediations = emptyList(),
        footballScenarios = emptyList(),
        errorStats = emptyList(),
        dominantErrorArchetype = null,
        unresolvedMistakes = emptyList(),
        prunedItems = emptyList(),
        directive = ControllerDirective(
            actionType = DirectiveActionType.LAUNCH_TARGETED_DRILL,
            headline = "Controller title",
            rationale = "Controller reason.",
            badgeText = "",
            roiBadgeText = "",
            targetPillar = C1Pillar.RHETORIK,
            targetModuleId = null,
            estimatedMinutes = 15
        ),
        orderedModules = emptyList(),
        orderedSrsCards = emptyList(),
        dueSrsCount = 0,
        dailyGoalMinutes = 15,
        minutesToday = 0,
        streakDays = 0,
        totalXp = 0,
        aiDiagnosticBriefing = ""
    )
}

