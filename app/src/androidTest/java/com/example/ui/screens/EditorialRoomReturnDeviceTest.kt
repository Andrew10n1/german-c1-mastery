package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Actual MainActivity backstack; no hidden inputs, network actions, learner data or settings writes. */
@RunWith(AndroidJUnit4::class)
class EditorialRoomReturnDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun has(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun await(tag: String) = compose.waitUntil(20_000) { has(tag) }

    @Test fun realTrainingAndPrivacyReturnToTheExactRoomTheyOpenedFrom() {
        compose.waitUntil(30_000) { has("nav_studio") || has("sonare_welcome_start") || has("flow_skip") }
        if (has("sonare_welcome_start")) {
            compose.onNodeWithTag("sonare_welcome_start").performScrollTo().performClick()
            compose.waitUntil(20_000) { has("nav_studio") || has("flow_skip") }
        }
        if (has("flow_skip")) compose.onNodeWithTag("flow_skip").performClick()
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick()
        compose.onNodeWithTag("studio_tool_coach").performClick()
        await("coach_ai_training_btn")
        compose.onNodeWithTag("coach_ai_training_btn").performScrollTo().performClick()
        await("ai_training_back")
        compose.onNodeWithTag("ai_training_back").performClick()
        await("coach_back")
        compose.onNodeWithTag("coach_section_0").assertIsSelected()
        compose.onNodeWithTag("coach_back").performClick()
        await("studio_tool_profile")
        compose.onNodeWithTag("studio_tool_profile").performClick()
        await("archive_settings_toggle")
        compose.onNodeWithTag("archive_settings_toggle").performScrollTo().performClick()
        await("settings_row_datenschutzerklaerung")
        compose.onNodeWithTag("settings_row_datenschutzerklaerung").performScrollTo().performClick()
        await("legal_back")
        compose.onNodeWithTag("legal_back").assertIsDisplayed().performClick()
        await("settings_row_datenschutzerklaerung")
        compose.onNodeWithTag("settings_row_datenschutzerklaerung").assertIsDisplayed()
    }
}
