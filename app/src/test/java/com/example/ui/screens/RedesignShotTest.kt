package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.domain.engine.ControllerDirective
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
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
import com.example.ROUTE_EXPLORE
import com.example.topDestinationsFor
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsSectionHeader
import com.example.ui.theme.FloatingDockNavigationBar
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Redesign render proof (26 Nov 2026, Instinct). Phone 390dp-class and a wide size.
 * Screenshots land in build/screenshots via BeatShotTestBase.shot.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class RedesignShotTest : BeatShotTestBase() {

    private fun beat(i: Int, type: DailyBeatType, title: String, pillar: C1Pillar, min: Int) = DailySessionBeat(
        id = "b$i", sectorNumber = i, beatType = type, title = title,
        controllerReason = "", estimatedMinutes = min, targetPillar = pillar
    )

    private val queue6 = listOf(
        beat(1, DailyBeatType.BLIND_LISTENING_SCENE, "Hören: Schichtübergabe im Werk", C1Pillar.RHETORIK, 6),
        beat(2, DailyBeatType.SRS_VOCAB_BURST, "Wortschatz: Umgangssprache im Büro", C1Pillar.RHETORIK, 5),
        beat(3, DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT, "Satzbau: Nebensätze verbinden", C1Pillar.RHETORIK, 8),
        beat(4, DailyBeatType.SPONTANEOUS_SPEAKING, "Sprechen: Kurzes Statusupdate", C1Pillar.RHETORIK, 6),
        beat(5, DailyBeatType.ADAPTIVE_PRODUCTION, "Schreiben: Kurze E-Mail an das Team", C1Pillar.RHETORIK, 7),
        beat(6, DailyBeatType.DELAYED_TRANSFER, "Transfer: Gelerntes im Gespräch", C1Pillar.RHETORIK, 5)
    )

    private fun showHome(state: MasterControlState) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachHomeScreen(controlState = state, learningObservations = emptyList(), onStartSession = {})
                }
            }
        }
        settle()
    }

    @Test fun dockAndSectionHeader() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg), contentAlignment = Alignment.BottomCenter) {
                    Column(Modifier.padding(18.dp).align(Alignment.TopStart)) {
                        DsSectionHeader(title = "Dein Stand")
                        DsCard { Text("Beispielkarte") }
                    }
                    FloatingDockNavigationBar(
                        destinations = topDestinationsFor(LocalVibePalette.current.iconSet),
                        currentRoute = ROUTE_EXPLORE,
                        onSelect = {}
                    )
                }
            }
        }
        settle()
        compose.onNodeWithText("Entdecken").assertIsDisplayed()
        shot("redesign_dock_and_section_header")
    }

    @Test fun homeFreshNoQueue() {
        showHome(controlState(emptyList(), 0, 20, 0))
        // 2 Dec 2026 (redesign, owner refs 1 Dec): the goal ring was
        // deliberately removed from home; the cover CTA is the action.
        compose.onNodeWithTag("start_session_btn").assertIsDisplayed()
        shot("redesign_home_fresh")
    }

    @Test fun homeSessionPathInProgress() {
        // 26 Nov 2026 (Instinct): production sizes the plan to the daily goal
        // (StintSequenceOptimizer.buildOptimalStint), so fixture goal 37 matches the
        // 37-minute queue; 8 done leaves 29 on the ring, preset rounds to 35.
        showHome(controlState(queue6, 8, 37, 4))
        // 2 Dec 2026 (redesign): the journey path (today_path_*) was removed
        // from home by design; the duration segments are the path decision now.
        compose.onNodeWithTag("start_session_btn").assertIsDisplayed()
        // 7 Dec 2026 (UX slice B2): the chooser lives in a bottom sheet now; the cover carries its trigger chip.
        compose.onNodeWithTag("heute_duration_chip").assertExists()
        shot("redesign_home_path_in_progress")
    }

    @Test fun homeGoalReached() {
        showHome(controlState(queue6.take(3), 20, 20, 9))
        // 2 Dec 2026 (owner refs 1 Dec): no goal-celebration stat on the
        // cover — goal progress lives in Fortschritt.
        compose.onNodeWithText("geschafft", substring = true).assertDoesNotExist()
        compose.onNodeWithTag("start_session_btn").assertIsDisplayed()
        // Audit P3 (3 Dec 2026, Instinct, lane I): the reached-goal CTA no longer
        // contradicts the footer's "20 von 20 Min".
        compose.onNodeWithText("Ziel erreicht", substring = true).assertExists()
        shot("redesign_home_goal_reached")
    }

    private fun controlState(queue: List<DailySessionBeat>, minutesToday: Int, goal: Int, streak: Int) = MasterControlState(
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
            headline = "Heute: Abwägen und Argumentieren",
            rationale = "Deine letzten Antworten zeigen Lücken bei Nebensatzverbindungen.",
            badgeText = "",
            roiBadgeText = "",
            targetPillar = C1Pillar.RHETORIK,
            targetModuleId = null,
            estimatedMinutes = 15
        ),
        dailySessionQueue = queue,
        orderedModules = emptyList(),
        orderedSrsCards = emptyList(),
        dueSrsCount = 0,
        dailyGoalMinutes = goal,
        minutesToday = minutesToday,
        streakDays = streak,
        totalXp = 0,
        aiDiagnosticBriefing = ""
    )
}

