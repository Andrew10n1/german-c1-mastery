package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.domain.reviewforecast.ReviewForecastEngine
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReviewForecastScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val now = 1_764_700_000L

    @Test
    fun rendersTodayAndWeekTotals() {
        val forecast = ReviewForecastEngine.forecast(
            dueEpochSecs = List(4) { now } + List(6) { now + 86_400 * 3 },
            nowEpochSec = now,
        )
        compose.setContent {
            GermanC1Theme {
                ReviewForecastScreen(forecast = forecast, onBack = {})
            }
        }
        compose.onNodeWithText("4 fällig").assertExists()
        compose.onNodeWithText(
            "Diese Woche insgesamt 10. Ein ruhiges Tempo wären 2 pro Tag.",
        ).assertExists()
        compose.onNodeWithText("Heute").assertExists()
        compose.onNodeWithText("+3 Tage").assertExists()
    }

    @Test
    fun overloadedDayIsCalledOut() {
        val forecast = ReviewForecastEngine.forecast(
            dueEpochSecs = List(40) { now + 86_400 * 2 },
            nowEpochSec = now,
        )
        compose.setContent {
            GermanC1Theme {
                ReviewForecastScreen(forecast = forecast, onBack = {})
            }
        }
        compose.onNodeWithText("+2 Tage wird voll (mehr als 30 pro Tag). Verteile vorher ein paar Wiederholungen.").assertExists()
    }

    @Test
    fun startReviewButtonAppearsWhenDueAndInvokesCallback() {
        val forecast = ReviewForecastEngine.forecast(dueEpochSecs = List(3) { now }, nowEpochSec = now)
        var started = 0
        compose.setContent {
            GermanC1Theme {
                ReviewForecastScreen(forecast = forecast, onBack = {}, onStartReview = { started++ })
            }
        }
        compose.onNodeWithTag("forecast-start-review").performScrollTo().performClick()
        compose.runOnIdle { assert(started == 1) }
    }

    @Test
    fun quietWeekHidesStartReviewButton() {
        val forecast = ReviewForecastEngine.forecast(dueEpochSecs = List(4) { now + 86_400 * 3 }, nowEpochSec = now)
        compose.setContent {
            GermanC1Theme {
                ReviewForecastScreen(forecast = forecast, onBack = {})
            }
        }
        compose.onNodeWithTag("forecast-start-review").assertDoesNotExist()
    }

    @Test
    fun quietWeekHasNoOverloadCallout() {
        val forecast = ReviewForecastEngine.forecast(dueEpochSecs = List(5) { now }, nowEpochSec = now)
        compose.setContent {
            GermanC1Theme {
                ReviewForecastScreen(forecast = forecast, onBack = {})
            }
        }
        compose.onNodeWithText("5 fällig").assertExists()
        compose.onNodeWithText("wird voll.", substring = true).assertDoesNotExist()
    }
}
