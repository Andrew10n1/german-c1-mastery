package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.domain.engine.ProgressSeries
import com.example.domain.engine.SpeakingProgress
import com.example.domain.engine.SpeakingProgress.Dimension
import com.example.domain.engine.SpeakingProgress.Kind
import com.example.ui.theme.GermanC1Theme
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class SpeakingTrendCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val utc = TimeZone.getTimeZone("UTC")
    private val day = ProgressSeries.DAY_MS
    private val now = 20_795L * day + 12 * 3_600_000L
    private fun a(daysAgo: Int, acc: Double, wpm: Double? = null) = SpeakingProgress.Attempt(
        now - daysAgo * day, Kind.RETELL, "k$daysAgo", listOfNotNull(Dimension.ACCURACY to acc, wpm?.let { Dimension.TEMPO to it }).toMap()
    )

    @Test fun emptyStateUnderThreeAttempts() {
        val s = SpeakingProgress.summarize(listOf(a(1, 50.0), a(8, 60.0)), now, utc)
        compose.setContent { GermanC1Theme { SpeakingTrendCard(s) } }
        compose.waitForIdle()
        compose.onNodeWithTag("speaking_empty", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("speaking_note", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("speaking_accuracy_row", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun noAttemptsAtAll() {
        compose.setContent { GermanC1Theme { SpeakingTrendCard(SpeakingProgress.EMPTY) } }
        compose.waitForIdle()
        compose.onNodeWithTag("speaking_empty", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun enoughDataShowsRowsWithChartOnlyWhereSeriesIsOk() {
        val list = listOf(a(1, 80.0, 120.0), a(9, 70.0), a(16, 60.0), a(23, 55.0))
        val s = SpeakingProgress.summarize(list, now, utc)
        compose.setContent { GermanC1Theme { SpeakingTrendCard(s) } }
        compose.waitForIdle()
        compose.onNodeWithTag("speaking_empty", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("speaking_accuracy_row", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("speaking_accuracy_chart", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("speaking_accuracy_label", useUnmergedTree = true).assertIsDisplayed()
        // Tempo has one attempt only: row with an honest short note, no chart.
        compose.onNodeWithTag("speaking_tempo_short", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("speaking_tempo_chart", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("speaking_pronunciation_row", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun spokenWeeksCanBeReadWithoutInterpretingTheChart() {
        val samples = listOf(a(1, 80.0), a(9, 70.0), a(16, 60.0), a(23, 55.0))
        val summary = SpeakingProgress.summarize(samples, now, utc)
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) { SpeakingTrendCard(summary) }
            }
        }
        val toggle = compose.onNodeWithTag("speaking_accuracy_weeks_toggle", useUnmergedTree = true)
        compose.onNodeWithTag("speaking_accuracy_weeks", useUnmergedTree = true).assertDoesNotExist()
        toggle.performScrollTo().performClick()
        compose.onNodeWithTag("speaking_accuracy_weeks", useUnmergedTree = true).assertExists()
        val weeks = compose.onAllNodesWithText("Woche ab", substring = true, useUnmergedTree = true).fetchSemanticsNodes()
        org.junit.Assert.assertTrue("more than one weekly value is available as text", weeks.size > 1)
        compose.onAllNodesWithText("80 %", substring = true, useUnmergedTree = true).fetchSemanticsNodes().also {
            org.junit.Assert.assertTrue("the measured value is present", it.isNotEmpty())
        }
        toggle.performScrollTo().performClick()
        compose.onNodeWithTag("speaking_accuracy_weeks", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun texts() {
        assertEquals("120 Wörter/Min", speakingValueText(Dimension.TEMPO, 119.6))
        assertEquals("2,5 pro 100 Wörter", speakingValueText(Dimension.FILLERS, 2.5))
        val s = SpeakingProgress.summarize(listOf(a(1, 80.0), a(2, 80.0), a(3, 80.0), a(30, 60.0), a(31, 60.0), a(32, 60.0)), now, utc)
        val t = s.dimensions.first { it.dimension == Dimension.ACCURACY }
        assertEquals("besser als davor (28 Tage)", speakingTrendText(t))
        assertNull(speakingTrendText(s.dimensions.first { it.dimension == Dimension.RANGE }))
    }
}
