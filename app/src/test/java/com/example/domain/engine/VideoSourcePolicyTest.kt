package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * VideoSourcePolicy — ZDF explainer pages (29 Nov 2026, device feedback).
 *
 * The curated ZDF Global Politix video lives at
 * zdf.de/explainer/auslandsjournal-global-politix-100. Without the
 * "explainer" path marker, decide() returned EXTERNAL_FALLBACK for it and
 * the player showed a dead end ("Video nicht verfügbar") instead of the
 * provider embed — even though the resolver had already fetched the page
 * and only failed to find a permitted contentUrl in it.
 */
class VideoSourcePolicyTest {

    @Test fun zdfExplainerPageFallsBackToPublisherEmbed() {
        val decision = VideoSourcePolicy.decide(
            "https://www.zdf.de/explainer/auslandsjournal-global-politix-100"
        )
        assertEquals(VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED, decision.mode)
        assertEquals(
            "https://www.zdf.de/explainer/auslandsjournal-global-politix-100",
            decision.playbackUrl
        )
    }

    @Test fun plainZdfArticleStillFallsBackExternally() {
        val decision = VideoSourcePolicy.decide(
            "https://www.zdf.de/nachrichten/politik/irgendwas-100"
        )
        assertEquals(VideoSourcePolicy.PlaybackMode.EXTERNAL_FALLBACK, decision.mode)
    }
    @Test
    fun `unsafe publisher URL authorities fall back while standard HTTPS authorities pass`() {
        listOf(
            "http://www.zdf.de/explainer/test",
            "https://user@www.zdf.de/explainer/test",
            "https://www.zdf.de:8443/explainer/test",
            "https://[invalid/explainer/test"
        ).forEach { raw ->
            assertEquals(
                "$raw must not be embedded",
                VideoSourcePolicy.PlaybackMode.EXTERNAL_FALLBACK,
                VideoSourcePolicy.decide(raw).mode
            )
        }

        assertEquals(
            VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED,
            VideoSourcePolicy.decide("HTTPS://WWW.ZDF.DE:443/explainer/test").mode
        )
    }

}
