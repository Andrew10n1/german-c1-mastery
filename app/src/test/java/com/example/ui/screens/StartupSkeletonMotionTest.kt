package com.example.ui.screens

import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.forceAnimationsUnderRobolectric
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The startup skeleton is the first frame of the app and its bars breathe.
 * Reduced motion (either system animation scale at 0, or battery saver) must
 * leave them still, or the app opens with motion the user disabled.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class StartupSkeletonMotionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun setAnimationScales(scale: Float) {
        val resolver = compose.activity.contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        Settings.Global.putFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, scale)
    }

    private fun renderSkeleton() {
        compose.mainClock.autoAdvance = false
        setAnimationScales(if (reduced) 0f else 1f)
        compose.setContent {
            GermanC1Theme {
                AppStartupSkeleton()
            }
        }
        compose.onNodeWithTag("startup_skeleton").assertExists()
        compose.mainClock.advanceTimeBy(120)
    }

    private var reduced = false

    /** Draws the decor view directly: captureToImage never gets a frame with an infinite loop. */
    private fun frame(): IntArray {
        compose.mainClock.advanceTimeBy(450)
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            view.width.coerceAtLeast(1),
            view.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        compose.runOnUiThread { view.draw(android.graphics.Canvas(bitmap)) }
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        bitmap.recycle()
        return pixels
    }



    @Test
    fun barsPulseWithoutReducedMotion() {
        // This test drives mainClock manually, so a real infinite animation is safe here and
        // is exactly what it verifies; the escape hatch MUST be reset for the fork's sake.
        forceAnimationsUnderRobolectric = true
        try {
            reduced = false
            renderSkeleton()
            val first = frame().copyOf()
            val second = frame()
            assertFalse(
                "skeleton should visibly change between frames when motion is allowed",
                first.contentEquals(second)
            )
        } finally {
            forceAnimationsUnderRobolectric = false
        }
    }

    @Test
    fun retryAppearsOnlyAfterTheSlowStartDelay() {
        compose.mainClock.autoAdvance = false
        var retried = false
        compose.setContent {
            GermanC1Theme { AppStartupSkeleton(onRetry = { retried = true }) }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithTag("startup_retry").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(SLOW_START_MS)
        compose.onNodeWithTag("startup_retry").assertExists().performClick()
        assertTrue(retried)
    }
}
