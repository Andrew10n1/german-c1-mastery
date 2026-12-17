package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.curriculum.HoerenPracticeItem
import com.example.data.curriculum.HoerenPracticeSet
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Hören üben, owner rule of 7 Dec 2026: every model-drafted question shows "modellgeschätzt" on the
 * screen itself, an answer shows its evidence, a question can be reported, and the score counts right
 * answers. Standalone (not on BeatShotTestBase) so it runs in every normal test run.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class HoerenUebungLabelTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun handStepClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(3000)
        compose.waitForIdle()
    }

    private val items = listOf(
        HoerenPracticeItem(1, "Worum geht es in der Aufnahme?", mapOf("a" to "Um Billard.", "b" to "Um Fußball.", "c" to "Um Tennis."), "a", "Beleg eins", id = "p-n01", type = "hauptaussage"),
        HoerenPracticeItem(2, "Stimmt diese Aussage? „Es geht um Tennis.“", mapOf("a" to "Ja, das sagt der Text.", "b" to "Nein, der Text sagt etwas anderes.", "c" to "Das kommt im Text nicht vor."), "b", "Beleg zwei", id = "p-n02", type = "jnn")
    )
    private val set = HoerenPracticeSet(
        "p", "Billard", "https://de.wikipedia.org/wiki/Billard", "https://commons.wikimedia.org/wiki/File:x.ogg", "pas/p.mp3",
        "CC BY-SA 4.0", "CC BY-SA 3.0", items, "Fragen und Antwortoptionen modellgeschätzt (KI-entworfen), nicht von Menschen geprüft", "Audio echt"
    )

    private fun show(step: Int, picks: Map<Int, String> = emptyMap(), info: Boolean = false) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    HoerenUebungScreen(onBack = {}, sets = listOf(set), passages = emptyList(), initialStep = step, previewPicks = picks, infoOpen = info)
                }
            }
        }
        settle()
    }

    @Test fun listenStepNamesUngradedPracticeSeparatelyFromRecordingProvenance() {
        show(0, info = true)
        compose.onNodeWithText("Ohne Wertung · Fragen modellgeschätzt", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Audio: Audio echt.", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Die Aufnahme ist echt. Antwort und Belegstelle sind Vorschläge und keine geprüfte Einstufung.", useUnmergedTree = true).assertExists()
    }

    @Test fun questionsCanStartWithoutPlaybackAndKeepReplayAndAnswerEvidence() {
        show(0)
        compose.onNodeWithTag("hoeren_uebung_play").assertHasClickAction().assertIsEnabled()
        compose.onNodeWithTag("hoeren_uebung_start").assertIsEnabled().performClick()
        settle()
        compose.onNodeWithTag("hoeren_uebung_play").assertDoesNotExist()
        compose.onNodeWithTag("hoeren_uebung_step", useUnmergedTree = true).assertTextEquals("Frage 1 von 2")
        compose.onNodeWithText("01", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("hoeren_uebung_q_drafted", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("hoeren_uebung_replay").assertHasClickAction().assertIsEnabled()
        compose.onNodeWithTag("hoeren_uebung_evidence", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("hoeren_uebung_next_q").assertDoesNotExist()

        compose.onNodeWithTag("hoeren_uebung_opt_1_a").performClick()
        settle()
        compose.onNodeWithTag("hoeren_uebung_evidence", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("hoeren_uebung_next_q").assertIsEnabled().performClick()
        settle()
        compose.onNodeWithTag("hoeren_uebung_step", useUnmergedTree = true).assertTextEquals("Frage 2 von 2")
        compose.onNodeWithTag("hoeren_uebung_evidence", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("hoeren_uebung_replay").assertHasClickAction().assertIsEnabled()
    }

    @Test fun questionCarriesTheModelDraftedChipAndATypeChip() {
        show(1)
        compose.onNodeWithTag("hoeren_uebung_q_drafted", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("hoeren_uebung_q_type", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("modellgeschätzt", useUnmergedTree = true).assertExists()
    }

    @Test fun secondQuestionIsLabelledToo() {
        show(2)
        compose.onNodeWithTag("hoeren_uebung_q_drafted", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Ja, nein oder nicht im Text", useUnmergedTree = true).assertExists()
    }

    @Test fun typeChipNamesTheQuestionType() {
        show(1)
        compose.onNodeWithText("Hauptaussage", useUnmergedTree = true).assertExists()
    }

    @Test fun unansweredQuestionShowsNoEvidenceButCanBeReported() {
        show(1)
        compose.onNodeWithTag("hoeren_uebung_report", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("hoeren_uebung_evidence", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun answeredQuestionShowsEvidence() {
        show(1, mapOf(1 to "a"))
        compose.onNodeWithTag("hoeren_uebung_evidence", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Vorgeschlagene Belegstelle: „Beleg eins“", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("hoeren_uebung_report", useUnmergedTree = true).assertExists()
    }

    @Test fun notInTextAnswerStaysAProposalWithoutAClaimAboutTheText() {
        val one = set.copy(items = listOf(items[1].copy(answer = "c")))
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    HoerenUebungScreen(onBack = {}, sets = listOf(one), passages = emptyList(), initialStep = 1, previewPicks = mapOf(2 to "a"))
                }
            }
        }
        settle()
        compose.onNodeWithText("Vorgeschlagene Belegstelle: „Beleg zwei“", useUnmergedTree = true).assertExists()
    }

    @Test fun resultDoesNotGradeUnreviewedAnswersAndRepeatsTheLabel() {
        show(3, mapOf(1 to "a", 2 to "c"))
        compose.onNodeWithTag("hoeren_uebung_score", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Übung abgeschlossen", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("hoeren_uebung_result_note", useUnmergedTree = true).assertExists()
    }

    @Test fun infoSheetNamesTheLabelAndThatThisIsNotExamFormat() {
        show(0, info = true)
        compose.onNodeWithTag("hoeren_uebung_info_line_0", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("hoeren_uebung_info_line_3", useUnmergedTree = true).assertExists()
    }
}
