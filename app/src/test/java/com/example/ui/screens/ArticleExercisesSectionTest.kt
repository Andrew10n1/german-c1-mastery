package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ArticleExerciseKind
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Gap exercises under an article: collapsed first, rule-made label, answers reported to the host (8 Dec 2026). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class ArticleExercisesSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val paragraphs = listOf(
        "Die Regierung hat die Entscheidung gestern lange besprochen und am Abend beschlossen. Die Gesellschaft erwartet von der Wirtschaft mehr Verantwortung für die Entwicklung.",
        "Nach Ansicht vieler Fachleute bleibt die Möglichkeit einer Einigung bestehen, wenn die Bedeutung der Forschung anerkannt wird. Die Gemeinde hat die Ergebnisse veröffentlicht und weiter beraten."
    )

    @Test fun startsCollapsedThenShowsASentenceAndReportsTheAnswer() {
        val answers = mutableListOf<Triple<ArticleExercise, String, Boolean>>()
        compose.setContent {
            GermanC1Theme { ArticleExercisesSection(paragraphs, seedKey = "res1", onAnswered = { e, p, ok -> answers += Triple(e, p, ok) }) }
        }
        compose.onNodeWithTag("article_exercises_note").assertExists()
        compose.onNodeWithTag("article_exercise_sentence").assertDoesNotExist()
        compose.onNodeWithTag("article_exercises_start").performClick()
        compose.onNodeWithTag("article_exercise_sentence").assertExists()
        compose.onNodeWithTag("article_exercise_option_0").performClick()
        compose.onNodeWithTag("article_exercise_solution").assertExists()
        assertEquals(1, answers.size)
        assertNotNull(answers.first().first.answer)
        compose.onNodeWithTag("article_exercise_next").assertExists()
    }

    @Test fun wordOrderTapsChunksInOrderWithUndoAndReportsTheKind() {
        val answers = mutableListOf<Triple<ArticleExercise, String, Boolean>>()
        compose.setContent {
            GermanC1Theme {
                ArticleExercisesSection(
                    paragraphs, seedKey = "res1", kinds = setOf(com.example.domain.engine.ArticleExerciseKind.WORD_ORDER),
                    onAnswered = { e, p, ok -> answers += Triple(e, p, ok) }
                )
            }
        }
        compose.onNodeWithTag("article_exercises_start").performClick()
        val e = com.example.domain.engine.ArticleExerciseExtractor.extract(
            paragraphs, emptyMap(), setOf(com.example.domain.engine.ArticleExerciseKind.WORD_ORDER), 5, "res1".hashCode().toLong()
        ).first()
        compose.onNodeWithTag("article_exercise_chunk_0").performClick()
        compose.onNodeWithTag("article_exercise_undo").performClick()
        compose.onNodeWithTag("article_exercise_chunk_0").assertIsEnabled()
        e.correctOrder.forEach { compose.onNodeWithTag("article_exercise_chunk_$it").performClick() }
        compose.onNodeWithTag("article_exercise_solution").assertExists()
        assertEquals(1, answers.size)
        assertEquals(true, answers.first().third)
        assertEquals(com.example.domain.engine.ArticleExerciseKind.WORD_ORDER, answers.first().first.kind)
    }

    @Test fun anAnsweredOriginalItemRestoresExactlyEvenIfTheSuggestedKindsChanged() {
        val answers = mutableListOf<Triple<ArticleExercise, String, Boolean>>()
        val restoration = StateRestorationTester(compose)
        var suggested by mutableStateOf(setOf(ArticleExerciseKind.GAP, ArticleExerciseKind.WORD_ORDER))
        restoration.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ArticleExercisesSection(paragraphs, seedKey = "resume-pinned-round", kinds = suggested,
                        onAnswered = { e, p, ok -> answers += Triple(e, p, ok) })
                }
            }
        }
        compose.onNodeWithTag("article_exercises_start").performClick()
        compose.onNodeWithTag("article_exercise_option_0").performScrollTo().performClick()
        val original = answers.single().first
        compose.onNodeWithTag("article_exercise_solution").assertTextEquals(original.sentence)
        compose.runOnIdle { suggested = setOf(ArticleExerciseKind.WORD_ORDER) }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("article_exercise_sentence").assertTextEquals(original.gapSentence)
        compose.onNodeWithTag("article_exercise_solution").assertTextEquals(original.sentence)
        assertEquals(1, answers.size)
        compose.onNodeWithTag("article_exercise_next").performScrollTo().performClick()
        assertEquals(1, answers.size)
    }

}
