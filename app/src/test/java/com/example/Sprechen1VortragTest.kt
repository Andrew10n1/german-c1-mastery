package com.example

import com.example.data.curriculum.GoetheMockLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Sprechen Teil 1 Vortrag topics (9 Dec 2026, Instinct): 12 topics, 5 points and 5 ideas each, written by Instinct, not human-reviewed. */
class Sprechen1VortragTest {
    private val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private val bank by lazy { GoetheMockLoader.parseSprechen1Vortrag(File(dir, GoetheMockLoader.SPRECHEN1_VORTRAG_FILE).readText()) }

    @Test fun twelveTopicsWithFivePointsAndFiveIdeasEach() {
        val topics = bank.topics
        assertEquals(12, topics.size)
        assertEquals(12, topics.map { it.id }.toSet().size)
        topics.forEach {
            assertEquals(it.id, "Sprechen Aufgabe 1", it.task)
            assertEquals(it.id, 5, it.points.size)
            assertEquals(it.id, 5, it.ideas.size)
            assertTrue(it.id, it.stimulusDe.isNotBlank() && it.topicDe.isNotBlank())
            assertTrue(it.id, it.points.all { p -> p.isNotBlank() } && it.ideas.all { idea -> idea.isNotBlank() })
        }
    }

    @Test fun threeTopicsCarryModelVortraege() {
        val withModel = bank.topics.filter { !it.modelVortragDe.isNullOrBlank() }
        assertEquals(3, withModel.size)
        withModel.forEach { t ->
            val words = t.modelVortragDe!!.split(Regex("\\s+")).filter { w -> w.isNotBlank() }.size
            assertTrue("model of ${'$'}{t.id} too short: ${'$'}words", words >= 150)
            assertTrue("model of ${'$'}{t.id} has emdash", !t.modelVortragDe!!.contains('\u2014'))
        }
    }

    @Test fun redemittelCoverAllVortragPhases() {
        listOf("einleitung", "ueberleitung", "abwaegen", "schluss").forEach { phase ->
            assertTrue(phase, bank.redemittel[phase]?.isNotEmpty() == true)
        }
    }

    @Test fun labelledAsWrittenByInstinct() {
        bank.topics.forEach { assertTrue(it.id, it.authorship.contains("Instinct") && it.authorship.contains("nicht von Menschen")) }
    }

    @Test fun malformedTopicIsSkippedNotTheFile() {
        val json = """{"redemittel":{"einleitung":["x"]},"topics":[{"id":"bad"},{"id":"ok","topicDe":"t","stimulus":"s","points":["a"],"ideas":["b"]}]}"""
        assertEquals(listOf("ok"), GoetheMockLoader.parseSprechen1Vortrag(json).topics.map { it.id })
    }
}
