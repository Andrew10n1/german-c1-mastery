package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class BibliothekRetrievalTest {
    @Test fun meaningHiddenOnlyInRetrievalUntilRevealed() {
        assertEquals(false, libraryMeaningHidden(retrieval = false, revealed = false))
        assertEquals(true, libraryMeaningHidden(retrieval = true, revealed = false))
        assertEquals(false, libraryMeaningHidden(retrieval = true, revealed = true))
    }

    @Test fun unavailableCopyHasNoFaultWords() {
        val text = (libraryUnavailableTitle() + libraryUnavailableSummary()).lowercase()
        listOf("fehler", "fehlgeschlagen", "konnte nicht", "kein zugriff").forEach {
            assertEquals(it, false, text.contains(it))
        }
    }
}
