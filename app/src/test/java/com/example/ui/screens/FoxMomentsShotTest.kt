package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.ui.ds.PaletteB
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for the fox moments (3 Dec 2026, Instinct): welcome, streak milestone. Gated shots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class FoxMomentsShotTest : BeatShotTestBase() {
    @Test
    fun welcomeHasFox() {
        compose.setContent { GermanC1Theme { SonareWelcomeScreen(onStart = {}) } }
        settle()
        compose.onNodeWithTag("fox_welcome").assertExists()
        shot("fox_welcome_390")
    }

    @Test
    fun streakMilestoneHasFox() {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.fillMaxSize().background(PaletteB.BgBase).padding(24.dp)) {
                    HeuteNextStepBlock(
                        step = HeuteNextStep(headline = "Zwei Ausdrücke sind heute fällig.", detail = "Heute geplant: 15 Min"),
                        streakLine = "7 Tage in Folge",
                        minutesLine = "Heute 12 von 15 Min",
                        streakDays = 7
                    )
                }
            }
        }
        settle()
        compose.onNodeWithTag("fox_streak").assertExists()
        shot("fox_streak_390")
    }
}
