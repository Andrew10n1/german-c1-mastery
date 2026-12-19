package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.ArticleExerciseExtractor
import com.example.domain.engine.ArticleExerciseKind
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArticleExerciseRoundHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val paragraphs = listOf(
        "Nach Ansicht vieler Fachleute bleibt die Möglichkeit einer Einigung bestehen, wenn die Bedeutung der Forschung anerkannt wird.",
        "Die Stadt plant mehrere neue Radwege, die im nächsten Jahr gebaut werden sollen, damit mehr Menschen aufs Rad umsteigen."
    )
    private val kinds = setOf(ArticleExerciseKind.WORD_ORDER)
    private val seed = "source-round-host"
    private val exercises = ArticleExerciseExtractor.extract(paragraphs, emptyMap(), kinds, 15, seed.hashCode().toLong())
    private val answers = mutableListOf<Triple<ArticleExercise, String, Boolean>>()
    private var displayedSource by mutableStateOf(paragraphs)
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun click(tag: String) = node(tag).performScrollTo().performClick()
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.articleRoundFrames")?.let(::File) ?: return
        check(dir.isDirectory || dir.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(dir, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
    private fun show(): StateRestorationTester {
        val restore = StateRestorationTester(compose)
        restore.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    val palette = LocalVibePalette.current
                    Column(Modifier.fillMaxSize().background(palette.imprintStageBg).verticalScroll(rememberScrollState()).padding(18.dp)) {
                        Spacer(Modifier.height(640.dp))
                        ArticleExercisesSection(displayedSource, seed, contentColor = palette.textPrimary, kinds = kinds,
                            explainEmpty = true, onAnswered = { e, answer, correct -> answers += Triple(e, answer, correct) })
                        Spacer(Modifier.height(450.dp))
                    }
                }
            }
        }
        return restore
    }

    @Test fun advanceReturnsToTheExactNextPromptAndTheAnswerIsNotCountedOnRestore() {
        assertEquals(2, exercises.size)
        val restore = show()
        click("article_exercises_start")
        node("article_exercise_number").assertTextEquals("ÜBUNG 1 / 2").assertIsDisplayed()
        exercises.first().correctOrder.forEach { i ->
            node("article_exercise_chunk_$i").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        }
        val first = exercises.first()
        assertEquals(listOf(Triple(first, first.sentence, true)), answers)
        restore.emulateSavedInstanceStateRestore()
        node("article_exercise_solution").performScrollTo().assertTextEquals(first.sentence)
        snap("01-restored-source-feedback-200")
        click("article_exercise_next")
        node("article_exercise_number").assertTextEquals("ÜBUNG 2 / 2").assertIsDisplayed()
        node("article_exercise_kind_label").assertIsDisplayed()
        snap("02-next-prompt-200")
        assertEquals(1, answers.size)
        exercises.last().correctOrder.forEach { click("article_exercise_chunk_$it") }
        click("article_exercise_next")
        node("article_exercises_done").assertTextEquals("2 von 2 wie in der Quelle").assertIsDisplayed()
        assertEquals(2, answers.size)
    }

    @Test fun changedSourceDoesNotSubstituteAQuestionInTheOpenRound() {
        show()
        click("article_exercises_start")
        click("article_exercise_chunk_0")
        compose.runOnIdle { displayedSource = listOf("Ganz anderer Text ohne passende Satzteile.") }
        node("article_exercises_unavailable").performScrollTo().assertTextContains("nicht sicher fortsetzen", substring = true).assertIsDisplayed()
        node("article_exercise_next").assertDoesNotExist()
        assertTrue(answers.isEmpty())
        click("article_exercises_reset")
        node("article_exercises_unavailable").performScrollTo().assertTextContains("keine passenden", substring = true)
        assertTrue(answers.isEmpty())
    }
}
