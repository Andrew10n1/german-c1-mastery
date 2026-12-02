package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.C1ReadingPassage
import com.example.domain.vocabulary.ContextualWordMeaning
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import com.example.ui.components.WordLookupUiState

/** Deep interaction tests for the reader: word lookup, marginale answering, close flow. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ReadingFlowInteractionTest {
    @get:Rule
    val compose = createComposeRule()

    @org.junit.Before
    fun freezeClock() {
        // 2 Dec 2026 (Instinct): ambient infinite animations never idle under an
        // auto-advancing clock (shard 3 hang, CI runs 46855520343 / 46869260907).
        compose.mainClock.autoAdvance = false
    }

    private val passage = C1ReadingPassage(
        id = "flow-passage-1",
        domain = "WISSENSCHAFT",
        title = "Studienzusammenfassung: Spracherwerb im Erwachsenenalter",
        textType = "Studienzusammenfassung",
        cefrLevel = "C1",
        wordCount = 320,
        source = "Kuratiert; nicht extern zertifiziert",
        text = "Erwachsene lernen Sprachen anders als Kinder, doch die Forschung zeigt, " +
            "dass intensives Lesen den Wortschatz am stärksten fördert.",
        comprehensionTasks = listOf(
            ReadingComprehensionTask(
                type = "GLOBAL",
                question = "Welche Rolle spielt intensives Lesen laut dem Text?",
                options = listOf("Zentral", "Keine"),
                correctIndex = 0,
                explanation = "Der Text nennt intensives Lesen als stärksten Faktor."
            ),
            ReadingComprehensionTask(
                type = "DETAIL",
                question = "Für welche Gruppe gilt die Aussage im Text?",
                options = listOf("Nur Kinder", "Erwachsene"),
                correctIndex = 1,
                explanation = "Der Text vergleicht Erwachsene mit Kindern."
            )
        )
    )

    private var savedCalls = 0
    private var dismissed = false
    private var lastTapped: Pair<String, String>? = null
    private fun resetCounters() { savedCalls = 0; dismissed = false; lastTapped = null }

    private fun setContent(
        width: Int = 390,
        lookup: WordLookupUiState = WordLookupUiState.Idle,
        savedLemmas: List<String> = emptyList()
    ) {
        resetCounters()
        compose.setContent {
            GermanC1Theme {
                Box(modifier = Modifier.requiredSize(DpSize(width.dp, 2400.dp))) {
                    ReadingLibraryScreen(
                        wordLookupState = lookup,
                        onSaveTappedWord = { savedCalls++ },
                        onDismissWordSheet = { dismissed = true },
                        onWordTapped = { word, sentence, _, _ -> lastTapped = word to sentence },
                        savedWordLemmas = savedLemmas,
                        passagesOverride = listOf(passage)
                    )
                }
            }
        }
    }

    private fun openReader() {
        compose.onNodeWithTag("passage_card_${passage.id}").performClick()
        compose.mainClock.advanceTimeBy(300)
    }

    @Test
    fun marginale_headerCountsCorrectAnswers() {
        setContent(width = 1280)
        openReader()
        compose.onNodeWithTag("marginale_1_opt_0").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithTag("marginale_2_opt_1").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText("MARGINALE · 2/2 RICHTIG").assertExists()
    }

    @Test
    fun marginale_wrongAnswer_showsExplanation_notCounted() {
        setContent(width = 1280)
        openReader()
        compose.onNodeWithTag("marginale_1_opt_1").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText("Der Text nennt intensives Lesen als stärksten Faktor.").assertExists()
        compose.onNodeWithText("MARGINALE · VERSTÄNDNIS").assertExists()
    }

    @Test
    fun lookupReady_showsMeaningSheet_contentAndProvenance() {
        val meaning = ContextualWordMeaning(
            word = "intensives",
            lemma = "das intensive Lesen",
            meaningDe = "Lernform, bei der viel und regelmäßig gelesen wird.",
            translation = "extensive reading",
            targetLanguage = "Deutsch",
            registerDe = "Fachsprache",
            exampleDe = "Intensives Lesen baut Wortschatz auf.",
            contextSentence = "dass intensives Lesen den Wortschatz am stärksten fördert.",
            sourceTitle = passage.title,
            sourceUrl = null
        )
        setContent(lookup = WordLookupUiState.Ready("intensives", "… fördert.", meaning))
        compose.onNodeWithText("WORTERKLÄRUNG").assertExists()
        compose.onNodeWithText("das intensive Lesen").assertExists()
        compose.onNodeWithText("extensive reading").assertExists()
        compose.onNodeWithText("KI-generiert").assertExists()
        compose.onNodeWithText("AUS DEINEM TEXT").assertExists()
    }

    @Test
    fun lookupReady_saveButtonFires_oncePerClick() {
        val meaning = ContextualWordMeaning(
            word = "intensives",
            lemma = "das intensive Lesen",
            meaningDe = "Lernform, bei der viel und regelmäßig gelesen wird.",
            translation = "extensive reading",
            targetLanguage = "Deutsch",
            registerDe = "Fachsprache",
            exampleDe = "Intensives Lesen baut Wortschatz auf.",
            contextSentence = "dass intensives Lesen den Wortschatz am stärksten fördert.",
            sourceTitle = passage.title,
            sourceUrl = null
        )
        setContent(lookup = WordLookupUiState.Ready("intensives", "… fördert.", meaning))
        compose.waitForIdle()
        compose.onNode(hasText("Zu meinem Wortschatz") and hasClickAction())
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(1, savedCalls) }
    }

    @Test
    fun lookupSaved_stateShowsConfirmedPill_notButton() {
        val meaning = ContextualWordMeaning(
            word = "intensives",
            lemma = "das intensive Lesen",
            meaningDe = "Lernform, bei der viel und regelmäßig gelesen wird.",
            translation = "extensive reading",
            targetLanguage = "Deutsch",
            registerDe = "Fachsprache",
            exampleDe = "Intensives Lesen baut Wortschatz auf.",
            contextSentence = "dass intensives Lesen den Wortschatz am stärksten fördert.",
            sourceTitle = passage.title,
            sourceUrl = null
        )
        setContent(lookup = WordLookupUiState.Ready("intensives", "… fördert.", meaning, saved = true))
        compose.onNodeWithText("In deinem Wortschatz ✓").assertExists()
        compose.onNode(hasText("Zu meinem Wortschatz")).assertDoesNotExist()
    }

    @Test
    fun lookupFailed_showsHonestErrorWithoutFakeMeaning() {
        setContent(lookup = WordLookupUiState.Failed("intensives", "Wörterbuch nicht erreichbar"))
        compose.onNodeWithText("intensives").assertExists()
        compose.onNodeWithText("Wörterbuch nicht erreichbar").assertExists()
        compose.onNode(hasText("Zu meinem Wortschatz")).assertDoesNotExist()
    }

    @Test
    fun closeReader_returnsToLibrary() {
        setContent()
        openReader()
        compose.onNodeWithTag("passage_close_btn").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithTag("passage_card_${passage.id}").assertExists()
    }
}

