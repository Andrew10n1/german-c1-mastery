package com.example

import com.example.data.curriculum.SchreibenTaskLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Schreiben Redemittel bank (10 Dec 2026, Instinct): 3 formats x 4 phases x 3 phrases, written by Instinct, not human-reviewed. */
class SchreibenRedemittelTest {
    private val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private val raw by lazy { File(dir, SchreibenTaskLoader.REDEMITTEL_FILE).readText() }
    private val bank by lazy { SchreibenTaskLoader.parseRedemittel(raw) }

    @Test fun threeFormatsWithFourPhasesAndThreePhrasesEach() {
        val expected = mapOf(
            "FORUMSBEITRAG" to listOf("einleitung", "position", "beispiel", "appell"),
            "LESERBRIEF" to listOf("bezug", "standpunkt", "vorschlag", "schluss"),
            "FORMELLER_BRIEF" to listOf("bezug", "anliegen", "forderung", "gruss"),
        )
        assertEquals(expected.keys, bank.keys)
        expected.forEach { (format, phases) ->
            phases.forEach { phase ->
                val phrases = bank[format]?.get(phase)
                assertTrue("$format/$phase missing", phrases != null && phrases.size == 3)
                assertTrue("$format/$phase blank", phrases!!.all { it.isNotBlank() })
            }
        }
    }

    @Test fun noEmdashesAndLabelled() {
        bank.values.forEach { phases ->
            phases.values.flatten().forEach { assertTrue(it, !it.contains('—')) }
        }
        assertTrue(raw.contains("geschrieben von Instinct") && raw.contains("nicht von Menschen"))
    }

    @Test fun formalFormatsUseSieForm() {
        listOf("LESERBRIEF", "FORMELLER_BRIEF").forEach { format ->
            bank[format]!!.values.flatten().forEach { p ->
                assertTrue(p, !Regex("\\b(dir|dich|dein|deine)\\b").containsMatchIn(p))
            }
        }
    }
}
