package com.example.ui.screens

import com.example.domain.engine.DailyBeatType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SessionStepTitlesTest {
    @Test fun srsAnchorLosesEngineWording() {
        val t = SessionStepTitles.friendly(DailyBeatType.SRS_VOCAB_BURST, "Lokaler SRS-Satzrahmen-Anker (3 Kollokationen)")
        assertEquals("Wörter festigen", t)
    }
    @Test fun topicIsKeptWhenShort() {
        assertEquals("Zuhören: Im Büro", SessionStepTitles.friendly(DailyBeatType.BLIND_LISTENING_SCENE, "Authentisches Hören: Im Büro"))
    }
    @Test fun noEngineWordsLeak() {
        DailyBeatType.values().forEach {
            val t = SessionStepTitles.friendly(it, "Entdecken: SRS-Anker (2 Kollokationen)")
            assertFalse(t.contains("SRS"))
            assertFalse(t.contains("Kollokation"))
        }
    }
    @Test fun activeScreenKeepsAuthoredTitlesAndHidesEngineLabels() {
        assertEquals("Wörter festigen", SessionStepTitles.display(DailyBeatType.SRS_VOCAB_BURST, "Lokaler SRS-Satzrahmen-Anker (3 Kollokationen)"))
        assertEquals("Kurz testen: Wortstellung", SessionStepTitles.display(DailyBeatType.ADAPTIVE_PROBE_BURST, "Goethe & C1 Präzisions-Impuls: Wortstellung (L4)"))
        assertEquals("Diskussion: Künstliche Intelligenz am Arbeitsplatz", SessionStepTitles.display(DailyBeatType.SPONTANEOUS_SPEAKING, "Diskussion: Künstliche Intelligenz am Arbeitsplatz"))
    }
    @Test fun repeatedTitlesGetPartNumbers() {
        val out = SessionStepTitles.friendlyAll(listOf(
            DailyBeatType.SPONTANEOUS_SPEAKING to "x",
            DailyBeatType.SRS_VOCAB_BURST to "y",
            DailyBeatType.SPONTANEOUS_SPEAKING to "z"
        ))
        assertEquals(listOf("Frei sprechen · Teil 1", "Wörter festigen", "Frei sprechen · Teil 2"), out)
    }
}
