package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.C1ReadingPassage
import com.example.ui.WordLookupUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingLibraryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val passage = C1ReadingPassage(
        id = "test-passage-1",
        domain = "WISSENSCHAFT",
        title = "Studienzusammenfassung: Spracherwerb im Erwachsenenalter",
        textType = "Studienzusammenfassung",
        cefrLevel = "C1",
        wordCount = 320,
        source = "Kuratiert; nicht extern zertifiziert",
        text = "Der Text ist die Lektion. Erwachsene lernen Sprachen anders als Kinder, " +
            "doch die Forschung zeigt, dass intensives Lesen den Wortschatz am stärksten fördert.",
        comprehensionTasks = listOf(
            ReadingComprehensionTask(
                type = "GLOBAL",
                question = "Welche Rolle spielt intensives Lesen laut dem Text?",
                options = listOf("Zentral", "Keine"),
                correctIndex = 0,
                explanation = "Der Text nennt intensives Lesen als stärksten Faktor."
            )
        )
    )

    private fun setContent(width: Int, passages: List<C1ReadingPassage>) {
        compose.setContent {
            GermanC1Theme {
                Box(modifier = Modifier.requiredSize(DpSize(width.dp, 900.dp))) {
                    ReadingLibraryScreen(
                        wordLookupState = WordLookupUiState.Idle,
                        onSaveTappedWord = {},
                        onDismissWordSheet = {},
                        onWordTapped = { _, _, _, _ -> },
                        passagesOverride = passages
                    )
                }
            }
        }
    }

    @Test
    fun mastheadAndPassageCardsAreVisibleAtPhoneWidth() {
        setContent(width = 390, passages = listOf(passage))
        compose.onNodeWithText("LESEBIBLIOTHEK").assertExists()
        compose.onNodeWithText("Der Text ist die Lektion").assertExists()
        compose.onNodeWithText(passage.title).assertExists()
    }

    @Test
    fun mastheadAndPassageCardsAreVisibleAtDesktopWidth() {
        setContent(width = 1280, passages = listOf(passage))
        compose.onNodeWithText("LESEBIBLIOTHEK").assertExists()
        compose.onNodeWithText("Der Text ist die Lektion").assertExists()
        compose.onNodeWithText(passage.title).assertExists()
    }

    @Test
    fun tappingAPassageOpensTheReaderWithAnnotationRail() {
        setContent(width = 390, passages = listOf(passage))
        compose.onNodeWithTag("passage_card_test-passage-1").performClick()
        compose.onNodeWithText("MARGINALE · VERSTÄNDNIS").assertExists()
        compose.onNodeWithText("Welche Rolle spielt intensives Lesen laut dem Text?").assertExists()
        compose.onNodeWithText("Quelle").assertExists()
        compose.onNodeWithTag("passage_close_btn").assertExists()
    }

    @Test
    fun emptyLibraryShowsTheEmptyFrame() {
        setContent(width = 390, passages = emptyList())
        compose.onNodeWithTag("library_empty").assertExists()
    }
}

