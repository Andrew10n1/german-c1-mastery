package com.example.ui.ds

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Regression test for the FocusCelebration reduced-motion defect
 * (recon-opening-motion §B2-19, fixed 29 Nov 2026): with the animation
 * scales at 0 the old code animated to progress 1 instantly, which made
 * `visible` false and the celebration — verdict line included — never
 * render at all. The verdict is the only part that teaches, so under
 * reduced motion it must render statically at full opacity.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class FocusCelebrationMotionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun verdictRendersUnderReducedMotion() {
        val resolver = compose.activity.contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        Settings.Global.putFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 0f)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                FocusCelebration(headline = "Du hast Fortschritte gemacht.")
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Du hast Fortschritte gemacht.").assertExists()
    }
}
