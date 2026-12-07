package com.example

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.ui.screens.ExploreTab
import com.example.ui.screens.ExploreOpenRoute
import com.example.ui.screens.exploreOpenRoute
import com.example.ui.screens.defaultExploreTab
import com.example.ui.screens.exploreCategoryFor
import com.example.ui.screens.filterForExploreTab
import com.example.ui.screens.sourceTagLabelDe
import com.example.ui.screens.exploreInterestScore
import com.example.ui.screens.estimateReadingTimeMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test fun interestScoreUsesTitleSummarySourceAndPrefixMatching() {
        val item = resource("score", GermanResourceFormat.ARTICLE).copy(
            title = "Wissenschaft und Technik",
            sourceName = "Deutschlandfunk",
            summaryDe = "Künstliche Intelligenz verändert Arbeit."
        )

        assertEquals(4, exploreInterestScore(item, setOf("Wissenschaft", "Künstliche Intelligenz", "Deutschlandfunk")))
        assertEquals(1, exploreInterestScore(item, setOf("Künst")))
        assertEquals(0, exploreInterestScore(item, setOf("Sport")))
    }

    @Test fun readingTimeEstimatorRoundsUpAt200WordsAndClampsToOneMinute() {
        assertEquals(1, estimateReadingTimeMinutes(""))
        assertEquals(1, estimateReadingTimeMinutes(" \n\t "))
        assertEquals(1, estimateReadingTimeMinutes(List(199) { "Wort" }.joinToString(" ")))
        assertEquals(1, estimateReadingTimeMinutes(List(200) { "Wort" }.joinToString(" ")))
        assertEquals(2, estimateReadingTimeMinutes(List(201) { "Wort" }.joinToString(" ")))
        assertEquals(2, estimateReadingTimeMinutes(List(400) { "Wort" }.joinToString(" ")))
        assertEquals(3, estimateReadingTimeMinutes(List(401) { "Wort" }.joinToString(" ")))
    }

    @Test fun completedTabShowsOnlyCompletedAcrossFormats() {
        assertEquals(listOf("b", "p"), names(ExploreTab.ABGESCHLOSSEN))
    }

    @Test fun podcastUsesPlayerOnlyWhenAPlayableFeedIsMapped() {
        val noFeed = resource("unmapped", GermanResourceFormat.PODCAST)
        val playable = noFeed.copy(podcastFeedId = "ldn")

        assertEquals(ExploreOpenRoute.STUDY_CARD, exploreOpenRoute(noFeed))
        assertEquals(ExploreOpenRoute.AUDIO_SHEET, exploreOpenRoute(playable))
    }

    @Test fun everyFormatHasACategoryTab() {
        GermanResourceFormat.entries.forEach {
            assert(exploreCategoryFor(it) != ExploreTab.ABGESCHLOSSEN)
        }
    }

    @Test fun roadmapKeepsHeuteTabSelected() {
        // 30 Nov 2026 (flat navigation): coach, progress and roadmap are branches of
        // Heute; the skill rooms belong to Studio. Audit M4 (3 Dec 2026, Instinct,
        // lane I): the coach assertion now matches the comment (was Studio).
        assertEquals("hub", com.example.dockRouteFor("roadmap"))
        // 7 Dec 2026 (UX audit P1-5): Coach is opened from Studio's header, Studio stays lit.
        assertEquals(com.example.ROUTE_STUDIO, com.example.dockRouteFor("coach"))
        assertEquals("hub", com.example.dockRouteFor("fortschritt"))
        assertEquals(com.example.ROUTE_STUDIO, com.example.dockRouteFor("speak"))
        assertEquals("hub", com.example.dockRouteFor("hub"))
    }

    // (Entdecken resources, 29 Nov 2026 — device feedback: with the feeds
    // down the curated catalog holds only 2 Artikel, so the hardcoded
    // ARTIKEL default opened on a near-empty tab while Magazin held 11.)
    private fun resource(id: String, format: GermanResourceFormat) = GermanLearningResource(
        id = id, title = id, sourceName = "S", url = "https://example.com/$id",
        format = format, summaryDe = "s", publishedAt = null,
        relatedSkills = emptySet(), accessNoteDe = ""
    )

    @Test fun defaultTabUsesFirstTabWithContent() {
        val curatedOnly = listOf(
            resource("a1", GermanResourceFormat.ARTICLE),
            resource("a2", GermanResourceFormat.ARTICLE),
            resource("m1", GermanResourceFormat.VISUAL_MAGAZINE)
        )
        assertEquals(ExploreTab.MAGAZIN, defaultExploreTab(curatedOnly, emptySet()))
        assertEquals(
            ExploreTab.ARTIKEL,
            defaultExploreTab(curatedOnly.filter { it.format == GermanResourceFormat.ARTICLE }, emptySet())
        )
        assertEquals(
            ExploreTab.VIDEOS,
            defaultExploreTab(listOf(resource("v1", GermanResourceFormat.VIDEO)), emptySet())
        )
        assertEquals(ExploreTab.ARTIKEL, defaultExploreTab(emptyList(), emptySet()))
        // Completed items do not count: a completed magazine leaves Artikel.
        assertEquals(
            ExploreTab.ARTIKEL,
            defaultExploreTab(curatedOnly, setOf("https://example.com/m1"))
        )
    }

    @Test fun sourceTagLabelsAreGerman() {
        // All 20 tags present in app/src/main/assets/c1_content_sources.json.
        val tags = listOf(
            "ACADEMIC", "BEFORE_AFTER", "CULTURE_IMMERSION", "DATA_LITERACY",
            "GENERAL_COLLOQUIAL", "ILLUSTRATED_LEARNING", "ILLUSTRATED_READING",
            "INFOGRAPHIC", "LEARNER_ADAPTED", "NATIVE_GERMAN", "NEWS",
            "PHOTO_DOCUMENTS", "PROVIDER_ORIGINAL", "PUBLISHER_MANUSCRIPTS",
            "REGIONAL_SWABIAN", "SWISS_GERMAN_VARIANTS", "VISUAL_EXPLAINER",
            "VISUAL_PROCESS", "WORKPLACE_TECHNICAL", "WRITING_REFERENCE"
        )
        tags.forEach { tag ->
            val label = sourceTagLabelDe(tag)
            assertTrue("tag $tag has no German label", label != tag)
            assertFalse("label for $tag still looks like an enum name: $label", label.contains('_'))
        }
        assertEquals("Vorher / Nachher", sourceTagLabelDe("BEFORE_AFTER"))
        assertEquals("Kultur & Eintauchen", sourceTagLabelDe("CULTURE_IMMERSION"))
        // Unknown tags pass through so a new tag never vanishes from the filter row.
        assertEquals("SOME_NEW_TAG", sourceTagLabelDe("SOME_NEW_TAG"))
    }

    private companion object { const val ROUTE_COACH_FOR_TEST = "coach" }
}
