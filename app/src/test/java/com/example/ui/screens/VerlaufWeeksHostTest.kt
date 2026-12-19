package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.SonareRobolectricTestRunner
import com.example.domain.engine.ProgressSeries
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.util.TimeZone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VerlaufWeeksHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val today = 20_795L
    private val now = today * ProgressSeries.DAY_MS + ProgressSeries.DAY_MS / 2L
    private val week = ProgressSeries.weekStart(today)
    private val utc = TimeZone.getTimeZone("UTC")
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.verlaufFrames")?.let(::File) ?: return
        check(out.isDirectory || out.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
    private fun show(points: List<ProgressSeries.DayAmount>): StateRestorationTester {
        val data = VerlaufData(
            ProgressSeries.retention(emptyList(), now, utc), ProgressSeries.listening(points, now, utc),
            ProgressSeries.level(emptyList(), now, utc), null
        )
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    Column(Modifier.fillMaxSize().background(LocalVibePalette.current.imprintStageBg).verticalScroll(rememberScrollState()).padding(18.dp)) {
                        VerlaufContent(data)
                    }
                }
            }
        }
        return restoration
    }

    @Test fun datesAndActualDurationsStayReadableAt200PercentAndRestoreOpen() {
        val restore = show(listOf(ProgressSeries.DayAmount(week - 14, 72_000), ProgressSeries.DayAmount(today, 22)))
        node("verlauf_listening_summary").performScrollTo().assertTextEquals("Diese Woche: 22 Sek.")
        node("verlauf_listening_chart").performScrollTo().assertIsDisplayed()
        snap("01-listening-axis-200")
        node("verlauf_listening_weeks_toggle").performScrollTo().performClick()
        node("verlauf_listening_value_$week").performScrollTo().assertTextEquals("22 Sek.").assertIsDisplayed()
        node("verlauf_listening_value_${week - 7}").performScrollTo().assertTextEquals("0 Min.")
        node("verlauf_listening_value_${week - 14}").performScrollTo().assertTextEquals("1200 Min.")
        node("verlauf_listening_value_${week - 21}").performScrollTo().assertTextEquals("Kein Wert")
        snap("02-week-values-200")
        restore.emulateSavedInstanceStateRestore()
        node("verlauf_listening_value_$week").performScrollTo().assertTextEquals("22 Sek.")
        node("verlauf_retention_weeks_toggle").assertDoesNotExist()
        node("verlauf_level_weeks_toggle").assertDoesNotExist()
    }

    @Test fun noWeeklyTrendIsOfferedBelowTheExistingEvidenceMinimum() {
        show(listOf(ProgressSeries.DayAmount(today, 35)))
        node("verlauf_listening_empty").performScrollTo().assertTextEquals("Noch zu wenig Daten").assertIsDisplayed()
        node("verlauf_listening_chart").assertDoesNotExist()
        node("verlauf_listening_weeks_toggle").assertDoesNotExist()
    }
}
