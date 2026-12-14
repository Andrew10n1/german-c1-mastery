package com.example.ui

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedResourcesCodecTest {
    private val format = GermanResourceFormat.entries.first().name

    private fun entry(id: String, withUrl: Boolean = true) =
        """{"id":"$id","title":"T$id","source":"S","${if (withUrl) "url" else "x"}":"https://example.org/$id","format":"$format","summary":"","published":null,"access":""}"""

    @Test
    fun oneBrokenEntryDoesNotDropTheOtherBookmarks() {
        // Regression (5 Dec 2026 audit): the whole list was lost, then overwritten on the next save.
        val raw = "[" + listOf(entry("a"), entry("b", withUrl = false), entry("c")).joinToString(",") + "]"
        assertEquals(listOf("a", "c"), SavedResourcesCodec.parse(raw).map { it.id })
    }

    @Test
    fun unknownFormatEntryIsSkippedAndGarbageGivesEmpty() {
        val raw = "[" + entry("a").replace(format, "NOPE") + "," + entry("b") + "]"
        assertEquals(listOf("b"), SavedResourcesCodec.parse(raw).map { it.id })
        assertTrue(SavedResourcesCodec.parse("not json").isEmpty())
        assertTrue(SavedResourcesCodec.parse(null).isEmpty())
    }
    @Test
    fun bookmarkPreservesPublisherRouteAndFeedProvenance() {
        val article = GermanLearningResource("a", "Grafiken", "Quelle", "https://example.org/graphics",
            GermanResourceFormat.VISUAL_MAGAZINE, "", null, emptySet(), "Original bevorzugt",
            preferOriginal = true, licenceUrl = "https://example.org/license", roleDe = "Grafiken lesen")
        val episode = article.copy(id = "b", format = GermanResourceFormat.PODCAST,
            url = "https://example.org/episode", podcastFeedId = "real-feed", origin = ResourceOrigin.CACHED_FEED)
        assertEquals(listOf(article, episode), SavedResourcesCodec.parse(SavedResourcesCodec.encode(listOf(article, episode))))
    }
}
