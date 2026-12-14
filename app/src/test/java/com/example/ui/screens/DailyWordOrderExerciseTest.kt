package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.SonareRobolectricTestRunner
import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ArticleExerciseKind
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class DailyWordOrderExerciseTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun undoChangesTheAssemblyAndOnlyCompleteAssembliesCanBeCompared() {
        val exercise = ArticleExercise("fixture", "", "Ich warte, bis du kommst.",
            listOf("bis du kommst.", "Ich warte,"), -1, "Ich warte, bis du kommst.",
            kind = ArticleExerciseKind.WORD_ORDER, correctOrder = listOf(1, 0))
        compose.setContent {
            GermanC1Theme {
                var revealed by remember { mutableStateOf(false) }
                // Match SessionTextOfDay: sibling controls occupy successive rows in a scrollable host.
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    DailyWordOrderExercise(exercise, revealed) { revealed = true }
                }
            }
        }
        compose.onNodeWithTag("session_real_text_compare").assertIsNotEnabled()
        compose.onNodeWithTag("session_real_text_chunk_0").performScrollTo().performClick()
        compose.onNodeWithTag("session_real_text_chunk_0").assertIsNotEnabled()
        compose.onNodeWithTag("session_real_text_built").assertTextEquals("bis du kommst.")
        compose.onNodeWithTag("session_real_text_undo").performScrollTo().performClick()
        compose.onNodeWithTag("session_real_text_built").assertTextEquals("Noch keine Satzteile gewählt.")
        compose.onNodeWithTag("session_real_text_compare").assertIsNotEnabled()
        compose.onNodeWithTag("session_real_text_chunk_1").performScrollTo().performClick()
        compose.onNodeWithTag("session_real_text_chunk_0").performScrollTo().performClick()
        compose.onNodeWithTag("session_real_text_compare").performScrollTo().performClick()
        compose.onNodeWithText(exercise.sentence).assertExists()
        compose.onNodeWithTag("session_real_text_compare").assertDoesNotExist()
    }
}
