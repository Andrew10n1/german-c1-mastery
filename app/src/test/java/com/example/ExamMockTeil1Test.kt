package com.example

import com.example.data.curriculum.LesenLueckentextLoader
import com.example.data.curriculum.toQuizItem
import com.example.domain.engine.ExamSimulationEngine
import com.example.domain.engine.ExamSimulationEngine.SectionKind
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exam mocks (4 Dec 2026, Instinct): Lesen Teil 1 Lückentext comes from the exam-format
 * bank, first in the Lesen section; the paper reports a 60 percent pass mark per module.
 * Simulation content, not original exam material.
 */
class ExamMockTeil1Test {

    private fun gap(id: String) = C1QuizItem(
        id = id, pillar = C1Pillar.NOMINALISIERUNG, difficulty = 3,
        archetype = ErrorArchetype.CASE_GOVERNMENT, promptDe = "Satz ___ $id", contextSnippet = "",
        options = listOf("a", "b", "c", "d"), correctIndex = 2, visualDiagram = VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
        trapNote = "Konnektor", explanationDe = "Weil.", explanationEn = ""
    )

    private fun inputWith(items: List<C1QuizItem>) =
        ExamSimulationEngine.AssemblyInput.FromSessionState(
            readingPassages = emptyList(), quizProbes = emptyList(), listeningMissions = emptyList(),
            writingPrompts = emptyList(), speakingScenarios = emptyList(), lueckentextItems = items
        )

    private fun teil1(paper: ExamSimulationEngine.ExamPaper) =
        paper.section(SectionKind.LESEN)!!.tasks.first() as ExamSimulationEngine.ExamTask.ReadingProbes

    @Test
    fun `teil 1 is the first lesen task and holds the configured item count`() {
        val paper = ExamSimulationEngine.assemble(inputWith((1..20).map { gap("g$it") }), nowMs = 0L)
        val task = teil1(paper)
        assertEquals("lesen-teil1-lueckentext", task.id)
        assertEquals(ExamSimulationEngine.TEIL1_ITEM_COUNT, task.items.size)
        assertEquals(task.items.size, task.items.map { it.id }.distinct().size)
    }

    @Test
    fun `fewer items than the block size are all used`() {
        val task = teil1(ExamSimulationEngine.assemble(inputWith(listOf(gap("a"), gap("b"))), nowMs = 0L))
        assertEquals(2, task.items.size)
    }

    @Test
    fun `duplicate ids are dropped`() {
        val task = teil1(ExamSimulationEngine.assemble(inputWith(listOf(gap("a"), gap("a"), gap("b"))), nowMs = 0L))
        assertEquals(listOf("a", "b"), task.items.map { it.id })
    }

    @Test
    fun `window rotates by day and wraps without repeating inside one paper`() {
        val items = (1..8).map { gap("g$it") }
        val day0 = teil1(ExamSimulationEngine.assemble(inputWith(items), nowMs = 0L)).items.map { it.id }
        val day1 = teil1(ExamSimulationEngine.assemble(inputWith(items), nowMs = 86_400_000L)).items.map { it.id }
        assertEquals(listOf("g1", "g2", "g3", "g4", "g5", "g6"), day0)
        assertEquals(listOf("g2", "g3", "g4", "g5", "g6", "g7"), day1)
        val day7 = teil1(ExamSimulationEngine.assemble(inputWith(items), nowMs = 7 * 86_400_000L)).items.map { it.id }
        assertEquals(listOf("g8", "g1", "g2", "g3", "g4", "g5"), day7)
    }

    @Test
    fun `empty bank leaves the paper exactly as before`() {
        val without = ExamSimulationEngine.assemble(ExamSimulationEngineTest().fullInput(), nowMs = 5L)
        assertTrue(without.section(SectionKind.LESEN)!!.tasks.none { it.id == "lesen-teil1-lueckentext" })
    }

    @Test
    fun `teil 1 answers count in the lesen score`() {
        val items = (1..6).map { gap("g$it") }
        val answers = items.associate { it.id to 2 }
        assertEquals(100, ExamSimulationEngine.scoreReading(items, answers).percent)
        assertEquals(0, ExamSimulationEngine.scoreReading(items, items.associate { it.id to 0 }).percent)
    }

    private fun result(kind: SectionKind, pct: Int, evaluated: Boolean = true) =
        ExamSimulationEngine.SectionResult(kind, pct, 0.25f, "", null, evaluated)

    @Test
    fun `pass mark is 60 percent per module`() {
        val m = ExamSimulationEngine.modulePassed(
            listOf(result(SectionKind.LESEN, 59), result(SectionKind.HOEREN, 60), result(SectionKind.SCHREIBEN, 100, evaluated = false))
        )
        assertEquals(false, m[SectionKind.LESEN])
        assertEquals(true, m[SectionKind.HOEREN])
        assertEquals(false, m[SectionKind.SCHREIBEN])
    }

    @Test
    fun `passing overall needs all four modules present evaluated and passed`() {
        val all = SectionKind.entries.map { result(it, 70) }
        assertTrue(ExamSimulationEngine.passedAllModules(all))
        assertFalse(ExamSimulationEngine.passedAllModules(all.dropLast(1)))
        assertFalse(ExamSimulationEngine.passedAllModules(all.map { if (it.kind == SectionKind.SPRECHEN) result(it.kind, 59) else it }))
        assertFalse(ExamSimulationEngine.passedAllModules(emptyList()))
    }

    @Test
    fun `real bank converts to valid exam items`() {
        val bank = LesenLueckentextLoader.load()
        assertTrue("bank must load from assets", bank.size >= 30)
        val items = bank.map { it.toQuizItem() }
        assertEquals(items.size, items.map { it.id }.distinct().size)
        items.forEach {
            assertEquals(4, it.options.size)
            assertTrue(it.correctIndex in it.options.indices)
            assertTrue(it.promptDe.contains(LesenLueckentextLoader.GAP_MARKER))
        }
        val task = teil1(ExamSimulationEngine.assemble(inputWith(items), nowMs = 123_456_789L))
        assertEquals(ExamSimulationEngine.TEIL1_ITEM_COUNT, task.items.size)
    }
}
