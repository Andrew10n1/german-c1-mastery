package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Proves an AI-content report round-trips through the DataStore encoding
 * (same pipe-delimited pattern as CoachFeedbackRequest) and renders a
 * shareable German text.
 */
class AiContentReportTest {

    @Test
    fun `report round-trips through encode and decode`() {
        val report = AiContentReport(
            id = "report-1",
            recordedAtMs = 1_700_000_000_000L,
            kind = AiReportKind.IMAGE,
            reason = AiReportReason.INAPPROPRIATE,
            note = "a|b;c~d"
        )
        val decoded = AiContentReport.decode(report.encode())
        assertEquals("report-1", decoded?.id)
        assertEquals(1_700_000_000_000L, decoded?.recordedAtMs)
        assertEquals(AiReportKind.IMAGE, decoded?.kind)
        assertEquals(AiReportReason.INAPPROPRIATE, decoded?.reason)
        // Separators are sanitized on encode, never stored raw.
        assertEquals("a b c d", decoded?.note)
    }

    @Test
    fun `decodeAll splits multiple records`() {
        val first = AiContentReport.create(AiReportKind.IMAGE, AiReportReason.MISLEADING, "")
        val second = AiContentReport.create(AiReportKind.FEEDBACK, AiReportReason.OFFENSIVE, "Hinweis")
        val decoded = AiContentReport.decodeAll(AiContentReport.encodeAll(listOf(first, second)))
        assertEquals(2, decoded.size)
        assertEquals(first.id, decoded[0].id)
        assertEquals(second.id, decoded[1].id)
        assertEquals("Hinweis", decoded[1].note)
    }

    @Test
    fun `decode returns null for blank and malformed input`() {
        assertNull(AiContentReport.decode(null))
        assertNull(AiContentReport.decode(""))
        assertNull(AiContentReport.decode("1|only-two-fields"))
        assertNull(AiContentReport.decode("1|id|not-a-number|IMAGE|INAPPROPRIATE|note"))
        assertTrue(AiContentReport.decodeAll(null).isEmpty())
        assertTrue(AiContentReport.decodeAll("").isEmpty())
    }

    @Test
    fun `unknown kind and reason fall back to OTHER`() {
        val decoded = AiContentReport.decode("1|id-1|1700000000000|NOPE|ALSO_NOPE|note")
        assertEquals(AiReportKind.OTHER, decoded?.kind)
        assertEquals(AiReportReason.OTHER, decoded?.reason)
        assertEquals("note", decoded?.note)
    }

    @Test
    fun `toShareText contains kind, reason and id`() {
        val report = AiContentReport(
            id = "report-9",
            recordedAtMs = 1_700_000_000_000L,
            kind = AiReportKind.FEEDBACK,
            reason = AiReportReason.MISLEADING,
            note = ""
        )
        val text = AiContentReport.toShareText(report)
        assertTrue(text.contains("KI-Rückmeldung"))
        assertTrue(text.contains("Irreführend / falsch"))
        assertTrue(text.contains("report-9"))
        assertTrue(text.contains("Sonare"))
    }
}
