package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.staticFramesRequestedByTestRunner
import org.junit.Before
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Isolated native cover only: existing local artwork and synthetic empty category counts. */
@RunWith(AndroidJUnit4::class)
class ExploreEditorialDepthDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private var restoreStatic = true

    @Before fun enableMotionForThisWitnessOnly() {
        restoreStatic = staticFramesRequestedByTestRunner
        staticFramesRequestedByTestRunner = false
        compose.mainClock.autoAdvance = false
    }
    @After fun restoreRunnerDefault() { staticFramesRequestedByTestRunner = restoreStatic }

    @Test fun decorativeDepthMovesButRoomAndSearchStayStableAndActionable() {
        val scrollPx = mutableIntStateOf(0)
        var room: ExploreTab? = null
        val selected = mutableStateOf(ExploreTab.MAGAZIN)
        var searchCalls = 0
        var offset = 0
        compose.setContent {
            offset = with(LocalDensity.current) { 240.dp.roundToPx() }
            GermanC1Theme {
                Box(Modifier.width(390.dp).testTag("entdecken_native_witness")) {
                    ExploreHero(isLoading = false, onRefresh = {}, counts = ExploreTab.entries.associateWith { 0 },
                        selected = selected.value, onSelectRoom = { room = it; selected.value = it }, onToggleSearch = { searchCalls++ },
                        editorialScrollOffsetPx = { scrollPx.intValue })
                }
            }
        }
        // Finish the existing finite ambient entrance before comparing the distinct art motion.
        compose.mainClock.advanceTimeBy(14_250)
        val cover = compose.onNodeWithTag("entdecken_native_witness").assertIsDisplayed()
        val search = compose.onNodeWithTag("explore_search_toggle").assertIsDisplayed()
        val podcasts = compose.onNodeWithTag("explore_cover_PODCASTS").assertIsDisplayed()
        val searchBefore = search.fetchSemanticsNode().boundsInRoot
        val roomBefore = podcasts.fetchSemanticsNode().boundsInRoot
        val atRest = cover.captureToImage().asAndroidBitmap()
        compose.runOnIdle { scrollPx.intValue = offset }
        compose.mainClock.advanceTimeBy(48)
        compose.waitForIdle()
        val moved = cover.captureToImage().asAndroidBitmap()
        assertEquals(searchBefore, search.fetchSemanticsNode().boundsInRoot)
        assertEquals(roomBefore, podcasts.fetchSemanticsNode().boundsInRoot)
        assertArtMoves(atRest, moved)
        search.performClick()
        podcasts.performClick()
        compose.mainClock.advanceTimeBy(420)
        compose.runOnIdle { assertEquals(1, searchCalls); assertEquals(ExploreTab.PODCASTS, room) }
        podcasts.assertIsSelected()
        compose.onNodeWithText("ENTDECKEN · HÖREN").assertIsDisplayed()
        val roomFrame = cover.captureToImage().asAndroidBitmap()
        assertEquals(searchBefore, search.fetchSemanticsNode().boundsInRoot)
        assertEquals(roomBefore, podcasts.fetchSemanticsNode().boundsInRoot)
        assertArtMoves(moved, roomFrame)
        // Runner-local only, no upload. Inspect these pixels before claiming native visual acceptance.
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        dir.resolve("entdecken-art-at-rest.png").outputStream().use { assertTrue(atRest.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
        dir.resolve("entdecken-art-in-motion.png").outputStream().use { assertTrue(moved.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
        dir.resolve("entdecken-art-hoeren.png").outputStream().use { assertTrue(roomFrame.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
        println("SONARE_ENTDECKEN_DEPTH_NATIVE=PASS art_moves=true room_reframe=true fixed_search_and_room=true callbacks=2")
    }
    private fun assertArtMoves(before: android.graphics.Bitmap, after: android.graphics.Bitmap) {
        assertEquals(before.width, after.width)
        assertEquals(before.height, after.height)
        var differences = 0
        var samples = 0
        // Central upper artwork, outside search, text and the ornamental numeral.
        for (y in before.height/6 until before.height/3 step 3) for (x in before.width/4 until before.width/2 step 3) {
            val a = before.getPixel(x,y); val b = after.getPixel(x,y)
            fun d(shift: Int) = kotlin.math.abs(((a shr shift) and 255) - ((b shr shift) and 255))
            if (d(16) + d(8) + d(0) >= 30) differences++
            samples++
        }
        assertTrue("Art region must change materially in the native capture", samples > 100 && differences > samples/10)
    }

}
