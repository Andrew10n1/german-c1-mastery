package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.curriculum.ExamMock
import com.example.data.curriculum.ExamQuestion
import com.example.data.curriculum.ExamSpeakingTask
import com.example.data.curriculum.ExamTask
import com.example.data.curriculum.ExamTaskFormat
import com.example.data.curriculum.ExamTaskSkill
import com.example.data.curriculum.ExamWritingTask
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the Modelltest screen (4 Dec 2026, Instinct). The fixture is hand-written
 * placeholder data for the render only, not exam content: the machine-written mock assets stay
 * uncommitted per the owner directive. Gated behind BEAT_SCREENSHOTS like the other shot suites;
 * PNGs land in app/build/screenshots/.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExamMockShotTest : BeatShotTestBase() {

    private fun task(id: String, skill: ExamTaskSkill, teil: Int) = ExamTask(
        id = id, skill = skill, teil = teil, format = ExamTaskFormat.MC, domain = "Modelltest",
        titleDe = "Teil $teil", instructionDe = "Lesen Sie den Text und kreuzen Sie an.",
        passageDe = if (skill == ExamTaskSkill.LESEN) "Ein kurzer Platzhaltertext für den Render." else null,
        transcriptDe = if (skill == ExamTaskSkill.HOEREN) "Platzhalter-Transkript." else null,
        questions = listOf(
            ExamQuestion("${id}_q1", "Frage eins?", listOf("A", "B", "C"), 0, "A ist richtig."),
            ExamQuestion("${id}_q2", "Frage zwei?", listOf("A", "B", "C"), 1, "B ist richtig.")
        ),
        maxPlays = if (skill == ExamTaskSkill.HOEREN) 1 else null
    )

    private fun fixtureMock() = ExamMock(
        id = "render_mock_1",
        titleDe = "Modelltest 1",
        lesen = (1..4).map { task("render_l$it", ExamTaskSkill.LESEN, it) },
        hoeren = (1..4).map { task("render_h$it", ExamTaskSkill.HOEREN, it) },
        schreiben = listOf(
            ExamWritingTask(1, "E-Mail", 30, 150, "Schreiben Sie eine E-Mail.", "Kriterien.", null),
            ExamWritingTask(2, "Erörterung", 50, 250, "Schreiben Sie eine Erörterung.", "Kriterien.", null)
        ),
        sprechen = listOf(
            ExamSpeakingTask(1, "Vortrag", 5, 15, "Halten Sie einen Vortrag.", "Hinweis.", null),
            ExamSpeakingTask(2, "Diskussion", 10, null, "Diskutieren Sie.", "Hinweis.", null)
        )
    )

    @Test
    fun mockListPhone() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExamMockScreen(onBack = {}, mocks = listOf(fixtureMock()))
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("mock_tile_render_mock_1").assertExists()
        shot("modelltest_list_phone")
    }

    @Test
    fun mockHubPhone() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExamMockScreen(onBack = {}, mocks = listOf(fixtureMock()), initialMockId = "render_mock_1")
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("mock_skill_lesen").assertExists()
        shot("modelltest_hub_phone")
    }

    @Test
    fun mockLesenExamModePhone() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExamMockScreen(
                        onBack = {}, mocks = listOf(fixtureMock()),
                        initialMockId = "render_mock_1", initialSection = "lesen", initialExamMode = true
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(200)
        compose.waitForIdle()
        compose.onNodeWithTag("mock_timer").assertExists()
        shot("modelltest_lesen_exam_phone")
    }
}
