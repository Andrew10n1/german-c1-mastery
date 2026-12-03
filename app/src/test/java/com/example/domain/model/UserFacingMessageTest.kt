package com.example.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** 3 Dec 2026 (Instinct, lane L bug scan): library text must never reach the German UI. */
class UserFacingMessageTest {
    private val fallback = "Das hat gerade nicht geklappt. Bitte erneut versuchen."

    @Test fun englishNetworkTextFallsBack() {
        assertEquals(fallback, java.net.UnknownHostException("Unable to resolve host \"feeds.example.org\"").userFacingGerman(fallback))
    }

    @Test fun sqlTextFallsBack() {
        assertEquals(fallback, IllegalStateException("no such table: saved_words (code 1 SQLITE_ERROR)").userFacingGerman(fallback))
    }

    @Test fun ownGermanLineIsKept() {
        val line = "Die ausgewählte Publisher-Quelle ist nicht mehr verfügbar."
        assertEquals(line, IllegalStateException(line).userFacingGerman(fallback))
    }

    @Test fun errorWordingFromOwnCodeFallsBack() {
        assertEquals(fallback, IllegalStateException("Das Speichern ist fehlgeschlagen. Bitte erneut versuchen.").userFacingGerman(fallback))
    }

    @Test fun blankNullAndLongMessagesFallBack() {
        assertEquals(fallback, IllegalStateException("  ").userFacingGerman(fallback))
        assertEquals(fallback, IllegalStateException().userFacingGerman(fallback))
        assertEquals(fallback, (null as Throwable?).userFacingGerman(fallback))
        assertEquals(fallback, IllegalStateException("Die " + "x".repeat(200)).userFacingGerman(fallback))
    }

    @Test fun germanTextWithStackMarkerFallsBack() {
        assertEquals(fallback, IllegalStateException("Die Anfrage wurde nicht beantwortet: java.net.SocketTimeoutException").userFacingGerman(fallback))
    }
}
