package com.example.ui.screens

import com.example.domain.model.VisualSceneType
import com.example.ui.sound.FocusStageSoundManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionPlayerTransitionsTest {
    @Test fun `ambience cue follows the visual scene`() {
        assertEquals(
            FocusStageSoundManager.Cue.AMBIENCE_PLATZ,
            SessionPlayerTransitions.ambienceCueFor(VisualSceneType.TOWN_HALL)
        )
        assertEquals(
            FocusStageSoundManager.Cue.AMBIENCE_UNI,
            SessionPlayerTransitions.ambienceCueFor(VisualSceneType.ACADEMIC_PODIUM)
        )
        assertEquals(
            FocusStageSoundManager.Cue.AMBIENCE_KANTINE,
            SessionPlayerTransitions.ambienceCueFor(VisualSceneType.MULTI_SPEAKER_TABLE)
        )
        assertEquals(
            FocusStageSoundManager.Cue.AMBIENCE_BUERO,
            SessionPlayerTransitions.ambienceCueFor(VisualSceneType.WAVEFORM_RADAR)
        )
        assertNull(SessionPlayerTransitions.ambienceCueFor(null))
    }

    @Test fun `pilot resume stage is coerced and initial stage wins`() {
        assertEquals(0, SessionPlayerTransitions.resolvePilotStage(null, null, true))
        assertEquals(1, SessionPlayerTransitions.resolvePilotStage(null, null, false))
        assertEquals(3, SessionPlayerTransitions.resolvePilotStage(null, 3, true))
        assertEquals(1, SessionPlayerTransitions.resolvePilotStage(null, 0, true))
        assertEquals(2, SessionPlayerTransitions.resolvePilotStage(2, 5, true))
    }
}
