package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticle
import com.example.ui.ArticleReaderUiState
import com.example.ui.components.LocalInAppWebArticleEnabled
import com.example.ui.components.WordLookupUiState
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class ArticleReturnHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val source = GermanLearningResource(id = "reading-fixture", title = "Eine ruhige Frage zum Leben in der Stadt",
        sourceName = "Beispielredaktion", url = "https://example.invalid/reader", format = GermanResourceFormat.ARTICLE,
        summaryDe = "", publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "")
    private val ready = ArticleReaderUiState.Ready(NativeArticle(source.title,
        (1..10).joinToString("\n\n") { "Absatz $it. Die Stadt verändert sich, wenn ihre Bewohner die Wege neu entdecken." },
        source.url), source)
    private val state = mutableStateOf<ArticleReaderUiState>(ready)
    private var closed = 0
    private val original = arrayListOf<String>()
    private val story = arrayListOf<String>()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.readerReturnFrames")?.let(::File) ?: return
        check(dir.isDirectory || dir.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(dir, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
    private fun show() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f),
                LocalSonareReveal provides false, LocalInAppWebArticleEnabled provides false) {
                GermanC1Theme {
                    ArticleReaderOverlay(state = state.value, wordLookupState = WordLookupUiState.Idle,
                        onWordTapped = { _, _, _, _ -> }, onSaveTappedWord = {}, onDismissWordSheet = {},
                        onClose = { closed++; state.value = ArticleReaderUiState.Idle },
                        onOpenOriginal = { original += it }, onOpenSourceStory = { story += it })
                }
            }
        }
        compose.waitForIdle()
    }
    private fun back() = compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test fun allLargeTextActionsFitAndBackClosesTheContextBeforeTheExactArticle() {
        show()
        listOf("article_close_btn", "article_context_btn", "article_open_original_btn", "article_source_story_btn").forEach {
            node(it).assertHeightIsAtLeast(48.dp).assertIsDisplayed()
        }
        snap("01-reader-actions-200")
        node("article_art_provenance").performScrollTo().assertTextContains("APP-GRAFIK · NICHT VOM ANBIETER").assertIsDisplayed()
        node("article_art_credit").performScrollTo().assertIsDisplayed()
        snap("03-reader-credit-200")
        node("article_open_original_btn").performClick()
        node("article_source_story_btn").performClick()
        assertEquals(listOf(source.url), original)
        assertEquals(listOf(source.id), story)
        node("article_context_btn").performClick()
        node("article_context_drawer").assertIsDisplayed()
        back()
        node("article_context_drawer").assertDoesNotExist()
        node("article_close_btn").assertIsDisplayed()
        assertEquals(0, closed)
        back()
        node("article_close_btn").assertDoesNotExist()
        assertEquals(1, closed)
    }

    @Test fun failedFullTextKeepsTheOriginalActionWithoutAttributingTheFailureToARestriction() {
        state.value = ArticleReaderUiState.Failed("Verbindung fehlgeschlagen", source)
        show()
        compose.onNodeWithText("Der Volltext konnte in Sonare nicht geladen werden.").performScrollTo().assertIsDisplayed()
        node("article_failed_open_original_btn").performScrollTo().assertTextContains("Original öffnen").performClick()
        assertEquals(listOf(source.url), original)
        snap("02-reader-failure-200")
        back()
        assertEquals(1, closed)
    }
}
