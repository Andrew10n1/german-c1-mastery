@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.audio.PodcastCatalogueLoader
import com.example.ui.ds.AppButton
import com.example.ui.ds.FocusMorphHost
import com.example.ui.ds.LocalNavAnimatedVisibilityScope
import com.example.ui.ds.LocalSharedTransitionScope
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real Compose pages, real navigation and a synthetic catalogue/player seam. Never streams audio. */
@RunWith(AndroidJUnit4::class)
class EditorialListeningJourneyDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun artworkCarriesIntoCatalogueAndReframesForEpisodeWithFixedBack() {
        val originalStatic = staticFramesRequestedByTestRunner
        staticFramesRequestedByTestRunner = false
        compose.mainClock.autoAdvance = false
        try {
            val catalogue = PodcastCatalogueLoader.parse(JSONObject("""{"shows":[{"id":"qa-show","title":"Synthetischer Verlag","publisher":"QA","websiteUrl":"https://example.invalid/","noteDe":""}],"entries":[{"id":"qa-episode","showId":"qa-show","title":"Eine synthetische Folge","publisher":"QA","language":"de","durationSec":960,"licenseName":"Fixture","attributionDe":"Synthetic QA only.","verification":"verified","verificationNoteDe":"Only a test.","mediaKind":"audio","audioUrl":"https://example.org/example.ogg","pageUrl":"https://example.org/example","transcript":"keins"}]}"""))
            assertEquals(1, catalogue.entries.size)
            val selected = mutableStateOf(ExploreTab.MAGAZIN)
            var host: SharedTransitionScope? = null
            compose.setContent {
                GermanC1Theme {
                    FocusMorphHost(Modifier.fillMaxSize()) {
                        val shared = LocalSharedTransitionScope.current
                        SideEffect { host = shared }
                        val nav = rememberNavController()
                        NavHost(nav, startDestination = "discover", enterTransition = { fadeIn(tween(190)) },
                            exitTransition = { fadeOut(tween(160)) }) {
                            composable("discover") {
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                    Column {
                                        ExploreHero(false, {}, counts = ExploreTab.entries.associateWith { 0 },
                                            selected = selected.value, onSelectRoom = { selected.value = it })
                                        if (selected.value == ExploreTab.PODCASTS) AppButton("Podcast-Mediathek", { nav.navigate("listen") }, tag = "qa_open_audio_room")
                                    }
                                }
                            }
                            composable("listen") {
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                    PodcastsScreen(onBack = { nav.popBackStack() }, catalogue = catalogue, online = false,
                                        asrAvailable = false, continueExploreCover = true,
                                        player = { _, _, _ -> Text("Lokaler Prüfplayer", Modifier.testTag("local_fixture_player")) })
                                }
                            }
                        }
                    }
                }
            }
            compose.mainClock.advanceTimeBy(14_250)
            compose.onNodeWithTag("explore_cover_PODCASTS").performClick()
            compose.mainClock.advanceTimeBy(420)
            val before = recordPrivateFrame("01-discovery")
            compose.onNodeWithTag("qa_open_audio_room").performClick()
            compose.mainClock.advanceTimeBy(120)
            compose.runOnIdle { assertTrue("art must be matched across destinations", host?.isTransitionActive == true) }
            val travelling = recordPrivateFrame("02-travelling-120ms")
            assertFalse(travelling.sameAs(before))
            compose.mainClock.advanceTimeBy(100)
            recordPrivateFrame("03-travelling-220ms")
            compose.mainClock.advanceTimeBy(340)
            compose.onNodeWithText("Echtes Deutsch im Gespräch").assertIsDisplayed()
            recordPrivateFrame("04-catalogue")
            val cover = compose.onNodeWithTag("podcast_editorial_room_art").assertIsDisplayed()
            val back = compose.onNodeWithTag("podcasts_back").assertIsDisplayed()
            val backAtList = back.fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("podcasts_list").performScrollToIndex(1)
            val listArt = cover.captureToImage().asAndroidBitmap()
            compose.onNodeWithTag("podcast_featured_play_qa-episode").performClick()
            compose.mainClock.advanceTimeBy(144)
            recordPrivateFrame("05-episode-reframe-144ms")
            compose.mainClock.advanceTimeBy(256)
            compose.onNodeWithTag("podcast_detail_qa-episode").assertIsDisplayed()
            compose.onNodeWithText("Eine synthetische Folge").assertIsDisplayed()
            val detailArt = cover.captureToImage().asAndroidBitmap()
            recordPrivateFrame("06-episode")
            assertEquals(backAtList, back.fetchSemanticsNode().boundsInRoot)
            assertEquals(listArt.width, detailArt.width)
            assertEquals(listArt.height, detailArt.height)
            assertFalse("camera should reframe the same art region", listArt.sameAs(detailArt))
            back.performClick()
            compose.mainClock.advanceTimeBy(400)
            compose.onNodeWithText("Echtes Deutsch im Gespräch").assertIsDisplayed()
            back.performClick()
            compose.mainClock.advanceTimeBy(440)
            compose.onNodeWithTag("explore_cover_PODCASTS").assertIsDisplayed()
            recordPrivateFrame("07-discovery-return")
            println("SONARE_CONTINUOUS_COVER_NATIVE=PASS hop=shared_element detail=reframed back=fixed return=discovery")
        } finally { staticFramesRequestedByTestRunner = originalStatic }
    }

    // Synthetic fixture only. Cache is private to the instrumented app and no artifact is uploaded.
    private fun recordPrivateFrame(file: String): Bitmap {
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
            .resolve("sonare-listening-journey")
        check(dir.isDirectory || dir.mkdirs())
        dir.resolve("$file.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        return image
    }
}
