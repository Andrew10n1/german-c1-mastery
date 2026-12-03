package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the Exam Stage home (30 Nov 2026). Gated behind
 * BEAT_SCREENSHOTS like the other shot suites; PNGs land in
 * app/build/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExamStageShotTest : BeatShotTestBase() {

    private fun home(queue: List<com.example.domain.engine.DailySessionBeat>, minutesToday: Int = 0) {
        compose.setContent {
            GermanC1Theme {
                val palette = LocalVibePalette.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.canvasBg)
                ) {
                    CoachHomeScreen(
                        openSubScreen = {},
                        controlState = ExamStageTestState.controlState(queue, minutesToday = minutesToday),
                        learningObservations = emptyList(),
                        onStartSession = {},
                        onOpenProfile = {}
                    )
                }
            }
        }
    }

    @Test
    fun phoneStage() {
        home(listOf(ExamStageTestState.leadBeat()))
        compose.onNodeWithText("Mietpreise in Berlin").assertExists()
        // 3 Dec 2026 (Instinct, lane I): the Tageslicht Heute cover quotes the day's key
        // phrase itself in the glass card; the "Schlüsselphrase" caption belonged to the
        // retired exam-stage hero. Assert the phrase, not the retired label.
        compose.onNodeWithText("die Kaltmiete").assertExists()
        compose.onNodeWithTag("start_session_btn").assertExists()
        shot("exam_stage_phone_home")
    }

    @Test
    fun phoneStageMidwayThroughTheDay() {
        home(listOf(ExamStageTestState.leadBeat()), minutesToday = 12)
        // 2 Dec 2026 (owner refs 1 Dec): no stat line on the cover; goal
        // progress lives in Fortschritt.
        compose.onNodeWithText("Minuten heute", substring = true).assertDoesNotExist()
        compose.onNodeWithTag("start_session_btn").assertExists()
        shot("exam_stage_phone_progress")
    }

    @Test
    fun phoneStageEmpty() {
        home(emptyList())
        // 3 Dec 2026 empty-queue redesign (owner decision): the action is
        // now "Jetzt entdecken" on the new empty hero.
        compose.onNodeWithText("Jetzt entdecken").assertExists()
        shot("exam_stage_phone_empty")
    }

    @Test
    fun tabletStage() {
        RuntimeEnvironment.setQualifiers("+w840dp-h1100dp")
        home(listOf(ExamStageTestState.leadBeat()))
        compose.onNodeWithText("Mietpreise in Berlin").assertExists()
        shot("exam_stage_tablet_home")
    }
}
