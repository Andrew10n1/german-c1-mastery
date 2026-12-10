package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fortschritt must show curriculum coverage as a visual (one tick per unit) and as
 * numbers, not only as prose. The coverage report is read from the shipped assets, so
 * an empty proficiency profile is enough to render it.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h840dp-normal-notlong-notround-420dpi")
class FortschrittCoverageTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun coverageMeterAndRatiosRender() {
        compose.setContent {
            GermanC1Theme {
                FortschrittScreen(
                    proficiencyProfile = ProficiencyProfileSnapshot(
                        demonstratedCompetencies = emptyList(),
                        retiredErrorPatterns = emptyList(),
                        remainingWeaknesses = emptyList(),
                        validScoredSkillCount = 0,
                        generatedAt = 0L
                    )
                )
            }
        }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        // The coverage report loads on Dispatchers.IO in a LaunchedEffect, so
        // a bare waitForIdle can return before it lands; poll for the card.
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("Lehrplan-Abdeckung").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("Lehrplan-Abdeckung").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("coverage_unit_strip").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Grammatik").assertExists()
        compose.onNodeWithText("Sprachhandlungen").assertExists()
    }
}

