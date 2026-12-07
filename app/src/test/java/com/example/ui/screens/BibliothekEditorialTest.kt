package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Bibliothek editorial pass (7 Dec 2026): hero, segmented control, due badge, empty state. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class BibliothekEditorialTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun word(id: String, lemma: String, nextReviewAt: Long?) = SavedWordReviewItem(
        word = SavedWordSenseEntity(
            id = id, senseKey = "sense-$id", word = lemma, lemma = lemma,
            meaningDe = "Bedeutung $id", translation = "Bedeutung $id", targetLanguage = "de",
            registerDe = "neutral", exampleDe = "Satz $id.", contextSentence = "Satz $id.",
            sourceTitle = "Quelle $id", sourceUrl = null, provenance = "test", createdAt = 0L
        ),
        nextReviewAt = nextReviewAt
    )

    private fun show(words: List<SavedWordReviewItem>) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                BibliothekScreen(
                    savedWords = words,
                    savedResources = emptyList(),
                    dueReviewCount = 1,
                    onOpenWord = { _, _, _, _ -> },
                    onReviewWords = {},
                    onOpenResource = {},
                    onOpenReadingRoom = {},
                    onExploreMore = {}
                )
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
    }

    @Test fun heroHasHeadingAndSentenceSummary() {
        show(listOf(word("w1", "die Miete", null)))
        compose.onNode(
            hasText("Fundstücke") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
            useUnmergedTree = true
        ).assertExists()
        compose.onNodeWithText("1 Wörter · 0 gemerkte Quellen", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("library_reading_room").assertHeightIsAtLeast(48.dp)
    }

    @Test fun segmentedControlReportsSelectionAndIs48dp() {
        show(listOf(word("w1", "die Miete", null)))
        fun selected(tag: String, value: Boolean) = compose.onAllNodes(
            hasTestTag(tag) and SemanticsMatcher.expectValue(SemanticsProperties.Selected, value)
        ).fetchSemanticsNodes().size
        assertEquals(1, selected("library_filter_0", true))
        assertEquals(1, selected("library_filter_1", false))
        compose.onNodeWithTag("library_filter_0").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("library_filter_1").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        assertEquals(1, selected("library_filter_1", true))
    }

    @Test fun dueWordCarriesAVioletBadgeAndAFutureWordDoesNot() {
        show(listOf(word("due", "fällig", 1L), word("later", "später", Long.MAX_VALUE / 2)))
        compose.onNodeWithTag("library_word_due_due", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("library_word_due_later", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun emptyStateExplainsWhatGathersHereAndOffersTheFirstStep() {
        show(emptyList())
        compose.onNodeWithTag("library_empty_state").assertExists()
        compose.onNodeWithText("Was bleibt, wenn du weiterliest.", useUnmergedTree = true).assertExists()
        compose.onNode(hasText("Tippe beim Lesen oder Hören", substring = true), useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("library_empty_explore").assertHeightIsAtLeast(48.dp)
    }
}
