package com.example.ui.screens

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ROUTE_PLAN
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
    val compose = createComposeRule()

    @Test
    fun showsGreetingAndPrimaryActionsAndOpensSpeaking() {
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

        compose.onNodeWithText("Guten", substring = true).assertExists()
        compose.onNodeWithText("Hallo, Name").assertDoesNotExist()
        compose.onNodeWithText("Sprechen").assertExists()
        compose.onNodeWithText("Sprechen").performClick()
        compose.runOnIdle { assertEquals(listOf("speak"), openedRoutes) }
    }

    @Test
    fun showsPillarRadarWhenSnapshotsExist() {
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

        compose.onNodeWithText("Deine Säulen").assertExists()
        compose.onNodeWithTag("c1RadarChart").assertExists()
        // RadarLabelBadge renders "<shortLabel> <mastery>%" per assessed pillar.
        compose.onNodeWithText("Nominalstil", substring = true).assertExists()
        compose.onNodeWithText("Rhetorik", substring = true).assertExists()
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

        compose.onNodeWithTag("c1RadarChart").assertDoesNotExist()
        compose.onNodeWithText("Deine Säulen").assertDoesNotExist()
    }

    private fun pillarSnapshot(pillar: C1Pillar, mastery: Float) = PillarDiagnosticSnapshot(
        pillar = pillar,
        mastery = mastery,
        confidenceSigma = 8f,
        targetDifficultyTier = 2,
        roiScore = 40f,
        roiSharePercent = 16,
        isParetoVital20 = false,
        urgencyScore = 20f,
        statusTag = PillarStatusTag.DEVELOPING,
        attemptsCount = 12,
        accuracyPercent = 70,
        visualSlidesCompleted = 0,
        unresolvedMistakesCount = 0,
        aiSlidesAddedCount = 0
    )

    private fun controlState(pillarSnapshots: List<PillarDiagnosticSnapshot> = emptyList()) =
        MasterControlState(
        overallC1Index = 0f,
        cefrLevel = "",
        functionalC1ReadinessPercent = 0,
        examReadinessPercent = 0,
        selectedContextTrack = ContextTrack.GENERAL,
        strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
        cognitiveLoad = CognitiveLoadLevel.UNKNOWN,
        calibrated = false,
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

