package com.example

import com.example.data.resource.NativeArticleRepository
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NativeArticleExtractionTest {
    private val body = "Die Werkstatt erklärt den Ablauf verständlich. Dabei werden Beobachtungen von Vermutungen getrennt. ".repeat(6)
    @Test fun publicArticleKeepsSourceAndRemovesNavigation() {
        val html = "<html><nav>Startseite</nav><article><header>Menü</header><h1>Arbeit im Team</h1><p>$body</p><aside>Werbung</aside></article></html>"
        val result = NativeArticleRepository.parse(html, "https://example.org/article", "Fallback")
        assertEquals("Arbeit im Team", result.title)
        assertTrue(result.text.contains("Werkstatt"))
        assertFalse(result.text.contains("Werbung"))
        assertFalse(result.text.contains("Menü"))
        assertEquals("https://example.org/article", result.sourceUrl)
    }
    @Test fun accessRestrictedStructuredArticleIsNotUsed() {
        assertThrows(IllegalArgumentException::class.java) {
            NativeArticleRepository.parse("""<script type="application/ld+json">{"@type":"NewsArticle","isAccessibleForFree":false,"articleBody":"$body"}</script>""", "https://example.org", "Titel")
        }
    }
    @Test fun pageShellCannotBePresentedAsArticle() {
        assertThrows(IllegalStateException::class.java) {
            NativeArticleRepository.parse("<html><main><p>Bitte anmelden.</p></main></html>", "https://example.org", "Titel")
        }
    }
    @Test fun structuredArticleCarriesPublisherImage() {
        val html = """<script type="application/ld+json">{"@type":"NewsArticle","headline":"Titel","image":{"url":"https://cdn.example.org/lead.jpg"},"articleBody":"$body"}</script>"""
        val result = NativeArticleRepository.parse(html, "https://example.org/a", "Titel")
        assertEquals("https://cdn.example.org/lead.jpg", result.imageUrl)
    }
    @Test fun htmlArticleFallsBackToOgImage() {
        val html = "<html><head><meta property=\"og:image\" content=\"https://img.example.org/og.jpg\"></head><article><h1>T</h1><p>$body</p></article></html>"
        val result = NativeArticleRepository.parse(html, "https://example.org/a", "T")
        assertEquals("https://img.example.org/og.jpg", result.imageUrl)
    }
    @Test fun nonHttpsOrLocalImageUrlsAreRejected() {
        assertEquals(null, NativeArticleRepository.metaImageUrl("<meta property='og:image' content='http://example.org/x.jpg'>"))
        assertEquals(null, NativeArticleRepository.metaImageUrl("<meta property='og:image' content='https://localhost/x.jpg'>"))
        assertEquals(null, NativeArticleRepository.metaImageUrl("<meta name='twitter:image' content='notaurl'>"))
    }
    @Test fun articleWithoutImageMetadataHasNoImage() {
        val html = "<html><article><h1>T</h1><p>$body</p></article></html>"
        assertEquals(null, NativeArticleRepository.parse(html, "https://example.org/a", "T").imageUrl)
    }
    @Test fun structuredDataObjectWithoutTypeDoesNotCrashParsing() {
        val html = """<script type="application/ld+json">{"@graph":[{"name":"ohne type"},{"@type":"NewsArticle","headline":"Mit Typ","articleBody":"$body"}]}</script>"""
        val result = NativeArticleRepository.parse(html, "https://example.org/a", "T")
        assertEquals("Mit Typ", result.title)
    }
    @Test fun untypedStructuredDataFallsBackToArticleMarkup() {
        val html = """<script type="application/ld+json">{"name":"x"}</script><article><h1>Fallback-Titel</h1><p>$body</p></article>"""
        assertEquals("Fallback-Titel", NativeArticleRepository.parse(html, "https://example.org/a", "T").title)
    }
    @Test fun leadImageIsFoundEvenWhenArticleTextCannotBeParsed() {
        val html = "<html><head><meta property=\"og:image\" content=\"https://img.example.org/lead.jpg\"></head><main><p>Bitte anmelden.</p></main></html>"
        assertEquals("https://img.example.org/lead.jpg", NativeArticleRepository.leadImageFromHtml(html))
    }
    @Test fun leadImageSurvivesUntypedStructuredData() {
        val html = """<script type="application/ld+json">{"@graph":[{"name":"x"},{"@type":"NewsArticle","image":"https://cdn.example.org/a.jpg"}]}</script>"""
        assertEquals("https://cdn.example.org/a.jpg", NativeArticleRepository.leadImageFromHtml(html))
    }
    @Test fun textAndImageExtractionShareStructuredScriptTraversal() {
        val html = """
            <script type="application/ld+json">{"@type":"WebPage","name":"ignore"}</script>
            <script type="application/ld+json">{"@graph":[{"@type":"NewsArticle","headline":"Zweite Quelle","image":{"url":"https://cdn.example.org/shared.jpg"},"articleBody":"$body"}]}</script>
        """.trimIndent()
        val article = NativeArticleRepository.parse(html, "https://example.org/a", "Fallback")
        assertEquals("Zweite Quelle", article.title)
        assertEquals("https://cdn.example.org/shared.jpg", article.imageUrl)
        assertEquals("https://cdn.example.org/shared.jpg", NativeArticleRepository.leadImageFromHtml(html))
    }

}
