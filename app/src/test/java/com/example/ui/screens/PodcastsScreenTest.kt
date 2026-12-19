package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import com.example.audio.PodcastCatalogue
import com.example.audio.PodcastCatalogueEntry
import com.example.audio.PodcastCatalogueLoader
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PodcastTranscriptStatus
import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import com.example.ui.theme.GermanC1Theme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Podcasts screen (8 Dec 2026): pure helpers and Compose behaviour on a small inline catalogue, so every card is
 * in the viewport. The heavy player card is replaced through the screen's `player` seam (no audio, no Whisper in a
 * unit test); the real card is only rendered by the gated PodcastsPreviewShotTest.
 */
class PodcastsHelpersTest {
    @Test fun durationReadsLikeAPerson() {
        assertEquals("", podcastDurationDe(null))
        assertEquals("81 Sek.", podcastDurationDe(81))
        assertEquals("9 Min.", podcastDurationDe(540))
        assertEquals("1 Std.", podcastDurationDe(3600))
        assertEquals("1 Std. 23 Min.", podcastDurationDe(4980))
    }

    @Test fun sizeIsRoundedAndAbsentWhenUnknown() {
        assertEquals("", podcastSizeDe(null))
        assertEquals("", podcastSizeDe(0))
        assertEquals("ca. 66 MB", podcastSizeDe(66_100_000L))
        assertEquals("ca. 1 MB", podcastSizeDe(10_000L))
    }
}

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shows = """"shows":[{"id":"s1","title":"Testsendung","publisher":"Testverlag","websiteUrl":"https://example.org/","noteDe":""}]"""

    private val audio = """{"id":"a1","showId":"s1","title":"Folge mit Ton","publisher":"Testverlag","language":"de","durationSec":4980,
        "audioBytes":66100000,"licenseName":"CC BY-SA 4.0","licenseUrl":"https://creativecommons.org/licenses/by-sa/4.0/",
        "attributionDe":"Folge mit Ton, Testverlag, CC BY-SA 4.0. Quelle: https://archive.org/details/x","verification":"verified",
        "verificationNoteDe":"Metadaten gelesen.","verifiedOn":"2026-12-07","mediaKind":"audio",
        "audioUrl":"https://archive.org/download/x/y.ogg","pageUrl":"https://archive.org/details/x","transcript":"ki_moeglich",
        "levelNoteDe":"C1, Einschätzung.","warningDe":"Politische Inhalte: Meinung des Anbieters."}"""

    private val video = """{"id":"v1","showId":"s1","title":"Folge als Video","publisher":"Testverlag","language":"de","durationSec":81,
        "licenseName":"CC BY 4.0","licenseUrl":"https://creativecommons.org/licenses/by/4.0/",
        "attributionDe":"Folge als Video, Testverlag, CC BY 4.0. Quelle: https://commons.wikimedia.org/wiki/File:x.webm",
        "verification":"verified","verificationNoteDe":"Seite gelesen.","verifiedOn":"2026-12-07","mediaKind":"video",
        "pageUrl":"https://commons.wikimedia.org/wiki/File:x.webm","transcript":"keins","levelNoteDe":"C1, Einschätzung."}"""

    private val page = """{"id":"p1","showId":"s1","title":"Seite des Anbieters","publisher":"Testverlag","language":"de",
        "verification":"needs_verification","verificationNoteDe":"Nicht geprüft.","attributionDe":"Quelle: Testverlag.",
        "mediaKind":"page","pageUrl":"https://example.org/seite","transcript":"keins"}"""

    private fun catalogue(vararg entries: String): PodcastCatalogue = PodcastCatalogueLoader.parse(
        JSONObject("""{$shows,"entries":[${entries.joinToString(",")}]}""")
    ).also { assertTrue("fixture skipped: ${it.skipped}", it.skipped.isEmpty()) }

    private val shownPlayers = mutableListOf<Triple<String, String, Boolean>>()

    private val stubPlayer: @androidx.compose.runtime.Composable (PodcastCatalogueEntry, PodcastEpisodeItem, Boolean) -> Unit =
        { entry, episode, transcript ->
            shownPlayers += Triple(entry.id, episode.audioUrl, transcript)
            Box(Modifier.testTag("stub_player")) { Text("player ${entry.id} transcript=$transcript") }
        }

    private fun show(
        catalogue: PodcastCatalogue? = catalogue(audio, video, page),
        online: Boolean = true,
        asrAvailable: Boolean = true,
        initialEntryId: String? = null,
        onBack: () -> Unit = {},
        preview: PublishedTranscript? = null
    ) {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(
                    onBack = onBack, catalogue = catalogue, online = online, asrAvailable = asrAvailable,
                    initialEntryId = initialEntryId, player = stubPlayer, previewTranscript = preview
                )
            }
        }
        compose.waitForIdle()
    }

    @Test fun listLeadsWithOneFeaturedEpisodeAndKeepsEveryOtherEntryAsACompactRow() {
        show()
        compose.onNodeWithTag("podcasts").assertExists()
        compose.onNodeWithTag("podcast_show_s1").assertExists()
        // a1 is the only streamable entry, so it leads; it is not repeated as a row.
        compose.onNodeWithTag("podcast_featured_a1").assertExists()
        compose.onNodeWithTag("podcast_featured_play_a1").assertExists()
        compose.onAllNodesWithTag("podcast_row_a1").assertCountEquals(0)
        listOf("v1", "p1").forEach { compose.onNodeWithTag("podcast_row_$it").assertExists() }
        // Descriptions, chips and level notes are one tap deeper, not on the list.
        compose.onAllNodesWithTag("podcast_transcript_a1").assertCountEquals(0)
        compose.onAllNodesWithTag("podcast_licence_a1").assertCountEquals(0)
        compose.onAllNodesWithText("Schwierigkeit (modellgeschätzt)", substring = true).assertCountEquals(0)
        // What changes how a row opens stays visible; audio rows carry no access label.
        compose.onNodeWithTag("podcast_meta_v1", useUnmergedTree = true).assertTextContains("Video, nur Link", substring = true)
        compose.onNodeWithTag("podcast_meta_p1", useUnmergedTree = true).assertTextContains("Nur Link", substring = true)
        // Honest warnings stay on the featured card; the rest show a short "Hinweis" in the row meta.
        compose.onNodeWithTag("podcast_warning_a1", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("podcast_warning_v1", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun featuredEntryIsTheShortestStreamableOneNewestOnATie() {
        fun variant(id: String, seconds: Int, published: String) = audio
            .replace("\"id\":\"a1\"", "\"id\":\"$id\"")
            .replace("\"durationSec\":4980", "\"durationSec\":$seconds")
            .replace("\"pageUrl\":\"https://archive.org/details/x\"", "\"pageUrl\":\"https://archive.org/details/x\",\"publishedOn\":\"$published\"")
        val long = variant("long", 7200, "2024-01-01")
        val shortOld = variant("shortOld", 1260, "2019-11-19")
        val shortNew = variant("shortNew", 1260, "2021-10-13")
        assertEquals("shortNew", podcastFeaturedEntry(catalogue(long, shortOld, shortNew, video))?.id)
        assertNull(podcastFeaturedEntry(catalogue(video, page)))
    }

    @Test fun footerCarriesSourcesAndLicences() {
        show()
        compose.onNodeWithTag("podcasts_footer").assertExists()
    }

    @Test fun offlineBannerOnlyWhenOffline() {
        show(online = false)
        compose.onNodeWithTag("podcasts_offline").assertExists()
    }

    @Test fun noOfflineBannerWhenOnline() {
        show(online = true)
        compose.onAllNodesWithTag("podcasts_offline").assertCountEquals(0)
    }

    @Test fun emptyCatalogueShowsTheSharedEmptyState() {
        show(catalogue = PodcastCatalogue(shows = emptyList(), entries = emptyList(), footerDe = "", skipped = emptyList()))
        compose.onNodeWithTag("podcasts_empty").assertExists()
    }

    @Test fun streamDetailOffersAnExplicitTranscriptStepWithTheRealCost() {
        show()
        compose.onNodeWithTag("podcast_featured_play_a1").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("podcast_detail_a1").assertExists()
        compose.onNodeWithTag("stub_player").assertExists()
        // Nothing is generated before the learner asks.
        assertEquals(false, shownPlayers.last().third)
        compose.onNodeWithTag("podcast_transcript_card").assertExists()
        compose.onNodeWithTag("podcast_transcript_cost").assertTextContains("nur im WLAN empfohlen", substring = true)
        compose.onNodeWithTag("podcast_transcript_cost")
            .assertTextContains("${PodcastLocalAsrRepository.MODEL_DOWNLOAD_BYTES / 1_000_000L} MB", substring = true)
        compose.onNodeWithTag("podcast_transcript_cost").assertTextContains("ca. 66 MB", substring = true)
        compose.onNodeWithTag("podcast_transcript_create").assertIsEnabled()
        compose.onNodeWithText("Transkript erzeugen (KI, lokal)", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("podcast_detail_licence").assertCountEquals(0)
        compose.onNodeWithTag("podcast_detail_warning").assertExists()
        compose.onNodeWithTag("podcast_attribution").assertExists()
        compose.onNodeWithTag("podcast_episode_title").assertTextEquals("Folge mit Ton")
        compose.onNodeWithTag("podcast_credit").assertTextContains("Testverlag", substring = true)
        compose.onNodeWithTag("podcast_credit_license").assertTextEquals("CC BY-SA 4.0")
        compose.onAllNodesWithTag("podcast_open_licence").assertCountEquals(0)
    }

    @Test fun openingEpisodeWithoutWorkManagerKeepsThePlayerAvailable() {
        show(initialEntryId = "a1")
        compose.onNodeWithTag("stub_player").assertExists()
        compose.onNodeWithTag("podcast_offline_download").assertIsNotEnabled()
    }

    @Test fun tappingCreateTurnsTheTranscriptSectionOnAndRemovesTheCard() {
        show(initialEntryId = "a1")
        compose.onNodeWithTag("podcast_transcript_create").performClick()
        compose.waitForIdle()
        assertTrue("player was told to show the transcript", shownPlayers.last().third)
        compose.onAllNodesWithTag("podcast_transcript_card").assertCountEquals(0)
    }

    @Test fun createIsDisabledAndExplainedWhenOffline() {
        show(initialEntryId = "a1", online = false)
        compose.onNodeWithTag("podcast_detail_offline").assertExists()
        compose.onNodeWithTag("podcast_transcript_offline").assertExists()
        compose.onNodeWithTag("podcast_transcript_create").assertIsNotEnabled()
    }

    @Test fun createIsDisabledAndExplainedWithoutTheNativeLibrary() {
        show(initialEntryId = "a1", asrAvailable = false)
        compose.onNodeWithTag("podcast_transcript_unavailable").assertExists()
        compose.onNodeWithTag("podcast_transcript_create").assertIsNotEnabled()
    }

    @Test fun videoOnlyEntryIsALinkCardWithNoPlayerAndNoTranscriptAction() {
        show(initialEntryId = "v1")
        compose.onNodeWithTag("podcast_link_card").assertExists()
        compose.onNodeWithTag("podcast_open_page").assertExists()
        compose.onAllNodesWithTag("stub_player").assertCountEquals(0)
        compose.onAllNodesWithTag("podcast_transcript_create").assertCountEquals(0)
        compose.onAllNodesWithTag("podcast_open_licence").assertCountEquals(0)
    }

    @Test fun pageOnlyEntryOpensThePageAndShowsNoLicenceLabel() {
        show(initialEntryId = "p1")
        compose.onAllNodesWithTag("podcast_detail_licence").assertCountEquals(0)
        compose.onNodeWithTag("podcast_link_card").assertExists()
        compose.onNodeWithTag("podcast_verification_note").assertExists()
        compose.onAllNodesWithTag("podcast_open_licence").assertCountEquals(0)
        compose.onAllNodesWithTag("stub_player").assertCountEquals(0)
    }

    @Test fun backFromDetailReturnsToTheListBeforeLeavingTheScreen() {
        var left = 0
        show(initialEntryId = "a1", onBack = { left++ })
        compose.onNodeWithTag("podcast_detail_a1").assertExists()
        compose.onNodeWithTag("podcasts_back").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("podcasts_list").assertExists()
        assertEquals(0, left)
        compose.onNodeWithTag("podcasts_back").performClick()
        compose.waitForIdle()
        assertEquals(1, left)
    }

    @Test fun returnKeepsThePreviouslyVisibleCatalogueRow() {
        val extra = (1..20).map { i ->
            page.replace("\"p1\"", "\"extra_$i\"").replace("example.org/seite", "example.org/seite-$i")
        }
        show(catalogue = catalogue(audio, *extra.toTypedArray()))
        val row = "podcast_row_extra_18"
        compose.onNodeWithTag("podcasts_list").performScrollToNode(hasTestTag(row))
        compose.onNodeWithTag(row).performClick()
        compose.onNodeWithTag("podcast_detail_extra_18").assertExists()
        compose.onNodeWithTag("podcasts_back").performClick()
        compose.onNodeWithTag(row).assertIsDisplayed()
    }

    @Test fun transcriptNoneDoesNotAcceptPreviewOrOfferLocalCreation() {
        val noTranscript = audio.replace("ki_moeglich", "keins")
        val preview = PublishedTranscript("https://example.org/transcript.vtt", listOf(PublishedTranscriptCue("Test", 0L, 1000L)))
        show(catalogue = catalogue(noTranscript), initialEntryId = "a1", preview = preview)
        compose.onNodeWithTag("stub_player").assertExists()
        assertFalse(shownPlayers.last().third)
        compose.onNodeWithTag("podcast_transcript_create").assertDoesNotExist()
        compose.onNodeWithTag("podcast_clips_slot").assertDoesNotExist()
    }

    @Test fun chipsHelperMatchesTheCards() {
        val c = catalogue(audio, video, page)
        val a = podcastChips(c.entry("a1")!!)
        assertEquals("CC BY-SA 4.0", a.licence)
        assertNull(a.access)
        assertEquals("Video, nur Link", podcastChips(c.entry("v1")!!).access)
        assertEquals("Lizenz nicht geprüft", podcastChips(c.entry("p1")!!).licence)
        assertTrue(podcastCanOfferAsr(c.entry("a1")!!))
        assertFalse(podcastCanOfferAsr(c.entry("v1")!!))
        assertFalse(podcastCanOfferAsr(c.entry("p1")!!))
    }
}

/** Video feeds (8 Dec 2026): a card per feed, the episode list from the feed, a tap opens the in-app video player. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastsVideoFeedsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val feed = com.example.audio.PodcastFeedSpec(
        id = "video_test", name = "Testnachrichten", categoryDe = "Nachrichten · Testsender",
        rssUrl = "https://example.org/feed.xml", websiteUrl = "https://example.org", video = true
    )
    private val episode = PodcastEpisodeItem(
        feedId = "video_test", sourceName = "Testnachrichten", title = "Sendung vom Montag", audioUrl = "",
        pubDate = "Mon, 07 Dec 2026", durationLabel = "—", summaryDe = "Die Themen des Tages.",
        videoUrl = "https://tagesschau-progressive.ard-mcdn.de/video/a.mp4"
    )

    private fun show(result: Result<List<PodcastEpisodeItem>>) {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(
                    onBack = {}, catalogue = PodcastCatalogueLoader.parse(JSONObject("""{"shows":[{"id":"s1","title":"Testsendung","publisher":"Testverlag","websiteUrl":"https://example.org/","noteDe":""}],"entries":[{"id":"p1","showId":"s1","title":"x","publisher":"y","language":"de","verification":"needs_verification","verificationNoteDe":"n","attributionDe":"a","mediaKind":"page","pageUrl":"https://example.org/s","transcript":"keins"}]}""")),
                    online = true, videoFeeds = listOf(feed), videoEpisodes = { result }
                )
            }
        }
        compose.waitForIdle()
    }

    @Test fun feedCardOpensEpisodesAndTheirPlayer() {
        show(Result.success(listOf(episode)))
        compose.onNodeWithTag("video_feeds_head").assertExists()
        compose.onNodeWithTag("video_feed_video_test").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("video_feed_detail_video_test").assertExists()
        compose.onNodeWithText("Sendung vom Montag").assertExists()
        compose.onAllNodesWithTag("video_feed_player").assertCountEquals(0)
        compose.onNodeWithText("Sendung vom Montag").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("video_feed_player").assertExists()
    }

    @Test fun failedFetchShowsRetry() {
        show(Result.failure(IllegalStateException("offline")))
        compose.onNodeWithTag("video_feed_video_test").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("video_feed_error").assertExists()
    }
}
