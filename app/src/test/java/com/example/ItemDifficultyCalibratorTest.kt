package com.example

import com.example.domain.engine.ItemDifficultyCalibrator
import com.example.domain.engine.ItemDifficultyStore
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/** 12 Dec 2026 engine wave 2: exercise difficulty measured from the learner's own answers. */
class ItemDifficultyCalibratorTest {
    private fun q(id: String, tier: Int = 3, ai: Boolean = false, url: String? = null) = C1QuizItem(
        id = id, pillar = C1Pillar.entries.first(), difficulty = tier, archetype = ErrorArchetype.REGISTER_COLLOCATION,
        promptDe = id, contextSnippet = "", options = listOf("a", "b"), correctIndex = 0,
        visualDiagram = VisualDiagramType.COLLOCATION_NETWORK, explanationDe = "", explanationEn = "", trapNote = "",
        isAiGenerated = ai, sourceResourceUrl = url
    )

    private fun answers(n: Int, expected: Float, correct: Boolean): ItemDifficultyCalibrator.GroupState? {
        var s: ItemDifficultyCalibrator.GroupState? = null
        repeat(n) { s = ItemDifficultyCalibrator.update(s, expected, correct) }
        return s
    }

    @Test
    fun groupKeySeparatesSourceFamilyAndTier() {
        val pillar = C1Pillar.entries.first().name
        assertEquals("$pillar|real:www.dwds.de|t3", ItemDifficultyCalibrator.groupKey(q("cloze_1", url = "https://www.dwds.de/x")))
        assertEquals("$pillar|ai|t2", ItemDifficultyCalibrator.groupKey(q("g1", tier = 2, ai = true)))
        assertEquals("$pillar|other|t4", ItemDifficultyCalibrator.groupKey(q("o1", tier = 4)))
    }

    @Test
    fun answeringRightMoreThanExpectedMakesTheGroupEasier() {
        val easier = answers(12, expected = 0.5f, correct = true)!!
        assertTrue(easier.offset < 0f)
        val harder = answers(12, expected = 0.5f, correct = false)!!
        assertTrue(harder.offset > 0f)
        assertEquals(12, easier.answers)
    }

    @Test
    fun offsetIsBounded() {
        val s = answers(500, expected = 0.99f, correct = false)!!
        assertTrue(s.offset <= ItemDifficultyCalibrator.MAX_OFFSET)
    }

    @Test
    fun noChangeBelowMinimumAnswers() {
        val item = q("o1", tier = 3)
        val few = mapOf(ItemDifficultyCalibrator.groupKey(item) to ItemDifficultyCalibrator.GroupState(ItemDifficultyCalibrator.MIN_ANSWERS - 1, -1.4f))
        assertEquals(3, ItemDifficultyCalibrator.calibratedTier(item, few))
        val enough = mapOf(ItemDifficultyCalibrator.groupKey(item) to ItemDifficultyCalibrator.GroupState(ItemDifficultyCalibrator.MIN_ANSWERS, -1.4f))
        assertEquals(2, ItemDifficultyCalibrator.calibratedTier(item, enough))
    }

    @Test
    fun applyKeepsHandTierSoTheGroupKeyIsStable() {
        val item = q("o1", tier = 3)
        val key = ItemDifficultyCalibrator.groupKey(item)
        val groups = mapOf(key to ItemDifficultyCalibrator.GroupState(20, 0.9f))
        val served = ItemDifficultyCalibrator.apply(listOf(item), groups).single()
        assertEquals(4, served.difficulty)
        assertEquals(3, served.handDifficulty)
        assertEquals(key, ItemDifficultyCalibrator.groupKey(served))
        // Unchanged items stay untouched.
        val plain = ItemDifficultyCalibrator.apply(listOf(q("x", tier = 2)), groups).single()
        assertNull(plain.handDifficulty)
    }

    @Test
    fun storeRoundTrips() {
        val dir = Files.createTempDirectory("itemdiff").toFile()
        val store = ItemDifficultyStore(dir)
        assertTrue(store.load().isEmpty())
        repeat(3) { store.record("A|ai|t3", 0.4f, true) }
        store.record("B|other|t2", 0.7f, false)
        val loaded = store.load()
        assertEquals(3, loaded["A|ai|t3"]!!.answers)
        assertTrue(loaded["A|ai|t3"]!!.offset < 0f)
        assertTrue(loaded["B|other|t2"]!!.offset > 0f)
        dir.deleteRecursively()
    }
}
