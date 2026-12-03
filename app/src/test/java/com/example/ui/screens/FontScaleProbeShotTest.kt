package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.domain.engine.toProficiencyProfile
import com.example.domain.model.ContextTrack
import com.example.ui.ExploreUiState
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Font-scale probe (3 Dec 2026, audit lane O, findings only): renders the main screens at 320 dp
 * with the system font scale forced to 1.6 and 2.0, to prove or disprove clipped/overflowing text.
 * Probe only. Not part of any gate. Screenshots go to build/screenshots/fontscale_*.
 */
abstract class FontScaleProbeBase(private val scale: Float, private val tag: String) : RealContentBase() {

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, scale)) {
                GermanC1Theme {
                    Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) { content() }
                }
            }
        }
        settle()
    }

    @Test fun heute() = runTestBlock {
        val state = realState(returning = true)
        show { CoachHomeScreen(controlState = state, learningObservations = emptyList(), onStartSession = {}) }
        shot("fontscale_heute_$tag")
    }

    @Test fun fortschritt() = runTestBlock {
        val state = realState(returning = true)
        show { FortschrittScreen(proficiencyProfile = state.toProficiencyProfile(), streakDays = state.streakDays) }
        shot("fontscale_fortschritt_$tag")
    }

    @Test fun profil() = runTestBlock {
        show {
            ProfileScreen(
                dailyGoalMinutes = 30, selectedTrack = ContextTrack.GENERAL, isAutoRotateTrack = true,
                selectedInterests = emptySet(), learnerProfile = "", learnerDataDeletionError = null,
                pendingOfflineAssessmentCount = 0, offlineAssessmentQueueError = null,
                onSelectGoal = {}, onSelectTrack = {}, onOpenLibraryArea = {}, onToggleInterest = {},
                onSaveLearnerProfile = {}, onRetryOfflineAssessments = {}, onDeleteAllLearnerData = {}
            )
        }
        shot("fontscale_profil_$tag")
    }

    @Test fun ueben() = runTestBlock {
        show {
            UebenHubScreen(
                onGrammar = {}, onStartDrill = {}, onBack = {},
                onQuizAnswer = { _, _ -> }, onCheckpointAnswer = { _, _, _ -> }
            )
        }
        shot("fontscale_ueben_$tag")
    }

    @Test fun coach() = runTestBlock {
        show { CoachHubScreen() }
        shot("fontscale_coach_$tag")
    }

    @Test fun sprechen() = runTestBlock {
        val state = realState(returning = true)
        show {
            SpeakHomeScreen(
                controlState = state, naturalnessState = NaturalnessCoachUiState.Idle,
                onCoachNaturalness = { _, _ -> }, onSaveCorrection = { _, _ -> }, onResetCoach = {}
            )
        }
        shot("fontscale_sprechen_$tag")
    }

    @Test fun sprechenMehr() = runTestBlock {
        val state = realState(returning = true)
        show {
            SpeakHomeScreen(
                controlState = state, naturalnessState = NaturalnessCoachUiState.Idle,
                onCoachNaturalness = { _, _ -> }, onSaveCorrection = { _, _ -> }, onResetCoach = {}
            )
        }
        compose.onNodeWithTag("speak_more_btn").performClick()
        settle()
        shot("fontscale_sprechenmehr_$tag")
    }

    @Test fun entdecken() = runTestBlock {
        val state = ExploreUiState(
            report = ResourceDiscoveryReport(
                resources = listOf(
                    GermanLearningResource(
                        id = "a1", title = "Wie Forschung den Körper versteht: Schlaf, Bewegung und Vorsorge im Vergleich",
                        sourceName = "Testquelle", url = "https://example.org/a1", format = GermanResourceFormat.ARTICLE,
                        summaryDe = "Die Folge beschreibt den Übergang vom Kleinfeld zum Großfeld und zeigt, warum sich Trainingsinhalte ändern müssen.",
                        publishedAt = null, relatedSkills = emptySet(), accessNoteDe = ""
                    )
                ),
                feedFailures = emptyList()
            )
        )
        show { ExploreScreen(state = state, interestTopics = emptySet(), onRefresh = {}, onToggleSave = {}, isSaved = { false }) }
        shot("fontscale_entdecken_$tag")
    }

    @Test fun debrief() = runTestBlock {
        val debrief = laneADebriefFixture()
        show {
            CoachDebriefScreen(
                debrief = debrief, onAccept = {}, onAdjust = {}, onDisagree = {}, onClose = {}, stepsDone = 4
            )
        }
        shot("fontscale_debrief_$tag")
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h1700dp-xxhdpi")
class FontScale16ProbeShotTest : FontScaleProbeBase(1.6f, "320_x1.6")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h1700dp-xxhdpi")
class FontScale20ProbeShotTest : FontScaleProbeBase(2.0f, "320_x2.0")
