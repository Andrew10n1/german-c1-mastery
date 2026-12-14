package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.domain.engine.FsrsFitRecord
import com.example.domain.engine.FsrsPersonalizationStatus
import com.example.domain.engine.FsrsPersonalizer
import com.example.domain.engine.FsrsWeights
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * 7 Dec 2026 (M3): the FSRS status group is honest and its reset is confirmed before it acts.
 * Real taps and callback counts; compose clickable merges descendants, so text is read with
 * useUnmergedTree.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class FsrsPersonalizerStatusGroupTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val fitted = FsrsWeights.DEFAULT.copy(growth = 1.4f)
    private val fit = FsrsFitRecord(FsrsPersonalizer.Stage.MEDIUM, true, 1_796_652_300_000L, 0.3445, 0.3301)

    private fun show(status: FsrsPersonalizationStatus?, onReset: () -> Unit = {}, onAllow: () -> Unit = {}) {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    FsrsPersonalizerStatusGroup(status = status, onReset = onReset, onAllowFitting = onAllow)
                }
            }
        }
    }

    @Test fun nullStatusRendersNothing() {
        show(null)
        compose.onNodeWithTag("fsrs_status_group", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun defaultsShowStatusAndNoResetButton() {
        show(FsrsPersonalizationStatus.build(40, FsrsWeights.DEFAULT, null, null, false))
        compose.onNodeWithTag("fsrs_status_headline", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("fsrs_status_reviews", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("fsrs_status_held_out", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("fsrs_reset_button", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("fsrs_allow_button", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun resetNeedsConfirmationAndCancelDoesNothing() {
        var resets = 0
        show(FsrsPersonalizationStatus.build(250, fitted, fit, fit, false), onReset = { resets++ })
        compose.onNodeWithTag("fsrs_status_held_out", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("fsrs_status_details_toggle").performScrollTo().performClick()
        compose.onNodeWithTag("fsrs_status_held_out", useUnmergedTree = true).assertExists()

        compose.onNodeWithTag("fsrs_reset_dialog", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("fsrs_reset_button").performScrollTo().performClick()
        compose.onNodeWithTag("fsrs_reset_dialog", useUnmergedTree = true).assertExists()
        compose.runOnIdle { assertEquals(0, resets) }

        compose.onNodeWithTag("fsrs_reset_dialog_dismiss").performClick()
        compose.onNodeWithTag("fsrs_reset_dialog", useUnmergedTree = true).assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, resets) }
    }

    @Test fun confirmingResetCallsBackOnceAndClosesTheDialog() {
        var resets = 0
        show(FsrsPersonalizationStatus.build(250, fitted, fit, fit, false), onReset = { resets++ })
        compose.onNodeWithTag("fsrs_reset_button").performScrollTo().performClick()
        compose.onNodeWithTag("fsrs_reset_dialog_confirm").performClick()
        compose.runOnIdle { assertEquals(1, resets) }
        compose.onNodeWithTag("fsrs_reset_dialog", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun pausedStateOffersToAllowFittingAgain() {
        var allowed = 0
        show(FsrsPersonalizationStatus.build(250, FsrsWeights.DEFAULT, null, fit, true), onAllow = { allowed++ })
        compose.onNodeWithTag("fsrs_reset_button", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("fsrs_allow_button").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, allowed) }
    }
}
