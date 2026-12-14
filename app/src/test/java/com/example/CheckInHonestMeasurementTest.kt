package com.example

import com.example.domain.engine.CheckIn
import com.example.domain.engine.CheckInProgress
import com.example.domain.engine.CheckInProgress.Change
import com.example.domain.engine.CheckInSkillStore
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.ProgressSeries
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import org.junit.rules.TemporaryFolder
import org.junit.Rule

/**
 * Honest-measurement pins for the Check-in (14 Dec 2026, finding-4 review). They lock the limits the result
 * language relies on: the check measures Grammatik, Lesen and Hoeren only; one short check can only nudge the
 * learner model; a change counts only outside the 80 % noise band; before/after ranges stay well-formed.
 * Complements CheckInTest (schedule, bands, log) and CheckInProgressTest (comparison basics).
 */
class CheckInHonestMeasurementTest {

    @get:Rule val temporaryFolder = TemporaryFolder()

    private fun placed(p: C1Pillar, mastery: Float, sigma: Float, answered: Int) = PlacementEngine.PlacedPillar(
        p, mastery, sigma, 2, answered = answered
    )
    private fun result(vararg ps: PlacementEngine.PlacedPillar) = PlacementEngine.PlacementResult(ps.toList(), 50f, true)

    // ------------------------------------------------------------ honest scope

    @Test fun `check-in skill labels exclude speaking and writing and the note says why`() {
        assertEquals(
            listOf("GRAMMATIK", "LESEN", "HOEREN"),
            PlacementEngine.PlacementSkill.entries.map { it.name }
        )
        assertTrue(CheckInProgress.NOT_MEASURED_NOTE.startsWith("Sprechen und Schreiben misst der Check nicht."))
    }

    @Test fun `a skill with no answers in either check never gets a before-after line`() {
        val rows = listOf(
            CheckInSkillStore.Row(1L, "HOEREN", -1.0, 0.3, 0),
            CheckInSkillStore.Row(2L, "HOEREN", 1.5, 0.3, 0)
        )
        assertTrue(CheckInProgress.skills(rows).isEmpty())
    }

    // ------------------------------------------------------------ scoring limits (blend)

    @Test fun checkInBlendWeightIsCapped() {
        // Maximally uncertain current level (sigma 20) against a maximally precise measurement (sigma 1).
        val out = CheckIn.blend(
            mapOf(C1Pillar.RHETORIK to (50f to 20f)),
            result(placed(C1Pillar.RHETORIK, 60f, 1f, 4))
        ).single()
        assertEquals(0.35f, out.weight, 1e-6f)
        assertEquals(53.5f, out.after, 1e-4f)
        assertEquals(50f, out.before, 1e-6f)
        assertEquals(60f, out.measured, 1e-6f)
    }

    @Test fun `blend never overshoots the measurement and keeps sigma inside 5 to 20`() {
        for (sigma in listOf(5f, 10f, 20f)) for (mSigma in listOf(1f, 6f, 20f)) {
            val out = CheckIn.blend(
                mapOf(C1Pillar.RHETORIK to (50f to sigma)),
                result(placed(C1Pillar.RHETORIK, 62f, mSigma, 2))
            ).single()
            assertTrue("weight ${out.weight}", out.weight in 0f..0.35f)
            assertTrue("after ${out.after}", out.after >= 50f && out.after <= 62f + 1e-4f)
            assertTrue("step ${out.after - 50f}", out.after - 50f <= CheckIn.BLEND_MAX_STEP)
            assertTrue("sigmaAfter ${out.sigmaAfter}", out.sigmaAfter in 5f..20f)
            assertTrue("sigma grew: ${out.sigmaAfter} > $sigma", out.sigmaAfter <= sigma + 1e-4f)
        }
    }

    @Test fun `a pillar the learner model does not hold is left out of the blend`() {
        val out = CheckIn.blend(
            mapOf(C1Pillar.KONJUNKTIV to (50f to 10f)),
            result(placed(C1Pillar.RHETORIK, 80f, 6f, 2))
        )
        assertTrue(out.isEmpty())
    }

    // ------------------------------------------------------------ before/after ranges

    @Test fun `range sentence keeps the 80 percent frame and names both band edges`() {
        assertEquals(
            "Mit etwa 80 % Sicherheit liegst du innerhalb von C1.1.",
            CheckIn.rangeSentence(0.5, 0.05)
        )
        assertEquals(
            "Mit etwa 80 % Sicherheit liegst du zwischen B2.2 und C1.2.",
            CheckIn.rangeSentence(0.5, 0.6)
        )
    }

    @Test fun `before and after use their own uncertainty even when the midpoint is unchanged`() {
        val newer = ProgressSeries.LevelMeasurement(20L, 0.5, 0.6, "C1.1", true)
        val older = ProgressSeries.LevelMeasurement(10L, 0.5, 0.05, "C1.1", true)
        val rows = listOf(
            CheckInSkillStore.Row(20L, "LESEN", 0.5, 0.05, 1),
            CheckInSkillStore.Row(10L, "HOEREN", 0.5, 0.05, 2),
            CheckInSkillStore.Row(20L, "HOEREN", 0.5, 0.6, 0)
        )
        assertEquals(
            listOf("Gesamt: vorher C1.1, jetzt B2.2 bis C1.2.", "Lesen: jetzt C1.1, noch kein Vergleich."),
            CheckInProgress.rangeLines(listOf(newer, older), rows)
        )
    }

    @Test fun `a change at exactly the noise threshold is not called progress`() {
        val se = 0.5
        val threshold = 1.2816 * kotlin.math.sqrt(se * se + se * se)
        assertEquals(Change.WITHIN_NOISE, CheckInProgress.change(0.0, se, threshold, se))
        assertEquals(Change.WITHIN_NOISE, CheckInProgress.change(0.0, se, -threshold, se))
        assertEquals(Change.UP, CheckInProgress.change(0.0, se, threshold + 1e-9, se))
        assertEquals(Change.DOWN, CheckInProgress.change(0.0, se, -threshold - 1e-9, se))
    }

    @Test fun `a band change inside the noise band is reported as no secure difference`() {
        val d = CheckInProgress.Delta(
            "LESEN", "Lesen", -0.6, -0.3, "B2.1", "B2.2",
            CheckInProgress.change(-0.6, 0.5, -0.3, 0.5)
        )
        assertEquals(Change.WITHIN_NOISE, d.change)
        assertEquals(0.3, d.diff, 1e-12)
        assertTrue(CheckInProgress.sentence(d).contains("kein sicherer Unterschied"))
        val down = CheckInProgress.Delta("GRAMMATIK", "Grammatik und Wortschatz", 1.5, 0.3, "C1.2", "C1.1", Change.DOWN)
        assertTrue("a drop is hedged, the check is short", CheckInProgress.sentence(down).contains("Ein Check ist kurz"))
    }

    @Test fun `skill store keeps only finite answered rows and loads them in time order`() {
        val dir = temporaryFolder.newFolder()
        val store = CheckInSkillStore(dir)
        fun est(theta: Double, se: Double, answered: Int) = PlacementCat.SkillEstimate(
            PlacementEngine.PlacementSkill.LESEN, theta, se, answered, answered,
            PlacementCat.Band.forTheta(if (theta.isFinite()) theta else 0.0)
        )
        store.append(2L, listOf(est(0.3, 0.4, 3), est(Double.NaN, 0.4, 3), est(0.9, Double.POSITIVE_INFINITY, 3), est(1.5, 0.4, 0)))
        store.append(1L, listOf(est(-0.2, 0.5, 4)))
        File(dir, CheckInSkillStore.FILE_NAME).appendText("not a measurement\n")
        val rows = store.load()
        assertEquals(listOf(1L, 2L), rows.map { it.timeMs })
        assertEquals(listOf(-0.2, 0.3), rows.map { it.theta })
        assertEquals(listOf(4, 3), rows.map { it.answered })
    }
    @Test fun newestOverallWithoutSkillRowsDoesNotReuseOldOrUnmatchedResults() {
        val history = listOf(
            ProgressSeries.LevelMeasurement(10L, 0.2, 0.3, "B2.2", true),
            ProgressSeries.LevelMeasurement(20L, 0.4, 0.3, "C1.1", true)
        )
        val rows = listOf(
            CheckInSkillStore.Row(10L, "HOEREN", 0.1, 0.3, 2),
            CheckInSkillStore.Row(11L, "LESEN", 0.2, 0.3, 2),
            CheckInSkillStore.Row(21L, "GRAMMATIK", 0.5, 0.3, 2)
        )
        val lines = CheckInProgress.rangeLines(history, rows)
        assertEquals(1, lines.size)
        assertTrue(lines.single().startsWith("Gesamt:"))
    }

}
