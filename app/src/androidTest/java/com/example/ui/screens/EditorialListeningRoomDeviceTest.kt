package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real picker and learning mission shell, with no audio URL, feed, or external page. */
@RunWith(AndroidJUnit4::class)
class EditorialListeningRoomDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun missionSelectionKeepsBackFixedAndDoesNotClaimListening() {
        val restore = staticFramesRequestedByTestRunner
        staticFramesRequestedByTestRunner = false
        compose.mainClock.autoAdvance = false
        val mission = AuthenticListeningMission("qa-listening-harbor", "Synthetische Hörmission", "QA", "synthetic",
            podcastFeedId = "", externalUrl = "", audioUrl = "", segmentStartSec = 0, segmentEndSec = 1,
            contextTrack = ContextTrack.GENERAL, mappedPillar = C1Pillar.NOMINALISIERUNG, difficulty = "Test",
            goetheExamPartTag = "", listeningMissionDe = "Lokaler Prüfauftrag", keyCollocationsToCatch = emptyList(),
            spokenFeaturesNoteDe = "", comprehensionProbes = emptyList(), speakingReactionPromptDe = "",
            writingTransferPromptDe = "", transcriptDe = "", transcriptEn = "", publishedAt = 0)
        val folder = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir.resolve("sonare-listening-practice-witness")
        check(folder.isDirectory || folder.mkdirs())
        var recorded = 0
        var exits = 0
        fun frame(name: String) {
            val shot = compose.onRoot().captureToImage().asAndroidBitmap()
            folder.resolve("$name.png").outputStream().use { assertTrue(shot.compress(Bitmap.CompressFormat.PNG,100,it)) }
        }
        try {
            compose.setContent {
                GermanC1Theme {
                    ListeningRouteScreen(onBack = { exits++ }, onWordTapped = { _,_,_,_ -> },
                        onRecordMediaMission = { _,_ -> recorded++ }, suppliedAuthenticMissions = listOf(mission),
                        suppliedMediaMissions = emptyList())
                }
            }
            compose.mainClock.advanceTimeBy(530)
            val back = compose.onNodeWithTag("listening_back_btn").assertIsDisplayed()
            val fixed = back.fetchSemanticsNode().boundsInRoot
            val title = compose.onNodeWithText(mission.title).performScrollTo().assertIsDisplayed()
            frame("01-harbor-picker")
            title.performClick()
            compose.mainClock.advanceTimeBy(112)
            assertEquals(fixed, back.fetchSemanticsNode().boundsInRoot)
            frame("02-harbor-mission-mid")
            compose.mainClock.advanceTimeBy(500)
            compose.onNodeWithText(mission.listeningMissionDe).assertIsDisplayed()
            frame("03-harbor-mission")
            back.performClick()
            compose.mainClock.advanceTimeBy(520)
            title.assertIsDisplayed()
            compose.runOnIdle { assertEquals(0, recorded); assertEquals(0, exits) }
            println("SONARE_LISTENING_PRACTICE_WITNESS=PASS back=fixed return=fixture_picker playback=not_requested")
        } finally {
            staticFramesRequestedByTestRunner = restore
            compose.mainClock.autoAdvance = true
        }
    }
}
