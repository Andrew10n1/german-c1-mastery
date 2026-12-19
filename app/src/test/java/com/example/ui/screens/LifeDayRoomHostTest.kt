package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.example.domain.lebenstag.LifeDayParser
import com.example.domain.lebenstag.LifeDayPlanner
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class LifeDayRoomHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun waitFor(tag: String) = compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.lifeFrames")?.let(::File) ?: return
        check(out.isDirectory || out.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }

    @Test fun firstBundledSceneKeepsItsAudioControlAndSkipNeverBecomesPractice() {
        val app = RuntimeEnvironment.getApplication()
        System.getProperty("sonare.host.lifeAssets")?.let { path ->
            check((android.content.res.AssetManager::class.java.getDeclaredMethod("addAssetPath", String::class.java)
                .invoke(app.assets, path) as Int) > 0)
        }
        val book = app.assets.open(LifeDayParser.ASSET).bufferedReader().use { LifeDayParser.parse(it.readText()) }
        val day = requireNotNull(book.day("schicht"))
        val first = day.scenes.first()
        assertTrue(!first.isListening)
        val requests = CopyOnWriteArrayList<Pair<String, Float>>()
        var playing by mutableStateOf<String?>(null)
        val restore = StateRestorationTester(compose)
        restore.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    LebenstageScreen(onBack = {}, isoWeekday = 1, backend = null,
                        onPlayScene = { scene, speed -> requests += scene.id to speed; playing = scene.id },
                        onStopScene = { playing = null }, isScenePlaying = { it.id == playing })
                }
            }
        }
        waitFor("lebenstag_day_schicht")
        snap("04-actual-life-shelf-200")
        node("lebenstag_day_schicht").performScrollTo().performClick()
        node("lebenstag_scene_time").assertTextContains(first.time)
        node("lebenstag_line_0").assertDoesNotExist()
        node("lebenstag_play").performScrollTo().performClick()
        assertEquals(listOf(first.id to 1.25f), requests.toList())
        node("lebenstag_show_text").performScrollTo().performClick()
        node("lebenstag_line_0").assertExists()
        snap("05-actual-life-transcript-200")
        node("lebenstag_skip").assertIsDisplayed().performClick()
        compose.waitUntil(10_000) { readLifeDayProgress(app, day.id).skipped == setOf(first.id) }
        compose.waitForIdle()
        assertTrue(readLifeDayProgress(app, day.id).practiced.isEmpty())
        assertEquals(null, playing)
        val time = day.scenes[1].time
        node("lebenstag_scene_time").assertTextContains(time)
        restore.emulateSavedInstanceStateRestore()
        waitFor("lebenstag_scene_time")
        node("lebenstag_scene_time").assertTextContains(time)
        node("lebenstag_back").performClick()
        node("lebenstag_day_schicht").performScrollTo().performClick()
        node("lebenstag_scene_time").assertTextContains(time)
        node("lebenstag_photo_credit").performScrollTo().assertTextContains("Julian Herzog", substring = true)
    }

    @Test fun corruptedAndFailedReceiptsCannotBeReportedAsSavedOrOverwriteLegacy() {
        val booked = LifeDayParser.parse("""{"days":[]}""")
        assertTrue(booked.days.isEmpty())
        val folder = tmp.newFolder("receipts")
        val legacy = "23;2;first"
        val store = LifeDayProgressStorage(folder) { legacy }
        val fromOld = store.load("schicht")
        assertEquals(setOf("first"), fromOld.doneScenes)
        assertTrue(fromOld.practiced.isEmpty())
        val fresh = store.update("schicht") { LifeDayPlanner.restart(it, LocalDate.now().toEpochDay()) }
        assertEquals(fresh, LifeDayProgressStorage(folder).load("schicht"))
        val receipt = File(folder, "schicht.receipt")
        receipt.writeText("damaged")
        assertTrue(runCatching { store.update("schicht") { it } }.isFailure)
        assertEquals("damaged", receipt.readText())
        val unavailable = LifeDayProgressStorage(tmp.newFile("not-a-directory")) { legacy }
        assertTrue(runCatching { unavailable.update("schicht") { it.copy(skipped = setOf("first")) } }.isFailure)
        assertEquals(fromOld, unavailable.load("schicht"))
    }
}
