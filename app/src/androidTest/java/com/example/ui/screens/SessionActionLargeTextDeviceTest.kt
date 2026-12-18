package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real chips and layout in a constrained fixture. The app's controller and scoring are not involved. */
@RunWith(AndroidJUnit4::class)
class SessionActionLargeTextDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun theFullArmedLabelFitsAndOnlyASecondTapConfirms() {
        var confirmed = 0
        compose.setContent {
            GermanC1Theme {
                val density = LocalDensity.current.density
                CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                    // 320 dp total minus the 18 dp content inset on either side.
                    Box(Modifier.width(284.dp)) {
                        var armed by remember { mutableStateOf(false) }
                        SessionActionLayout(
                            pause = { SessionControlChip("Pause", Icons.Rounded.Pause, false, "session_pause") {} },
                            hint = { SessionControlChip("Tipp aus", Icons.Rounded.Lightbulb, true, "session_hint") {} },
                            skip = {
                                SessionControlChip(if (armed) "Wirklich überspringen?" else "Überspringen",
                                    Icons.Rounded.SkipNext, armed, "session_skip") {
                                    if (armed) { confirmed += 1; armed = false } else armed = true
                                }
                            }
                        )
                    }
                }
            }
        }
        val pause = compose.onNodeWithTag("session_pause").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val hint = compose.onNodeWithTag("session_hint").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val skip = compose.onNodeWithTag("session_skip").assertIsDisplayed()
        assertTrue(skip.fetchSemanticsNode().boundsInRoot.top >= maxOf(pause.bottom, hint.bottom))
        skip.performClick()
        compose.runOnIdle { assertEquals(0, confirmed) }
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Wirklich überspringen?", useUnmergedTree = true).assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        assertEquals(1, layouts.size)
        assertFalse(layouts.single().hasVisualOverflow)
        assertEquals(pause, compose.onNodeWithTag("session_pause").fetchSemanticsNode().boundsInRoot)
        assertEquals(hint, compose.onNodeWithTag("session_hint").fetchSemanticsNode().boundsInRoot)
        skip.performClick()
        compose.runOnIdle { assertEquals(1, confirmed) }
        compose.onNodeWithText("Überspringen").assertIsDisplayed()
    }
}
