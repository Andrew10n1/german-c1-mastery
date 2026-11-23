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
}
