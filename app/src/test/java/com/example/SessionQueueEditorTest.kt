package com.example

import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionQueueEditor
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionQueueEditorTest {
    private val probe = DailyBeatType.ADAPTIVE_PROBE_BURST
    private val vocab = DailyBeatType.SRS_VOCAB_BURST
    private val media = DailyBeatType.NATIVE_MEDIA_IMMERSION

    private fun beat(type: DailyBeatType, id: String = type.name) = DailySessionBeat(
        id = id, sectorNumber = 9, beatType = type, title = id, controllerReason = "test",
        estimatedMinutes = 3, targetPillar = C1Pillar.KONJUNKTIV
    )

    @Test fun moveRemoveAndAddUseOnlyAvailableDistinctTypes() {
        val initial = listOf(probe, vocab)
        assertEquals(listOf(vocab, probe), SessionQueueEditor.move(initial, vocab, -1))
        assertEquals(initial, SessionQueueEditor.move(initial, probe, -1))
        assertEquals(listOf(probe), SessionQueueEditor.remove(initial, vocab))
        assertEquals(listOf(probe), SessionQueueEditor.remove(listOf(probe), probe))
        assertEquals(listOf(probe, vocab, media), SessionQueueEditor.add(initial, media, setOf(media)))
        assertEquals(initial, SessionQueueEditor.add(initial, media, emptySet()))
        assertEquals(initial, SessionQueueEditor.add(initial, probe, setOf(probe)))
    }

    @Test fun resolveUsesFreshCandidatesAndRenumbersWithoutResurrectingStaleContent() {
        val automatic = listOf(beat(probe, "old"), beat(vocab))
        val fresh = listOf(beat(probe, "new"), beat(media))
        val result = SessionQueueEditor.resolve(listOf(media, probe, vocab, probe), fresh, automatic)
        assertEquals(listOf("NATIVE_MEDIA_IMMERSION", "new"), result.map { it.id })
        assertEquals(listOf(1, 2), result.map { it.sectorNumber })
    }

    @Test fun unavailableManualChoiceFallsBackToAutomaticQueue() {
        val auto = listOf(beat(vocab))
        assertEquals(auto, SessionQueueEditor.resolve(null, emptyList(), auto))
        assertEquals(listOf(vocab), SessionQueueEditor.resolve(listOf(probe), emptyList(), auto).map { it.beatType })
        assertTrue(SessionQueueEditor.resolve(listOf(probe), emptyList(), emptyList()).isEmpty())
    }
}
