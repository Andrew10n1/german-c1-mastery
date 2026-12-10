package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.curriculum.LeseLabels
import com.example.data.curriculum.LeseSource
import com.example.data.curriculum.LeseText
import com.example.data.curriculum.LesetexteLibrary
import com.example.domain.vocabulary.KnownWordEntry
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Known-word chip, toggle and honest help text in the Originaltexte reader (9 Dec 2026). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class KnownWordsReaderTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val paragraphs = listOf(
        "Die Regierung hat die Entscheidung gestern lange besprochen und am Abend beschlossen.",
        "Der Zeitgeist verlangt Verantwortung."
    )
    private val lib = LesetexteLibrary(
        listOf(
            LeseText(
                id = "t1", title = "Über das Lesen", author = "Erika Beispiel", year = 1911, genre = "Essay", register = "", note = "",
                source = LeseSource("Wikisource", "https://example.org/t1", "Gemeinfrei", "Erika Beispiel, 1911", "2026-12-07"),
                wordCount = 20, paragraphs = paragraphs
            )
        ),
        LeseLabels("Echte Texte", "", "")
    )

    private fun open(entries: List<KnownWordEntry>, onTapped: (String, String, String) -> Unit = { _, _, _ -> }) {
        compose.setContent {
            CompositionLocalProvider(LocalWordKnowledgeEntries provides entries) {
                GermanC1Theme { LesetexteScreen(onBack = {}, library = lib, initialTextId = "t1", onWordTapped = onTapped) }
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTagCount("lesetexte_known_chip") > 0
        }
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTagCount(tag: String) =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().size

    @Test fun chipShowsPercentKnownAsEstimateWithCounts() {
        open(listOf(KnownWordEntry("Verantwortung", "Verantwortung", 30f, 4)))
        compose.onNodeWithTag("lesetexte_known_chip", useUnmergedTree = true).assertTextContains("% bekannt", substring = true)
        compose.onNodeWithTag("lesetexte_known_counts", useUnmergedTree = true).assertTextContains("(Schätzung)", substring = true)
    }

    @Test fun toggleIsOnByDefaultAndSwitchesOff() {
        open(emptyList())
        compose.onNodeWithTag("lesetexte_known_toggle").assertIsOn()
        compose.onNodeWithTag("lesetexte_known_toggle").performClick()
        compose.onNodeWithTag("lesetexte_known_toggle").assertIsOff()
        compose.onNodeWithTag("lesetexte_known_toggle").performClick()
    }

    @Test fun helpExplainsItIsAnEstimateFromOwnWordsAndFrequency() {
        open(emptyList())
        compose.onNodeWithTag("lesetexte_known_help").assertDoesNotExist()
        compose.onNodeWithTag("lesetexte_known_help_btn").performClick()
        compose.onNodeWithTag("lesetexte_known_help", useUnmergedTree = true).assertTextContains("Schätzung", substring = true)
        compose.onNodeWithTag("lesetexte_known_help", useUnmergedTree = true).assertTextContains("gespeicherten Wörtern", substring = true)
    }

    @Test fun readerTextStaysIntactWithHighlighting() {
        open(emptyList())
        compose.onNodeWithTag("lesetexte_paragraph_0").assertTextContains(paragraphs[0], substring = true)
    }

    private fun underlined(tag: String): List<String> {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val text = node.config.getOrNull(SemanticsProperties.Text)!!.first()
        return text.spanStyles.filter { it.item.textDecoration == TextDecoration.Underline }.map { text.text.substring(it.start, it.end) }
    }

    @Test fun unknownWordsAreUnderlinedAndKnownOnesAreNot() {
        open(listOf(KnownWordEntry("Verantwortung", "Verantwortung", 30f, 4)))
        compose.waitUntil(5_000) { underlined("lesetexte_paragraph_1").isNotEmpty() }
        val u = underlined("lesetexte_paragraph_1")
        assertTrue("Zeitgeist should be underlined: $u", "Zeitgeist" in u)
        assertTrue("learned word must not be underlined: $u", "Verantwortung" !in u)
        assertTrue("frequent word must not be underlined: $u", "Der" !in u)
    }

    @Test fun switchingOffRemovesTheUnderlines() {
        open(emptyList())
        compose.waitUntil(5_000) { underlined("lesetexte_paragraph_1").isNotEmpty() }
        compose.onNodeWithTag("lesetexte_known_toggle").performClick()
        compose.waitUntil(5_000) { underlined("lesetexte_paragraph_1").isEmpty() }
        compose.onNodeWithTag("lesetexte_known_toggle").performClick()
    }

    @Test fun meineQuellenReaderShowsTheSameChip() {
        val tmp = java.io.File(java.nio.file.Files.createTempDirectory("kw").toFile(), "my-sources")
        val store = com.example.domain.engine.MySourceStore(tmp)
        val text = "Die Regierung hat gestern beschlossen, dass die Städte mehr Geld für den Ausbau der Radwege bekommen. " +
            "Nach Ansicht der Fachleute ist das nicht genug, weil der Verkehr in den Städten sehr stark zunimmt und die Menschen " +
            "auch auf dem Land mit dem Rad zur Arbeit fahren wollen. Es wird noch lange darüber gesprochen werden, ob die Mittel reichen."
        compose.setContent {
            CompositionLocalProvider(LocalWordKnowledgeEntries provides emptyList()) {
                GermanC1Theme { MeineQuellenScreen(onBack = {}, store = store) }
            }
        }
        compose.onNodeWithTag("meine_quellen_input").performTextInput(text)
        compose.onNodeWithTag("meine_quellen_add").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithTagCount("meine_quellen_known_chip") > 0 }
        compose.onNodeWithTag("meine_quellen_known_chip", useUnmergedTree = true).assertTextContains("% bekannt", substring = true)
    }
}
