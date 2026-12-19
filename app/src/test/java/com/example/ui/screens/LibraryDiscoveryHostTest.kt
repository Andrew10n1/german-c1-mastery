package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class LibraryDiscoveryHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val loading = mutableStateOf(false)
    private val error = mutableStateOf<String?>(null)
    private val bookmarks = mutableStateOf<List<GermanLearningResource>>(emptyList())
    private var retries = 0
    private val wordsOpened = mutableListOf<String>()
    private val sourcesOpened = mutableListOf<String>()
    private val entries = (1..6).map { number ->
        val term = if (number == 6) "nachvollziehbar" else "Vokabel $number"
        SavedWordReviewItem(SavedWordSenseEntity(id = "w$number", senseKey = "s$number", word = term, lemma = term,
            meaningDe = "Bedeutung $number", translation = "Erklärung $number", targetLanguage = "de", registerDe = "neutral",
            exampleDe = "Beispiel $number", contextSentence = "Mein Kontext $number", sourceTitle = "Quelle $number",
            sourceUrl = null, provenance = "test", createdAt = 0L), nextReviewAt = null)
    }
    private val article = GermanLearningResource(id = "saved", title = "Wem gehört der öffentliche Raum?",
        sourceName = "Archiv", url = "https://example.invalid/article", format = GermanResourceFormat.ARTICLE,
        summaryDe = "Eine gespeicherte Quelle.", publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "")
    private fun node(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true)
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.libraryFrames")?.let(::File) ?: return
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
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    BibliothekScreen(entries, bookmarks.value, dueReviewCount = 0,
                        onOpenWord = { word, _, _, _ -> wordsOpened += word }, onReviewWords = { },
                        onOpenResource = { sourcesOpened += it.id }, onOpenReadingRoom = { }, onExploreMore = { },
                        onRetry = { retries++ }, recommendationsLoading = loading.value, recommendationsError = error.value)
                }
            }
        }
        settle()
    }
    private fun settle() {
        compose.waitForIdle()
        repeat(3) { compose.mainClock.advanceTimeBy(550); compose.waitForIdle() }
    }
    private fun tab(i: Int) { node("library_filter_$i").performScrollTo().performClick(); settle() }

    @Test fun discoveryRefreshCannotHideSavedWordsOrBookmarks() {
        loading.value = true
        bookmarks.value = listOf(article)
        show()
        node("library_word_w1").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("Vokabel 1"), wordsOpened)
        tab(1)
        compose.runOnIdle { loading.value = false; error.value = "Feed nicht erreichbar" }
        settle()
        node("library_recommendations_status").assertDoesNotExist()
        node("library_source_saved").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("saved"), sourcesOpened)
        snap("02-saved-source-200")
    }

    @Test fun missingOptionalFeedHasItsOwnRetryAndDoesNotResetWordSearch() {
        loading.value = true
        show()
        node("library_words_search").performScrollTo().performTextInput("nachvollziehbar")
        settle()
        node("library_word_w1").assertDoesNotExist()
        tab(1)
        node("library_recommendations_status").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { loading.value = false; error.value = "Feed fehlt" }
        settle()
        node("library_recommendations_status").performScrollTo().assertIsDisplayed()
        node("library_recommendations_retry").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, retries)
        snap("01-discovery-optional-error-200")
        tab(0)
        node("library_words_search").assertTextContains("nachvollziehbar")
        node("library_word_w1").assertDoesNotExist()
        node("library_word_w6").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("nachvollziehbar"), wordsOpened)
    }
}
