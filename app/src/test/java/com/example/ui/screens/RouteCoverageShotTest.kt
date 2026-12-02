package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.example.domain.engine.C1SkillDomain
import com.example.domain.engine.CoachDebrief
import com.example.domain.engine.CoachFeedback
import com.example.domain.engine.CoachPlanItem
import com.example.domain.engine.CoachPlanKind
import com.example.domain.engine.ControllerDirective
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
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Whole-app visual acceptance (1 Dec 2026, Instinct): shot coverage for the four
 * top-level routes that had no screenshot test - Schreiben (ROUTE_WRITING),
 * Sprechen (ROUTE_SPEAK), Lernweg (ROUTE_ROADMAP) and the coach debrief
 * (ROUTE_DEBRIEF). Screenshots land in build/screenshots via BeatShotTestBase.shot.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class RouteCoverageShotTest : BeatShotTestBase() {

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    content()
                }
            }
        }
        settle()
    }

    @Test fun writingRouteRendersPromptList() {
        show {
            WritingRouteScreen(
                evalState = AdaptiveProductionEvalUiState.Idle,
                writingEvalState = WritingEvalUiState.Idle,
                onEvaluate = { _, _, _ -> },
                onReset = {},
                onEvaluateWriting = { _, _, _, _ -> },
                onRetryWriting = null,
                onSaveWritingSubmission = { _, _, _, _, _ -> },
                onResetWritingEval = {},
                onBack = {}
            )
        }
        // Prompts load from the bundled repository on Dispatchers.IO; wait for either
        // the loaded list or the loading state, never a bare sleep.
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("writing_prompt_list").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithTag("writing_loading").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("writing_prompt_list").assertExists()
        shot("route_writing_prompt_list")
    }

    @Test fun roadmapPathRenders() {
        show {
            RoadmapPathScreen(controlState = controlState(), onStartCurrentUnit = {})
        }
        compose.onNodeWithTag("roadmap_tab_screen").assertExists()
        shot("route_roadmap_path")
    }

    @Test fun speakHomeRenders() {
        show {
            SpeakHomeScreen(
                controlState = controlState(),
                naturalnessState = NaturalnessCoachUiState.Idle,
                onCoachNaturalness = { _, _ -> },
                onSaveCorrection = { _, _ -> },
                onResetCoach = {}
            )
        }
        compose.onRoot().assertExists()
        shot("route_speak_home")
    }

    @Test fun coachDebriefRenders() {
        val debrief = CoachDebrief(
            sessionTitleDe = "Session vom Montag",
            sessionId = "session-1732550400000",
            durationMinutes = 18,
            feedback = CoachFeedback(
                strength = "Starke Lesegeschwindigkeit",
                weakness = "Konjunktiv II im Hören",
                pattern = "3 Fehler bei Nominalisierung",
                correction = null,
                retention = "82% nach 7 Tagen",
                action = "Wiederhole Konjunktiv-II-Hördialoge"
            ),
            plan = listOf(
                CoachPlanItem(CoachPlanKind.MORE_SPEAKING, "Mehr Sprechen", "Dialoge zuerst"),
                CoachPlanItem(CoachPlanKind.SHORTER_SESSION, "Kürzere Sessions", "12 Minuten Ziel")
            ),
            assessedSkills = listOf(C1SkillDomain.SPEAKING, C1SkillDomain.GRAMMAR),
            nextSessionSummaryDe = "Fokus Sprechen"
        )
        show {
            CoachDebriefScreen(
                debrief = debrief,
                onAccept = {},
                onAdjust = {},
                onDisagree = {},
                onClose = {}
            )
        }
        compose.onRoot().assertExists()
        shot("route_coach_debrief")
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
            headline = "Heute: Abwägen und Argumentieren",
            rationale = "Deine letzten Antworten zeigen Lücken bei Nebensatzverbindungen.",
            badgeText = "",
            roiBadgeText = "",
            targetPillar = C1Pillar.RHETORIK,
            targetModuleId = null,
            estimatedMinutes = 15
        ),
        dailySessionQueue = emptyList<DailySessionBeat>(),
        orderedModules = emptyList(),
        orderedSrsCards = emptyList(),
        dueSrsCount = 0,
        dailyGoalMinutes = 20,
        minutesToday = 0,
        streakDays = 0,
        totalXp = 0,
        aiDiagnosticBriefing = ""
    )
}
