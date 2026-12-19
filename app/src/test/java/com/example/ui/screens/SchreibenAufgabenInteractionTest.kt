package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import org.junit.Assert.assertEquals
import com.example.data.curriculum.SchreibenTaskLoader
import com.example.ui.theme.GermanC1Theme
import org.json.JSONArray
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** UX slice A4a (7 Dec 2026): a written draft is confirmed away; criteria are real checkboxes. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SchreibenAufgabenInteractionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun item(id: String) =
        """{"id":"$id","format":"LESERBRIEF","topicDe":"T$id","situationDe":"S","taskDe":"Schreiben Sie.","leitpunkteDe":["a","b","c"],"minWords":150,"targetWords":"150-190","register":"formell",""" +
            """"criteria":[{"key":"k","labelDe":"K","maxPoints":5,"descriptorDe":"D"}],"label":"written by Instinct, not human-reviewed"}"""

    private val tasks = SchreibenTaskLoader.parse(JSONArray("[${item("a")},${item("b")}]"))

    private fun show(text: String) {
        compose.setContent {
            GermanC1Theme {
                SchreibenAufgabenScreen(onBack = {}, tasks = tasks, initialStep = 2, initialText = text)
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun nextTaskAsksBeforeDroppingAWrittenDraft() {
        show("Mein Entwurf")
        compose.onNodeWithTag("schreiben_next").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithTag("schreiben_next_dialog").assertExists()
        compose.onNodeWithTag("schreiben_next_stay").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithTag("schreiben_next_dialog").assertDoesNotExist()
        compose.onNodeWithTag("schreiben_input").assertExists()
    }

    @Test
    fun nextTaskSkipsTheDialogForABlankDraft() {
        show("")
        compose.onNodeWithTag("schreiben_next").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithTag("schreiben_next_dialog").assertDoesNotExist()
        // Back on the briefing of the next task.
        compose.onNodeWithTag("schreiben_start").assertExists()
    }

    @Test
    fun criteriaRowsAreCheckboxesThatToggle() {
        show("")
        compose.onNodeWithTag("schreiben_fold_criteria").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithTag("schreiben_crit_k").assertIsOff()
        compose.onNodeWithTag("schreiben_crit_k").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithTag("schreiben_crit_k").assertIsOn()
    }

    @Test
    fun largeTextEditorAndCriteriaCanBeReachedAndDraftSurvivesBackToShelf() {
        compose.setContent {
            GermanC1Theme {
                val density = LocalDensity.current.density
                CompositionLocalProvider(LocalDensity provides Density(density, 2f)) {
                    Box(Modifier.width(320.dp)) {
                        SchreibenAufgabenScreen(onBack = {}, tasks = tasks, initialStep = 2, initialText = "Mein Entwurf")
                    }
                }
            }
        }
        compose.onNodeWithTag("schreiben_word_count_text").performScrollTo().assertExists()
        compose.onNodeWithTag("schreiben_fold_criteria").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("schreiben_sheet_criteria").assertExists()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("schreiben_sheet_criteria").assertDoesNotExist()
        repeat(2) { compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() } }
        compose.onNodeWithTag("schreiben_resume").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        val input = compose.onNodeWithTag("schreiben_input").fetchSemanticsNode()
        assertEquals("Mein Entwurf", input.config[SemanticsProperties.EditableText].text)
    }

}
