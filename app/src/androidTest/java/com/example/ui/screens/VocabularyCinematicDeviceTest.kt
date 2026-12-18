package com.example.ui.screens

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

/** Actual app path, no grade, enrollment, microphone, translation or cloud source. */
@RunWith(AndroidJUnit4::class)
class VocabularyCinematicDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    fun has(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    fun await(tag: String) = compose.waitUntil(20_000) { has(tag) }

    @Test fun keepsBackStillFromTheRealDeckThroughLearningWithoutGrading() {
        compose.waitUntil(30_000) { has("nav_studio") || has("sonare_welcome_start") || has("flow_skip") }
        if (has("sonare_welcome_start")) {
            compose.onNodeWithTag("sonare_welcome_start").performScrollTo().performClick()
            compose.waitUntil(20_000) { has("flow_skip") || has("nav_studio") }
        }
        if (has("flow_skip")) compose.onNodeWithTag("flow_skip").performClick()
        await("nav_studio")
        compose.onNodeWithTag("nav_studio").performClick()
        compose.onNodeWithTag("studio_tool_review").performScrollTo().performClick()
        await("flashcards_start")
        val back = compose.onNodeWithTag("flashcards_back").assertIsDisplayed()
        val pinned = back.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("flashcards_start").performClick()
        await("flashcards_card")
        assertEquals(pinned, back.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("vocab_learn").performClick()
        await("flashcards_answer")
        assertEquals(pinned, back.fetchSemanticsNode().boundsInRoot)
        back.performClick()
        await("studio_tool_review")
    }
}
