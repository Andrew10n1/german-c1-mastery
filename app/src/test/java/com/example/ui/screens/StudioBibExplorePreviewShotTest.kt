package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Preview renders for the editorial Studio / Bibliothek / Entdecken pass (7 Dec 2026).
 * Gated by BEAT_SCREENSHOTS like every shot suite; PNGs land in app/build/screenshots/.
 *
 * Studio and Bibliothek scroll vertically, so each has a phone-height shot (what the user sees
 * first) and a tall-viewport shot (h2400dp) where every group and tile is composed. Tall
 * viewports replace performScrollTo, which never settles under the hand-stepped test clock.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class StudioBibExplorePreviewShotTest : BeatShotTestBase() {

    private fun word(id: String, lemma: String, meaning: String, sentence: String, source: String, due: Boolean) =
        SavedWordReviewItem(
            word = SavedWordSenseEntity(
                id = id, senseKey = "sense-$id", word = lemma, lemma = lemma,
                meaningDe = meaning, translation = meaning, targetLanguage = "de",
                registerDe = "neutral", exampleDe = sentence, contextSentence = sentence,
                sourceTitle = source, sourceUrl = null, provenance = "shot", createdAt = 0L
            ),
            nextReviewAt = if (due) 1L else null
        )

    private fun res(id: String, title: String, format: GermanResourceFormat, source: String = "Deutschlandfunk") =
        GermanLearningResource(
            id = id, title = title, sourceName = source, url = "https://example.org/$id",
            format = format, summaryDe = "Hintergrund und Einordnung zum Thema des Tages.",
            publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "Frei zugänglich"
        )

    private fun setStudio(due: Int) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    StudioScreen(
                        dueReviews = due,
                        savedWords = 24,
                        readingPassageTitle = "Mietpreise in Berlin",
                        readingPassageWordCount = 320,
                        onStartSpeaking = {},
                        onStartListening = {},
                        onStartReading = {},
                        onStartWriting = {},
                        onReviewDue = {},
                        onOpenExam = {},
                        onOpenCurriculum = {}
                    )
                }
            }
        }
        settle()
    }

    @Test
    fun studioTop() {
        setStudio(due = 7)
        compose.onNodeWithTag("studio_header").assertExists()
        compose.onNodeWithTag("studio_tool_review").assertExists()
        shot("preview_studio_top")
    }

    /** Every group and tile in one frame: proves the lower tiles (Hörbuch, Lesetexte, Schreiben). */
    @Config(sdk = [35], qualifiers = "w411dp-h2400dp-xhdpi")
    @Test
    fun studioFullLength() {
        setStudio(due = 7)
        listOf(
            "studio_group_ueben", "studio_group_hoeren_sprechen", "studio_group_lesen", "studio_group_schreiben",
            "studio_tool_review", "studio_tool_hoerbuch", "studio_tool_nachsprechen", "studio_tool_aussprache"
        ).forEach { compose.onNodeWithTag(it).assertExists() }
        shot("preview_studio_full")
    }

    @Config(sdk = [35], qualifiers = "w320dp-h2400dp-xhdpi")
    @Test
    fun studioNarrowFullLength() {
        setStudio(due = 0)
        compose.onNodeWithTag("studio_tool_hoerbuch").assertExists()
        shot("preview_studio_narrow")
    }

    private fun setBibliothek(words: List<SavedWordReviewItem>, sources: List<GermanLearningResource>) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    BibliothekScreen(
                        savedWords = words,
                        savedResources = sources,
                        dueReviewCount = words.count { it.nextReviewAt != null },
                        onOpenWord = { _, _, _, _ -> },
                        onReviewWords = {},
                        onOpenResource = {},
                        onOpenReadingRoom = {},
                        onExploreMore = {}
                    )
                }
            }
        }
        settle()
    }

    private val sampleWords = listOf(
        word("w1", "die Miete", "monatliche Zahlung fürs Wohnen",
            "Die Mieten in Berlin steigen schneller als die Löhne.", "Mietpreise in Berlin", due = true),
        word("w2", "der Mietendeckel", "gesetzliche Obergrenze für Mieten",
            "Der Mietendeckel wurde vom Gericht gekippt.", "Mietpreise in Berlin", due = false),
        word("w3", "verdrängen", "aus einem Viertel hinausdrücken",
            "Neue Wohnungen verdrängen die alten Bewohner.", "Stadt im Wandel", due = false)
    )

    private val sampleSources = listOf(
        res("res-1", "Mietpreise in Berlin", GermanResourceFormat.PODCAST),
        res("res-2", "Wie Städte wachsen", GermanResourceFormat.ARTICLE, "Spektrum")
    )

    @Config(sdk = [35], qualifiers = "w411dp-h2000dp-xhdpi")
    @Test
    fun bibliothekWords() {
        setBibliothek(sampleWords, sampleSources)
        compose.onNodeWithTag("library_word_w1").assertExists()
        compose.onNodeWithTag("library_word_due_w1", useUnmergedTree = true).assertExists()
        shot("preview_bibliothek_words")
    }

    @Config(sdk = [35], qualifiers = "w411dp-h2000dp-xhdpi")
    @Test
    fun bibliothekTexte() {
        setBibliothek(sampleWords, sampleSources)
        compose.onNodeWithTag("library_filter_1").performSemanticsAction(SemanticsActions.OnClick)
        settle()
        shot("preview_bibliothek_texte")
    }

    @Test
    fun bibliothekEmpty() {
        setBibliothek(emptyList(), emptyList())
        compose.onNodeWithTag("library_empty_state").assertExists()
        shot("preview_bibliothek_empty")
    }

    private fun setExplore(items: List<GermanLearningResource>) {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExploreScreen(
                        state = ExploreUiState(report = ResourceDiscoveryReport(items, emptyList())),
                        interestTopics = emptySet(),
                        onRefresh = {},
                        onToggleSave = {},
                        isSaved = { false }
                    )
                }
            }
        }
        settle()
    }

    private val exploreItems = listOf(
        res("e1", "Warum die Mieten in Städten weiter steigen", GermanResourceFormat.ARTICLE, "Süddeutsche Zeitung"),
        res("e2", "Ein Gespräch über Wohnen", GermanResourceFormat.PODCAST),
        res("e3", "Stadtplanung in Hamburg", GermanResourceFormat.VIDEO, "ZDF"),
        res("e4", "Wie Städte wachsen", GermanResourceFormat.ARTICLE, "Spektrum"),
        res("e5", "Leben ohne Auto", GermanResourceFormat.ARTICLE, "Zeit Online")
    )

    @Test
    fun exploreTop() {
        setExplore(exploreItems)
        compose.onNodeWithTag("explore_section_index").assertExists()
        compose.onNodeWithTag("explore_filter_open").assertExists()
        shot("preview_explore_top")
    }

    @Test
    fun exploreFilterSheet() {
        setExplore(exploreItems)
        compose.onNodeWithTag("explore_filter_open").performSemanticsAction(SemanticsActions.OnClick)
        repeat(3) { settle() }
        compose.onNodeWithTag("explore_filter_sheet").assertExists()
        shot("preview_explore_filter_sheet")
    }
}
