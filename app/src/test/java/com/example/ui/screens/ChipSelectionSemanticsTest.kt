package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Selection chips report their state to TalkBack (7 Dec 2026, UX audit P1-4): the Aussprache
 * focus chip is a selectable radio-style control, not a plain button. Unmerged tree per CLAUDE.md.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ChipSelectionSemanticsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun focusChipExposesSelectedStateAndRadioRole() {
        var clicks = 0
        compose.setContent {
            GermanC1Theme {
                Row {
                    FocusChip("Alle", true, "chip_on") { clicks++ }
                    FocusChip("ei / ie", false, "chip_off") { clicks++ }
                }
            }
        }
        compose.onNodeWithTag("chip_on", useUnmergedTree = true).assertIsSelected()
        compose.onNodeWithTag("chip_off", useUnmergedTree = true).assertIsNotSelected()
        compose.onNodeWithTag("chip_off", useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))

        compose.onNodeWithTag("chip_off", useUnmergedTree = true).performClick()
        assertEquals(1, clicks)
    }
}
