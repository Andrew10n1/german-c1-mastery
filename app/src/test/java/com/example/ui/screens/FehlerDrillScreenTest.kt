package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.example.SonareRobolectricTestRunner
import com.example.domain.errorjournal.DrillSourceSentence
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.FehlerDrill
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeCorrection
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Fehler-Drill (12 Dec 2026): typed answers settle the step, count the context once, and a repeat slip is reported. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class FehlerDrillScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val c = MistakeCorrection(
        "Wegen dem Regen haben wir das Training abgesagt.", "Wegen des Regens haben wir das Training abgesagt.",
        "Wegen des Regens ist das Training ausgefallen.", "„wegen“ steht im Standarddeutsch mit dem Genitiv.", aiMade = true,
    )
    private val records = ErrorJournalEngine.record(
        emptyList(),
        MistakeObservation(MistakeCategory.CASE_ENDING, MistakeSkill.WRITING, "Wegen dem Regen", "Wegen des Regens", c.sentence, 1_000L, c),
    )
    private val items = FehlerDrill.round(records, listOf(DrillSourceSentence("Wegen des Regens wurde das Spiel um eine Stunde verschoben.", "Wikinews")), 2_000L)

    private val produced = ArrayList<Pair<String, String>>()
    private val missed = ArrayList<String>()

    private fun show(list: List<com.example.domain.errorjournal.FehlerDrillItem> = items) {
        compose.setContent {
            GermanC1Theme {
                FehlerDrillScreen(list, onBack = {}, onProduced = { k, ctx -> produced += k to ctx }, onMissed = { missed += it })
            }
        }
        compose.waitForIdle()
    }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun type(text: String) {
        compose.onNodeWithTag("fehler_drill_input").performTextReplacement(text)
        compose.waitForIdle()
    }

    @Test fun ownSentenceRightCountsOnceAndFinishesTheRound() {
        show()
        compose.onNodeWithTag("fehler_drill_prompt", useUnmergedTree = true).assertExists()
        type("Wegen des Regens haben wir das Training abgesagt")
        tap("fehler_drill_check")
        compose.onNodeWithTag("fehler_drill_correct", useUnmergedTree = true).assertExists()
        assertEquals(listOf(records.single().key to items.single().contextId), produced)
        tap("fehler_drill_next")
        compose.onNodeWithTag("fehler_drill_done", useUnmergedTree = true).assertExists()
    }

    @Test fun theSameSlipIsReportedAndShowsTheCorrection() {
        show()
        // The field starts with his own sentence; checking it unchanged repeats the slip.
        tap("fehler_drill_check")
        compose.onNodeWithTag("fehler_drill_same_mistake", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("fehler_drill_correction_correct", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("fehler_drill_correction_ai_label", useUnmergedTree = true).assertExists()
        assertEquals(listOf(records.single().key), missed)
        assertEquals(0, produced.size)
    }

    @Test fun aRightAnswerAfterSeeingTheHintDoesNotCount() {
        show()
        type("Wegen des Regen haben wir das Training abgesagt")
        tap("fehler_drill_check")
        compose.onNodeWithTag("fehler_drill_not_yet", useUnmergedTree = true).assertExists()
        type("Wegen des Regens haben wir das Training abgesagt")
        tap("fehler_drill_check")
        compose.onNodeWithTag("fehler_drill_correct", useUnmergedTree = true).assertExists()
        assertEquals(0, produced.size)
    }

    @Test fun emptyRoundSaysWhatComesNext() {
        show(emptyList())
        compose.onNodeWithTag("fehler_drill_empty", useUnmergedTree = true).assertExists()
    }
}
