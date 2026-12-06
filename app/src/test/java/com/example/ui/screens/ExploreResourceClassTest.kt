package com.example.ui.screens

import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.data.resource.ResourceVerificationState
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Render-time resource classification (6 Dec 2026, worker 2): the class comes only from
 * fields the catalogue already carries — verification state, format, media availability —
 * via the same routing the open action uses. No persisted field, no invented status.
 */
class ExploreResourceClassTest {
    private fun res(
        id: String,
        format: GermanResourceFormat = GermanResourceFormat.ARTICLE,
        origin: ResourceOrigin = ResourceOrigin.CURATED,
        feed: String? = null,
        preferOriginal: Boolean = false,
        verification: ResourceVerificationState? = null
    ) = GermanLearningResource(
        id = id, title = id, sourceName = "Quelle", url = "https://example.org/$id", format = format,
        summaryDe = "x", publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "",
        origin = origin, podcastFeedId = feed, preferOriginal = preferOriginal
    ).let { r -> verification?.let { r.copy(verificationState = it) } ?: r }

    @Test
    fun fullInAppForReaderAndAudioRoutes() {
        assertEquals(ExploreResourceClass.FULL_IN_APP, exploreResourceClass(res("a")))
        assertEquals(ExploreResourceClass.FULL_IN_APP, exploreResourceClass(res("b", GermanResourceFormat.VISUAL_MAGAZINE)))
        assertEquals(ExploreResourceClass.FULL_IN_APP, exploreResourceClass(res("c", GermanResourceFormat.PODCAST, feed = "feed-1")))
    }

    @Test
    fun externalWithSupportForStudyCardRoutes() {
        assertEquals(ExploreResourceClass.EXTERNAL_WITH_SUPPORT, exploreResourceClass(res("v", GermanResourceFormat.VIDEO)))
        assertEquals(ExploreResourceClass.EXTERNAL_WITH_SUPPORT, exploreResourceClass(res("n", GermanResourceFormat.NEWS_BRIEF)))
        assertEquals(ExploreResourceClass.EXTERNAL_WITH_SUPPORT, exploreResourceClass(res("t", GermanResourceFormat.SCIENCE_TALK)))
        // Podcast without a live feed: no in-app playback, study card only.
        assertEquals(ExploreResourceClass.EXTERNAL_WITH_SUPPORT, exploreResourceClass(res("p", GermanResourceFormat.PODCAST)))
        // Rights-protected article-like source: studied as a card, never the reader.
        assertEquals(ExploreResourceClass.EXTERNAL_WITH_SUPPORT, exploreResourceClass(res("r", preferOriginal = true)))
    }

    @Test
    fun previewOnlyForKnownBadSources() {
        assertEquals(
            ExploreResourceClass.PREVIEW_ONLY,
            exploreResourceClass(res("u", verification = ResourceVerificationState.UNAVAILABLE))
        )
        assertEquals(
            ExploreResourceClass.PREVIEW_ONLY,
            exploreResourceClass(res("w", GermanResourceFormat.VIDEO, verification = ResourceVerificationState.UNAVAILABLE))
        )
    }

    @Test
    fun expiredKeepsItsRouteClass() {
        // A stale feed entry still opens its cached surface; only UNAVAILABLE drops to preview.
        assertEquals(
            ExploreResourceClass.FULL_IN_APP,
            exploreResourceClass(res("s", origin = ResourceOrigin.STALE_FEED))
        )
    }

    @Test
    fun classLabelsAreShortHonestGerman() {
        assertEquals("In der App", exploreClassLabelDe(ExploreResourceClass.FULL_IN_APP))
        assertEquals("Mit Lernkarte", exploreClassLabelDe(ExploreResourceClass.EXTERNAL_WITH_SUPPORT))
        assertEquals("Nur Vorschau", exploreClassLabelDe(ExploreResourceClass.PREVIEW_ONLY))
    }
}
