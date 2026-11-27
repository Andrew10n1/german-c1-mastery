package com.example.diagnostics

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RemoteDiagnosticsPayloadTest {
    @Test
    fun boundedCrashReadDoesNotExceedRequestedBytesForAscii() {
        val file = File.createTempFile("crash-bounded", ".txt")
        try {
            file.writeText("0123456789abcdef")
            assertEquals("012345", RemoteDiagnostics.readBounded(file, 6))
        } finally {
            file.delete()
        }
    }

    @Test
    fun trimDropsEventsThenOldestCrashUntilPayloadFits() {
        val crashes = JSONArray()
            .put(JSONObject().put("file", "new.txt").put("body", "n".repeat(300_000)))
            .put(JSONObject().put("file", "old.txt").put("body", "o".repeat(300_000)))
        val body = JSONObject()
            .put("version", "1")
            .put("events", JSONArray().put("e".repeat(100_000)))
            .put("crashes", crashes)

        val trimmed = RemoteDiagnostics.trimPayloadToLimit(body)
        assertTrue(trimmed != null)
        assertEquals(0, trimmed!!.getJSONArray("events").length())
        assertTrue(trimmed.getJSONArray("crashes").length() < 2)
        assertTrue(trimmed.toString().toByteArray(Charsets.UTF_8).size <= 512 * 1024)
    }

    @Test
    fun trimReturnsNullWhenOnlyOversizedPayloadDataRemains() {
        val body = JSONObject()
            .put("version", "1")
            .put("events", JSONArray())
            .put("crashes", JSONArray().put(JSONObject().put("file", "x").put("body", "x".repeat(600_000))))

        assertNull(RemoteDiagnostics.trimPayloadToLimit(body))
    }
}
