package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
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

    private fun scrollToActions() {
        // performScrollTo waits for an animated scroll that cannot finish on this paused test clock.
        compose.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { scroll ->
            scroll(0f, 10_000f)
        }
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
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

    @Test
    @Config(qualifiers = "w320dp-h820dp-xxhdpi")
    fun goalCanBeClearedAt320dpAndDoubleTextWithoutMovingEnterOrWritingADefault() {
        val events = mutableListOf<String>()
        compose.setContent {
            GermanC1Theme {
                val default = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(default.density, 2f)) {
                    Box(Modifier.width(320.dp)) {
                        SonareWelcomeScreen(onStart = { events.add("start") }, onGoalChosen = { events.add("goal:$it") })
                    }
                }
            }
        }
        scrollToActions()
        val enter = compose.onNodeWithTag("sonare_welcome_start").assertIsDisplayed()
        val anchor = enter.fetchSemanticsNode().boundsInRoot
        val goal = compose.onNodeWithTag("welcome_goal_20").assertIsDisplayed()
        goal.performClick()
        compose.mainClock.advanceTimeBy(200)
        goal.performClick()
        compose.mainClock.advanceTimeBy(200)
        assertEquals(anchor, enter.fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { assertEquals(emptyList<String>(), events) }
        enter.performClick()
        compose.runOnIdle { assertEquals(listOf("start"), events) }
    }

    @Test fun goalIsWrittenOnlyWhenEnteringAndBeforeNavigation() {
        val events = mutableListOf<String>()
        compose.setContent {
            GermanC1Theme {
                SonareWelcomeScreen(onStart = { events.add("start") }, onGoalChosen = { events.add("goal:$it") })
            }
        }
        scrollToActions()
        compose.onNodeWithTag("welcome_goal_30").assertIsDisplayed().performClick()
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { assertEquals(emptyList<String>(), events) }
        compose.onNodeWithTag("sonare_welcome_start").performClick()
        compose.runOnIdle { assertEquals(listOf("goal:30", "start"), events) }
    }

}
