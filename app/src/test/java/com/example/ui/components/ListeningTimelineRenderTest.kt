package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.audio.PublishedTranscriptCue
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The listening timeline is a real waveform only when the amplitude meter is
 * granted and attached; otherwise it must stay a plain scrubber with chapter
 * ticks, and say so in its description. The reference shows a dense waveform,
 * so this pins both halves: bars when there are samples, no invented bars when
 * there are none.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ListeningTimelineRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun render(samples: List<Float>, name: String, cueWaveform: List<Float> = emptyList()) {
        // 48 dp canvas at xxhdpi. Every bar must stay inside it: the earlier
        // geometry (62% baseline, 16 dp half-height) drew past the bottom edge
        // and the captured waveform looked cut off.
        val canvasPx = 48f * 3f
        listOf(0f, 0.01f, 0.5f, 1f).forEach { amplitude ->
            val span = waveformBarSpan(canvasPx, amplitude)
            assertTrue("bar at $amplitude starts above the canvas: ${span.start}", span.start >= 0f)
            assertTrue(
                "bar at $amplitude ends below the canvas: ${span.endInclusive}",
                span.endInclusive <= canvasPx
            )
        }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(LocalVibePalette.current.canvasBg)
                        .padding(16.dp)
                ) {
                    ListeningTimeline(
                        positionMs = 42_000,
                        durationMs = 180_000,
                        cueStartsMs = listOf(30_000, 75_000, 120_000, 150_000),
                        activeCueFraction = null,
                        liveSamples = samples,
                        cueWaveform = cueWaveform
                    )
                }
            }
        }
        repeat(3) {
            compose.mainClock.advanceTimeBy(400)
            compose.waitForIdle()
        }
        val node = compose.onNodeWithTag("podcast_timeline").fetchSemanticsNode()
        val description = node.config.getOrNull(SemanticsProperties.ContentDescription)
            ?.joinToString(" ").orEmpty()
        if (samples.isEmpty()) {
            assertTrue("a scrubber without samples must not claim a live level: $description",
                !description.contains("Live-Pegel"))
        } else {
            assertTrue("samples must be announced as a live level: $description",
                description.contains("Live-Pegel"))
        }
        if (cueWaveform.isEmpty()) {
            assertTrue("a timeline without cues must not claim transcript sections: $description",
                !description.contains("Transkript-Abschnitte"))
        } else {
            assertTrue("cue sections must be announced as transcript, not level: $description",
                description.contains("Transkript-Abschnitte"))
        }
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            view.width.coerceAtLeast(1),
            view.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        File("build/screenshots").mkdirs()
        FileOutputStream(File("build/screenshots/$name.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun waveformWithRealSamples() = render(
        samples = List(40) { i -> 0.25f + 0.6f * kotlin.math.abs(kotlin.math.sin(i * 0.7f)) },
        name = "podcast_waveform_live_390"
    )

    @Test
    fun scrubberWithoutMeter() = render(emptyList(), "podcast_waveform_quiet_390")

    @Test
    fun cueStripBeforePlayback() {
        val cues = listOf(
            PublishedTranscriptCue(text = "Kurz.", startMs = 0, endMs = 2_000),
            PublishedTranscriptCue(text = "Ein längerer Satz.", startMs = 2_000, endMs = 10_000)
        )
        render(
            samples = emptyList(),
            name = "podcast_waveform_cue_strip_390",
            cueWaveform = cueWaveformAmplitudes(cues, durationMs = 180_000)
        )
    }
}
