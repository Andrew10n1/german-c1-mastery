package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.example.SonareRobolectricTestRunner
import com.example.domain.vocabulary.ContextualWordMeaning
import com.example.ui.TappedWordSaveAttempt
import com.example.ui.TappedWordSaveAttempt.Result
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.WordMeaningSheet
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WordSaveRecoveryHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val meaning = ContextualWordMeaning("abwägen", "abwägen", "Mehrere Gründe sorgfältig vergleichen.",
        "to weigh up", "English", "neutral", "Wir müssen die beiden Möglichkeiten abwägen.",
        "Vor der Entscheidung müssen wir die Folgen abwägen.", "Beispielquelle", "https://example.invalid/source")
    private val ready = WordLookupUiState.Ready(meaning.word, meaning.contextSentence, meaning)
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.wordSaveFrames")?.let(::File) ?: return
        check(out.isDirectory || out.mkdirs())
        compose.runOnIdle {
            val base = compose.activity.window.decorView
            val view = WindowInspector.getGlobalWindowViews().last { it !== base && it.width > 0 && it.height > 0 }
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }

    @Test fun failedLocalWriteKeepsTheMeaningAndRetriesOnlyTheSameSense() {
        // The sheet owns a separate Android dialog window, which reads real
        // window resources rather than only the parent composition's density.
        compose.runOnIdle { RuntimeEnvironment.setFontScale(2f) }
        val state = mutableStateOf<WordLookupUiState>(ready)
        val writes = arrayListOf<TappedWordSaveAttempt>()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    WordMeaningSheet(state.value, onSave = {
                        TappedWordSaveAttempt.begin(7, state.value)?.let { attempt ->
                            writes += attempt
                            state.value = attempt.pending
                        }
                    }, onDismiss = { state.value = WordLookupUiState.Idle })
                }
            }
        }
        node("word_save_action").performScrollTo().performClick()
        node("word_save_action").performScrollTo().assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(1, writes.size)
            assertNull(TappedWordSaveAttempt.begin(7, state.value))
            state.value = requireNotNull(writes.single().finish(7, state.value, Result.Failed("Das Wort konnte nicht gespeichert werden.")))
            assertSame(meaning, (state.value as WordLookupUiState.Ready).meaning)
        }
        node("word_save_action").performScrollTo().assertTextContains("Erneut speichern").assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        node("word_save_error").assertIsDisplayed().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(2f, layouts.single().layoutInput.density.fontScale)
        snap("01-word-save-retry-200")
        node("word_save_action").performClick()
        compose.runOnIdle {
            assertEquals(2, writes.size)
            assertSame(meaning, writes.last().pending.meaning)
            assertNull(writes.first().finish(7, state.value, Result.Saved))
            state.value = requireNotNull(writes.last().finish(7, state.value, Result.Saved))
        }
        val receipt = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("In deinem Wortschatz ✓").performScrollTo().assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(receipt) }
        assertEquals(2f, receipt.single().layoutInput.density.fontScale)
        assertEquals("In deinem Wortschatz ✓".length, receipt.single().let { it.getLineEnd(it.lineCount - 1, visibleEnd = true) })
        node("word_save_error").assertDoesNotExist()
        snap("02-word-save-confirmed-200")
    }

    @Test fun lateOrCancelledWriteCannotMarkAnotherLookupSaved() {
        val attempt = requireNotNull(TappedWordSaveAttempt.begin(4, ready))
        assertNull(attempt.finish(5, attempt.pending, Result.Saved))
        assertNull(attempt.finish(4, ready.copy(saving = true), Result.Saved))
        assertNull(attempt.finish(4, WordLookupUiState.Idle, Result.Saved))
        val cancelled = requireNotNull(attempt.finish(4, attempt.pending, Result.Cancelled))
        assertFalse(cancelled.saving)
        assertFalse(cancelled.saved)
        assertSame(meaning, cancelled.meaning)
    }
}
