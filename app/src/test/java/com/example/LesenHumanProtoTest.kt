package com.example

import com.example.data.curriculum.ExamTaskBankLoader
import com.example.data.curriculum.ExamTaskFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Human-sourced Lesen prototype sets (5 Dec 2026, Instinct): Satzergänzung + Zuordnung + Multiple Choice, Wikipedia, CC BY-SA 4.0. Fragen der MC-Aufgaben von Instinct geschrieben, nicht von Menschen geprüft. */
class LesenHumanProtoTest {
    private val wp = ExamTaskBankLoader.loadLesen(null, null).filter { it.id.contains("_wp") }

    @Test fun wikipediaTasksLoad() {
        assertEquals(78, wp.count { it.format == ExamTaskFormat.SATZERGAENZUNG })
        assertEquals(191, wp.count { it.format == ExamTaskFormat.ZUORDNUNG })
        assertEquals(30, wp.count { it.format == ExamTaskFormat.MC })
    }

    @Test fun everyTaskCarriesAttributionAndLicence() {
        wp.forEach {
            assertEquals(it.id, "CC-BY-SA-4.0", it.licence)
            assertTrue(it.id, it.sourceUrl!!.startsWith("https://de.wikipedia.org/"))
            assertTrue(it.id, it.attributionDe!!.contains("CC BY-SA 4.0"))
        }
    }
}
