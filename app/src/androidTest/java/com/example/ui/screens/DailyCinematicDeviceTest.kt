package com.example.ui.screens

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pristine deny-egress guest only. Covers entry and stage presence, not content, audio, mic or scoring. */
@RunWith(AndroidJUnit4::class)
class DailyCinematicDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun has(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun await(tag: String) = compose.waitUntil(20_000) { has(tag) }
    private fun stepLabel() = compose.onNodeWithTag("session_step_position")
        .assertIsDisplayed().fetchSemanticsNode().config[SemanticsProperties.Text].single().text

    @Test fun realTodayPillOpensTheSameSoundStageBeforeAndAfterBegin() {
        compose.waitUntil(30_000) { has("nav_session") || has("sonare_welcome_start") || has("flow_skip") }
        if (has("sonare_welcome_start")) {
            compose.onNodeWithTag("sonare_welcome_start").performScrollTo().performClick()
            compose.waitUntil(20_000) { has("flow_skip") || has("nav_session") }
        }
        if (has("flow_skip")) compose.onNodeWithTag("flow_skip").performClick()
        await("start_session_btn")
        compose.onNodeWithTag("start_session_btn").performScrollTo().performClick()
        await("session_cover_begin")
        compose.onNodeWithTag("session_sound_object_pane").assertIsDisplayed()
        compose.onNodeWithTag("session_cover_exit").assertIsDisplayed()
        compose.onNodeWithTag("session_cover_begin").assertIsDisplayed().performClick()
        await("session_activity_host")
        compose.onNodeWithTag("session_sound_object_pane").assertIsDisplayed()
        compose.onNodeWithTag("session_exit").assertIsDisplayed()
        val initialStep = stepLabel()

        // Android recreates the real activity and navigation entry with no beat resolved.
        // Keep the begun cover dismissed without treating Beginnen as evidence or a skip.
        compose.activityRule.scenario.recreate()
        await("session_activity_host")
        compose.onNodeWithTag("session_cover_begin").assertDoesNotExist()
        compose.onNodeWithTag("session_sound_object_pane").assertIsDisplayed()
        assertEquals(initialStep, stepLabel())

        compose.onNodeWithTag("session_pause").assertIsDisplayed().performClick()
        await("session_resume")
        compose.onNodeWithTag("session_pause").assertDoesNotExist()
        compose.onNodeWithTag("session_resume").performScrollTo().assertIsDisplayed().performClick()
        await("session_pause")
        assertEquals(initialStep, stepLabel())

        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        await("session_exit_stay")
        compose.onNodeWithTag("session_exit_stay").assertIsDisplayed().performClick()
        compose.onNodeWithTag("session_exit_stay").assertDoesNotExist()
        assertEquals(initialStep, stepLabel())
    }
}
