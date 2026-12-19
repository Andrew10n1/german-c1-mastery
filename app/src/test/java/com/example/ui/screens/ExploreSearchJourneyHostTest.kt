package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.performScrollTo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceDiscoveryReport
import com.example.data.resource.ResourceOrigin
import com.example.ui.ExploreUiState
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class ExploreSearchJourneyHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val pending = mutableStateOf<GermanLearningResource?>(null)
    private val opened = mutableListOf<String>()
    private val readerOpen = mutableStateOf(false)
    private var consumed = 0
    private var refreshes = 0
    private fun article(id: String, title: String, words: Int = 600) = GermanLearningResource(id = id, title = title,
        sourceName = "Beispielredaktion", url = "https://example.invalid/$id", format = GermanResourceFormat.ARTICLE,
        summaryDe = "Unser Beispiel für die Suche.", publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "",
        origin = ResourceOrigin.LIVE_FEED, wordCount = words)
    private val transit = article("trams", "Straßenbahnen in der Innenstadt")
    private val civic = article("archive", "Die Öffnungszeiten des Stadtarchivs")
    private val feedState = ExploreUiState(report = ResourceDiscoveryReport(listOf(transit, civic), emptyList()))
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun reveal(tag: String) = node("explore_feed").performScrollToNode(hasTestTag(tag))
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.searchFrames")?.let(::File) ?: return
        check(dir.isDirectory || dir.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(dir, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
    private fun show(filteredJourney: Boolean = false) {
        val state = if (filteredJourney) ExploreUiState(report = ResourceDiscoveryReport(
            listOf(transit, civic, article("long", "Radwege in der Innenstadt", 4400)), emptyList())) else feedState
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), LocalSonareReveal provides false) {
                GermanC1Theme {
                    EditorialCityCameraHost(EditorialCityRoom.DISCOVER) {
                        ExploreScreen(state = state, interestTopics = emptySet(), onRefresh = { refreshes++ },
                            onToggleSave = {}, isSaved = { false }, onOpenArticle = {
                                opened += it.id
                                if (filteredJourney) readerOpen.value = true
                            },
                            resourceToOpen = pending.value, onResourceOpenConsumed = { consumed++; pending.value = null })
                        // Synthetic reader boundary: use the real shelf callback and platform Back,
                        // but do not instantiate the article WebView or fetch the fixture URL.
                        if (readerOpen.value) {
                            BackHandler { readerOpen.value = false }
                            Box(Modifier.fillMaxSize().testTag("qa_explore_reader"))
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test fun coverSearchShowsItsFocusedFieldAndEmptyQueryRecoveryDoesNotRefetch() {
        show()
        snap("01-explore-cover-200")
        node("explore_search_toggle").assertIsDisplayed().performClick()
        node("explore_search_field").assertIsDisplayed().assertIsFocused().performTextInput("keinpassenderbeitrag")
        snap("02-explore-search-from-cover-200")
        reveal("explore_empty_action")
        node("explore_empty_action").assertIsDisplayed().assertTextContains("Suche leeren")
        snap("03-explore-search-no-match-200")
        node("explore_empty_action").performClick()
        reveal("explore_card_trams")
        node("explore_card_trams").assertIsDisplayed()
        val badge = compose.onNodeWithTag("explore_badges_trams", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val kicker = compose.onNodeWithTag("explore_kicker_trams", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(badge.height > 0f && kicker.height > 0f && badge.bottom <= kicker.top)
        snap("04-explore-card-readability-200")
        reveal("explore_search_close")
        node("explore_search_close").performClick()
        node("explore_search_toggle").assertIsDisplayed()
        node("explore_search_field").assertDoesNotExist()
        assertEquals(0, refreshes)
    }

    @Test fun openingARealSavedRouteConsumesTheRequestAndClearsStaleSearch() {
        show()
        node("explore_search_toggle").performClick()
        node("explore_search_field").performTextInput("keinpassenderbeitrag")
        compose.runOnIdle { pending.value = civic }
        compose.waitForIdle()
        assertEquals(listOf(civic.id), opened)
        assertEquals(1, consumed)
        node("explore_search_field").assertDoesNotExist()
        reveal("explore_card_trams")
        node("explore_card_trams").assertIsDisplayed()
    }

    @Test fun articleBackPreservesExactQueryAndDurationFilterWithoutRefetch() {
        show(filteredJourney = true)
        node("explore_search_toggle").performClick()
        node("explore_search_field").performTextInput("Innenstadt")
        reveal("explore_filter_open")
        node("explore_filter_open").performClick()
        node("explore_filter_duration_KURZ").performScrollTo().performClick()
        node("explore_filter_done").performClick()
        reveal("explore_result_count")
        node("explore_result_count").assertTextContains("1 Ressource")
        reveal("explore_card_trams")
        node("explore_card_trams").performClick()
        node("qa_explore_reader").assertExists()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        node("qa_explore_reader").assertDoesNotExist()
        reveal("explore_search_field")
        node("explore_search_field").assertTextContains("Innenstadt")
        reveal("explore_result_count")
        node("explore_result_count").assertTextContains("1 Ressource")
        reveal("explore_filter_open")
        node("explore_filter_open").performClick()
        node("explore_filter_duration_KURZ").performScrollTo().assertIsSelected()
        node("explore_filter_done").performClick()
        reveal("explore_card_trams")
        node("explore_card_trams").assertIsDisplayed()
        assertEquals(listOf(transit.id), opened)
        assertEquals(0, refreshes)
    }

    @Test fun filterSortAndCountRemainUsableAt320DpAnd200PercentText() {
        var filterClicks = 0
        var sortClicks = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), LocalSonareReveal provides false) {
                GermanC1Theme {
                    ExploreFilterBar(activeCount = 3, resultCount = 42, onOpenFilters = { filterClicks++ },
                        activeChips = emptyList(), modifier = Modifier.width(320.dp), onToggleFitSort = { sortClicks++ })
                }
            }
        }
        node("explore_filter_open").assertIsDisplayed().performClick()
        node("explore_sort_fit").assertIsDisplayed().performClick()
        node("explore_result_count").assertIsDisplayed().assertTextContains("42 Ressourcen")
        compose.runOnIdle { assertEquals(1, filterClicks); assertEquals(1, sortClicks) }
    }

}
