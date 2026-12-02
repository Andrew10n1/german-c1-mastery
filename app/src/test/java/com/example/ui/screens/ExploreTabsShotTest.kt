package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.R
import com.example.ui.ExploreUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExploreTabsShotTest : BeatShotTestBase() {
    private fun res(id: String, title: String, format: GermanResourceFormat) = GermanLearningResource(
        id = id, title = title, sourceName = "Testquelle", url = "https://example.org/$id",
        format = format, summaryDe = "Kurzbeschreibung zum Inhalt.", publishedAt = null,
        relatedSkills = emptySet(), accessNoteDe = ""
    )

    @Test fun tabsAndCompletedTab() {
        val state = ExploreUiState(
            report = ResourceDiscoveryReport(
                resources = listOf(
                    res("a1", "Offener Artikel", GermanResourceFormat.ARTICLE),
                    res("a2", "Fertiger Artikel", GermanResourceFormat.ARTICLE),
                    res("v1", "Ein Video", GermanResourceFormat.VIDEO),
                    res("p1", "Ein Podcast", GermanResourceFormat.PODCAST)
                ),
                feedFailures = emptyList()
            ),
            completedUrls = setOf("https://example.org/a2")
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExploreScreen(
                        state = state, interestTopics = emptySet(), onRefresh = {}, onToggleSave = {},
                        isSaved = { false }
                    )
                }
            }
        }
        settle()
        // 2 Dec 2026 (editorial section index): tabs live in a LazyRow and
        // "Abgeschlossen" (5th, ExploreTab.entries[4]) starts off-viewport —
        // scroll it in first. performScrollToIndex dispatches the instant
        // ScrollToIndex action; performScrollToNode's animated scroll never
        // settles under the frozen test clock and OOMs (ShadowTrace growth).
        compose.onNodeWithTag("explore_section_index").performScrollToIndex(4)
        // Under the frozen clock the scroll applies to the list state at once
        // but the re-layout only lands on the next hand-stepped frame, so
        // settle before reading visibility.
        settle()
        compose.onNodeWithText("Abgeschlossen").assertIsDisplayed()
        shot("explore_tabs_artikel")
        compose.onNodeWithText("Abgeschlossen").performClick()
        settle()
        compose.onNodeWithText("Fertiger Artikel", substring = true).assertIsDisplayed()
        shot("explore_tabs_abgeschlossen")
    }

    @Test fun featuredResourceUsesCreditedPublisherPhotoBeforeDomainFallback() {
        val featured = res("publisher-photo", "Ein eigener Bildbericht", GermanResourceFormat.ARTICLE).copy(
            heroDomain = "SCIENCE_TECHNOLOGY",
            imageUrl = "android.resource://${context.packageName}/${com.example.uicomponents.R.drawable.img_reader_hero_environment}",
            imageCreditDe = "Foto: Deutschlandfunk · Quelle"
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExploreScreen(
                        state = ExploreUiState(
                            report = ResourceDiscoveryReport(listOf(featured), emptyList())
                        ),
                        interestTopics = emptySet(),
                        onRefresh = {},
                        onToggleSave = {},
                        isSaved = { false }
                    )
                }
            }
        }
        settle()
        // The featured story is the second feed item (after the header) and
        // starts below the 891dp fold, so it is never composed and its image
        // never loads. Scroll it into view first (instant, frozen-clock safe).
        compose.onNodeWithTag("explore_feed").performScrollToIndex(1)
        settle()
        // Mirror the podcast artwork test (PodcastPlayerVisualShotTest): Coil
        // only resolves the local drawable while the clock auto-advances, so
        // unfreeze just for the load window, then refreeze for the capture.
        compose.mainClock.autoAdvance = true
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("topic_image_loaded").fetchSemanticsNodes().isNotEmpty()
        }
        compose.mainClock.autoAdvance = false
        settle()

        compose.onNodeWithTag("topic_image_loaded").assertIsDisplayed()
        compose.onNodeWithText("Bild: Foto: Deutschlandfunk · Quelle").assertExists()
        compose.onAllNodesWithText("Foto: luvqs · Pixabay").assertCountEquals(0)
        shot("explore_source_photo_preferred")
    }

    @Test fun failedPublisherPhotoFallsBackToCreditedDomainHero() {
        val featured = res("broken-photo", "Bild mit lokaler Rettung", GermanResourceFormat.ARTICLE).copy(
            heroDomain = "SCIENCE_TECHNOLOGY",
            imageUrl = "android.resource://com.example/0",
            imageCreditDe = "Foto: nicht geladen"
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ExploreScreen(
                        state = ExploreUiState(
                            report = ResourceDiscoveryReport(listOf(featured), emptyList())
                        ),
                        interestTopics = emptySet(),
                        onRefresh = {},
                        onToggleSave = {},
                        isSaved = { false }
                    )
                }
            }
        }
        settle()

        compose.onNodeWithContentDescription("Bild mit lokaler Rettung").assertIsDisplayed()
        compose.onNodeWithText("Foto: luvqs · Pixabay").assertExists()
        compose.onAllNodesWithText("Bild: Foto: nicht geladen").assertCountEquals(0)
    }
}

