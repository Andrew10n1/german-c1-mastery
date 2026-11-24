package com.example

import com.example.data.resource.GermanResourceFormat
import com.example.ui.screens.ExploreTab
import com.example.ui.screens.exploreCategoryFor
import com.example.ui.screens.filterForExploreTab
import org.junit.Assert.assertEquals
import org.junit.Test

class ExploreTabsTest {
    private data class Item(val name: String, val format: GermanResourceFormat, val done: Boolean)

    private val items = listOf(
        Item("a", GermanResourceFormat.ARTICLE, false),
        Item("b", GermanResourceFormat.ARTICLE, true),
        Item("m", GermanResourceFormat.VISUAL_MAGAZINE, false),
        Item("v", GermanResourceFormat.VIDEO, false),
        Item("p", GermanResourceFormat.PODCAST, true),
        Item("w", GermanResourceFormat.LEARNING_REFERENCE, false),
        Item("n", GermanResourceFormat.NEWS_BRIEF, false)
    )

    private fun names(tab: ExploreTab) =
        filterForExploreTab(items, tab, { it.format }, { it.done }).map { it.name }

    @Test fun categoriesHideCompletedItems() {
        assertEquals(listOf("a", "w", "n"), names(ExploreTab.ARTIKEL))
        assertEquals(listOf("m"), names(ExploreTab.MAGAZIN))
        assertEquals(listOf("v"), names(ExploreTab.VIDEOS))
        assertEquals(emptyList<String>(), names(ExploreTab.PODCASTS))
    }

    @Test fun completedTabShowsOnlyCompletedAcrossFormats() {
        assertEquals(listOf("b", "p"), names(ExploreTab.ABGESCHLOSSEN))
    }

    @Test fun everyFormatHasACategoryTab() {
        GermanResourceFormat.entries.forEach {
            assert(exploreCategoryFor(it) != ExploreTab.ABGESCHLOSSEN)
        }
    }

    @Test fun roadmapKeepsCoachTabSelected() {
        assertEquals(ROUTE_COACH_FOR_TEST, com.example.dockRouteFor("roadmap"))
        assertEquals("coach", com.example.dockRouteFor("fortschritt"))
        assertEquals("uben", com.example.dockRouteFor("speak"))
        assertEquals("hub", com.example.dockRouteFor("hub"))
    }

    private companion object { const val ROUTE_COACH_FOR_TEST = "coach" }
}
