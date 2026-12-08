package com.example.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorReportTest {
    private val key = "AIzaSyA1b2C3d4E5f6G7h8I9j0K1l2M3n4O5p6Q"
    private val journal = "Heute war ich sehr traurig und habe mein Tagebuch geschrieben"

    private val crash = listOf(
        "time: 2026-12-07-10-00-00",
        "thread: main",
        "version: 1.2.6",
        "java.lang.IllegalStateException: $journal",
        "\tat com.example.ui.MainViewModel.foo(MainViewModel.kt:10)",
        "\tat android.os.Handler.dispatchMessage(Handler.java:106)",
        "caused by:",
        "Caused by: java.io.IOException: https://x/y?key=$key&q=1",
        "\t... 5 more",
        "Mein Antworttext steht hier ohne Struktur"
    ).joinToString("\n")

    private fun input(secrets: List<String> = listOf(key)) = ErrorReport.Input(
        appVersion = "1.2.6", androidVersion = "14 (API 34)", deviceModel = "Pixel 8",
        schemaVersion = "26", crashReports = listOf(crash),
        errorLines = listOf("1 MainViewModel: save failed [java.io.IOException @ com.example.A.b:3]", "2 X: $key"),
        funnel = listOf(1L to "session_completed"), secrets = secrets
    )

    @Test fun reportNeverContainsKeyOrJournalText() {
        val r = ErrorReport.build(input())
        assertFalse(r.contains(key))
        assertFalse(r.contains("AIza"))
        assertFalse(r.contains("traurig"))
        assertFalse(r.contains("Tagebuch"))
        assertFalse(r.contains("Antworttext"))
    }

    @Test fun keepsDiagnosticallyUsefulParts() {
        val r = ErrorReport.build(input())
        assertTrue(r.contains("java.lang.IllegalStateException"))
        assertTrue(r.contains("com.example.ui.MainViewModel.foo(MainViewModel.kt:10)"))
        assertTrue(r.contains("Caused by: java.io.IOException"))
        assertTrue(r.contains("App-Version: 1.2.6"))
        assertTrue(r.contains("Datenbank-Schema: 26"))
        assertTrue(r.contains("Pixel 8"))
    }

    @Test fun explicitSecretIsScrubbedEvenWithoutPattern() {
        val odd = "sk-custom-secret-value"
        val r = ErrorReport.build(input(listOf(odd)).copy(errorLines = listOf("1 T: leaked $odd")))
        assertFalse(r.contains(odd))
    }

    @Test fun limitsCrashCount() {
        val r = ErrorReport.build(input().copy(crashReports = List(7) { crash }))
        assertEquals(ErrorReport.MAX_CRASHES, Regex("-- Bericht \\d+ --").findAll(r).count())
    }

    @Test fun errorLogStoresNoExceptionMessageAndIsBounded() {
        ErrorLog.clear()
        repeat(ErrorLog.MAX_ENTRIES + 20) { ErrorLog.record("T", "what $it", IllegalStateException(journal)) }
        val lines = ErrorLog.lines()
        assertEquals(ErrorLog.MAX_ENTRIES, lines.size)
        assertTrue(lines.none { it.contains("traurig") })
        assertTrue(lines.last().contains("java.lang.IllegalStateException"))
        ErrorLog.clear()
    }
}
