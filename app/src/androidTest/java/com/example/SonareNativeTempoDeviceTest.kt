package com.example

import android.Manifest
import android.content.ContentValues
import android.graphics.Bitmap
import android.os.SystemClock
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.audio.NativeSpeedClipsLoader
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.engine.FastSpeechDictation
import com.example.domain.engine.TempoStepPlanner
import com.example.domain.model.C1Pillar
import com.example.ui.screens.HoerbuchPlayer
import com.example.ui.screens.renderVisualTempoBeat
import com.example.ui.screens.schnellHoerenCues
import com.example.ui.screens.tempoCandidates
import com.example.ui.theme.GermanC1Theme
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Disposable Android evidence. Host fixtures do not claim Heute plan generation or live ASR. */
@RunWith(AndroidJUnit4::class)
class SonareNativeTempoDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext.applicationContext

    private fun awaitTag(tag: String) = compose.waitUntil(timeoutMillis = 20_000) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        instrumentation.uiAutomation.waitForIdle(250, 3_000)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sonare-native-tempo-evidence/")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
            try {
                requireNotNull(resolver.openOutputStream(uri)).use {
                    assertTrue("Could not encode $name", bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun standaloneRouteHonorsOffOverride() {
        val previous = FeatureFlags.isEnabled(Feature.SCHNELL_HOEREN)
        val bounced = AtomicBoolean(false)
        FeatureFlags.override(Feature.SCHNELL_HOEREN, false)
        try {
            compose.setContent {
                GermanC1Theme {
                    NavHost(rememberNavController(), startDestination = ROUTE_SCHNELL_HOEREN) {
                        schnellHoerenRoute(onBack = { bounced.set(true) }, onMiss = { _, _ -> })
                    }
                }
            }
            compose.waitUntil(timeoutMillis = 10_000) { bounced.get() }
            compose.onNodeWithTag("schnell_hoeren").assertDoesNotExist()
        } finally {
            FeatureFlags.override(Feature.SCHNELL_HOEREN, previous)
        }
    }

    @Test fun standaloneRouteLoadsRankedCatalogueWithDisclosure() {
        val previous = FeatureFlags.isEnabled(Feature.SCHNELL_HOEREN)
        val highest = NativeSpeedClipsLoader.byTempo(NativeSpeedClipsLoader.load(context).getOrThrow().clips).first()
        val bounced = AtomicBoolean(false)
        FeatureFlags.override(Feature.SCHNELL_HOEREN, true)
        try {
            compose.setContent {
                GermanC1Theme {
                    NavHost(rememberNavController(), startDestination = ROUTE_SCHNELL_HOEREN) {
                        schnellHoerenRoute(onBack = { bounced.set(true) }, onMiss = { _, _ -> })
                    }
                }
            }
            val tag = "schnell_hoeren_clip_${highest.id}"
            awaitTag(tag)
            compose.onNodeWithTag(tag).assertIsDisplayed()
            compose.onNodeWithTag("schnell_hoeren_notice").assertTextContains("modellgeschätzt", substring = true)
            assertFalse("Enabled route unexpectedly bounced", bounced.get())
            capture("native-tempo-catalogue")
            compose.onNodeWithTag(tag).performClick()
            awaitTag("schnell_hoeren_transcript_toggle")
            compose.onNodeWithTag("schnell_hoeren_line").assertDoesNotExist()
            compose.onNodeWithTag("schnell_hoeren_consent_card").assertDoesNotExist()
            compose.onNodeWithTag("schnell_hoeren_notice").assertTextContains("modellgeschätzt", substring = true)
            compose.onNodeWithTag("schnell_hoeren_speed").performScrollTo().assertTextContains("Tempo 1×")
            capture("native-desk-original")
            compose.onNodeWithTag("schnell_hoeren_transcript_toggle").performScrollTo().performClick()
            awaitTag("schnell_hoeren_line")
            compose.onNodeWithTag("schnell_hoeren_transcript_toggle").performClick()
            compose.onNodeWithTag("schnell_hoeren_line").assertDoesNotExist()
            compose.onNodeWithTag("schnell_hoeren_speed").performClick().assertTextContains("Tempo 0,75×")
            compose.onNodeWithTag("schnell_hoeren_typing_btn").performScrollTo().assertIsDisplayed()
            if (highest.episodeUrl.startsWith("https://")) compose.onNodeWithTag("schnell_hoeren_source").assertExists()
            else compose.onNodeWithTag("schnell_hoeren_source").assertDoesNotExist()
            compose.onNodeWithTag("schnell_hoeren_next").assertExists()
            capture("native-desk-transport")
            compose.onNodeWithTag("schnell_hoeren_typing_btn").performClick()
            awaitTag("schnell_hoeren_typing_back")
        } finally {
            FeatureFlags.override(Feature.SCHNELL_HOEREN, previous)
        }
    }

    @Test fun embeddedBeatConsentAndNoSpeechUsesSkip() {
        val flag = Feature.ECHTES_TEMPO_STEP
        val previous = FeatureFlags.isEnabled(flag)
        val store = context.contentDataStore
        val key = ContentPrefs.VOICE_RECORDING_CONSENT
        val originalConsent = runBlocking { withTimeout(10_000) { store.data.first()[key] } }
        FeatureFlags.override(flag, true)
        try {
            runBlocking { withTimeout(10_000) { store.edit { it.remove(key) } } }
            val catalogue = NativeSpeedClipsLoader.load(context).getOrThrow()
            val decision = TempoStepPlanner.decide(30, emptyMap(), setOf(com.example.domain.model.C1SkillDomain.SPEAKING))
            assertTrue("Fixture must qualify for the planner", decision.scheduled)
            val clip = requireNotNull(TempoStepPlanner.pickClip(tempoCandidates(catalogue), 2f, 0))
            val beat = TempoStepPlanner.buildBeat(clip, decision, 0, C1Pillar.RHETORIK)
            val calls = mutableListOf<String>()
            compose.setContent {
                GermanC1Theme {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        renderVisualTempoBeat(beat, Color.White, onSkipStep = { calls.add("skip") }) {
                            calls.add("complete")
                        }
                    }
                }
            }
            awaitTag("schnell_hoeren_record")
            compose.onNodeWithTag("schnell_hoeren_consent_card").assertDoesNotExist()
            compose.onNodeWithTag("schnell_hoeren_record").performScrollTo().assertIsEnabled().performClick()
            awaitTag("schnell_hoeren_consent")
            compose.onNodeWithTag("schnell_hoeren_consent").performScrollTo().assertIsDisplayed()
            capture("native-tempo-consent")
            compose.onNodeWithTag("schnell_hoeren_consent_dismiss").performScrollTo().performClick()
            compose.onNodeWithTag("schnell_hoeren_consent_card").assertDoesNotExist()
            assertFalse(runBlocking { withTimeout(10_000) { store.data.first()[key] == true } })
            compose.onNodeWithTag("schnell_hoeren_record").performScrollTo().performClick()
            awaitTag("schnell_hoeren_consent")
            val permissionBefore = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            compose.onNodeWithTag("schnell_hoeren_consent").performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
            // Wait for hidden consent and a real persisted opt-in independently. The former
            // makes a missed off-screen tap distinguishable from a storage timeout.
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("schnell_hoeren_consent_card").fetchSemanticsNodes().isEmpty()
            }
            assertTrue("Visible consent closed but voice opt-in was not persisted",
                runBlocking { kotlinx.coroutines.withTimeoutOrNull(15_000) { store.data.first { it[key] == true } } != null })
            compose.onNodeWithTag("schnell_hoeren_record").assertIsEnabled()
            assertEquals("App opt-in is not an Android mic grant", permissionBefore,
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO))
            compose.onNodeWithTag("tempo_step_notice").assertTextContains("modellgeschätzt", substring = true)
            repeat(TempoStepPlanner.LINES) {
                compose.onNodeWithTag("schnell_hoeren_result").assertDoesNotExist()
                compose.onNodeWithTag("schnell_hoeren_next").performScrollTo().performClick()
            }
            compose.onNodeWithTag("tempo_step_done_score").assertDoesNotExist()
            compose.onNodeWithTag("tempo_step_continue").performScrollTo().assertIsDisplayed()
            capture("native-tempo-no-speech")
            compose.onNodeWithTag("tempo_step_continue").performClick()
            compose.runOnIdle { assertEquals(listOf("skip"), calls) }
        } finally {
            FeatureFlags.override(flag, previous)
            runBlocking { withTimeout(10_000) {
                store.edit { if (originalConsent == null) it.remove(key) else it[key] = originalConsent }
            } }
        }
    }
}

/** Live public stream, separate from synthetic UI gates. Proves decoder/position, not audibility. */
@RunWith(AndroidJUnit4::class)
class SonareNativeTempoPlaybackProbeTest {
    @Test fun catalogueOriginalDecodesAdvancesAndStopsAtCue() {
        val runner = InstrumentationRegistry.getInstrumentation()
        val context = runner.targetContext.applicationContext
        val clips = NativeSpeedClipsLoader.load(context).getOrThrow().clips
        val (clip, line) = requireNotNull(clips.asSequence().mapNotNull { clip ->
            FastSpeechDictation.lines(schnellHoerenCues(clip), max = TempoStepPlanner.LINES)
                .firstOrNull { it.endMs - it.startMs >= 2_500 }?.let { clip to it }
        }.firstOrNull()) { "Shipped catalogue did not contain a playable probe cue" }
        val prepared = CountDownLatch(1)
        val failed = AtomicBoolean(false)
        var cleanup: HoerbuchPlayer? = null
        try {
            runner.runOnMainSync {
                val player = HoerbuchPlayer(context, onError = { failed.set(true); prepared.countDown() })
                cleanup = player
                player.loadUrl(clip.audioUrl) { prepared.countDown() }
            }
            val player = requireNotNull(cleanup)
            assertTrue("Public original timed out (${clip.id})", prepared.await(50, TimeUnit.SECONDS))
            assertFalse("Could not prepare public original (${clip.id})", failed.get())
            runner.runOnMainSync {
                assertTrue("Cue outside decoded stream (${clip.id})", player.durationMs() >= line.endMs)
                player.setSpeed(1f)
                assertTrue("Cue did not start (${clip.id})", player.playSegment(line.startMs, line.endMs))
            }
            var firstPosition: Long? = null
            var position = -1L
            var advanced = false
            var stoppedAtCue = false
            val deadline = SystemClock.elapsedRealtime() + 20_000
            while (SystemClock.elapsedRealtime() < deadline && !stoppedAtCue && !failed.get()) {
                runner.runOnMainSync {
                    position = player.positionMs()
                    if (player.isPlaying() && position >= line.startMs - 300) {
                        val first = firstPosition
                        if (first == null) firstPosition = position else if (position - first >= 300) advanced = true
                    }
                    if (player.tickSegment()) {
                        position = player.positionMs()
                        stoppedAtCue = !player.isPlaying() && position >= line.endMs
                    }
                }
                if (!stoppedAtCue) SystemClock.sleep(60)
            }
            val evidence = "clip=${clip.id} cue=${line.startMs}..${line.endMs} ms first=$firstPosition last=$position"
            assertFalse("Playback error: $evidence", failed.get())
            assertTrue("Decoder position did not advance inside the cue: $evidence", advanced)
            assertTrue("Segment did not stop at its boundary: $evidence", stoppedAtCue)
            android.util.Log.i("NativeTempoProbe", "PASS $evidence")
        } finally {
            cleanup?.let { player -> runner.runOnMainSync { player.release() } }
        }
    }
}
