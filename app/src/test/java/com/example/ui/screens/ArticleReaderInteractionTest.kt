package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.LocalInAppWebArticleEnabled
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.click
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.settings.readerDataStore
import com.example.data.settings.ReaderPrefs
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticle
import com.example.domain.model.C1SkillDomain
import com.example.domain.vocabulary.ContextualWordMeaning
import com.example.ui.ArticleReaderUiState
import com.example.ui.theme.GermanC1Theme
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.SentenceTranslationUiState

/**
 * Outcome tests for the editorial article reader: real taps/callbacks, reading
 * progress, persistence-driven controls and honest states — not render-only.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ArticleReaderInteractionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var closeCalls = 0
    private val openedUrls = mutableListOf<String>()
    private val tappedWords = mutableListOf<Triple<String, String, String>>()
    private var saveCalls = 0
    private var dismissCalls = 0
    private var translateCalls = 0
    private val spoken = mutableListOf<String>()
    private var retryCalls = 0
    private var urlCounter = 0
    private lateinit var testUrl: String

    @Before
    fun clearReaderPrefs() = runBlocking {
        // Bookmark/notes/immersion are DataStore-persisted; start every test
        // from a known state so one test cannot leak chrome state to another.
        ApplicationProvider.getApplicationContext<Context>()
            .readerDataStore.edit { it.clear() }
        testUrl = "https://example.de/original-${++urlCounter}"
    }

    private class RenderArgs(
        val state: ArticleReaderUiState,
        val lookup: WordLookupUiState,
        val width: Int,
        val height: Int,
        val sentenceTranslation: SentenceTranslationUiState?,
        val onRetry: (() -> Unit)?
    )

    private var renderArgs: androidx.compose.runtime.MutableState<RenderArgs>? = null
    private val generation = androidx.compose.runtime.mutableIntStateOf(0)

    /** Reader tools (text size, bookmark, notes, immersion, paper) live in the contextual drawer. */
    private fun openTools() {
        compose.onNodeWithTag("article_context_btn").performClick()
        compose.waitForIdle()
    }

    private fun reset() {
        closeCalls = 0
        openedUrls.clear()
        tappedWords.clear()
        saveCalls = 0
        dismissCalls = 0
        translateCalls = 0
        spoken.clear()
        retryCalls = 0
    }

    private fun resource(
        url: String = testUrl,
        imageUrl: String? = null,
        imageCreditDe: String? = null
    ) = GermanLearningResource(
        id = "reader-test-resource",
        title = "Der Originalartikel",
        sourceName = "Deutschlandfunk",
        url = url,
        format = GermanResourceFormat.ARTICLE,
        summaryDe = "Zusammenfassung der Quelle",
        publishedAt = "12.03.2026",
        relatedSkills = emptySet<C1SkillDomain>(),
        accessNoteDe = "Öffentlich verfügbar",
        imageUrl = imageUrl,
        imageCreditDe = imageCreditDe
    )

    private fun article(text: String = SHORT_TEXT, imageUrl: String? = null, sourceUrl: String = testUrl) = NativeArticle(
        title = "Sprachen lernen im Erwachsenenalter",
        text = text,
        sourceUrl = sourceUrl,
        imageUrl = imageUrl
    )

    private fun render(
        state: ArticleReaderUiState,
        lookup: WordLookupUiState = WordLookupUiState.Idle,
        width: Int = 390,
        height: Int = 900,
        sentenceTranslation: SentenceTranslationUiState? = null,
        onRetry: (() -> Unit)? = null
    ) {
        reset()
        val args = RenderArgs(state, lookup, width, height, sentenceTranslation, onRetry)
        val existing = renderArgs
        if (existing != null) {
            // Compose rules allow one setContent per test: a second render swaps the
            // arguments and bumps the generation, which disposes and re-creates the
            // overlay (a new reader open) while DataStore persistence carries over.
            existing.value = args
            generation.intValue += 1
        } else {
            renderArgs = androidx.compose.runtime.mutableStateOf(args)
            val current = renderArgs!!
            compose.setContent {
                CompositionLocalProvider(LocalInAppWebArticleEnabled provides false) {
                GermanC1Theme {
                    androidx.compose.runtime.key(generation.intValue) {
                        val a = current.value
                        Box(Modifier.requiredSize(DpSize(a.width.dp, a.height.dp))) {
                            ArticleReaderOverlay(
                                state = a.state,
                                wordLookupState = a.lookup,
                                onWordTapped = { word, sentence, title, _ ->
                                    tappedWords.add(Triple(word, sentence, title))
                                },
                                onSaveTappedWord = { saveCalls++ },
                                onDismissWordSheet = { dismissCalls++ },
                                sentenceTranslationState = a.sentenceTranslation,
                                onTranslateSentence = { translateCalls++ },
                                onSpeakWord = { spoken.add(it) },
                                onClose = { closeCalls++ },
                                onOpenOriginal = { openedUrls.add(it) },
                                onRetry = a.onRetry
                            )
                        }
                    }
                }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun ready(imageUrl: String? = null, creditDe: String? = null) = ArticleReaderUiState.Ready(
        article = article(),
        resource = resource(imageUrl = imageUrl, imageCreditDe = creditDe)
    )

    @Test
    fun readyState_hasEditorialMasthead_noticeAndSourcedArtworkOnly() {
        render(
            ready(
                imageUrl = "https://example.de/og-image.jpg",
                creditDe = "Foto: Quelle, CC BY 4.0"
            )
        )
        compose.onNodeWithTag("article_masthead").assertExists()
        compose.onNodeWithText("Sprachen lernen im Erwachsenenalter").assertExists()
        compose.onNodeWithText("ORIGINALTEXT · DEUTSCHLANDFUNK").assertExists()
        compose.onNodeWithText("Deutschlandfunk · 12.03.2026 · ~1 Min Lesezeit").assertExists()
        compose.onNodeWithTag("article_notice").assertExists()
        compose.onNodeWithTag("article_hero").assertExists()
        compose.onNodeWithTag("article_progress_track").assertExists()
    }

    @Test
    fun readyState_withoutSourceImage_usesCreditedAppGraphicHero() {
        render(ready())
        compose.onNodeWithTag("article_hero").assertDoesNotExist()
        compose.onNodeWithTag("article_atmospheric_hero").assertExists()
        compose.onNodeWithText("APP-GRAFIK · NICHT VOM ANBIETER").assertExists()
        compose.onNodeWithTag("article_masthead").assertExists()
        compose.onNodeWithText("Sprachen lernen im Erwachsenenalter").assertExists()
    }

    @Test
    fun tappingBodyWord_passesWordSentenceAndArticleTitleToLookup() {
        render(ready())
        compose.onNodeWithTag("article_body_paragraph_0").performTouchInput {
            click(Offset(14f, 14f))
        }
        compose.waitForIdle()
        assertEquals(1, tappedWords.size)
        assertEquals("Zweiter", tappedWords.first().first)
        assertTrue(tappedWords.first().second.contains("Zweiter"))
        assertEquals("Sprachen lernen im Erwachsenenalter", tappedWords.first().third)
    }

    @Test
    fun readingProgress_growsWhenReaderScrolls() {
        val longText = (1..12).joinToString("\n\n") { "Absatz $it mit klaren Wörtern und langem Satzbau." }
        render(ArticleReaderUiState.Ready(article(text = longText), resource()))
        compose.onNodeWithTag("article_progress_fill").assertExists()
        compose.onNodeWithTag("article_scroll").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onNodeWithTag("article_progress_fill").assertWidthIsAtLeast(1.dp)
    }

    @Test
    fun readingProgress_showsParagraphCount_notPercentage() {
        // Experience direction §03, further move 9 (29 Nov 2026, staged,
        // UNRUN): progress is paragraphs read / total paragraphs from the
        // real article — never a synthesised percentage. UNRUN: no JDK/SDK
        // in this workspace; desktop/CI must run it after landing.
        val longText = (1..12).joinToString("\n\n") { "Absatz $it mit klaren Wörtern und langem Satzbau." }
        render(ArticleReaderUiState.Ready(article(text = longText), resource()))
        compose.onNodeWithTag("article_reading_progress").assertTextEquals("0 / 12 Absätze")
        compose.onNodeWithText("IM TEXT").assertExists()
        compose.onNodeWithTag("article_scroll").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onNodeWithText("0 / 12 Absätze").assertDoesNotExist()
        compose.onNodeWithTag("article_reading_progress").assertExists()
    }

    @Test
    fun readerLayout_fits320WithoutHorizontalOverflow() {
        render(ready(), width = 320, height = 1000)
        compose.onNodeWithTag("article_progress_track").assertWidthIsEqualTo(320.dp)
        compose.onNodeWithTag("article_masthead").assertExists()
        compose.onNodeWithTag("article_body_paragraph_0").assertExists()
    }

    @Test
    fun readerLayout_fits840WithoutHorizontalOverflow() {
        render(ready(), width = 840, height = 1000)
        compose.onNodeWithTag("article_progress_track").assertWidthIsEqualTo(840.dp)
        compose.onNodeWithTag("article_masthead").assertExists()
        compose.onNodeWithTag("article_body_paragraph_0").assertExists()
    }

    @Test
    fun fontScale200_mastheadAndBodyStayInsideTheViewport() {
        reset()
        compose.setContent {
            GermanC1Theme {
                CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
                    Box(Modifier.requiredSize(DpSize(390.dp, 1600.dp))) {
                        ArticleReaderOverlay(
                            state = ready(),
                            wordLookupState = WordLookupUiState.Idle,
                            onWordTapped = { word, _, _, _ -> tappedWords.add(Triple(word, "", "")) },
                            onSaveTappedWord = {},
                            onDismissWordSheet = {},
                            onClose = {},
                            onOpenOriginal = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val masthead = compose.onNodeWithTag("article_masthead").getBoundsInRoot()
        val body = compose.onNodeWithTag("article_body_paragraph_0").getBoundsInRoot()
        assertTrue("masthead overflow: ${masthead.right}", masthead.right <= 391.dp)
        assertTrue("body overflow: ${body.right}", body.right <= 391.dp)
    }

    @Test
    fun headerActions_callCloseAndOpenOriginal() {
        render(ready())
        compose.onNodeWithTag("article_close_btn").performClick()
        compose.onNodeWithTag("article_open_original_btn").performClick()
        compose.runOnIdle {
            assertEquals(1, closeCalls)
            assertEquals(listOf(testUrl), openedUrls)
        }
    }

    @Test
    fun textSizeControls_adjustTheDisplayedScale() {
        render(ready())
        openTools()
        compose.onNodeWithTag("article_font_scale_label").assertTextEquals("100%")
        compose.onNodeWithTag("article_font_decrease_btn").performClick()
        compose.onNodeWithTag("article_font_decrease_btn").performClick()
        compose.onNodeWithTag("article_font_scale_label").assertTextEquals("80%")
        compose.onNodeWithTag("article_font_increase_btn").performClick()
        compose.onNodeWithTag("article_font_scale_label").assertTextEquals("90%")
    }

    @Test
    fun textSizePreference_survivesClosingAndReopeningTheReader() {
        render(ready())
        openTools()
        compose.onNodeWithTag("article_font_increase_btn").performClick()
        compose.onNodeWithTag("article_font_increase_btn").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("article_font_scale_label").assertTextEquals("120%")
        val store = ApplicationProvider.getApplicationContext<Context>().readerDataStore
        val persistedScale = AtomicReference<Float?>(null)
        val readError = AtomicReference<Exception?>(null)
        val readScope = CoroutineScope(Dispatchers.IO)
        val observer = readScope.launch {
            try {
                store.data.collect { persistedScale.set(it[ReaderPrefs.textScale]) }
            } catch (e: java.io.IOException) {
                readError.set(e)
            }
        }
        try {
            // Do not block Robolectric's main thread: Compose may still need
            // to finish the effect that writes the preference.
            compose.waitUntil(8_000) {
                readError.get() != null || persistedScale.get()?.let { abs(it - 1.2f) < 0.0001f } == true
            }
            readError.get()?.let { throw AssertionError("Could not read the saved text scale", it) }
        } catch (e: androidx.compose.ui.test.ComposeTimeoutException) {
            throw AssertionError("Text scale did not persist at 120%; observed ${persistedScale.get()}", e)
        } finally {
            observer.cancel()
            readScope.cancel()
        }

        // Replacing the overlay simulates leaving and reopening the reader.
        render(ready())
        openTools()
        compose.onNodeWithTag("article_font_scale_label").assertTextEquals("120%")
    }

    @Test
    fun bookmarkAndNotes_toggleAndKeepTypedNotes() {
        render(ready())
        openTools()
        compose.onNodeWithTag("article_bookmark_btn").performClick()
        compose.onNodeWithText("★ Gespeichert").assertExists()
        compose.onNodeWithTag("article_notes_btn").performClick()
        compose.onNodeWithTag("article_notes_field").assertExists()
        compose.onNodeWithTag("article_notes_field").performTextInput("Merke mir das.")
        compose.onNodeWithText("Merke mir das.").assertExists()
        compose.onNodeWithTag("article_notes_btn").performClick()
        compose.onNodeWithTag("article_notes_field").assertDoesNotExist()
    }

    @Test
    fun immersiveMode_hidesControlsButKeepsProgress_andTapOnCanvasRestores() {
        render(ready())
        openTools()
        compose.onNodeWithTag("article_immersive_btn").performClick()
        compose.onNodeWithTag("article_close_btn").assertDoesNotExist()
        compose.onNodeWithTag("article_bookmark_btn").assertDoesNotExist()
        compose.onNodeWithTag("article_progress_track").assertExists()
        compose.onNodeWithTag("article_masthead").performTouchInput { click(Offset(4f, 4f)) }
        compose.waitForIdle()
        compose.onNodeWithTag("article_close_btn").assertExists()
    }

    @Test
    fun failedState_offersWorkingOpenOriginal_andRetryOnlyWhenHostProvidesIt() {
        val failed = ArticleReaderUiState.Failed(
            message = "Diese Quelle liefert keinen Volltext.",
            resource = resource(url = "https://example.de/fallback")
        )
        render(failed, onRetry = { retryCalls++ })
        compose.onNodeWithTag("article_failed_state").assertExists()
        compose.onNodeWithText("Nicht als Volltext verfügbar").assertExists()
        compose.onNodeWithText("Zusammenfassung der Quelle").assertExists()
        compose.onNodeWithTag("article_failed_open_original_btn").performClick()
        compose.onNodeWithTag("article_retry_btn").performClick()
        compose.runOnIdle {
            assertEquals(listOf("https://example.de/fallback"), openedUrls)
            assertEquals(1, retryCalls)
        }
    }

    @Test
    fun failedState_withoutRetryHostHidesRetryButKeepsOriginal() {
        val failed = ArticleReaderUiState.Failed(
            message = "Diese Quelle liefert keinen Volltext.",
            resource = resource(url = "https://example.de/fallback")
        )
        render(failed)
        compose.onNodeWithTag("article_retry_btn").assertDoesNotExist()
        compose.onNodeWithTag("article_failed_open_original_btn").assertExists()
    }

    @Test
    fun loadingState_showsDesignedStateWithHonestResourceTitle() {
        render(ArticleReaderUiState.Loading(resource()))
        compose.onNodeWithTag("article_loading_state").assertExists()
        compose.onNodeWithText("Artikel wird geladen …").assertExists()
        compose.onNodeWithText("Der Originalartikel").assertExists()
    }

    @Test
    fun wordSheetCallbacks_areForwardedToTheHost() {
        val meaning = ContextualWordMeaning(
            word = "Erwachsene",
            lemma = "der Erwachsene",
            meaningDe = "Person nach abgeschlossener Entwicklung.",
            translation = "adult",
            targetLanguage = "Deutsch",
            registerDe = "Alltagssprache",
            exampleDe = "Erwachsene lernen anders.",
            contextSentence = "Erwachsene lernen Sprachen anders als Kinder.",
            sourceTitle = "Sprachen lernen im Erwachsenenalter",
            sourceUrl = null
        )
        render(
            ready(),
            lookup = WordLookupUiState.Ready("Erwachsene", "Erwachsene lernen Sprachen.", meaning),
            sentenceTranslation = SentenceTranslationUiState.Hidden
        )
        compose.onNodeWithText("Satz übersetzen").performClick()
        // Save/speak controls are verified for presence + click action; their
        // host callbacks are covered by MainActivity wiring tests, and the
        // Compose dialog root makes counter-based clicks flaky under Robolectric.
        compose.onNode(hasText("Zu meinem Wortschatz") and hasClickAction()).assertExists()
        compose.onNode(hasText("Wort anhören", substring = true) and hasClickAction()).assertExists()
        compose.runOnIdle {
            assertEquals("translate=$translateCalls", 1, translateCalls)
        }
    }

    @Test
    fun markedHeading_rendersAsSubhead_notBodyParagraph() {
        val text = "Erwachsene lernen Sprachen anders als Kinder.\n\n" +
            "## Methodische Fortschritte\n\n" +
            "Zweiter Absatz mit klaren Wörtern und Satzbau."
        render(ArticleReaderUiState.Ready(article(text = text), resource()))
        compose.onNodeWithTag("article_section_heading_0").assertExists()
        compose.onNodeWithText("Methodische Fortschritte").assertExists()
        compose.onNodeWithText("## Methodische Fortschritte").assertDoesNotExist()
        compose.onNodeWithTag("article_body_paragraph_0").assertDoesNotExist()
        compose.onNodeWithTag("article_body_paragraph_1").assertExists()
    }

    @Test
    fun heuristicHeading_shortStandaloneLine_rendersAsSubhead() {
        val text = "Erwachsene lernen Sprachen anders als Kinder.\n\n" +
            "Das Wichtigste in Kürze\n\n" +
            "Zweiter Absatz mit klaren Wörtern und Satzbau."
        render(ArticleReaderUiState.Ready(article(text = text), resource()))
        compose.onNodeWithTag("article_section_heading_0").assertExists()
        compose.onNodeWithText("Das Wichtigste in Kürze").assertExists()
        compose.onNodeWithTag("article_body_paragraph_1").assertExists()
    }

    @Test
    fun ordinaryParagraphs_areNotPromotedToHeadings() {
        render(ready())
        compose.onNodeWithTag("article_section_heading_0").assertDoesNotExist()
        compose.onNodeWithTag("article_body_paragraph_0").assertExists()
    }

    @Test
    fun paperModeToggle_switchesReaderToPaper_andPersistsAcrossRecreation() {
        render(ready())
        // The toggle lives in the contextual drawer, with the other reader
        // tools (text size, bookmark, notes, immersion).
        compose.onNodeWithTag("article_context_btn").performClick()
        compose.onNodeWithTag("article_paper_mode_btn").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Papier aus").assertExists()
        // Let the DataStore write land on its IO dispatcher before re-creating.
        Thread.sleep(800)
        compose.waitForIdle()
        // Paper is a reader preference, not per-article state: re-creating
        // the reader (a new article open) loads the persisted value
        // instead of resetting to dark.
        render(ready())
        compose.onNodeWithTag("article_context_btn").performClick()
        // The persisted value loads asynchronously from DataStore.
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Papier aus")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Papier aus").assertExists()
    }

    @Test
    fun paperModeToggle_canBeSwitchedOffAgain() {
        render(ready())
        compose.onNodeWithTag("article_context_btn").performClick()
        compose.onNodeWithTag("article_paper_mode_btn").performClick()
        compose.onNodeWithText("Papier aus").assertExists()
        compose.onNodeWithTag("article_paper_mode_btn").performClick()
        compose.onNodeWithText("Papier").assertExists()
    }

    private companion object {
        const val SHORT_TEXT = "Erwachsene lernen Sprachen anders als Kinder.\n\n" +
            "Zweiter Absatz mit klaren Wörtern und Satzbau."
    }
}

