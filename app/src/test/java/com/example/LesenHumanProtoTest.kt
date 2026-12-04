package com.example

import com.example.data.curriculum.ExamTaskBankLoader
import com.example.data.curriculum.ExamTaskFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Human-sourced Lesen prototype sets (4 Dec 2026, Instinct): 20 Satzergänzung + 20 Zuordnung, Wikipedia, CC BY-SA 4.0. */
class LesenHumanProtoTest {
    private val wp = ExamTaskBankLoader.loadLesen(null, null).filter { it.id.contains("_wp") }

    @Test fun fortyWikipediaTasksLoad() {
        assertEquals(20, wp.count { it.format == ExamTaskFormat.SATZERGAENZUNG })
        assertEquals(20, wp.count { it.format == ExamTaskFormat.ZUORDNUNG })
    }

    @Test fun everyTaskCarriesAttributionAndLicence() {
        wp.forEach {
            assertEquals(it.id, "CC-BY-SA-4.0", it.licence)
            assertTrue(it.id, it.sourceUrl!!.startsWith("https://de.wikipedia.org/"))
            assertTrue(it.id, it.attributionDe!!.contains("CC BY-SA 4.0"))
        }
    }
}
