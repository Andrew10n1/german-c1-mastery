package com.example

import com.example.domain.engine.CheckInProgress
import com.example.domain.engine.CheckInProgress.Change
import com.example.domain.engine.CheckInSkillStore
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine.PlacementSkill
import com.example.domain.engine.ProgressSeries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/** 12 Dec 2026: the check-in comparison only calls a change real when it leaves the 80 % band. */
class CheckInProgressTest {
    @Test
    fun smallChangesAreWithinTheRange() {
        // combined se = 0.5 -> threshold 0.64
        assertEquals(Change.WITHIN_NOISE, CheckInProgress.change(0.0, 0.3, 0.6, 0.4))
        assertEquals(Change.UP, CheckInProgress.change(0.0, 0.3, 0.7, 0.4))
        assertEquals(Change.DOWN, CheckInProgress.change(0.0, 0.3, -0.7, 0.4))
        assertEquals(Change.WITHIN_NOISE, CheckInProgress.change(0.0, Double.NaN, 3.0, 0.4))
    }

    @Test
    fun overallNeedsTwoPoints() {
        val a = ProgressSeries.LevelMeasurement(1, -0.5, 0.3, "B2.1", true, "HOEREN=4")
        val b = ProgressSeries.LevelMeasurement(2, 0.5, 0.3, "B2.2", true, "HOEREN=4")
        assertNull(CheckInProgress.overall(listOf(a)))
        val d = CheckInProgress.overall(listOf(b, a))!!
        assertEquals(Change.UP, d.change)
        assertEquals("Bearbeitete Aufgaben: messbar gestiegen (B2.1 → B2.2).", CheckInProgress.sentence(d))
    }

    @Test
    fun skillsCompareTheLastTwoChecksThatMeasuredThem() {
        val dir = Files.createTempDirectory("progress").toFile()
        val store = CheckInSkillStore(dir)
        fun est(skill: PlacementSkill, theta: Double, answered: Int = 3) =
            PlacementCat.SkillEstimate(skill, theta, 0.5, answered, answered, PlacementCat.Band.forTheta(theta))
        val revision = CheckInProgress.ASSESSED_REVISION
        store.append(1, listOf(est(PlacementSkill.GRAMMATIK, -0.2), est(PlacementSkill.HOEREN, -1.5)), revision = revision)
        store.append(2, listOf(est(PlacementSkill.GRAMMATIK, 0.0), est(PlacementSkill.HOEREN, 0.0, answered = 0)), revision = revision)
        store.append(3, listOf(est(PlacementSkill.HOEREN, 0.3)), revision = revision)
        val deltas = CheckInProgress.skills(store.load())
        assertEquals(listOf("GRAMMATIK", "HOEREN"), deltas.map { it.key })
        assertEquals(Change.WITHIN_NOISE, deltas[0].change)
        assertEquals(Change.UP, deltas[1].change)
        assertTrue(CheckInProgress.sentence(deltas[0]).contains("Messgenauigkeit"))
        assertTrue(CheckInProgress.sentence(deltas[1]).startsWith("Gehörtes aufschreiben: messbar gestiegen"))
    }

    @Test
    fun disjointAndLegacyCoverageDoNotClaimImprovement() {
        val dictation = ProgressSeries.LevelMeasurement(11L, -1.4, 0.1, "B1", true, "HOEREN=4")
        val rewrite = ProgressSeries.LevelMeasurement(12L, 1.4, 0.1, "C1.2", true, "SCHREIBEN=4")
        assertNull(CheckInProgress.overall(listOf(dictation, rewrite)))
        assertNull(CheckInProgress.overall(listOf(dictation.copy(coverageKey = null), rewrite)))
        val revision = CheckInProgress.ASSESSED_REVISION
        val rows = listOf(CheckInSkillStore.Row(11L, "HOEREN", -1.4, 0.1, 4, revision),
            CheckInSkillStore.Row(12L, "SCHREIBEN", 1.4, 0.1, 4, revision))
        assertTrue(CheckInProgress.skills(rows).isEmpty())
        val range = CheckInProgress.rangeLines(listOf(dictation, rewrite), rows)
        assertTrue(range.none { "vorher" in it || "gestiegen" in it || "Gehörtes" in it })
    }

    @Test
    fun bankRevisionPreservesOldPointsWithoutCrossRevisionGain() {
        val dir = Files.createTempDirectory("placement-revisions").toFile()
        try {
            val store = com.example.domain.engine.LevelHistoryStore(dir)
            val skillStore = CheckInSkillStore(dir)
            val old = "controlled-tasks-v2"
            val current = CheckInProgress.ASSESSED_REVISION
            val coverage = "GRAMMATIK=2"
            fun est(theta: Double) = PlacementCat.SkillEstimate(PlacementSkill.GRAMMATIK, theta, 0.1, 2, 2,
                PlacementCat.Band.forTheta(theta))
            store.append(1L, -1.2, 0.1, "B1", true, coverageKey = "$old:$coverage")
            skillStore.append(1L, listOf(est(-1.2)), revision = old)
            store.append(2L, 0.2, 0.1, "B2", true, coverageKey = "$current:$coverage")
            skillStore.append(2L, listOf(est(0.2)), revision = current)
            assertEquals(listOf("$old:$coverage", "$current:$coverage"), store.load().map { it.coverageKey })
            assertNull(CheckInProgress.overall(store.load()))
            assertTrue(CheckInProgress.skills(skillStore.load()).isEmpty())
            assertTrue(CheckInProgress.rangeLines(store.load(), skillStore.load()).none { "vorher" in it })
            store.append(3L, 1.2, 0.1, "C1", true, coverageKey = "$current:$coverage")
            skillStore.append(3L, listOf(est(1.2)), revision = current)
            assertEquals(Change.UP, CheckInProgress.overall(store.load())?.change)
            assertEquals(Change.UP, CheckInProgress.skills(skillStore.load()).single().change)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun noteSaysSpeakingIsNotMeasured() {
        assertTrue(CheckInProgress.NOT_MEASURED_NOTE.contains("Sprechen"))
    }
}
