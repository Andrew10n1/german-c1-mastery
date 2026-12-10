package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import com.example.data.local.DailyActivityEntity
import com.example.domain.engine.DemonstratedCompetency
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.domain.model.C1SkillDomain
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Preview renders for the editorial Heute / Fortschritt / Welcome slice (7 Dec 2026, UX slice B2/B8).
 * Not a gate: it only writes PNGs (build/screenshots) so the authoring session can look at the screens.
 * Gated behind BEAT_SCREENSHOTS like PremiumPreviewShotTest. Fixtures are test-only and labelled as such.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class HeuteFortschrittPreviewShotTest : BeatShotTestBase() {

    private fun showHeute(minutesToday: Int, streak: Int, resume: Boolean) {
        val state = ExamStageTestState.controlState(
            listOf(ExamStageTestState.leadBeat()),
            minutesToday = minutesToday,
            goalMinutes = 25
        ).copy(streakDays = streak)
        val today = currentLocalEpochDay()
        // Fixture: the last `streak` days practised, one older practised day.
        val activity = (0 until streak).map { DailyActivityEntity(today - it, 2, 0L) } +
            DailyActivityEntity(today - streak - 2, 1, 0L)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachHomeScreen(
                        controlState = state,
                        learningObservations = emptyList(),
                        onStartSession = {},
                        resumeAvailable = resume,
                        dailyActivity = activity
                    )
                }
            }
        }
        settle()
    }

    @Test
    fun heuteOpenGoal() {
        showHeute(minutesToday = 10, streak = 4, resume = true)
        shot("preview_heute_goal_open")
    }

    @Test
    fun heuteGoalReached() {
        showHeute(minutesToday = 25, streak = 5, resume = false)
        shot("preview_heute_goal_reached")
    }

    @Test
    fun heuteFirstDay() {
        showHeute(minutesToday = 0, streak = 0, resume = false)
        shot("preview_heute_first_day")
    }

    private fun showFortschritt() {
        val today = currentLocalEpochDay()
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    FortschrittScreen(
                        proficiencyProfile = ProficiencyProfileSnapshot(
                            demonstratedCompetencies = listOf(
                                DemonstratedCompetency(C1SkillDomain.READING, "Texte erschließen", 91, 9, null),
                                DemonstratedCompetency(C1SkillDomain.LISTENING, "Gesprochenes verstehen", 76, 6, null),
                                DemonstratedCompetency(C1SkillDomain.WRITING, "Argumentieren", 72, 2, null)
                            ),
                            retiredErrorPatterns = emptyList(),
                            remainingWeaknesses = emptyList(),
                            validScoredSkillCount = 3,
                            generatedAt = 0L
                        ),
                        streakDays = 4,
                        dailyActivity = listOf(
                            DailyActivityEntity(today, 3, 0L),
                            DailyActivityEntity(today - 1, 5, 0L),
                            DailyActivityEntity(today - 2, 2, 0L),
                            DailyActivityEntity(today - 3, 4, 0L),
                            DailyActivityEntity(today - 5, 1, 0L)
                        ),
                        minutesToday = 12,
                        dailyGoalMinutes = 20
                    )
                }
            }
        }
        settle()
    }

    @Test
    fun fortschrittHero() {
        showFortschritt()
        shot("preview_fortschritt_hero")
    }

    @Test
    fun fortschrittRhythmAndMastery() {
        showFortschritt()
        compose.onNodeWithTag("fortschritt_rhythm_chart").performScrollTo()
        shot("preview_fortschritt_rhythm")
    }

    @Test
    fun welcomeWithGoalCard() {
        compose.setContent {
            GermanC1Theme { SonareWelcomeScreen(onStart = {}, onGoalChosen = {}) }
        }
        settle()
        shot("preview_welcome_goal_card")
    }
}
