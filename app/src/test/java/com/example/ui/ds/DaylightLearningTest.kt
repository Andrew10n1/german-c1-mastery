package com.example.ui.ds

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Lane F, 2 Dec 2026, Instinct: Tageslicht exercise card, ring maths, contrast and photo dim token. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class DaylightLearningTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun photoDimTokenIsTwentyTwoPercent() {
        assertEquals(0.22f, DaylightColors.PHOTO_DIM, 0.0001f)
    }

    @Test
    fun inkOnIvoryAndCreamPassesBodyContrast() {
        assertTrue(daylightContrast(DaylightColors.Ink, DaylightColors.Ivory) >= 7.0)
        assertTrue(daylightContrast(DaylightColors.Ink, DaylightColors.Cream) >= 7.0)
    }

    @Test
    fun ringSweepsClampAndLeaveGaps() {
        val sweeps = daylightRingSweeps(listOf(0f, 0.5f, 1f, 2f), 8f)
        assertEquals(4, sweeps.size)
        assertEquals(0f, sweeps[0], 0.001f)
        assertEquals(41f, sweeps[1], 0.001f)
        assertEquals(82f, sweeps[2], 0.001f)
        assertEquals(82f, sweeps[3], 0.001f)
        assertTrue(daylightRingSweeps(emptyList()).isEmpty())
    }

    @Test
    fun skillFractionsHandleZeroPlanned() {
        val f = daylightSkillFractions(
            done = mapOf(DaylightSkill.LESEN to 5, DaylightSkill.HOEREN to 3),
            planned = mapOf(DaylightSkill.LESEN to 10, DaylightSkill.HOEREN to 0)
        )
        assertEquals(listOf(0.5f, 0f, 0f, 0f), f)
    }

    @Test
    fun cardShowsPromptRowsAndReportsSelection() {
        var picked = -1
        compose.setContent {
            DaylightExerciseCard(
                skill = DaylightSkill.LESEN,
                kicker = "Lesen",
                prompt = "Welcher Satz klingt natürlich?",
                options = listOf("Erste Wahl", "Zweite Wahl"),
                rowStates = listOf(ExerciseRowState.IDLE, ExerciseRowState.FITS),
                onSelect = { picked = it }
            )
        }
        compose.onNodeWithText("Welcher Satz klingt natürlich?").assertIsDisplayed()
        compose.onNodeWithText("Passt").assertIsDisplayed()
        compose.onNodeWithTag("daylight_answer_0").performClick()
        assertEquals(0, picked)
    }
}
