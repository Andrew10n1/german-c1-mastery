package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.audio.PodcastCatalogue
import com.example.audio.PodcastCatalogueLoader
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import com.example.ui.theme.GermanC1Theme
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Preview renders of the Podcasts area (8 Dec 2026). Not a gate: it only writes PNGs for the authoring
 * session, gated behind BEAT_SCREENSHOTS like the other previews. The real shipped catalogue asset is
 * rendered; connectivity and the native-library check are pinned through the screen's test seams so the
 * pictures do not depend on the runner. The fixture transcript below exists only in this test (the app
 * passes `previewTranscript = null`), and the streaming player is replaced by a labelled placeholder in
 * the shots that do not need it, because no audio plays in a headless run.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastsPreviewShotTest : BeatShotTestBase() {

    private val assets = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }

    private fun shipped(): PodcastCatalogue =
        PodcastCatalogueLoader.parse(JSONObject(File(assets, PodcastCatalogueLoader.FILE).readText()))

    private val placeholderPlayer: @androidx.compose.runtime.Composable (
        com.example.audio.PodcastCatalogueEntry, com.example.audio.PodcastEpisodeItem, Boolean
    ) -> Unit = { _, _, _ ->
        Box(
            Modifier.fillMaxWidth().height(160.dp).background(SbeColors.Surface1)
                .border(1.dp, SbeColors.Hairline),
            contentAlignment = Alignment.Center
        ) {
            Text("Player (Platzhalter im Screenshot)", color = SbeColors.TextSecondary)
        }
    }

    @Test
    fun podcastsList() {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(onBack = {}, catalogue = shipped(), online = true, asrAvailable = true)
            }
        }
        compose.waitForIdle()
        shot("preview_podcasts_list")
    }

    @Test
    fun podcastsListOffline() {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(onBack = {}, catalogue = shipped(), online = false, asrAvailable = true)
            }
        }
        compose.waitForIdle()
        shot("preview_podcasts_list_offline")
    }

    /** Stream entry without published text: the explicit "Transkript erzeugen (KI, lokal)" card with its costs. */
    @Test
    fun podcastsStreamDetailWithTranscriptAction() {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(
                    onBack = {}, catalogue = shipped(), initialEntryId = "fg001",
                    online = true, asrAvailable = true, player = placeholderPlayer
                )
            }
        }
        compose.waitForIdle()
        shot("preview_podcasts_detail_stream")
    }

    /** Political-content warning plus the offline state on a stream entry. */
    @Test
    fun podcastsStreamDetailOfflineWithWarning() {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(
                    onBack = {}, catalogue = shipped(), initialEntryId = "lnp047",
                    online = false, asrAvailable = true, player = placeholderPlayer
                )
            }
        }
        compose.waitForIdle()
        shot("preview_podcasts_detail_offline")
    }

    /** Video-only Commons file: link card, personality-rights warning, licence and attribution. */
    @Test
    fun podcastsLinkOnlyVideoDetail() {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(
                    onBack = {}, catalogue = shipped(), initialEntryId = "wende52",
                    online = true, asrAvailable = true
                )
            }
        }
        compose.waitForIdle()
        shot("preview_podcasts_detail_video_link")
    }

    /** Playable Commons video (Planet Wissen): in-app player, licence chip and attribution. */
    @Test
    fun podcastsPlayableVideoDetail() {
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(
                    onBack = {}, catalogue = shipped(), initialEntryId = "cv_der_kalte_krieg_planet_wissen",
                    online = true, asrAvailable = true
                )
            }
        }
        compose.waitForIdle()
        shot("preview_podcasts_detail_unverified")
    }

    /** The real player card with a fixture "KI-generiertes Transkript" (test-only text, labelled as the app labels it). */
    @Test
    fun podcastsStreamDetailWithTranscript() {
        val fixture = PublishedTranscript(
            "https://example.org/podcasts-shot",
            listOf(
                PublishedTranscriptCue("Dies ist ein Testtext für die Bildschirmvorschau.", 0L, 4_000L),
                PublishedTranscriptCue("Er stammt nicht aus einer Sendung.", 4_000L, 8_000L),
                PublishedTranscriptCue("Das Transkript wäre sonst vom Gerät erzeugt.", 8_000L, 12_000L)
            ),
            "AI_GENERATED",
            PodcastLocalAsrRepository.NOTICE_DE
        )
        compose.setContent {
            GermanC1Theme {
                PodcastsScreen(
                    onBack = {}, catalogue = shipped(), initialEntryId = "fg001",
                    online = true, asrAvailable = true, previewTranscript = fixture
                )
            }
        }
        compose.waitForIdle()
        shot("preview_podcasts_detail_transcript")
    }
}
