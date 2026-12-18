package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real collection page, no personal words or sources. Does not open a browser or load remote imagery. */
@RunWith(AndroidJUnit4::class)
class EditorialLibraryArchiveDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun keepTabsStillWhileTheArchiveMovesFromWordsToTexts() {
        val restore = staticFramesRequestedByTestRunner
        staticFramesRequestedByTestRunner = false
        compose.mainClock.autoAdvance = false
        val resource = GermanLearningResource("qa-archive-text", "Eine lokale Probe", "QA", "https://example.invalid/archive",
            GermanResourceFormat.ARTICLE, "Synthetisch.", null, emptySet(), "Nur Test")
        val opened = mutableListOf<String>()
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir.resolve("sonare-library-archive-witness")
        check(dir.isDirectory || dir.mkdirs())
        fun frame(name: String) {
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            dir.resolve("$name.png").outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
        try {
            compose.setContent {
                GermanC1Theme {
                    EditorialCityCameraHost(EditorialCityRoom.ARCHIVE) {
                        BibliothekScreen(savedWords = emptyList(), savedResources = emptyList(), dueReviewCount = 0,
                            onOpenWord = { _,_,_,_ -> }, onReviewWords = {}, onOpenResource = { opened += it.id },
                            onOpenReadingRoom = {}, onExploreMore = {}, starterResources = listOf(resource))
                    }
                }
            }
            compose.mainClock.advanceTimeBy(600)
            val words = compose.onNodeWithTag("library_filter_0").assertIsSelected().assertIsDisplayed()
            val texts = compose.onNodeWithTag("library_filter_1").assertIsDisplayed()
            val fixed = listOf(words.fetchSemanticsNode().boundsInRoot, texts.fetchSemanticsNode().boundsInRoot)
            frame("01-woerter")
            texts.performClick()
            compose.mainClock.advanceTimeBy(112)
            assertEquals(fixed,listOf(words.fetchSemanticsNode().boundsInRoot,texts.fetchSemanticsNode().boundsInRoot))
            frame("02-archive-mid")
            compose.mainClock.advanceTimeBy(430)
            texts.assertIsSelected()
            assertEquals(fixed,listOf(words.fetchSemanticsNode().boundsInRoot,texts.fetchSemanticsNode().boundsInRoot))
            frame("03-texte")
            compose.onNodeWithTag("library_source_${resource.id}").performScrollTo().performClick()
            compose.runOnIdle { assertEquals(listOf(resource.id), opened) }
            println("SONARE_ARCHIVE_SHELF_WITNESS=PASS controls=fixed mode=texts source=opened_once")
        } finally {
            staticFramesRequestedByTestRunner = restore
            compose.mainClock.autoAdvance = true
        }
    }
}
