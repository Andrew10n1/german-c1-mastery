package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class WordTapComponentsTest {

    @Test
    fun aiContextualGlossLabelledKiGeneriert() {
        assertEquals("KI-generiert", wordMeaningProvenanceLabel("AI_CONTEXTUAL_GLOSS_V1"))
    }

    @Test
    fun aiNaturalnessCoachLabelledKiGeneriert() {
        assertEquals("KI-generiert", wordMeaningProvenanceLabel("AI_NATURALNESS_COACH_V1"))
    }

    @Test
    fun nonAiProvenanceShownVerbatim() {
        assertEquals("Duden", wordMeaningProvenanceLabel("Duden"))
    }

    @Test
    fun emptyProvenanceStaysEmpty() {
        assertEquals("", wordMeaningProvenanceLabel(""))
    }
}
