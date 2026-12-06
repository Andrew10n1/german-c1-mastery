package com.example.ui.screens

import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression guard for the fresh-install blank-session bug: a beat whose
 * payload is missing must NOT be treated as renderable — the player shows an
 * honest unavailable state instead of chrome over empty space.
 */
class VisualBeatContentGateTest {

    private fun emptyBeat(type: DailyBeatType) = DailySessionBeat(
        id = "test-${type.name}",
        sectorNumber = 1,
        beatType = type,
        title = "Test",
        controllerReason = "test",
        estimatedMinutes = 3,
        targetPillar = C1Pillar.NOMINALISIERUNG
    )

    @Test
    fun `media beat without missions is not renderable`() {
        assertFalse(beatHasRenderableContent(emptyBeat(DailyBeatType.NATIVE_MEDIA_IMMERSION), moduleAvailable = false))
    }

    @Test
    fun `story beat without exercise is not renderable`() {
        assertFalse(beatHasRenderableContent(emptyBeat(DailyBeatType.BLIND_LISTENING_SCENE), moduleAvailable = false))
    }

    @Test
    fun `memory beat without cards is not renderable`() {
        assertFalse(beatHasRenderableContent(emptyBeat(DailyBeatType.SRS_VOCAB_BURST), moduleAvailable = false))
    }

    @Test
    fun `lesson beat without passage or module is not renderable`() {
        assertFalse(beatHasRenderableContent(emptyBeat(DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT), moduleAvailable = false))
    }

    @Test
    fun `lesson beat with an available module is renderable`() {
        assertTrue(beatHasRenderableContent(emptyBeat(DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT), moduleAvailable = true))
    }

    @Test
    fun `production beat without any payload is not renderable`() {
        assertFalse(beatHasRenderableContent(emptyBeat(DailyBeatType.ADAPTIVE_PRODUCTION), moduleAvailable = false))
    }

    @Test
    fun `situation beat without exercise is not renderable`() {
        assertFalse(beatHasRenderableContent(emptyBeat(DailyBeatType.LIVE_TACTICAL_TRANSFER), moduleAvailable = false))
    }

    @Test
    fun `delayed transfer without a real scenario is not renderable`() {
        // TRACK B (6 Dec 2026, worker 3): the recall card needs a real scenario or
        // question; without one the step is honestly unavailable, never a generic
        // placeholder prompt.
        assertFalse(beatHasRenderableContent(emptyBeat(DailyBeatType.DELAYED_TRANSFER), moduleAvailable = false))
    }
}
