package com.example.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertDoesNotExist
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
 * Regression tests for the SuccessReward motion rework (29 Nov 2026,
 * recon-opening-motion §B2-15/16, §C2): the particle burst and the snap
 * pop are gone. The celebration is now a quiet static chip carrying the
 * rule that was applied — it renders only when a trigger fired AND the
 * host supplies that rule as a verdict; otherwise nothing renders.
 * SnapScale renders its content unchanged (no pop).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class SuccessRewardMotionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun verdictChipRendersOnCorrectAnswer() {
        compose.setContent {
            GermanC1Theme {
                SuccessBurst(
                    trigger = SuccessToken(1),
                    accent = Color.Red,
                    verdict = "Merke: Konjunktiv II"
                )
            }
        }
        compose.onNodeWithText("Merke: Konjunktiv II").assertExists()
    }

    @Test
    fun noCelebrationWithoutVerdict() {
        compose.setContent {
            GermanC1Theme {
                SuccessBurst(
                    trigger = SuccessToken(1),
                    accent = Color.Red
                )
            }
        }
        compose.onNodeWithText("Merke: Konjunktiv II").assertDoesNotExist()
    }

    @Test
    fun snapScaleRendersContentUnchanged() {
        compose.setContent {
            GermanC1Theme {
                SnapScale(trigger = SuccessToken(1)) {
                    Text("Inhalt")
                }
            }
        }
        compose.onNodeWithText("Inhalt").assertExists()
    }
}
