package com.example.data.resource

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreFeedRefreshTest {
    private fun feed(id: String) = ResourceFeed(
        id, id, "https://example.org/rss", setOf("example.org"),
        GermanResourceFormat.ARTICLE, emptySet(), ""
    )

    @Test fun publishesFastFeedAndKeepsItWhenSlowSiblingHitsDeadline() = runTest {
        val published = mutableListOf<String>()
        val cancelled = CompletableDeferred<Unit>()
        val result = async {
            GermanLearningResourceDiscovery.collectExploreFeeds(
                feeds = listOf(feed("slow"), feed("fast")),
                deadlineMillis = 1_000,
                fetch = {
                    if (it.id == "slow") {
                        try { awaitCancellation() } finally { cancelled.complete(Unit) }
                    }
                    delay(10)
                    it.id
                },
                onResult = { _, value -> published += value }
            )
        }
        advanceTimeBy(11)
        assertEquals(listOf("fast"), published)
        assertFalse(result.isCompleted)
        advanceTimeBy(989)
        runCurrent()
        assertFalse(result.await())
        assertTrue(cancelled.isCompleted)
        assertEquals(listOf("fast"), published)
    }

    @Test fun completionDoesNotWaitForDeadlineWhenFeedsFinish() = runTest {
        val published = mutableListOf<String>()
        val result = GermanLearningResourceDiscovery.collectExploreFeeds(
            feeds = listOf(feed("a"), feed("b")), deadlineMillis = 1_000,
            fetch = { it.id }, onResult = { _, value -> published += value }
        )
        assertTrue(result)
        assertEquals(setOf("a", "b"), published.toSet())
        assertEquals(0L, testScheduler.currentTime)
    }
}
