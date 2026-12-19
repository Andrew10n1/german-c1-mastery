package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextInput
import com.example.SonareRobolectricTestRunner
import com.example.data.curriculum.GrammarLibraryExample
import com.example.data.curriculum.GrammarLibraryTopics
import com.example.data.curriculum.GrammarTopicEntry
import com.example.domain.engine.MistakeTrends
import com.example.domain.errorjournal.MistakeCategory
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 12 Dec 2026: Fehlermuster rows open the grammar library; the library labels its explanations; the check-in panel compares. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class FehlermusterAndLibraryTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val pattern = MistakeTrends.Pattern(
        key = "j:WORD_ORDER", labelDe = "Wortstellung", source = MistakeTrends.Source.JOURNAL,
        totalOccurrences = 7, open = 2, mastered = 1, recurring = 1,
        latestWrong = "weil ich habe keine Zeit", latestRight = "weil ich keine Zeit habe",
        lastSeenMs = 0, journalCategory = MistakeCategory.WORD_ORDER
    )
    private val trend = MistakeTrends.Trend("j:WORD_ORDER", listOf(null, null, null, null, 4, 3, 1, 0), 1, 7, MistakeTrends.Verdict.SHRINKING)

    @Test
    fun fehlermusterRowShowsTrendAndOpensItsRule() {
        val opened = mutableListOf<String>()
        var practice = 0
        val row = FehlermusterRow(pattern, trend, fehlermusterTopic(pattern))
        compose.setContent {
            GermanC1Theme { FehlermusterScreen(listOf(row), onBack = {}, onOpenTopic = { opened += it }, onPractice = { practice++ }) }
        }
        compose.onNodeWithTag("fehlermuster_row_j:WORD_ORDER").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Wird seltener: zuletzt 1× in zwei Wochen, davor 7×.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("fehlermuster_rule_j:WORD_ORDER", useUnmergedTree = true).performScrollTo().performClick()
        assertEquals(listOf("verbstellung"), opened)
        compose.onNodeWithTag("fehlermuster_practice", useUnmergedTree = true).performScrollTo().performClick()
        assertEquals(1, practice)
    }

    @Test
    fun fehlermusterEmptyStateIsHonest() {
        compose.setContent { GermanC1Theme { FehlermusterScreen(emptyList(), onBack = {}) } }
        compose.onNodeWithTag("fehlermuster_empty").assertIsDisplayed()
    }

    @Test
    fun libraryOpensTheRequestedTopicWithLabelExamplesAndLink() {
        val urls = mutableListOf<String>()
        val entries = GrammarLibraryTopics.all.map {
            GrammarTopicEntry(
                it,
                if (it.id == "verbstellung") listOf(GrammarLibraryExample("Wir blieben drin, weil es regnete.", "weil", "Tatoeba")) else emptyList()
            )
        }
        compose.setContent {
            GermanC1Theme { GrammatikBibliothekScreen(entries, onBack = {}, openTopicId = "verbstellung", onOpenUrl = { urls += it }) }
        }
        compose.onNodeWithTag("grammar_topic_text_verbstellung", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("„Wir blieben drin, weil es regnete.“").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("grammar_topic_link_verbstellung", useUnmergedTree = true).performScrollTo().performClick()
        assertEquals(listOf("https://sites.lsa.umich.edu/german-resources/grammatik/wortstellung/"), urls)
        // Other topics stay closed until tapped.
        assertEquals(0, compose.onAllNodesWithTag("grammar_topic_text_passiv", useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNodeWithTag("grammar_topic_all").performScrollTo().performClick()
        compose.onNodeWithTag("grammar_library_search").performScrollTo().performTextInput("Passiv")
        compose.onNodeWithTag("grammar_library_shelf").performScrollToNode(hasTestTag("grammar_topic_toggle_passiv"))
        compose.onNodeWithTag("grammar_topic_toggle_passiv").performClick()
        compose.onNodeWithTag("grammar_topic_text_passiv", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun checkInPanelSaysWhenNextAndWhatMoved() {
        compose.setContent {
            GermanC1Theme { CheckInProgressContent(12, listOf("Hören: messbar gestiegen (B2.1 → B2.2).")) }
        }
        compose.onNodeWithText("Das nächste Check-in ist in 12 Tagen fällig.").assertIsDisplayed()
        compose.onNodeWithTag("checkin_progress_line", useUnmergedTree = true).assertIsDisplayed()
    }
}
