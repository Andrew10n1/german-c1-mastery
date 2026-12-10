package com.example

import com.example.data.curriculum.GoetheMockLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Sprechen Teil 2 partner scripts (5 Dec 2026, Instinct; +10 scenarios and shared Redemittel on 9 Dec 2026; colloquial Redemittel on 10 Dec 2026): 20 scenarios, 6 turns each, written by Instinct, not human-reviewed. */
class Sprechen2PartnerTest {
    private val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private val tasks by lazy { GoetheMockLoader.parseSprechen2Partner(File(dir, GoetheMockLoader.SPRECHEN2_PARTNER_FILE).readText()) }

    @Test fun twentyScenariosWithSixTurnsAndThreeOptions() {
        assertEquals(20, tasks.size)
        assertEquals(20, tasks.map { it.id }.toSet().size)
        tasks.forEach {
            assertEquals(it.id, 6, it.turns.size)
            assertEquals(it.id, (1..6).toList(), it.turns.map { t -> t.n })
            assertEquals(it.id, 3, it.task.options.size)
            assertEquals(it.id, 3, it.task.contentPoints.size)
            it.turns.forEach { t -> assertTrue(it.id, t.partnerDe.isNotBlank() && t.modelDe.isNotBlank() && t.moveDe.isNotBlank()) }
        }
    }

    @Test fun redemittelCoverAllSixMoves() {
        val redemittel = GoetheMockLoader.parseSprechen2Redemittel(File(dir, GoetheMockLoader.SPRECHEN2_PARTNER_FILE).readText())
        listOf("position", "widerspruch", "vergleich", "rueckfrage", "teilzustimmung", "entscheidung").forEach { move ->
            val phrases = redemittel[move]
            assertTrue("move ${'$'}move missing", phrases != null && phrases.size >= 3)
            assertTrue("move ${'$'}move has blank phrase", phrases!!.all { it.isNotBlank() })
            assertTrue("move ${'$'}move has emdash", phrases.none { it.contains('\u2014') })
        }
    }

    @Test fun redemittelUmgangCoverAllSixMovesInDuForm() {
        val redemittel = GoetheMockLoader.parseSprechen2RedemittelUmgang(File(dir, GoetheMockLoader.SPRECHEN2_PARTNER_FILE).readText())
        listOf("position", "widerspruch", "vergleich", "rueckfrage", "teilzustimmung", "entscheidung").forEach { move ->
            val phrases = redemittel[move]
            assertTrue("move ${'$'}move missing", phrases != null && phrases.size == 3)
            assertTrue("move ${'$'}move has blank phrase", phrases!!.all { it.isNotBlank() })
            assertTrue("move ${'$'}move has emdash", phrases.none { it.contains('\u2014') })
        }
    }

    @Test fun labelledAsWrittenByInstinct() {
        tasks.forEach { assertTrue(it.id, it.task.authorship.contains("Instinct") && it.task.authorship.contains("nicht von Menschen")) }
    }

    @Test fun malformedScenarioIsSkippedNotTheFile() {
        val json = """{"tasks":[{"id":"bad"},{"id":"ok","situation":"s","instruction":"i","options":["a","b","c"],"content_points":["x","y","z"],"turns":[{"n":1,"move":"m","partner":"p","model":"q"}]}]}"""
        assertEquals(listOf("ok"), GoetheMockLoader.parseSprechen2Partner(json).map { it.id })
    }
}
