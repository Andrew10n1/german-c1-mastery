package com.example

import com.example.data.resource.ArticleImageEnricher
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ArticleImageEnricherTest {

    @Before
    fun reset() = ArticleImageEnricher.clear()

    private fun resource(
        id: String,
        preferOriginal: Boolean = false,
        format: GermanResourceFormat = GermanResourceFormat.ARTICLE
    ) = GermanLearningResource(
        id = id,
        title = "Titel $id",
        sourceName = "Quelle-$id",
        url = "https://example.de/$id",
        format = format,
        summaryDe = "Zusammenfassung $id.",
        publishedAt = null,
        relatedSkills = emptySet(),
        accessNoteDe = "Frei zugaenglich.",
        preferOriginal = preferOriginal
    )

    @Test
    fun `warm caches the publisher image and never refetches`() = runTest {
        var fetches = 0
        val fetch: suspend (GermanLearningResource) -> String? = { res ->
            fetches++
            "https://example.de/img/${res.id}.jpg"
        }
        val r = resource("a")
        ArticleImageEnricher.warm(listOf(r), fetch)
        ArticleImageEnricher.warm(listOf(r), fetch)
        assertEquals("https://example.de/img/a.jpg", ArticleImageEnricher.cachedImageUrl("a"))
        assertEquals(1, fetches)
    }

    @Test
    fun `a fetched article without image is resolved and keeps the honest fallback`() = runTest {
        var fetches = 0
        ArticleImageEnricher.warm(listOf(resource("b"))) { fetches++; null }
        ArticleImageEnricher.warm(listOf(resource("b"))) { fetches++; null }
        assertNull(ArticleImageEnricher.cachedImageUrl("b"))
        assertTrue(ArticleImageEnricher.isResolved("b"))
        assertEquals(1, fetches)
    }

    @Test
    fun `preferOriginal sources are never fetched`() = runTest {
        var fetches = 0
        ArticleImageEnricher.warm(listOf(resource("c", preferOriginal = true))) { fetches++; "https://example.de/x.jpg" }
        assertEquals(0, fetches)
        assertFalse(ArticleImageEnricher.isResolved("c"))
    }

    @Test
    fun `non-https image urls are rejected`() = runTest {
        ArticleImageEnricher.warm(listOf(resource("d"))) { "http://example.de/insecure.jpg" }
        assertNull(ArticleImageEnricher.cachedImageUrl("d"))
    }

    @Test
    fun `a failing fetch marks the resource resolved without an image`() = runTest {
        ArticleImageEnricher.warm(listOf(resource("e"))) { throw java.io.IOException("offline") }
        assertNull(ArticleImageEnricher.cachedImageUrl("e"))
        assertTrue(ArticleImageEnricher.isResolved("e"))
    }

    @Test
    fun `podcasts and videos are eligible, preferOriginal podcast only with a feed`() {
        assertTrue(ArticleImageEnricher.isEligible(resource("p", format = GermanResourceFormat.PODCAST)))
        assertTrue(ArticleImageEnricher.isEligible(resource("v", format = GermanResourceFormat.VIDEO)))
        assertFalse(ArticleImageEnricher.isEligible(resource("po", preferOriginal = true, format = GermanResourceFormat.PODCAST)))
        assertTrue(ArticleImageEnricher.isEligible(
            resource("pf", preferOriginal = true, format = GermanResourceFormat.PODCAST).copy(podcastFeedId = "feed1")
        ))
    }

    @Test
    fun `warmAll uses podcast artwork from the feed`() = runTest {
        val r = resource("pod", format = GermanResourceFormat.PODCAST).copy(podcastFeedId = "feed1")
        ArticleImageEnricher.warmAll(listOf(r)) { id -> "https://cdn.example.de/$id/cover.jpg" }
        assertEquals("https://cdn.example.de/feed1/cover.jpg", ArticleImageEnricher.cachedImageUrl("pod"))
    }

    @Test
    fun `warmAll uses the YouTube thumbnail for a video`() = runTest {
        val r = resource("vid", format = GermanResourceFormat.VIDEO).copy(url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        ArticleImageEnricher.warmAll(listOf(r))
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", ArticleImageEnricher.cachedImageUrl("vid"))
    }

    @Test
    fun `youTubeThumbnail handles short links and rejects channels and other hosts`() {
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", ArticleImageEnricher.youTubeThumbnail("https://youtu.be/dQw4w9WgXcQ"))
        assertNull(ArticleImageEnricher.youTubeThumbnail("https://www.youtube.com/@EasyGerman"))
        assertNull(ArticleImageEnricher.youTubeThumbnail("https://example.de/watch?v=dQw4w9WgXcQ"))
        assertNull(ArticleImageEnricher.youTubeThumbnail("https://www.youtube.com/watch?v=short"))
    }

    @Test
    fun `lookups run at most four at once and cover more than sixteen items`() = runTest {
        var active = 0
        var peak = 0
        val items = (1..40).map { resource("m$it") }
        ArticleImageEnricher.warm(items) { r ->
            active++; peak = maxOf(peak, active)
            kotlinx.coroutines.yield()
            active--
            "https://example.de/${r.id}.jpg"
        }
        assertTrue("peak $peak", peak <= ArticleImageEnricher.MAX_CONCURRENT_FETCHES)
        assertEquals("https://example.de/m40.jpg", ArticleImageEnricher.cachedImageUrl("m40"))
    }
}
