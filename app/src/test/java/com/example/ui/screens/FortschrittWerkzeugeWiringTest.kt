package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ROUTE_FEHLER_JOURNAL
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane H wiring (2 Dec 2026, Instinct): Fortschritt carries the "Werkzeuge"
 * section with one 48dp row per Lane H feature; tapping a row reports the
 * feature's route through onOpenTool.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class FortschrittWerkzeugeWiringTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun emptyProfile() = ProficiencyProfileSnapshot(
        demonstratedCompetencies = emptyList(),
        retiredErrorPatterns = emptyList(),
        remainingWeaknesses = emptyList(),
        validScoredSkillCount = 0,
        generatedAt = 0L
    )

    @Test
    fun werkzeugeSectionListsAllSixTools() {
        compose.setContent {
            GermanC1Theme {
                FortschrittScreen(proficiencyProfile = emptyProfile())
            }
        }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()

        compose.onNodeWithText("Werkzeuge").performScrollTo().assertIsDisplayed()
        listOf(
            "Fehler-Journal",
            "Wort-Sichtungen",
            "Diktat",
            "Register-Leiter",
            "Wiederhol-Prognose",
            "Wochen-Brief",
        ).forEach { title ->
            compose.onNodeWithTag("fortschritt_tool_$title").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun tappingAToolRowReportsItsRoute() {
        val opened = mutableListOf<String>()
        compose.setContent {
            GermanC1Theme {
                FortschrittScreen(
                    proficiencyProfile = emptyProfile(),
                    onOpenTool = { opened += it },
                )
            }
        }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()

        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText("Werkzeuge").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("fortschritt_tool_Fehler-Journal").performScrollTo().performClick()

        assertEquals(listOf(ROUTE_FEHLER_JOURNAL), opened)
    }
}
