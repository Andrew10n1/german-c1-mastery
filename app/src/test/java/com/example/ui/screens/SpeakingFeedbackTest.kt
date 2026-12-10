package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.HangWatchdogRule
import com.example.domain.engine.WordAlignment
import com.example.domain.errorjournal.MistakeCategory
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Word-level speaking feedback (8 Dec 2026): pure journal/prompt logic and the stateless card. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class SpeakingFeedbackTest {
    @get:Rule(order = 0) val watchdog = HangWatchdogRule(60)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val target = "Die Regierung hat gestern eine Entscheidung getroffen."
    private val report = WordAlignment.alignOrdered(target, "die regierung hat eine entscheidungen getroffen")

    @Test fun shadowingJournalPlanUsesPronunciationAndCaps() {
        val plan = SpeakingFeedbackLogic.journalPlan(SpeakingFeedbackKind.SHADOWING, report)
        assertTrue(plan.all { it.category == MistakeCategory.PRONUNCIATION })
        assertEquals(listOf("Entscheidung", "gestern"), plan.map { it.correct })
        assertEquals("entscheidungen", plan[0].wrong)
        assertEquals(SpeakingFeedbackLogic.NOT_SPOKEN, plan[1].wrong)
        val many = WordAlignment.alignOrdered("Ein Zwei Drei Vier Fünf Sechs", "ein")
        assertEquals(SpeakingFeedbackLogic.MAX_JOURNAL_ENTRIES, SpeakingFeedbackLogic.journalPlan(SpeakingFeedbackKind.SHADOWING, many).size)
    }

    @Test fun nothingRecognisedIsNotJournaledAsPronunciation() {
        assertTrue(SpeakingFeedbackLogic.journalPlan(SpeakingFeedbackKind.SHADOWING, WordAlignment.alignOrdered(target, "")).isEmpty())
    }

    @Test fun retellJournalPlanIsVocabulary() {
        val r = WordAlignment.coverUnordered(listOf("Regierung", "Flüchtlinge"), "die regierung")
        val plan = SpeakingFeedbackLogic.journalPlan(SpeakingFeedbackKind.RETELL, r)
        assertEquals(1, plan.size)
        assertEquals(MistakeCategory.WORD_CHOICE, plan[0].category)
        assertEquals("Flüchtlinge", plan[0].correct)
    }

    @Test fun promptCarriesOnlyTextAndTheRuleResult() {
        val p = SpeakingFeedbackLogic.buildPrompt(SpeakingFeedbackKind.SHADOWING, target, "die regierung hat eine entscheidungen getroffen", report)
        assertTrue("gestern" in p && "entscheidungen->Entscheidung" in p)
    }

    @Test fun cleanReplyStripsMarkdownAndCaps() {
        assertEquals("Gut gemacht, achte auf die Endungen.", SpeakingFeedbackLogic.cleanReply("**Gut gemacht**, achte auf die Endungen."))
        assertNull(SpeakingFeedbackLogic.cleanReply("ok"))
        val long = SpeakingFeedbackLogic.cleanReply("Das ist ein Satz. ".repeat(60))
        assertNotNull(long)
        assertTrue(long!!.length <= SpeakingFeedbackLogic.MAX_AI_CHARS)
    }

    private fun show(ai: SpeakingAiState, onTap: () -> Unit = {}) = compose.setContent {
        GermanC1Theme {
            SpeakingFeedbackCard(SpeakingFeedbackKind.SHADOWING, report, WordAlignment.nextStepShadowing(report), ai, onTap)
        }
    }

    @Test fun cardShowsMissedFormNextStepWithoutAnyAi() {
        show(SpeakingAiState.Idle)
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_missed").assertIsDisplayed()
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_form").assertIsDisplayed()
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_next").assertIsDisplayed()
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_ai_label").assertDoesNotExist()
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_ai_start").assertIsDisplayed()
    }

    @Test fun aiOnlyOnExplicitTap() {
        var taps = 0
        show(SpeakingAiState.Idle) { taps++ }
        assertEquals(0, taps)
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_ai_start").performClick()
        assertEquals(1, taps)
    }

    @Test fun aiResultIsLabelled() {
        show(SpeakingAiState.Done("Gut gemacht."))
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_ai_label").assertIsDisplayed()
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_ai_text").assertIsDisplayed()
    }

    @Test fun noKeyFailureKeepsWordLevelPart() {
        show(SpeakingAiState.Failed(SpeakingAiFailure.NO_KEY))
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_ai_error").assertIsDisplayed()
        compose.onNodeWithTag("hoerbuch_shadowing_feedback_missed").assertIsDisplayed()
    }
}
