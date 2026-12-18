package com.example.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.example.audio.NativeSpeedClip
import com.example.audio.NativeSpeedClips
import com.example.audio.NativeSpeedCue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

import com.example.ui.theme.GermanC1Theme

class SonareTempoCinematicDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun realShelfAndTypingKeepBackFixedAtDoubleTypeWithNoAudioSource() {
        val loaded = mutableStateOf<NativeSpeedClips?>(null)
        val clip = NativeSpeedClip("local", "Lokale Probe", "Fixture", "Testfolge", "",
            "file:///nonexistent-tempo-fixture.wav", 0, 4_000, 140, 3.5, 0.0, .99,
            emptyList(), listOf(NativeSpeedCue("Hier steht ein schneller Probesatz mit mehreren Wörtern und ohne jede echte Aufnahme.", 0, 3_200, .99)))
        compose.setContent {
            val base = LocalDensity.current
            GermanC1Theme {
                CompositionLocalProvider(LocalDensity provides Density(base.density, 2f)) {
                    EditorialCityCameraHost(EditorialCityRoom.TEMPO_HALL) {
                        SchnellHoerenRoom(data = loaded.value, onBack = {}, onMiss = { _, _ -> error("This witness does not score") })
                    }
                }
            }
        }
        compose.onNodeWithTag("schnell_hoeren_loading").assertIsDisplayed()
        val back = compose.onNodeWithTag("schnell_hoeren_back").assertIsDisplayed()
        val pinned = back.fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { loaded.value = NativeSpeedClips.EMPTY }
        compose.onNodeWithTag("schnell_hoeren_empty").assertIsDisplayed()
        assertEquals(pinned, back.fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { loaded.value = NativeSpeedClips("Test", listOf(clip), emptyList()) }
        compose.onNodeWithTag("schnell_hoeren_clip_local").performScrollTo().performClick()
        val mirror = compose.onNodeWithTag("schnell_hoeren_mirror_back").assertIsDisplayed()
        assertEquals(pinned, mirror.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("schnell_hoeren_typing_btn").performClick()
        val typing = compose.onNodeWithTag("schnell_hoeren_typing_back").assertIsDisplayed()
        assertEquals(pinned, typing.fetchSemanticsNode().boundsInRoot)
        typing.performClick()
        mirror.performClick()
        compose.onNodeWithTag("schnell_hoeren_clip_local").assertIsDisplayed()
        assertEquals(pinned, back.fetchSemanticsNode().boundsInRoot)
    }
}
