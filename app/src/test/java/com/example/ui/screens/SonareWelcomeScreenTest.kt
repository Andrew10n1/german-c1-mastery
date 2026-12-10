package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SonareWelcomeScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        // Infinite ambient animations (aurora wash, shimmer, hero drift) never
        // idle under an auto-advancing clock: waitForIdle spun ~5.9M attempts
        // until Espresso's 60s master idling policy threw AppNotIdleException
        // (2 Dec 2026 CI run). Freeze the clock like the other UI suites.
        compose.mainClock.autoAdvance = false
    }

    @Test
    fun welcomeIntroducesSonareAndEntersTheAppWithOneAction() {
        var starts = 0
        compose.setContent {
            GermanC1Theme {
                SonareWelcomeScreen(onStart = { starts++ })
            }
        }

        compose.onNodeWithText("sonare").assertExists()
        compose.onNodeWithText("Eine Sprache.\nEine neue Welt.").assertExists()
        compose.onNodeWithText("SPRACHEN FÜR DAS ECHTE LEBEN").assertExists()
        compose.onNodeWithTag("sonare_welcome_start").assertExists().performClick()

        assertEquals(1, starts)
    }
}
