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
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.curriculum.HoerbuchClip
import com.example.data.curriculum.HoerbuchLabels
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchSentence
import com.example.data.curriculum.HoerbuchWork
import com.example.data.curriculum.LeseLabels
import com.example.data.curriculum.LeseSource
import com.example.data.curriculum.LeseText
import com.example.data.curriculum.LesetexteLibrary
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditorialCatalogueInteriorDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun evidence(folder: String, frame: String) {
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir.resolve(folder)
        check(dir.isDirectory || dir.mkdirs())
        val pixels = compose.onRoot().captureToImage().asAndroidBitmap()
        dir.resolve("$frame.png").outputStream().use { assertTrue(pixels.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    @Test fun originalTextKeepsBackStillAndRestoresTheCatalogueScroll() {
        val restore = staticFramesRequestedByTestRunner
        staticFramesRequestedByTestRunner = false
        compose.mainClock.autoAdvance = false
        try {
            val shelf = LesetexteLibrary((1..20).map { i ->
                LeseText("qa-$i", "Synthetischer Text $i", "QA", 0, "Probe", "", "",
                    LeseSource("QA", "https://example.invalid/text/$i", "Fixture", "Synthetic only", ""), 14,
                    listOf("Dieser Absatz ist eine lokale Probe. Er wird nicht aus dem Netz geladen."))
            }, LeseLabels("Lokaler Test", "", ""))
            compose.setContent {
                GermanC1Theme {
                    EditorialCityCameraHost(EditorialCityRoom.READING_ROOM) { LesetexteScreen(onBack = {}, library = shelf) }
                }
            }
            compose.mainClock.advanceTimeBy(500)
            val back = compose.onNodeWithTag("lesetexte_back").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("lesetexte_list").performScrollToIndex(17)
            val title = compose.onNodeWithTag("lesetexte_text_qa-17").assertIsDisplayed()
            evidence("sonare-text-catalogue", "01-shelf")
            title.performClick()
            compose.mainClock.advanceTimeBy(110)
            assertEquals(back, compose.onNodeWithTag("lesetexte_reader_back").assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
            evidence("sonare-text-catalogue", "02-reader-mid")
            compose.mainClock.advanceTimeBy(500)
            compose.onNodeWithText("Synthetischer Text 17").assertIsDisplayed()
            evidence("sonare-text-catalogue", "03-reader")
            compose.onNodeWithTag("lesetexte_reader_back").performClick()
            compose.mainClock.advanceTimeBy(530)
            title.assertIsDisplayed()
            println("SONARE_TEXT_INTERIOR_WITNESS=PASS back=fixed original=opened return=retained_list_position")
        } finally {
            staticFramesRequestedByTestRunner = restore
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun audiobookUnavailableStateKeepsTheSameBackControlPosition() {
        val restore = staticFramesRequestedByTestRunner
        staticFramesRequestedByTestRunner = false
        compose.mainClock.autoAdvance = false
        try {
            val work = HoerbuchWork("qa-work", "Lokales Prüfbuch", "QA", 0, "", "", "", "")
            val clips = (1..18).map { i ->
                HoerbuchClip("qa-clip-$i", work.id, "Synthetischer Ausschnitt $i", "QA", 10.0,
                    "__nonexistent_synthetic_audio__.ogg", 1.0, 4, 4.0, 0.0,
                    listOf(HoerbuchSentence("Ein rein lokaler Prüftext.", 0, 9000, 0)))
            }
            compose.setContent {
                GermanC1Theme {
                    EditorialCityCameraHost(EditorialCityRoom.AUDIOBOOK_ROOM) {
                        HoerbuchScreen(onBack = {}, library = HoerbuchLibrary(listOf(work), clips, HoerbuchLabels("QA","QA","QA","")))
                    }
                }
            }
            compose.mainClock.advanceTimeBy(500)
            val back = compose.onNodeWithTag("hoerbuch_back").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("hoerbuch_list").performScrollToIndex(17)
            // One library intro plus one work heading precede clip 1.
            val row = compose.onNodeWithTag("hoerbuch_clip_qa-clip-16").assertIsDisplayed()
            evidence("sonare-audio-catalogue", "01-shelf")
            row.performClick()
            compose.mainClock.advanceTimeBy(108)
            assertEquals(back, compose.onNodeWithTag("hoerbuch_player_back").assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
            evidence("sonare-audio-catalogue", "02-open-mid")
            compose.mainClock.advanceTimeBy(510)
            // Missing synthetic local asset is deliberate. This is not a playback or audio proof.
            compose.onNodeWithTag("hoerbuch_failed").assertIsDisplayed()
            evidence("sonare-audio-catalogue", "03-unavailable")
            compose.onNodeWithTag("hoerbuch_player_back").performClick()
            compose.mainClock.advanceTimeBy(550)
            row.assertIsDisplayed()
            println("SONARE_AUDIO_INTERIOR_WITNESS=PASS back=fixed unavailable=readable return=retained_list_position")
        } finally {
            staticFramesRequestedByTestRunner = restore
            compose.mainClock.autoAdvance = true
        }
    }
}
