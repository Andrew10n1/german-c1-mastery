package com.example

import com.example.data.resource.truncateFeedAtItemBoundary
import org.junit.Assert.*
import org.junit.Test

class FeedTruncationTest {
    private fun feed(items: Int) = "<rss><channel><title>t</title>" +
        (1..items).joinToString("") { "<item><title>e$it</title></item>" } + "</channel></rss>"

    @Test fun longFeedIsCutAtItemBoundaryAndClosed() {
        val out = truncateFeedAtItemBoundary(feed(100), maxItems = 10)
        assertEquals(10, Regex("</item>").findAll(out).count())
        assertTrue(out.endsWith("</item></channel></rss>"))
        assertFalse(out.contains("e11<"))
    }

    @Test fun shortFeedIsUnchanged() {
        val f = feed(5)
        assertEquals(f, truncateFeedAtItemBoundary(f, maxItems = 10))
    }
}
