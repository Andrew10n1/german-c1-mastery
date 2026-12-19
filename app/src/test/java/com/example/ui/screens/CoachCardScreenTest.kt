package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.SonareRobolectricTestRunner
import com.example.coach.CoachPlanner
import com.example.coach.CoachSessionLog
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 13 Dec 2026: the coach card is labelled KI, its brief reaches the model, the memory switch really turns it off. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class CoachCardScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val prompts = mutableListOf<String>()
    private val saved = mutableListOf<CoachSessionLog>()
    private val now = 1_800_000_000L
    private val plan = CoachPlanner.plan(
        journal = listOf(
            MistakeRecord(
                ErrorJournalEngine.keyOf(MistakeCategory.WORD_ORDER, "weil ich habe Zeit", "weil ich Zeit habe"), MistakeCategory.WORD_ORDER,
                "weil ich habe Zeit", "weil ich Zeit habe", "", 3, setOf(MistakeSkill.SPEAKING), now, now,
            )
        ),
        abilities = emptyMap(), logs = emptyList(), profileFields = emptySet(), nowEpochSec = now,
    )

    private fun show() {
        compose.setContent {
            GermanC1Theme {
                ConversationPartnerScreen(
                    onBack = {},
                    backend = { prompts += it; """{"reply":"Klingt gut, erzähl mal.","correction":null}""" },
                    hasKey = { true },
                    onJournal = { _, _, _, _ -> },
                    coachPlan = plan,
                    onCoachSessionEnd = { saved += it },
                )
            }
        }
    }

    @Test
    fun coachStartSendsBriefAndSavesSessionOnFinish() {
        show()
        compose.onNodeWithTag("kipartner_coach_label", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("kipartner_coach_line_0", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("kipartner_coach_start").performScrollTo().performClick()
        compose.onNodeWithTag("kipartner_input").performScrollTo().performTextInput("Ich bleib länger, weil ich Zeit habe.")
        compose.onNodeWithTag("kipartner_send").performScrollTo().performClick()
        compose.waitUntil(5_000) { prompts.isNotEmpty() }
        assertTrue(prompts.single().contains("GEDÄCHTNIS DES COACHES"))
        compose.waitForIdle()
        compose.onNodeWithTag("kipartner_finish").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(1, saved.size)
        assertEquals(plan.focus.map { it.key }, saved.single().focusHits)
    }

    @Test
    fun switchOffSendsNoMemoryAndSavesNothing() {
        show()
        compose.onNodeWithTag("kipartner_coach_toggle", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithTag("kipartner_scenario_wohnung", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithTag("kipartner_input").performScrollTo().performTextInput("Guten Tag")
        compose.onNodeWithTag("kipartner_send").performScrollTo().performClick()
        compose.waitUntil(5_000) { prompts.isNotEmpty() }
        assertFalse(prompts.single().contains("GEDÄCHTNIS"))
        compose.waitForIdle()
        compose.onNodeWithTag("kipartner_finish").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(saved.isEmpty())
    }
}
