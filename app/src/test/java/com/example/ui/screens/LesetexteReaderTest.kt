package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.example.data.curriculum.LeseLabels
import com.example.data.curriculum.LeseSource
import com.example.data.curriculum.LeseText
import com.example.data.curriculum.LesetexteLibrary
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Originaltexte reader (7 Dec 2026): editorial header, progress through the text, kept controls. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class LesetexteReaderTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val para = "Das ist ein längerer Absatz, der über mehrere Zeilen läuft und nur dazu dient, die Liste so hoch zu machen, dass sie scrollen muss, damit der Lesefortschritt sichtbar wird."

    private fun library(paragraphs: Int) = LesetexteLibrary(
        listOf(
            LeseText(
                id = "t1", title = "Über das Lesen", author = "Erika Beispiel", year = 1911, genre = "Essay", register = "", note = "",
                source = LeseSource("Wikisource", "https://example.org/t1", "Gemeinfrei", "Erika Beispiel, 1911", "2026-12-07"),
                wordCount = 540, paragraphs = List(paragraphs) { "$para ($it)" }
            )
        ),
        LeseLabels("Echte Texte", "", "")
    )

    private fun open(paragraphs: Int) {
        compose.setContent { GermanC1Theme { LesetexteScreen(onBack = {}, library = library(paragraphs), initialTextId = "t1") } }
        compose.waitForIdle()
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
        compose.onNodeWithTag("lesetexte_reader").performScrollToIndex(3)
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
}
