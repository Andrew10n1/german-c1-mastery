package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.SonareRobolectricTestRunner
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareColor
import com.example.ui.theme.GermanC1Theme
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w320dp-h640dp-xxhdpi")
class ProfileGoalKnobHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun savedGoalGestureBoundariesAndExplicitStepsAgreeAtLargeText() {
        val saved = mutableStateOf(37)
        val requested = arrayListOf<Int>()
        compose.runOnIdle { org.robolectric.RuntimeEnvironment.setFontScale(2f) }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), LocalSonareReveal provides false) {
                GermanC1Theme {
                    Column(Modifier.fillMaxSize().background(SonareColor.Canvas).padding(horizontal = 24.dp)) {
                        ProfileDailyGoal(saved.value) { requested += it; saved.value = it }
                    }
                }
            }
        }
        val dial = compose.onNodeWithTag("daily_goal_dial").assertIsDisplayed()
        val less = compose.onNodeWithContentDescription("Tagesziel verringern").assertIsDisplayed()
        val more = compose.onNodeWithContentDescription("Tagesziel erhöhen").assertIsDisplayed()
        fun value(minutes: Int) = dial.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Tagesziel $minutes Minuten"))
        value(37)
        snap("01-saved-37-minutes")
        more.performClick()
        value(45)
        more.assertIsNotEnabled()
        less.performClick()
        value(37)

        dial.performTouchInput {
            val angle = Math.toRadians(136.0)
            click(center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (width * .45f))
        }
        value(10)
        less.assertIsNotEnabled()
        dial.performTouchInput {
            // The bottom gap has no tick and must not select or store a goal.
            click(center + Offset(0f, width * .45f))
        }
        value(10)
        compose.runOnIdle { assertEquals(listOf(45, 37, 10), requested) }

        dial.performTouchInput {
            down(center)
            moveTo(center + Offset(width * .42f, 0f), delayMillis = 120L)
            cancel()
        }
        value(10)
        compose.runOnIdle { assertEquals(listOf(45, 37, 10), requested) }
        dial.performTouchInput {
            down(center)
            moveTo(center - Offset(0f, width * .40f), delayMillis = 120L)
            up()
        }
        compose.runOnIdle {
            assertEquals(4, requested.size)
            assertEquals(true, requested.last() > 10)
        }
        snap("02-saved-after-release")
    }

    private fun snap(name: String) {
        val output = System.getProperty("sonare.host.profileGoalFrames")?.let(::File) ?: return
        check(output.isDirectory || output.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            File(output, "$name.png").outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            bitmap.recycle()
        }
    }
}
