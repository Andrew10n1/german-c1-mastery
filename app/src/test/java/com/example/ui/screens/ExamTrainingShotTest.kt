package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.curriculum.ExamTaskBankLoader
import com.example.data.curriculum.ExamTaskSkill
import com.example.ui.theme.GermanC1Theme
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render and flow proof for the Prüfungstraining screen (4 Dec 2026, Instinct). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ExamTrainingShotTest : BeatShotTestBase() {
    private val lesen = ExamTaskBankLoader.loadLesen(null, null)
    private val hoeren = ExamTaskBankLoader.loadHoeren(null, null)

    /** performScrollTo needs a running clock: on the frozen shot clock it deadlocks (2 Dec 2026 finding). */
    private fun scrollTo(tag: String) {
        compose.mainClock.autoAdvance = true
        try { compose.onNodeWithTag(tag).performScrollTo() } finally { compose.mainClock.autoAdvance = false }
        settle()
    }

    @Test
    fun listThenLesenTaskThenResult() {
        var spoken = 0
        compose.setContent {
            GermanC1Theme { ExamTrainingScreen(onBack = {}, onSpeak = { _, _ -> spoken++ }, lesenTasks = lesen, hoerenTasks = hoeren) }
        }
        settle()
        compose.onNodeWithTag("exam_skill_lesen").assertIsDisplayed()
        shot("exam_training_list_lesen")
        val first = lesen.sortedWith(compareBy({ it.teil }, { it.id })).first()
        compose.onNodeWithTag("exam_task_${first.id}").performClick(); settle()
        compose.onNodeWithTag("exam_passage").assertIsDisplayed()
        shot("exam_training_task_lesen")
        scrollTo("exam_q0_o0"); compose.onNodeWithTag("exam_q0_o0").performClick(); settle(); shot("exam_training_task_lesen_answered")
        scrollTo("exam_check"); compose.onNodeWithTag("exam_check").performClick(); settle()
        scrollTo("exam_result"); compose.onNodeWithTag("exam_result").assertIsDisplayed()
        compose.onNodeWithTag("exam_expl_0").assertExists()
        shot("exam_training_result_lesen")
        scrollTo("exam_retry"); compose.onNodeWithTag("exam_retry").performClick(); settle()
        compose.onNodeWithTag("exam_check").assertExists()
        assertEquals(0, spoken)
    }

    @Test
    fun hoerenTaskPlaysAndShowsTranscriptAfterCheck() {
        var spoken = 0
        val first = hoeren.first()
        compose.setContent {
            GermanC1Theme {
                ExamTrainingScreen(
                    onBack = {}, onSpeak = { _, _ -> spoken++ }, lesenTasks = lesen, hoerenTasks = hoeren,
                    initialSkill = ExamTaskSkill.HOEREN, initialTaskId = first.id
                )
            }
        }
        settle()
        compose.onNodeWithTag("exam_play").performClick(); settle()
        assertEquals(1, spoken)
        shot("exam_training_task_hoeren")
        scrollTo("exam_check"); compose.onNodeWithTag("exam_check").performClick(); settle()
        scrollTo("exam_transcript"); compose.onNodeWithTag("exam_transcript").assertIsDisplayed()
        shot("exam_training_result_hoeren")
    }

    @Test
    fun withoutSpeechTheTranscriptWaitsForTheCheck() {
        val first = hoeren.first()
        compose.setContent {
            GermanC1Theme {
                ExamTrainingScreen(onBack = {}, onSpeak = null, lesenTasks = lesen, hoerenTasks = hoeren, initialSkill = ExamTaskSkill.HOEREN, initialTaskId = first.id)
            }
        }
        settle()
        compose.onNodeWithTag("exam_no_tts").assertExists()
        compose.onNodeWithTag("exam_transcript").assertDoesNotExist()
    }

    @Test
    fun hubShowsThePruefungstrainingEntry() {
        // Exams are hidden by default (7 Dec 2026, Instinct; ExamFeature.kt): this test
        // renders the hub entry with the flag on so its proof shot survives the pause.
        com.example.ExamFeature.enabled = true
        try {
            compose.setContent {
                GermanC1Theme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding(16.dp)) { FortschrittWerkzeugeCard(onOpenTool = {}) } }
            }
            settle()
            compose.onNodeWithTag("fortschritt_tool_Prüfungstraining").assertIsDisplayed()
            shot("exam_training_hub_entry")
        } finally {
            com.example.ExamFeature.enabled = false
        }
    }
}
