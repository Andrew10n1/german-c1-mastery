package com.example.ui.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.ui.components.WordLookupUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EditorialStoryWorldDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun closeStaysStillFromLoadingThroughTheRealSwipePager() {
        val ready = mutableStateOf(false)
        val activeScene = mutableStateOf<String?>(null)
        var closed = 0
        val scenes = listOf(
            StoryScene.Narration("street", null, listOf(StoryLine(null, "Der Platz ist heute leer."))),
            StoryScene.Narration("station", null, listOf(StoryLine(null, "Morgen beginnt das Fest.")))
        )
        compose.setContent {
            EditorialCityCameraHost(EditorialCityRoom.STORY_STAGE) {
                if (!ready.value) StoryPendingFrame("Wird geladen", "story_loading", { closed++ })
                else StoryPlayerScreen(scenes, false, WordLookupUiState.Idle, onSceneActive = { activeScene.value = it.id }, onToggleAudio = {},
                    onWordTapped = { _, _ -> }, onSaveTappedWord = {}, onDismissWordSheet = {}, onClose = { closed++ })
            }
        }
        val close = compose.onNodeWithTag("story_close_btn").assertIsDisplayed()
        val pinned = close.fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { ready.value = true }
        compose.onNodeWithTag("story_scene_street").assertIsDisplayed()
        val stage = compose.onNodeWithTag("story_stage")
        val roomBounds = stage.fetchSemanticsNode().boundsInRoot
        val transport = compose.onNodeWithTag("story_audio_toggle").assertIsDisplayed()
        val transportBounds = transport.fetchSemanticsNode().boundsInRoot
        assertEquals(pinned, close.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("story_player").performTouchInput { swipeUp() }
        compose.waitUntil(7_000) { activeScene.value == "station" }
        compose.onNodeWithTag("story_scene_station").assertIsDisplayed()
        assertEquals(roomBounds, stage.fetchSemanticsNode().boundsInRoot)
        assertEquals(transportBounds, transport.fetchSemanticsNode().boundsInRoot)
        assertEquals(pinned, close.fetchSemanticsNode().boundsInRoot)
        close.performClick()
        assertEquals(1, closed)
    }
}
