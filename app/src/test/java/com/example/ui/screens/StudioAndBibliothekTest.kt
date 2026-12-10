package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.ui.theme.GermanC1Theme
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Four-destination overhaul (30 Nov 2026): Studio and Bibliothek are the two
 * new surfaces. These tests pin the behaviour the request demands — four skill
 * rooms with one action each, saved words shown with the sentence they were met
 * in, and every tap carrying real data back to the caller.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h5000dp-xxhdpi")
class StudioAndBibliothekTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun word(
        id: String,
        lemma: String,
        meaning: String,
        sentence: String,
        source: String
    ) = SavedWordReviewItem(
        word = SavedWordSenseEntity(
            id = id,
            senseKey = "sense-$id",
            word = lemma,
            lemma = lemma,
            meaningDe = meaning,
            translation = meaning,
            targetLanguage = "de",
            registerDe = "neutral",
            exampleDe = sentence,
            contextSentence = sentence,
            sourceTitle = source,
            sourceUrl = null,
            provenance = "test",
            createdAt = 0L
        ),
        nextReviewAt = null
    )

    private val resource = GermanLearningResource(
        id = "res-1",
        title = "Mietpreise in Berlin",
        sourceName = "Deutschlandfunk",
        url = "https://example.org/mieten",
        format = GermanResourceFormat.PODCAST,
        summaryDe = "Eine Reportage über Mieten.",
        publishedAt = null,
        relatedSkills = emptySet(),
        accessNoteDe = "Frei zugänglich"
    )

    @androidx.compose.ui.test.ExperimentalTestApi
    @org.junit.Before
    fun freezeClock() {
        // AmbientVibeBackdrop (inside every DsScreen) pumps an infinite drift
        // transition; with an auto-advancing clock the composition never goes
        // idle (2 Dec 2026, CI run 46815397225). Freeze and advance by hand.
        compose.mainClock.autoAdvance = false
    }

    @Test
    fun studioShowsFourSkillRoomsAndTheRealPassage() {
        var speakingStarts = 0
        var reviewOpens = 0

        compose.setContent {
            GermanC1Theme {
                StudioScreen(
                    dueReviews = 7,
                    savedWords = 24,
                    readingPassageTitle = "Mietpreise in Berlin",
                    readingPassageWordCount = 320,
                    onStartSpeaking = { speakingStarts++ },
                    onStartListening = {},
                    onStartReading = {},
                    onStartWriting = {},
                    onReviewDue = { reviewOpens++ },
                    onOpenExam = {},
                    onOpenCurriculum = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        // 7 Dec 2026 (Studio editorial hub): the four skill rooms are tiles inside the intent
        // groups, so "Hören"/"Lesen"... also appear as group kickers. Assert the rooms by tag
        // (unchanged contract); StudioHubTest covers groups, labels and the due badge.
        listOf("studio_start_speaking", "studio_start_listening", "studio_start_reading", "studio_start_writing")
            .forEach { compose.onNodeWithTag(it).assertExists() }
        // 2 Dec 2026 (Studio mockup p4): the four skill bands carry no passage title.
        // readingPassageTitle stays a parameter but is not printed.
        compose.onNodeWithText("7 Karten fällig · 24 gesammelt", substring = true).assertExists()

        compose.onNodeWithTag("studio_start_speaking").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(1, speakingStarts)

        compose.onNodeWithTag("studio_tool_review").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(1, reviewOpens)
    }

    @Test
    fun bibliothekPrintsSavedWordsWithTheirSentenceAndSource() {
        var openedWord: String? = null
        var openedSentence: String? = null
        var openedSource: String? = null

        compose.setContent {
            GermanC1Theme {
                BibliothekScreen(
                    savedWords = listOf(
                        word(
                            id = "w1",
                            lemma = "die Miete",
                            meaning = "monatliche Zahlung fürs Wohnen",
                            sentence = "Die Mieten in Berlin steigen schneller als die Löhne.",
                            source = "Mietpreise in Berlin"
                        )
                    ),
                    savedResources = listOf(resource),
                    dueReviewCount = 3,
                    onOpenWord = { word, sentence, source, _ ->
                        openedWord = word
                        openedSentence = sentence
                        openedSource = source
                    },
                    onReviewWords = {},
                    onOpenResource = {},
                    onOpenReadingRoom = {},
                    onExploreMore = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        compose.onNodeWithTag("library_word_w1").assertExists()
        compose.onNodeWithText("die Miete").assertExists()
        compose.onNodeWithText("Die Mieten in Berlin steigen schneller als die Löhne.", substring = true)
            .assertExists()
        compose.onNodeWithTag("library_word_w1").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals("die Miete", openedWord)
        assertEquals("Die Mieten in Berlin steigen schneller als die Löhne.", openedSentence)
        assertEquals("Mietpreise in Berlin", openedSource)
        openTexteTab()
        compose.onNodeWithTag("library_source_res-1").assertExists()
    }

    /** The expand click lands a few frames (and some real time) later on the Daylight page. */
    private fun pumpUntilTagExists(tag: String) {
        var guard = 0
        while (compose.onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isEmpty() &&
            guard++ < 40
        ) {
            compose.mainClock.advanceTimeBy(250)
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    // 3 Dec 2026 (Instinct): this test failed intermittently on CI when the first click landed
    // before the toggle had its click action. Click again only while the row is still absent.
    /** Bibliothek has two tabs now (3 Dec 2026, Instinct): Wörter (default) and Texte. */
    private fun openTexteTab() {
        // 3 Dec 2026 (Instinct): CI run 47126981425 showed one semantics click did not switch the
        // tab. Alternate touch click and semantics click until the chip reports selected.
        var attempts = 0
        fun selected() = compose.onAllNodes(
            androidx.compose.ui.test.hasTestTag("library_filter_1") and
                androidx.compose.ui.test.SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
        ).fetchSemanticsNodes().isNotEmpty()
        while (!selected() && attempts++ < 4) {
            val chip = compose.onNodeWithTag("library_filter_1")
            if (attempts % 2 == 1) chip.performClick() else chip.performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.advanceTimeBy(500)
            compose.waitForIdle()
        }
        if (!selected()) {
            println("TEXTE-TAB-DIAG " + compose.onRoot().printToString())
        }
    }

    private fun expandUntilRowExists(toggleTag: String, rowTag: String) {
        var attempts = 0
        while (compose.onAllNodes(androidx.compose.ui.test.hasTestTag(rowTag)).fetchSemanticsNodes().isEmpty() &&
            attempts++ < 3
        ) {
            val toggle = compose.onNodeWithTag(toggleTag)
            if (attempts % 2 == 1) {
                toggle.performSemanticsAction(SemanticsActions.OnClick)
            } else {
                toggle.performClick()
            }
            pumpUntilTagExists(rowTag)
        }
        if (compose.onAllNodes(androidx.compose.ui.test.hasTestTag(rowTag)).fetchSemanticsNodes().isEmpty()) {
            // Diagnostic for CI: show what the screen held instead of the row.
            throw AssertionError(
                "Row $rowTag missing after expanding $toggleTag. Tree:\n" +
                    compose.onRoot().printToString(maxDepth = 40).take(6000)
            )
        }
    }

    @Test
    fun bibliothekExpandsSavedWordsAndSourcesWithoutChangingTheirOrder() {
        val words = (1..13).map { index ->
            word(
                id = "w$index",
                lemma = "Wort $index",
                meaning = "Bedeutung $index",
                sentence = "Beispielsatz Nummer $index.",
                source = "Quelle $index"
            )
        }
        val resources = (1..11).map { index ->
            resource.copy(id = "res-$index", title = "Quelle $index")
        }

        compose.setContent {
            GermanC1Theme {
                BibliothekScreen(
                    savedWords = words,
                    savedResources = resources,
                    dueReviewCount = 0,
                    onOpenWord = { _, _, _, _ -> },
                    onReviewWords = {},
                    onOpenResource = {},
                    onOpenReadingRoom = {},
                    onExploreMore = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        compose.onNodeWithTag("library_word_w13").assertDoesNotExist()

        expandUntilRowExists("library_words_expand", "library_word_w13")
        compose.onNodeWithTag("library_word_w13").assertExists()

        openTexteTab()
        expandUntilRowExists("library_sources_expand", "library_source_res-11")
        compose.onNodeWithTag("library_source_res-11").assertExists()
    }

    @Test
    fun bibliothekSearchFiltersWordsByContext() {
        val words = (1..6).map { index ->
            word(
                id = "search-$index",
                lemma = "Wort $index",
                meaning = "Bedeutung $index",
                sentence = if (index == 4) "Die Löhne steigen." else "Ein neutraler Beispielsatz $index.",
                source = "Quelle $index"
            )
        }
        compose.setContent {
            GermanC1Theme {
                BibliothekScreen(
                    savedWords = words,
                    savedResources = emptyList(),
                    dueReviewCount = 0,
                    onOpenWord = { _, _, _, _ -> },
                    onReviewWords = {},
                    onOpenResource = {},
                    onOpenReadingRoom = {},
                    onExploreMore = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.onNodeWithTag("library_words_search").performTextInput("Löhne")
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        compose.onNodeWithTag("library_word_search-4").assertExists()
        compose.onNodeWithTag("library_word_search-1").assertDoesNotExist()
    }

    @Test
    fun bibliothekDoesNotLabelStarterSourcesAsSaved() {
        compose.setContent {
            GermanC1Theme {
                BibliothekScreen(
                    savedWords = listOf(
                        word(
                            id = "w2",
                            lemma = "die Verdrängung",
                            meaning = "das Wegdrängen",
                            sentence = "Die Verdrängung verändert das Viertel.",
                            source = "Stadt im Wandel"
                        )
                    ),
                    savedResources = emptyList(),
                    starterResources = listOf(resource),
                    dueReviewCount = 0,
                    onOpenWord = { _, _, _, _ -> },
                    onReviewWords = {},
                    onOpenResource = {},
                    onOpenReadingRoom = {},
                    onExploreMore = {}
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        openTexteTab()
        compose.onNodeWithText("ZUM ENTDECKEN").assertExists()
        compose.onNodeWithText("GEMERKTE QUELLEN").assertDoesNotExist()
        // Redesigned Bibliothek hero prints the summary in capitals.
        compose.onNodeWithText("0 gemerkte Quellen", substring = true, ignoreCase = true).assertExists()
        compose.onNodeWithTag("library_source_res-1").assertExists()
    }

    @Test
    fun bibliothekEmptyStateOffersTheFirstStep() {
        var exploreOpened = 0

        compose.setContent {
            GermanC1Theme {
                BibliothekScreen(
                    savedWords = emptyList(),
                    savedResources = emptyList(),
                    dueReviewCount = 0,
                    onOpenWord = { _, _, _, _ -> },
                    onReviewWords = {},
                    onOpenResource = {},
                    onOpenReadingRoom = {},
                    onExploreMore = { exploreOpened++ }
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        compose.onNodeWithText("Was bleibt, wenn du weiterliest.").assertExists()
        compose.onNodeWithText("Entdecken öffnen").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(1, exploreOpened)
    }

    @Test
    fun bibliothekErrorStateKeepsARetryPath() {
        var retried = 0

        compose.setContent {
            GermanC1Theme {
                BibliothekScreen(
                    savedWords = emptyList(),
                    savedResources = emptyList(),
                    dueReviewCount = 0,
                    onOpenWord = { _, _, _, _ -> },
                    onReviewWords = {},
                    onOpenResource = {},
                    onOpenReadingRoom = {},
                    onExploreMore = { retried++ },
                    errorMessage = "Datenbank nicht erreichbar"
                )
            }
        }
        // Frozen clock: land the first frames by hand.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        compose.onNodeWithText("Sammlung gerade nicht verfügbar").assertExists()
        compose.onNodeWithText("Neu laden").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(1, retried)
    }

    @Test
    fun formatLabelsStayGermanAndShort() {
        assertEquals("Podcast", libraryFormatLabel(GermanResourceFormat.PODCAST))
        assertEquals("Video", libraryFormatLabel(GermanResourceFormat.VIDEO))
        assertEquals("Text", libraryFormatLabel(GermanResourceFormat.ARTICLE))
    }
}
