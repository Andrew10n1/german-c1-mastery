package com.example

import com.example.domain.engine.AiOutputGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiOutputGuardTest {
    @Test
    fun sanitizeStripsMarkdownFencesAndProse() {
        val raw = "Hier ist das Ergebnis:\n```json\n{\"text\":\"Gültig\"}\n```\nDanke."
        assertEquals("{\"text\":\"Gültig\"}", AiOutputGuard.sanitize(raw))
    }

    @Test
    fun validateRejectsEmptyFencedPlaceholderAndNonGerman() {
        assertFalse(AiOutputGuard.validate("").isValid)
        assertFalse(AiOutputGuard.validate("```json {} ```").isValid)
        assertFalse(AiOutputGuard.validate("{\"x\":\"Lorem ipsum\"}").isValid)
        assertFalse(AiOutputGuard.validate("{\"x\":\"hello world\"}").isValid)
    }

    @Test
    fun validateAcceptsGermanJson() {
        assertTrue(AiOutputGuard.validate("{\"text\":\"Gültige Antwort\"}").isValid)
    }

    @Test
    fun validateRejectsBareCommonWord() {
        assertFalse(AiOutputGuard.validate("{\"x\":\"der\"}").isValid)
        assertFalse(AiOutputGuard.validate("{\"x\":\"gut\"}").isValid)
        assertFalse(AiOutputGuard.validate("{\"x\":\"ist\"}").isValid)
    }

    @Test
    fun validateAcceptsMultiMarkerGermanJson() {
        assertTrue(AiOutputGuard.validate("{\"text\":\"Die Antwort ist gut und klar.\"}").isValid)
    }

    @Test(expected = IllegalArgumentException::class)
    fun enforceThrowsOnInvalidOutput() {
        AiOutputGuard.enforce("TODO")
    }
}
