package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.example.audio.PublishedTranscriptCue
import com.example.domain.engine.VideoPlayerState
import com.example.ui.components.IconDisc
import com.example.ui.components.MediaChip
import com.example.ui.components.MediaLens
import com.example.ui.components.SkipDisc
import com.example.ui.components.TranscriptSheet
import com.example.ui.components.VideoOverlayControls
import com.example.ui.ds.PaletteB
import com.example.ui.icons.AppIcon
import com.example.ui.theme.GermanC1Theme
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * 3 Dec 2026 Berlin (Instinct, Lane J): forced-state renders of the immersive kit: playing ring,
 * armed sleep timer, jump pill, video overlay while playing. Layout proof only, the live players
 * are not driven here.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ImmersiveStatesShotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun gate() {
        Assume.assumeTrue("screenshot workflow only", System.getenv("BEAT_SCREENSHOTS") != null)
    }

    private val cues = listOf(
        PublishedTranscriptCue("Heute sprechen wir darüber, wie Forschung den Körper versteht.", 0L, 4_000L),
        PublishedTranscriptCue("Zunächst geht es um die Frage, was Gesundheit eigentlich bedeutet.", 4_000L, 9_000L),
        PublishedTranscriptCue("Viele Studien zeigen, dass Schlaf und Bewegung zusammenhängen.", 9_000L, 14_000L),
        PublishedTranscriptCue("Daraus ergibt sich eine neue Sicht auf Vorsorge.", 14_000L, 19_000L)
    )

    private fun capture(name: String) {
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        lateinit var bitmap: android.graphics.Bitmap
        compose.runOnIdle {
            bitmap = android.graphics.Bitmap.createBitmap(
                view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888
            )
            view.draw(android.graphics.Canvas(bitmap))
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun podcastPlayingArmedJump() {
        compose.setContent {
            GermanC1Theme {
                Column(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(PaletteB.BgTop, PaletteB.BgMid, PaletteB.BgBase))),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MediaLens(
                        photoModel = null, progress = 0.38f, playing = true,
                        onToggle = {}, onScrub = {}, onScrubDone = {},
                        fallbackTitle = "Wie Forschung den Körper versteht",
                        modifier = Modifier.fillMaxWidth(0.6f).padding(top = 40.dp)
                    )
                    Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        SkipDisc(10, false, {}, "a")
                        MediaChip("1,25×", {}, "b")
                        SkipDisc(10, true, {}, "c")
                        IconDisc(AppIcon.TIMER, "Einschläfer an", {}, "d", armed = true)
                    }
                    val ls = rememberLazyListState()
                    var exp = remember { mutableStateOf(true) }
                    TranscriptSheet(
                        cues = cues, activeIndex = 1, listState = ls, follow = false, onFollowChange = {},
                        expanded = exp.value, onExpandedChange = { exp.value = it },
                        onSeek = {}, onWordTapped = { _, _ -> }, modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        capture("immersive_podcast_playing_390")
    }

    @Test
    fun videoPlayingOverlay() {
        compose.setContent {
            GermanC1Theme {
                Column(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(PaletteB.BgTop, PaletteB.BgMid, PaletteB.BgBase)))
                ) {
                    Box(Modifier.padding(top = 48.dp).fillMaxWidth().aspectRatio(16f / 9f).background(PaletteB.BgMid)) {
                        VideoOverlayControls(
                            state = VideoPlayerState.forSource("s").copy(isPlaying = true, positionMs = 45_000, durationMs = 120_000),
                            playing = true, title = "Stadtgrün gegen Hitze",
                            onSeek = {}, onTogglePlay = {}, onCycleSpeed = {}, onRetry = {}, onFullscreen = {}, onControlsInteracted = {}
                        )
                    }
                    val ls = rememberLazyListState()
                    var exp = remember { mutableStateOf(true) }
                    TranscriptSheet(
                        cues = cues, activeIndex = 2, listState = ls, follow = true, onFollowChange = {},
                        expanded = exp.value, onExpandedChange = { exp.value = it },
                        onSeek = {}, onWordTapped = { _, _ -> }, modifier = Modifier.weight(1f).padding(top = 12.dp)
                    )
                }
            }
        }
        capture("immersive_video_playing_390")
    }

    @Test
    fun sourceSheet() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(PaletteB.BgTop, PaletteB.BgMid, PaletteB.BgBase)))) {
                    com.example.ui.components.SourceSheet(
                        lines = listOf(
                            "Bild" to "Titelbild der Originalseite\nFoto: Quelle, CC BY 4.0",
                            "Text" to "Aus dem öffentlich gelieferten Artikeltext extrahiert. Bilder, Tabellen oder interaktive Elemente können fehlen.",
                            "Quelle" to "Deutschlandfunk · 12.03.2026"
                        ),
                        onDismiss = {}, actionLabel = "Original öffnen", onAction = {}
                    )
                }
            }
        }
        capture("immersive_source_sheet_390")
    }
}
