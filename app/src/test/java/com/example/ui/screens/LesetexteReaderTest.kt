package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.hasTestTag
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.example.data.curriculum.LeseLabels
import com.example.data.curriculum.LeseSource
import com.example.data.curriculum.LeseText
import com.example.data.curriculum.LesetexteLibrary
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Originaltexte reader (7 Dec 2026): editorial header, progress through the text, kept controls. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class LesetexteReaderTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val para = "Das ist ein längerer Absatz, der über mehrere Zeilen läuft und nur dazu dient, die Liste so hoch zu machen, dass sie scrollen muss, damit der Lesefortschritt sichtbar wird."

    private fun library(paragraphs: Int) = libraryOf(List(paragraphs) { "$para ($it)" })

    private fun libraryOf(texts: List<String>) = LesetexteLibrary(
        listOf(
            LeseText(
                id = "t1", title = "Über das Lesen", author = "Erika Beispiel", year = 1911, genre = "Essay", register = "", note = "",
                source = LeseSource("Wikisource", "https://example.org/t1", "Gemeinfrei", "Erika Beispiel, 1911", "2026-12-07"),
                wordCount = 540, paragraphs = texts
            )
        ),
        LeseLabels("Echte Texte", "", "")
    )

    private fun open(paragraphs: Int) = openLibrary(library(paragraphs))

    private fun openLibrary(lib: LesetexteLibrary, onAnswered: ((com.example.domain.engine.ArticleExercise, String, Boolean) -> Unit)? = null) {
        compose.setContent { GermanC1Theme { LesetexteScreen(onBack = {}, library = lib, initialTextId = "t1", onExerciseAnswered = onAnswered) } }
        compose.waitForIdle()
    }

    private val realParagraphs = listOf(
        "Die Regierung hat die Entscheidung gestern lange besprochen und am Abend beschlossen. Die Gesellschaft erwartet von der Wirtschaft mehr Verantwortung für die Entwicklung.",
        "Nach Ansicht vieler Fachleute bleibt die Möglichkeit einer Einigung bestehen, wenn die Bedeutung der Forschung anerkannt wird. Die Gemeinde hat die Ergebnisse veröffentlicht und weiter beraten."
    )

    @Test fun readerShowsTheLevelEstimateLabelledAsSchaetzung() {
        open(3)
        compose.onNodeWithTag("text_level_estimate").assertTextContains("Niveau (Schätzung):", substring = true)
    }

    @Test fun exercisesFromTheTextRunAndReportToTheHost() {
        val answers = mutableListOf<Boolean>()
        openLibrary(libraryOf(realParagraphs)) { _, _, ok -> answers += ok }
        compose.onNodeWithTag("lesetexte_reader").performScrollToIndex(3)
        compose.onNodeWithTag("article_exercises_note").assertTextContains("Ohne KI", substring = true)
        compose.onNodeWithTag("article_exercises_start").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("lesetexte_reader").performScrollToIndex(3)
        compose.onNodeWithTag("article_exercise_option_0").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("article_exercise_solution").assertExists()
        org.junit.Assert.assertEquals(1, answers.size)
    }

    private fun stateIs(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    @Test fun readerShowsBylineTitleAndKeepsItsTags() {
        open(3)
        compose.onNodeWithTag("lesetexte_byline").assertTextContains("ERIKA BEISPIEL · 1911")
        compose.onNodeWithTag("lesetexte_title").assertTextContains("Über das Lesen")
        compose.onNodeWithTag("lesetexte_size_down").assertExists()
        compose.onNodeWithTag("lesetexte_size_up").assertExists()
        compose.onNodeWithTag("lesetexte_paragraph_0").assertExists()
    }

    @Test fun progressStartsAtZeroOnALongTextAndEndsAtOneHundred() {
        open(30)
        compose.onNodeWithTag("lesetexte_progress").assert(stateIs("0 Prozent gelesen"))
        compose.onNodeWithTag("lesetexte_reader").performScrollToIndex(31)
        compose.waitForIdle()
        compose.onNodeWithTag("lesetexte_progress").assert(stateIs("100 Prozent gelesen"))
    }

    @Test fun aShortTextCountsAsFullyVisible() {
        open(1)
        compose.onNodeWithTag("lesetexte_progress").assert(stateIs("100 Prozent gelesen"))
    }

    @Test fun markReadStillToggles() {
        open(2)
        // header, 2 paragraphs, exercises (8 Dec 2026), then the mark-read button
        compose.onNodeWithTag("lesetexte_reader").performScrollToIndex(4)
        compose.onNodeWithTag("lesetexte_mark_read").assertTextContains("Als gelesen markieren")
        compose.onNodeWithTag("lesetexte_mark_read").performClick()
        compose.onNodeWithTag("lesetexte_mark_read").assertTextContains("Gelesen ✓")
    }

    @Test fun sizeControlsStillClickWithoutCrash() {
        open(2)
        compose.onNodeWithTag("lesetexte_size_up").performClick()
        compose.onNodeWithTag("lesetexte_size_down").performClick()
        compose.onNodeWithTag("lesetexte_paragraph_0").assertExists()
    }

    @Test
    @Config(qualifiers = "w320dp-h780dp-xxhdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun backPreservesTheSelectedGenreAndBothShelfScrollPositions() {
        fun item(id: String, genre: String) = LeseText(
            id = id, title = "Originaltext $id", author = "Erika Beispiel", year = 1911,
            genre = genre, register = "", note = "", source = LeseSource("Wikisource",
                "https://example.invalid/$id", "Gemeinfrei", "Erika Beispiel, 1911", "2026-12-07"),
            wordCount = 540, paragraphs = listOf(para),
        )
        val genres = listOf("Essay und längere Betrachtung", "Glosse und Kommentar", "Rede und Vortrag",
            "Reisebericht mit Zeitzeugnis", "Wissenschaftsprosa im Original")
        val lib = LesetexteLibrary(genres.flatMap { genre -> (1..7).map { item("$genre-$it", genre) } },
            LeseLabels("Echte Texte", "", ""))
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme { LesetexteScreen(onBack = {}, library = lib) }
            }
        }
        val genre = lib.genres.last()
        val genresRow = compose.onNodeWithTag("lesetexte_genres", useUnmergedTree = true).performScrollTo()
        fun scrollRange() = genresRow.fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange]
        fun filterOffset() = scrollRange().value()
        assertTrue("the genre fixture must overflow, max=${scrollRange().maxValue()}", scrollRange().maxValue() > 0f)
        repeat(3) { genresRow.performTouchInput { swipeLeft(durationMillis = 400) } }
        compose.waitForIdle()
        assertTrue("the genre rail must actually scroll", filterOffset() > 0f)
        val chip = compose.onNodeWithTag("lesetexte_genre_$genre").performScrollTo().assertIsDisplayed()
        val beforeSize = chip.fetchSemanticsNode().size
        assertTrue("the whole longest genre can fit in one viewport", beforeSize.width <= genresRow.fetchSemanticsNode().size.width)
        chip.performClick().assertIsSelected()
        assertEquals("selection does not resize the rail's hit target", beforeSize, chip.fetchSemanticsNode().size)
        val x = filterOffset()
        railFrame("02-complete-genre-at-200")
        assertTrue("selecting a visible filter must not rewind its rail", x > 0f)
        val shelf = compose.onNodeWithTag("lesetexte_list")
        fun shelfOffset() = shelf.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        val targetTag = "lesetexte_text_$genre-5"
        shelf.performScrollToNode(hasTestTag(targetTag))
        val y = shelfOffset()
        assertTrue(y > 0f)
        compose.onNodeWithTag(targetTag).performClick()
        compose.onNodeWithTag("lesetexte_reader").assertExists()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("lesetexte_reader").assertDoesNotExist()
        assertEquals(y, shelfOffset(), 0f)
        shelf.performScrollToIndex(0)
        assertEquals(x, filterOffset(), 0f)
        chip.assertIsSelected()
        railFrame("03-filter-restored-after-reader")
    }

    private fun railFrame(name: String) {
        val directory = System.getProperty("sonare.host.originaltexteFrames")?.let { java.io.File(it) } ?: return
        check(directory.isDirectory || directory.mkdirs())
        compose.runOnIdle {
            val window = compose.activity.window.decorView
            val image = android.graphics.Bitmap.createBitmap(window.width, window.height, android.graphics.Bitmap.Config.ARGB_8888)
            try {
                window.draw(android.graphics.Canvas(image))
                directory.resolve("$name.png").outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
            } finally { image.recycle() }
        }
    }

    @Test fun emptyBuiltInCatalogueKeepsItsOwnUnavailableStateAndBack() {
        var exits = 0
        compose.setContent {
            GermanC1Theme {
                LesetexteScreen(onBack = { exits++ }, library = LesetexteLibrary(emptyList(), LeseLabels("", "", "")))
            }
        }
        compose.onNodeWithTag("lesetexte_empty").assertTextContains("Noch keine Texte")
        compose.onNodeWithTag("lesetexte_reader").assertDoesNotExist()
        compose.onNodeWithTag("lesetexte_empty_back").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, exits) }
    }

}
