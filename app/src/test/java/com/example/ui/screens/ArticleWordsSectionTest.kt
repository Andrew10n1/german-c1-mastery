package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** "Wörter aus diesem Text": collapsed first, rule-made label, lookup goes through the host callback, no invented content (8 Dec 2026). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class ArticleWordsSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // "veröffentlicht" (rank 6034) and "Wirtschaft" (6297) are rarer than the 6000 cut in the bundled list.
    private val paragraphs = listOf(
        "Die Gesellschaft erwartet von der Wirtschaft mehr Verantwortung für die Entwicklung.",
        "Die Gemeinde hat die Ergebnisse veröffentlicht und weiter beraten."
    )

    @Test fun startsCollapsedThenListsWordsWithTheirSentenceAndLooksUpThroughTheHost() {
        val lookups = mutableListOf<Pair<String, String>>()
        compose.setContent {
            GermanC1Theme { ArticleWordsSection(paragraphs, seedKey = "res1", onLookup = { w, s -> lookups += w to s }) }
        }
        compose.onNodeWithTag("article_words_title").assertExists()
        compose.onNodeWithTag("article_words_note").assertExists()
        compose.onNodeWithTag("article_word_lookup_0").assertDoesNotExist()
        compose.onNodeWithTag("article_words_open").performClick()
        compose.onNodeWithTag("article_word_sentence_0").assertExists()
        compose.onNodeWithTag("article_word_lookup_0").performClick()
        assertEquals(1, lookups.size)
        assertTrue("sentence is verbatim", paragraphs.any { it.contains(lookups[0].second) })
        assertTrue(lookups[0].second.contains(lookups[0].first))
    }

    @Test fun rendersNothingWhenNoWordQualifies() {
        compose.setContent {
            GermanC1Theme { ArticleWordsSection(listOf("Kurz."), seedKey = "res2", onLookup = { _, _ -> }) }
        }
        compose.onNodeWithTag("article_words").assertDoesNotExist()
    }

    @Test fun boldsTheWordInItsSentence() {
        val a = sentenceWithWordBold("Die Gemeinde hat es veröffentlicht.", "veröffentlicht")
        assertEquals("Die Gemeinde hat es veröffentlicht.", a.text)
        assertEquals(1, a.spanStyles.size)
        assertEquals(20, a.spanStyles[0].start)
        assertEquals(34, a.spanStyles[0].end)
        assertTrue(sentenceWithWordBold("Kein Treffer.", "xyz").spanStyles.isEmpty())
    }
}
