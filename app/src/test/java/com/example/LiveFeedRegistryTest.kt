package com.example

import com.example.audio.LiveFeedRegistryLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** 12 Dec 2026: `podcasts/feed_registry.json` is read by the app; the shipped file must parse cleanly. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class LiveFeedRegistryTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private fun shipped() = LiveFeedRegistryLoader.parse(JSONObject(File(assets, LiveFeedRegistryLoader.FILE).readText()))

    @Test fun shippedRegistryParsesWithoutSkippedFeeds() {
        val r = shipped()
        assertEquals(emptyList<String>(), r.skipped)
        assertTrue(r.feeds.size >= 10)
        assertTrue(r.feeds.all { it.feedUrl.startsWith("https://") && it.websiteUrl.startsWith("https://") })
    }

    @Test fun inactiveFeedsAreNotShown() {
        assertFalse(shipped().feeds.any { it.id == "nsfw" })
    }

    @Test fun feedsWithPublishedTranscriptsComeFirst() {
        val feeds = shipped().feeds
        val withTranscript = feeds.takeWhile { it.transcriptInFeed == true }.map { it.id }
        assertTrue(withTranscript.containsAll(listOf("forschergeist", "cre", "lnp")))
        assertTrue(feeds.drop(withTranscript.size).none { it.transcriptInFeed == true })
        // Geschichten aus der Geschichte was checked on 12 Dec 2026: its feed carries no transcript.
        assertEquals(false, feeds.first { it.id == "gag" }.transcriptInFeed)
    }

    @Test fun badEntriesAreSkippedNotFatal() {
        val r = LiveFeedRegistryLoader.parse(JSONObject("""{"feeds":[
            {"id":"ok","title":"Gut","publisher":"P","feedUrl":"https://a.example/feed","websiteUrl":"https://a.example/","active":true,"priority":2},
            {"id":"http","title":"T","publisher":"P","feedUrl":"http://b.example/feed","websiteUrl":"https://b.example/","active":true},
            {"id":"ok","title":"Doppelt","publisher":"P","feedUrl":"https://c.example/feed","websiteUrl":"https://c.example/","active":true},
            {"id":"nodate","title":"T","publisher":"P","feedUrl":"https://d.example/feed","websiteUrl":"https://d.example/","active":true,"transcriptInFeed":true},
            {"id":"off","title":"T","publisher":"P","feedUrl":"https://e.example/feed","websiteUrl":"https://e.example/","active":false},
            {"id":"tx","title":"Mit","publisher":"P","feedUrl":"https://f.example/feed","websiteUrl":"https://f.example/","active":true,"priority":3,"transcriptInFeed":true,"transcriptCheckedOn":"2026-12-12"}
        ]}"""))
        assertEquals(listOf("tx", "ok"), r.feeds.map { it.id })
        assertEquals(3, r.skipped.size)
        assertEquals("reg_ok", r.feeds[1].toFeedSpec().id)
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class LiveFeedRegistrySwabianTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private fun shipped() = LiveFeedRegistryLoader.parse(JSONObject(File(assets, LiveFeedRegistryLoader.FILE).readText()))

    @Test fun swabianAndStuttgartFeedsShipAndLeadTheirGroup() {
        val feeds = shipped().feeds
        val swabian = feeds.filter { it.isSwabian }.map { it.id }
        assertTrue(swabian.containsAll(listOf("sag_bloss", "schwaebisch_fuer_anfaenger")))
        assertTrue(feeds.filter { it.regionDe == "Baden-Württemberg" }.map { it.id }.containsAll(listOf("podcannstatt", "swr1_leute")))
        // Regional feeds with a transcript come before every other transcript feed.
        assertEquals(setOf("sag_bloss", "podcannstatt"), feeds.take(2).map { it.id }.toSet())
    }

    @Test fun unknownSourceTagIsSkipped() {
        val r = LiveFeedRegistryLoader.parse(JSONObject("""{"feeds":[
            {"id":"x","title":"T","publisher":"P","feedUrl":"https://a.example/feed","websiteUrl":"https://a.example/","active":true,"sourceTag":"REGIONAL_BAVARIAN"}
        ]}"""))
        assertTrue(r.feeds.isEmpty())
        assertEquals(1, r.skipped.size)
    }
}
