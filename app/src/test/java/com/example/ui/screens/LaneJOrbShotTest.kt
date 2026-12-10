package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.example.ui.components.LiveOrbStage
import com.example.ui.ds.PaletteB
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Lane J (3 Dec 2026 Berlin, Instinct): render proof of the flat Sprechen orb stage. Layout only. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LaneJOrbShotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @org.junit.Before
    fun screenshotsOnly() {
        org.junit.Assume.assumeTrue("screenshot workflow only", System.getenv("BEAT_SCREENSHOTS") != null)
    }

    private fun shot(name: String) {
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(500)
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
    fun orbStageLive() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(PaletteB.BgBase).padding(horizontal = 18.dp)) {
                    LiveOrbStage(
                        caption = "Dr. Markus Weber · Betreuer",
                        status = "Partner spricht",
                        bigLine = "Können Sie kurz erläutern, warum die Ergebnisse noch nicht vorliegen?",
                        level = 0.6f,
                        isLive = true,
                        modifier = Modifier.padding(top = 120.dp)
                    )
                }
            }
        }
        shot("lane_j_orb_live")
    }
}
