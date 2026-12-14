package com.example.ui.screens

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import com.example.SonareRobolectricTestRunner
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.data.resource.ResourceOrigin
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xhdpi")
class DiscoveryLibraryRedesignTest : BeatShotTestBase() {
    private val saved = GermanLearningResource(
        id = "editorial-source", title = "Wie die Stadt ihre alten Gebäude neu nutzt",
        sourceName = "Beispielredaktion", url = "https://example.org/editorial-source",
        format = GermanResourceFormat.ARTICLE,
        summaryDe = "Leere Gebäude werden zu Werkstätten und neuen Treffpunkten im Viertel.",
        publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "Öffentlich verfügbar",
        origin = ResourceOrigin.CACHED_FEED
    )

    @Test fun discoverLeadHasVisibleOptionsAndCachedProvenance() {
        var savedUrl: String? = null
        compose.setContent {
            GermanC1Theme {
                ExploreScreen(
                    state = ExploreUiState(report = ResourceDiscoveryReport(listOf(saved), emptyList())),
                    interestTopics = emptySet(), onRefresh = {},
                    onToggleSave = { savedUrl = it.url }, isSaved = { false }
                )
            }
        }
        settle()
        compose.onNodeWithText("Entdecken").assertIsDisplayed()
        compose.onNodeWithTag("explore_tab_ARTIKEL").assertIsSelected()
        compose.onNodeWithTag("explore_search_toggle").assertHeightIsAtLeast(48.dp)
        shot("redesign_entdecken_entry_360")

        compose.onNodeWithTag("explore_feed").performScrollToIndex(1)
        settle()
        compose.onNodeWithText("Zwischenspeicher", substring = true, ignoreCase = true, useUnmergedTree = true)
            .assertIsDisplayed()
        val options = compose.onNodeWithTag("explore_card_options_${saved.id}", useUnmergedTree = true)
        options.assertHasClickAction().assertHeightIsAtLeast(48.dp).performClick()
        settle()
        compose.onNodeWithTag("explore_card_save_${saved.id}").performClick()
        settle()
        assertEquals(saved.url, savedUrl)
        shot("redesign_entdecken_lead_360")
    }

    @Test fun libraryTextTabKeepsSavedSourceLink() {
        var openedUrl: String? = null
        compose.setContent {
            GermanC1Theme {
                BibliothekScreen(
                    savedWords = emptyList(), savedResources = listOf(saved), dueReviewCount = 0,
                    onOpenWord = { _, _, _, _ -> }, onReviewWords = {},
                    onOpenResource = { openedUrl = it.url }, onOpenReadingRoom = {}, onExploreMore = {}
                )
            }
        }
        settle()
        compose.onNodeWithText("Fundstücke").assertIsDisplayed()
        compose.onNodeWithTag("library_filter_1").assertHeightIsAtLeast(48.dp).performClick()
        settle()
        compose.onNodeWithTag("library_filter_1").assertIsSelected()
        compose.onNodeWithText("GEMERKTE QUELLEN").assertIsDisplayed()
        compose.onNodeWithTag("library_source_${saved.id}").performClick()
        assertEquals(saved.url, openedUrl)
        shot("redesign_bibliothek_index_360")
    }
}
