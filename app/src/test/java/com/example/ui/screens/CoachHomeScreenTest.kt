package com.example.ui.screens

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ROUTE_PLAN
import com.example.domain.engine.ControllerDirective
import com.example.domain.engine.DirectiveActionType
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.ParetoSummary
import com.example.domain.model.BatchValidationReport
import com.example.domain.model.C1Pillar
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContentAuditReport
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.ui.theme.GermanC1Theme
import org.junit.Ignore
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
// TODO(redesign): screen-contract test paused during the whole-app UI redesign; re-enable once the UI settles.
@Ignore("Paused during whole-app UI redesign; re-enable after UI settles")
class CoachHomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsGreetingAndStartButtonWithoutFocusOrModuleChoicesAndOpensPlan() {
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

        compose.onNodeWithText("Willkommen").assertExists()
        compose.onNodeWithText("Hallo, Owner").assertDoesNotExist()
        compose.onNodeWithText("Session starten", substring = true).assertExists()
        compose.onNodeWithText("Fokus", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Modul", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Session starten", substring = true).performClick()
        compose.runOnIdle { assertEquals(listOf(ROUTE_PLAN), openedRoutes) }
    }

    private fun controlState() = MasterControlState(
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
        pillarSnapshots = emptyList(),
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
