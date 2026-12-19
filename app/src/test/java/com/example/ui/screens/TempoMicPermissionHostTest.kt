package com.example.ui.screens

import android.Manifest
import android.app.Application
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import com.example.SonareRobolectricTestRunner
import com.example.audio.NativeSpeedClipsLoader
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.engine.FastSpeechDictation
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import java.io.File
import java.time.Duration
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.ShadowSpeechRecognizer
import org.robolectric.shadows.util.DataSource

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class TempoMicPermissionHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.tempoPermissionFrames")?.let(::File) ?: return
        check(out.isDirectory || out.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }

    @Test fun deniedAndLateRepliesDoNotCaptureAndGrantRequiresAFreshTapOnTheExactCue() {
        val app = compose.activity.application
        System.getProperty("sonare.host.nativeMeta")?.let { path ->
            check((android.content.res.AssetManager::class.java.getDeclaredMethod("addAssetPath", String::class.java)
                .invoke(app.assets, path) as Int) > 0)
        }
        val library = NativeSpeedClipsLoader.load(app).getOrThrow()
        val clip = library.clips.first { FastSpeechDictation.lines(schnellHoerenCues(it), max = 2).size == 2 }
        val lines = FastSpeechDictation.lines(schnellHoerenCues(clip), max = 2)
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.RECORD_AUDIO)
        runBlocking { withTimeout(8_000) { app.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true } } }
        ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(true)
        ShadowMediaPlayer.addMediaInfo(DataSource.toDataSource(clip.audioUrl), ShadowMediaPlayer.MediaInfo((clip.endMs + 60_000).toInt(), 30))
        var player: ShadowMediaPlayer? = null
        ShadowMediaPlayer.setCreateListener { _, shadow -> player = shadow }
        val requests = ArrayList<Int>()
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                    assertEquals(Manifest.permission.RECORD_AUDIO, input)
                    requests += requestCode
                }
            }
        }
        try {
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), LocalActivityResultRegistryOwner provides owner) {
                    GermanC1Theme {
                        Column(Modifier.fillMaxSize().background(LocalVibePalette.current.imprintStageBg)
                            .verticalScroll(rememberScrollState()).padding(18.dp)) {
                            MirrorPane(clip, onClose = {}, onTyping = {}, embedded = true, lineLimit = 2, onFinish = { _, _ -> })
                        }
                    }
                }
            }
            compose.mainClock.autoAdvance = false
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(150))
            compose.mainClock.advanceTimeBy(420)
            fun play(index: Int) {
                val line = lines[index]
                node("schnell_hoeren_original").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(150))
                compose.mainClock.advanceTimeBy(160)
                for (cursor in line.startMs + 250 until line.endMs step 250) {
                    compose.runOnIdle { requireNotNull(player).setCurrentPosition(cursor.toInt()) }
                    compose.mainClock.advanceTimeBy(74)
                }
                compose.runOnIdle { requireNotNull(player).setCurrentPosition((line.endMs + 20).toInt()) }
                compose.mainClock.advanceTimeBy(180)
            }
            val mic = node("schnell_hoeren_record")
            fun cueControlLayout(): List<List<Float>> {
                val lineAnchor = node("tempo_step_line_count").fetchSemanticsNode().boundsInRoot
                val stage = node("schnell_hoeren_stage").fetchSemanticsNode().boundsInRoot
                return listOf("schnell_hoeren_original", "schnell_hoeren_record", "schnell_hoeren_next").map { tag ->
                    val bounds = node(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    assertTrue("$tag must stay within the action band above the changing stage", bounds.bottom <= stage.top)
                    listOf(bounds.left - lineAnchor.left, bounds.top - lineAnchor.top,
                        bounds.right - lineAnchor.left, bounds.bottom - lineAnchor.top)
                }
            }
            val initialControls = cueControlLayout()
            mic.assertIsNotEnabled()
            fun answer(granted: Boolean) {
                compose.runOnIdle { owner.activityResultRegistry.dispatchResult(requests.last(), granted) }
                compose.mainClock.advanceTimeBy(260)
            }
            fun notRecording() {
                compose.runOnIdle { assertNull(ShadowSpeechRecognizer.getLatestSpeechRecognizer()?.let { Shadows.shadowOf(it).lastRecognizerIntent }) }
                node("schnell_hoeren_result").assertDoesNotExist()
            }
            play(0)
            mic.assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.advanceTimeBy(200)
            assertEquals("mic notice=${compose.onAllNodesWithTag("schnell_hoeren_mic_notice").fetchSemanticsNodes().map { it.config }} permission=${compose.activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO)}", 1, requests.size)
            assertEquals("requesting permission must not move cue controls", initialControls, cueControlLayout())
            val pendingClick = mic.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.action
            compose.runOnIdle { pendingClick?.invoke() }
            assertEquals("a repeated tap while Android is pending must not open a second request", 1, requests.size)
            answer(false)
            node("schnell_hoeren_mic_notice").assertTextContains("Mikrofon nicht erlaubt", substring = true)
            notRecording()
            mic.assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.advanceTimeBy(160)
            node("schnell_hoeren_next").performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.advanceTimeBy(180)
            answer(false)
            node("schnell_hoeren_mic_notice").assertDoesNotExist()
            notRecording()
            play(1)
            mic.assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.advanceTimeBy(120)
            compose.runOnIdle { Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO) }
            answer(true)
            node("schnell_hoeren_mic_notice").assertTextContains("Tippe erneut auf Sprechen", substring = true)
            notRecording()
            compose.mainClock.autoAdvance = true
            node("tempo_step_line_count").performScrollTo().assertIsDisplayed()
            assertEquals("grant receipt must not move cue controls", initialControls, cueControlLayout())
            snap("01-cue-controls-after-grant-200")
            node("schnell_hoeren_mic_notice").performScrollTo().assertIsDisplayed()
            snap("01-granted-not-recording-200")
            mic.assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
            compose.mainClock.autoAdvance = false
            compose.mainClock.advanceTimeBy(320)
            val decoder = Shadows.shadowOf(requireNotNull(ShadowSpeechRecognizer.getLatestSpeechRecognizer()))
            compose.runOnIdle {
                assertEquals(3, requests.size)
                assertTrue(decoder.lastRecognizerIntent.getBooleanExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false))
                decoder.triggerOnResults(Bundle().apply { putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(lines[1].text)) })
            }
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120))
            compose.mainClock.advanceTimeBy(650)
            node("schnell_hoeren_result").assertTextContains("Wörtern erkannt", substring = true)
            compose.mainClock.autoAdvance = true
            node("tempo_step_line_count").performScrollTo().assertIsDisplayed()
            assertEquals("long comparison must not move cue controls", initialControls, cueControlLayout())
            node("schnell_hoeren_next").assertTextContains("Weiter")
            snap("03-cue-controls-on-comparison-200")
            node("schnell_hoeren_result").performScrollTo().assertIsDisplayed()
            snap("02-explicit-tap-compared-200")
        } finally {
            compose.mainClock.autoAdvance = true
            ShadowMediaPlayer.setCreateListener(null)
        }
    }
}
