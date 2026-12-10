package com.example.ui.ds

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Accessibility contract of the shared Immersive components (7 Dec 2026, UX audit slice A2/A3):
 * system Back closes an [ImmersiveSheet] instead of popping the screen behind it, the sheet and
 * top-bar titles are headings, the scrim is a labelled control, and the top-bar progress bar and the
 * default loading label behave as documented. Queries use the unmerged tree.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ImmersiveA11yTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        // Ambient/infinite animations never idle under an auto-advancing clock (see DsBackActionTest).
        compose.mainClock.autoAdvance = false
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
    }

    @Test
    fun systemBackClosesTheSheet() {
        var closeCalls = 0
        compose.setContent {
            GermanC1Theme {
                var open by remember { mutableStateOf(true) }
                Box(Modifier.fillMaxSize()) {
                    ImmersiveSheet(open, "Quelle und Hinweise", { closeCalls++; open = false }, "a11y_sheet") {
                        Text("Inhalt")
                    }
                }
            }
        }
        settle()
        compose.onNodeWithTag("a11y_sheet", useUnmergedTree = true).assertExists()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
        // The sheet animates out; step the frozen clock until the exit has finished (bounded).
        var steps = 0
        while (steps < 20 &&
            compose.onAllNodesWithTag("a11y_sheet", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        ) {
            compose.mainClock.advanceTimeBy(250)
            compose.waitForIdle()
            steps++
        }

        assertEquals(1, closeCalls)
        compose.onNodeWithTag("a11y_sheet", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun sheetTitleIsHeadingAndScrimIsLabelled() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    ImmersiveSheet(true, "Quelle und Hinweise", {}, "a11y_sheet") { Text("Inhalt") }
                }
            }
        }
        settle()
        compose.onNodeWithTag("a11y_sheet_title", useUnmergedTree = true)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithTag("a11y_sheet_scrim", useUnmergedTree = true)
            .assertContentDescriptionEquals("Schließen")
    }

    @Test
    fun topBarTitleIsHeadingAndProgressCanBeHidden() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    ImmersiveTopBar("Hörbuch", 0, 1, {}, "a11y_bar_plain", showProgress = false)
                }
            }
        }
        settle()
        compose.onNodeWithTag("a11y_bar_plain_step", useUnmergedTree = true)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithTag("a11y_bar_plain_progress", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun topBarShowsProgressByDefault() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    ImmersiveTopBar("Hören", 1, 3, {}, "a11y_bar_steps")
                }
            }
        }
        settle()
        compose.onNodeWithTag("a11y_bar_steps_progress", useUnmergedTree = true).assertExists()
    }

    @Test
    fun loadingSceneHasADefaultLabel() {
        compose.setContent {
            GermanC1Theme { ImmersiveLoading(SkillAccent.Hoeren, "a11y_loading") }
        }
        settle()
        compose.onNodeWithTag("a11y_loading_label", useUnmergedTree = true).assertTextEquals("Lädt …")
    }
}
