package com.example

import com.example.audio.PodcastCatalogue
import com.example.audio.PodcastCatalogueLoader
import com.example.audio.PodcastMediaKind
import com.example.audio.PodcastTranscriptStatus
import com.example.audio.PodcastVerification
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Podcast catalogue (8 Dec 2026): schema and honesty rules (inline fixtures) plus invariants of the
 * shipped asset. The asset test is the gate that no entry ships without a licence record, an rss-stream
 * note or a needs-verification flag, with unique ids and https stream URLs on known hosts.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class PodcastCatalogueTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }

    private fun asset(): PodcastCatalogue =
        PodcastCatalogueLoader.parse(JSONObject(File(assets, PodcastCatalogueLoader.FILE).readText()))

    private val verifiedAudio = """{"id":"v1","showId":"s1","title":"Folge 1","publisher":"P","language":"de","durationSec":3600,
        "audioBytes":1000,"licenseName":"CC BY-SA 4.0","licenseUrl":"https://creativecommons.org/licenses/by-sa/4.0/",
        "attributionDe":"Folge 1, P, CC BY-SA 4.0.","verification":"verified","verificationNoteDe":"Metadaten gelesen.",
        "verifiedOn":"2026-12-07","mediaKind":"audio","audioUrl":"https://archive.org/download/x/y.ogg",
        "pageUrl":"https://archive.org/details/x","transcript":"ki_moeglich","levelNoteDe":"C1, Einschätzung."}"""

    private val linkCard = """{"id":"l1","showId":"s1","title":"Seite","publisher":"P","language":"de","verification":"needs_verification",
        "verificationNoteDe":"Nicht geprüft.","attributionDe":"Quelle: P.","mediaKind":"page","pageUrl":"https://example.org/",
        "transcript":"keins"}"""

    private val rssAudio = """{"id":"r1","showId":"s1","title":"Folge 2","publisher":"P","language":"de","durationSec":1800,
        "audioBytes":29000000,"licenseName":"Alle Rechte vorbehalten","licenseUrl":null,
        "attributionDe":"Folge 2, P, Alle Rechte vorbehalten; Stream aus dem RSS-Feed. Quelle: https://example.org/folge2",
        "verification":"rss_stream",
        "verificationNoteDe":"Aus dem RSS-Feed des Anbieters abgelesen; nur für diese private Version freigegeben.",
        "mediaKind":"audio","audioUrl":"https://podcast-mp3.dradio.de/podcast/2026/12/04/folge2.mp3",
        "pageUrl":"https://example.org/folge2","transcript":"ki_moeglich","levelNoteDe":"C1, Einschätzung."}"""

    private fun parse(vararg entries: String): PodcastCatalogue = PodcastCatalogueLoader.parse(
        JSONObject(
            """{"shows":[{"id":"s1","title":"Show","publisher":"P","websiteUrl":"https://example.org/","noteDe":""}],
               "entries":[${entries.joinToString(",")}]}"""
        )
    )

    private fun JSONObject.with(vararg changes: Pair<String, Any?>): String {
        val copy = JSONObject(toString())
        changes.forEach { (k, v) -> if (v == null) copy.put(k, JSONObject.NULL) else copy.put(k, v) }
        return copy.toString()
    }

    private fun skipped(entry: String) = parse(entry).also { assertTrue("expected skip: ${it.entries}", it.entries.isEmpty()) }.skipped

    // ---- rules on inline fixtures ----

    @Test fun validVerifiedAudioAndLinkCardParse() {
        val c = parse(verifiedAudio, linkCard)
        assertEquals(emptyList<String>(), c.skipped)
        assertEquals(listOf("v1", "l1"), c.entries.map { it.id })
        val v = c.entry("v1")!!
        assertTrue(v.isVerified && v.isStreamable)
        assertEquals("1:00:00", v.durationLabel)
        assertEquals(PodcastTranscriptStatus.ASR_POSSIBLE, v.transcript)
        val l = c.entry("l1")!!
        assertFalse(l.isVerified)
        assertFalse(l.isStreamable)
        assertNull(l.licenseName)
        assertNull(l.licenseUrl)
    }

    @Test fun durationLabelFormats() {
        val c = parse(JSONObject(verifiedAudio).with("durationSec" to 563))
        assertEquals("9:23", c.entries.single().durationLabel)
        val unknown = parse(JSONObject(verifiedAudio).with("durationSec" to null))
        assertEquals("", unknown.entries.single().durationLabel)
    }

    @Test fun toEpisodeItemCarriesStreamAndSource() {
        val ep = parse(verifiedAudio).entries.single().toEpisodeItem("Show")!!
        assertEquals("https://archive.org/download/x/y.ogg", ep.audioUrl)
        assertEquals("Show", ep.sourceName)
        assertEquals("https://archive.org/details/x", ep.sourceUrl)
        assertEquals("1:00:00", ep.durationLabel)
        assertNull(ep.transcriptUrl)
        assertNull(parse(linkCard).entries.single().toEpisodeItem("Show"))
    }

    @Test fun verifiedEntryWithoutLicenceIsRejected() {
        val base = JSONObject(verifiedAudio)
        assertTrue(skipped(base.with("licenseName" to null)).single().contains("licen"))
        assertTrue(skipped(base.with("licenseUrl" to null)).isNotEmpty())
        assertTrue(skipped(base.with("licenseUrl" to "ftp://example.org/x")).isNotEmpty())
        assertTrue(skipped(base.with("attributionDe" to "")).isNotEmpty())
        assertTrue(skipped(base.with("verificationNoteDe" to "")).isNotEmpty())
        assertTrue(skipped(base.with("verifiedOn" to null)).isNotEmpty())
    }

    @Test fun unverifiedEntryMustNotClaimALicenceOrStream() {
        val base = JSONObject(linkCard)
        assertTrue(skipped(base.with("licenseName" to "CC BY 4.0")).isNotEmpty())
        assertTrue(skipped(base.with("licenseUrl" to "https://creativecommons.org/licenses/by/4.0/")).isNotEmpty())
        assertTrue(skipped(base.with("audioUrl" to "https://example.org/a.mp3", "mediaKind" to "audio")).isNotEmpty())
        assertTrue(skipped(base.with("transcript" to "ki_moeglich")).isNotEmpty())
        assertTrue(skipped(base.with("verificationNoteDe" to "")).isNotEmpty())
        assertTrue(skipped(base.with("mediaKind" to "video")).isNotEmpty())
    }

    @Test fun rssStreamAudioParsesAndKeepsItsHonestyRules() {
        val e = parse(rssAudio).entries.single()
        assertEquals(PodcastVerification.RSS_STREAM, e.verification)
        assertTrue(e.isStreamable)
        assertTrue(e.showsVerificationNote)
        val base = JSONObject(rssAudio)
        assertTrue(skipped(base.with("licenseName" to null)).isNotEmpty())
        assertTrue(skipped(base.with("licenseUrl" to "http://example.org/lizenz")).isNotEmpty())
        assertTrue(skipped(base.with("verificationNoteDe" to "")).isNotEmpty())
        assertTrue(skipped(base.with("levelNoteDe" to "")).isNotEmpty())
        assertTrue(skipped(base.with("attributionDe" to "")).isNotEmpty())
        assertTrue(skipped(base.with("mediaKind" to "page")).isNotEmpty())
        assertTrue(skipped(base.with("audioUrl" to "http://podcast-mp3.dradio.de/x.mp3")).isNotEmpty())
    }

    @Test fun rssStreamWithoutPageUrlFallsBackToTheShowSite() {
        val e = parse(JSONObject(rssAudio).with("pageUrl" to "")).entries.single()
        assertEquals("https://example.org/", e.pageUrl)
        assertTrue(e.isStreamable)
        // verified and needs-verification entries still need their real page
        assertTrue(skipped(JSONObject(verifiedAudio).with("pageUrl" to "")).isNotEmpty())
        assertTrue(skipped(JSONObject(linkCard).with("pageUrl" to "")).isNotEmpty())
    }

    @Test fun unknownEnumValuesAreRejected() {
        assertTrue(skipped(JSONObject(verifiedAudio).with("verification" to "maybe")).isNotEmpty())
        assertTrue(skipped(JSONObject(verifiedAudio).with("mediaKind" to "radio")).isNotEmpty())
        assertTrue(skipped(JSONObject(verifiedAudio).with("transcript" to "vielleicht")).isNotEmpty())
    }

    @Test fun streamAndPageUrlsMustBeHttps() {
        assertTrue(skipped(JSONObject(verifiedAudio).with("audioUrl" to "http://archive.org/download/x/y.ogg")).isNotEmpty())
        assertTrue(skipped(JSONObject(verifiedAudio).with("pageUrl" to "http://archive.org/details/x")).isNotEmpty())
        assertTrue(skipped(JSONObject(verifiedAudio).with("audioUrl" to null)).isNotEmpty())
    }

    @Test fun onlyAudioEntriesCarryAnAudioUrl() {
        val video = JSONObject(verifiedAudio).with("mediaKind" to "video", "transcript" to "keins")
        assertTrue("video with a stream url must be rejected", skipped(video).isNotEmpty())
        val ok = JSONObject(verifiedAudio).with("mediaKind" to "video", "transcript" to "keins", "audioUrl" to null)
        assertEquals(PodcastMediaKind.VIDEO_FILE, parse(ok).entries.single().mediaKind)
    }

    @Test fun transcriptStatusRules() {
        val base = JSONObject(verifiedAudio)
        // published needs https url and a mime type the repository can parse
        assertTrue(skipped(base.with("transcript" to "veroeffentlicht")).isNotEmpty())
        assertTrue(
            skipped(
                base.with("transcript" to "veroeffentlicht", "transcriptUrl" to "https://example.org/t.vtt", "transcriptMimeType" to "text/html")
            ).isNotEmpty()
        )
        val published = parse(
            base.with("transcript" to "veroeffentlicht", "transcriptUrl" to "https://example.org/t.vtt", "transcriptMimeType" to "text/vtt")
        ).entries.single()
        assertEquals(PodcastTranscriptStatus.PUBLISHED, published.transcript)
        assertEquals("text/vtt", published.toEpisodeItem("S")!!.transcriptMimeType)
        // ASR offer and a published url exclude each other; keins must not carry a url
        assertTrue(skipped(base.with("transcriptUrl" to "https://example.org/t.vtt")).isNotEmpty())
        assertTrue(skipped(base.with("transcript" to "keins", "transcriptUrl" to "https://example.org/t.vtt")).isNotEmpty())
    }

    @Test fun duplicateIdAndUnknownShowAndBadDurationAreRejected() {
        val c = parse(verifiedAudio, verifiedAudio)
        assertEquals(1, c.entries.size)
        assertTrue(c.skipped.single().contains("duplicate"))
        assertTrue(skipped(JSONObject(verifiedAudio).with("showId" to "nope")).single().contains("unknown show"))
        assertTrue(skipped(JSONObject(verifiedAudio).with("durationSec" to 0)).isNotEmpty())
        assertTrue(skipped(JSONObject(verifiedAudio).with("durationSec" to 90_000)).isNotEmpty())
    }

    @Test fun groupingFollowsShowOrderAndDropsEmptyShows() {
        val c = PodcastCatalogueLoader.parse(
            JSONObject(
                """{"shows":[{"id":"a","title":"A","publisher":"P","websiteUrl":"https://a.org/"},
                             {"id":"b","title":"B","publisher":"P","websiteUrl":"https://b.org/"},
                             {"id":"c","title":"C","publisher":"P","websiteUrl":"https://c.org/"}],
                   "entries":[${JSONObject(verifiedAudio).with("id" to "x1", "showId" to "c")},
                              ${JSONObject(verifiedAudio).with("id" to "x2", "showId" to "a")},
                              ${JSONObject(verifiedAudio).with("id" to "x3", "showId" to "c")}]}"""
            )
        )
        val grouped = c.groupedByShow()
        assertEquals(listOf("a", "c"), grouped.map { it.first.id })
        assertEquals(listOf("x1", "x3"), grouped[1].second.map { it.id })
    }

    @Test fun badShowIsSkippedWithoutBreakingTheRest() {
        val c = PodcastCatalogueLoader.parse(
            JSONObject(
                """{"shows":[{"id":"s1","title":"S","publisher":"P","websiteUrl":"http://insecure.org/"},
                             {"id":"s1","title":"S","publisher":"P","websiteUrl":"https://ok.org/"}],"entries":[$verifiedAudio]}"""
            )
        )
        assertEquals(listOf("s1"), c.shows.map { it.id })
        assertEquals(1, c.skipped.size)
        assertEquals(1, c.entries.size)
    }

    @Test fun emptyOrMissingSectionsGiveAnEmptyCatalogue() {
        val c = PodcastCatalogueLoader.parse(JSONObject("{}"))
        assertTrue(c.entries.isEmpty() && c.shows.isEmpty() && c.groupedByShow().isEmpty())
    }

    // ---- invariants of the shipped asset ----

    @Test fun shippedAssetParsesWithoutSkippedEntries() {
        val c = asset()
        assertEquals("entries skipped by the loader: ${c.skipped}", emptyList<String>(), c.skipped)
        assertTrue("catalogue has entries", c.entries.size >= 10)
        assertTrue("footer text present", c.footerDe.isNotBlank())
    }

    @Test fun idsAreUniqueAndEveryEntryHasAKnownShow() {
        val c = asset()
        assertEquals(c.entries.size, c.entries.map { it.id }.toSet().size)
        assertEquals(c.shows.size, c.shows.map { it.id }.toSet().size)
        c.entries.forEach { assertNotNull("show of ${it.id}", c.show(it.showId)) }
        assertEquals(c.entries.size, c.groupedByShow().sumOf { it.second.size })
        assertEquals("every show has at least one entry", c.shows.size, c.groupedByShow().size)
    }

    @Test fun noEntryShipsWithoutALicenceRecordStreamNoteOrOpenFlag() {
        asset().entries.forEach { e ->
            when (e.verification) {
                PodcastVerification.VERIFIED -> {
                    assertTrue("${e.id} licence name", !e.licenseName.isNullOrBlank())
                    assertTrue("${e.id} licence url", e.licenseUrl!!.startsWith("https://creativecommons.org/"))
                    assertTrue("${e.id} attribution names the licence", e.attributionDe.contains(e.licenseName!!))
                    assertTrue("${e.id} attribution names a source", e.attributionDe.contains("Quelle"))
                    assertTrue("${e.id} verification evidence", e.verificationNoteDe.isNotBlank() && e.verifiedOn in setOf("2026-12-07", "2026-12-08"))
                    assertTrue("${e.id} difficulty note", e.levelNoteDe.contains("Einschätzung"))
                }
                PodcastVerification.RSS_STREAM -> {
                    assertTrue("${e.id} licence name", !e.licenseName.isNullOrBlank())
                    assertTrue("${e.id} attribution names the licence", e.attributionDe.contains(e.licenseName!!))
                    assertTrue("${e.id} attribution names a source", e.attributionDe.contains("Quelle"))
                    assertTrue("${e.id} explains the stream", e.verificationNoteDe.contains("RSS-Feed"))
                    assertTrue("${e.id} flags the private build", e.verificationNoteDe.contains("privat"))
                    assertEquals("${e.id} streams audio", PodcastMediaKind.AUDIO, e.mediaKind)
                    assertTrue("${e.id} difficulty note", e.levelNoteDe.contains("Einschätzung"))
                }
                PodcastVerification.NEEDS_VERIFICATION -> {
                    assertNull("${e.id} must not claim a licence", e.licenseName)
                    assertNull("${e.id} must not claim a licence url", e.licenseUrl)
                    assertNull("${e.id} must not stream", e.audioUrl)
                    assertEquals(PodcastMediaKind.PAGE, e.mediaKind)
                    assertTrue("${e.id} says what is open", e.verificationNoteDe.contains("Nicht geprüft"))
                }
            }
        }
    }

    @Test fun streamsComeOnlyFromVerifiedHostsAndAreHttps() {
        val allowed = setOf("upload.wikimedia.org", "archive.org", "podcast-mp3.dradio.de", "audio.podigee-cdn.net")
        val streams = asset().entries.filter { it.audioUrl != null }
        assertTrue(streams.isNotEmpty())
        streams.forEach { e ->
            val host = java.net.URI(e.audioUrl!!).host
            assertTrue("${e.id} stream host $host", host in allowed)
            assertTrue("${e.id} verified or rss stream", (e.isVerified || e.verification == PodcastVerification.RSS_STREAM) && e.mediaKind == PodcastMediaKind.AUDIO)
            assertTrue("${e.id} needs a real duration", (e.durationSec ?: 0) > 60)
            assertTrue("${e.id} needs a byte size for the WLAN hint", (e.audioBytes ?: 0L) > 1_000_000L)
        }
    }

    @Test fun asrOnlyWhereThereIsAStreamAndPublishedOnlyWithAUrl() {
        asset().entries.forEach { e ->
            if (e.transcript == PodcastTranscriptStatus.ASR_POSSIBLE) assertTrue("${e.id} ASR needs a stream", e.isStreamable)
            if (e.transcript == PodcastTranscriptStatus.PUBLISHED) assertNotNull("${e.id} published url", e.transcriptUrl)
            if (!e.isStreamable) assertEquals("${e.id} link entries offer no transcript", PodcastTranscriptStatus.NONE, e.transcript)
        }
    }

    @Test fun carriesTheVerifiedShowsAndPlayableCommonsVideos() {
        val c = asset()
        assertTrue("no unchecked link card is left", c.entries.all { it.isVerified || it.verification == PodcastVerification.RSS_STREAM })
        val playable = c.entries.filter { it.isPlayableVideo }
        assertTrue("many playable videos", playable.size >= 25)
        playable.forEach { e ->
            assertTrue("${e.id} video host", java.net.URI(e.videoUrl!!).host == "upload.wikimedia.org")
            assertTrue("${e.id} is a webm file", e.videoUrl!!.endsWith(".webm"))
            assertTrue("${e.id} has a duration", (e.durationSec ?: 0) > 0)
            assertTrue("${e.id} stays inside the playback policy", com.example.domain.engine.VideoSourcePolicy.isPermittedDirectMedia(e.videoUrl))
        }
        val verifiedShows = c.entries.filter { it.isVerified }.map { it.showId }.toSet()
        assertTrue(verifiedShows.containsAll(setOf("forschergeist", "lnp", "meine_wende", "terra_x", "planet_wissen", "br_lernen", "erklaer")))
        assertTrue(c.entries.count { it.showId == "forschergeist" && it.isStreamable } >= 6)
    }

    @Test fun personalityAndPoliticalWarningsArePresentWhereRelevant() {
        val c = asset()
        c.entries.filter { it.showId == "meine_wende" }.forEach {
            assertTrue("${it.id} personality warning", it.warningDe!!.contains("Persönlichkeitsrechte"))
        }
        c.entries.filter { it.showId == "lnp" && it.isVerified }.forEach {
            assertTrue("${it.id} political warning", it.warningDe!!.contains("Politische"))
        }
    }

    @Test fun shippedTextHasNoMachineAuthoredLearnerContentMarkers() {
        // The catalogue is metadata. It must carry no questions, summaries or exercises.
        val raw = File(assets, PodcastCatalogueLoader.FILE).readText()
        listOf("\"questions\"", "\"summary\"", "\"quiz\"", "\"exercise\"").forEach { assertFalse(it, raw.contains(it)) }
    }
}
