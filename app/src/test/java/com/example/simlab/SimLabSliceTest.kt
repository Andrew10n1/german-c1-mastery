package com.example.simlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

/**
 * SHSVL slice 1: 10 virtual learners, one real production activity (vocabulary SRS review through
 * PsychometricMathEngine). Results are MODELLED. They say nothing about human learners.
 */
class SimLabSliceTest {
    private val cfg = SliceConfig()

    private fun runAll(cfg: SliceConfig = this.cfg, arms: List<Arm> = Arm.entries, log: EventLog? = null) =
        arms.associateWith { VocabSrsSlice.run(cfg, it, log) }

    @Test fun reproducible_sameSeedSameOutput() {
        val a = EventLog(); val b = EventLog()
        VocabSrsSlice.run(cfg, Arm.FULL, a); VocabSrsSlice.run(cfg, Arm.FULL, b)
        assertEquals(a.lines, b.lines)
        assertTrue(a.lines.size > 100)
        val c = EventLog()
        VocabSrsSlice.run(cfg.copy(populationSeed = cfg.populationSeed + 1), Arm.FULL, c)
        assertTrue(a.lines != c.lines)
    }

    @Test fun profiles_matchedAcrossArmsAndDistributionPlausible() {
        val ps = (0 until 1000).map { LearnerProfile.generate(it, 7L) }
        assertEquals(ps, (0 until 1000).map { LearnerProfile.generate(it, 7L) })
        assertTrue(ps.all { it.capacityMinutes in 8.0..120.0 && it.attendance in 0.15..0.99 })
        assertEquals(1.0, ps[0].archetypeWeights.values.sum(), 1e-9)
        assertEquals(12, ps[0].archetypeWeights.size)
        val medianCap = ps.map { it.capacityMinutes }.sorted()[500]
        assertTrue("median capacity $medianCap", medianCap in 18.0..45.0)
        val meanAtt = ps.map { it.attendance }.average()
        assertTrue("mean attendance $meanAtt", meanAtt in 0.6..0.9)
        // Archetypes are mixtures: no learner is a pure single archetype.
        assertTrue(ps.all { it.archetypeWeights.values.max() < 0.95 })
    }

    @Test fun eventSchema_validAndTrueStateSeparatedFromSonareEstimate() {
        val log = EventLog()
        VocabSrsSlice.run(cfg.copy(learners = 3), Arm.FULL, log)
        val reviews = log.lines.map { EventLog.parse(it) }.filter { it["event_type"] == "review" }
        assertTrue(reviews.isNotEmpty())
        for (line in log.lines) {
            val m = EventLog.parse(line)
            for (k in EventSchema.REQUIRED_KEYS) assertTrue("missing $k in $line", m.containsKey(k))
            assertEquals(EventSchema.VERSION, m["schema_version"])
        }
        // seq strictly increasing per learner
        val byL = log.lines.map { EventLog.parse(it) }.groupBy { it["learner_id"] }
        for ((_, ev) in byL) assertEquals(ev.indices.toList(), ev.map { it["seq"]!!.toInt() })
        // Sonare estimate and simulated truth are different quantities.
        assertTrue(reviews.any { it["sim_true_p_before"] != it["sonare_est_r_before"] })
    }

    @Test fun negativeControl_noStudyAndNoLearningShowNoGain() {
        val res = runAll(arms = listOf(Arm.NEG_NO_STUDY, Arm.NEG_NO_LEARNING))
        for (o in res.getValue(Arm.NEG_NO_STUDY)) {
            assertEquals(0, o.reviews)
            assertTrue("delayed ${o.delayedTestScore}", o.delayedTestScore < 0.08)
        }
        for (o in res.getValue(Arm.NEG_NO_LEARNING)) {
            assertTrue("no-learning delayed ${o.delayedTestScore}", o.delayedTestScore < 0.08)
        }
    }

    @Test fun positiveControl_practiceBeatsNoPractice_detectedWithCi() {
        // A large, real effect must be detectable. Modelled, not human.
        val big = cfg.copy(learners = 100)
        val r = runAll(big, listOf(Arm.FULL, Arm.NEG_NO_STUDY))
        val cmp = Stats.paired("delayed_test", Arm.FULL, Arm.NEG_NO_STUDY,
            r.getValue(Arm.FULL).map { it.delayedTestScore }, r.getValue(Arm.NEG_NO_STUDY).map { it.delayedTestScore })
        println("SHSVL positive control: $cmp")
        assertTrue("CI must exclude 0: $cmp", cmp.ciLow > 0.0)
    }

    @Test fun degradedRanking_isDetected_whenTimeMatched() {
        // Reversing the production ranking (lowest urgency first) under a time budget should clearly hurt.
        val big = cfg.copy(learners = 100)
        val r = runAll(big, listOf(Arm.FULL, Arm.DEGRADED_REVERSED))
        val cmp = Stats.paired("delayed_test", Arm.FULL, Arm.DEGRADED_REVERSED,
            r.getValue(Arm.FULL).map { it.delayedTestScore }, r.getValue(Arm.DEGRADED_REVERSED).map { it.delayedTestScore })
        println("SHSVL degraded detection: $cmp")
        assertTrue("CI must exclude 0: $cmp", cmp.ciLow > 0.0)
    }

    @Test fun writesReports_csvAndJsonl() {
        val dir = File(System.getProperty("shsvl.out") ?: "build/shsvl").apply { mkdirs() }
        val log = EventLog()
        val r = runAll(log = log)
        File(dir, "events_slice1.jsonl").writeText(log.lines.joinToString("\n"))
        File(dir, "outcomes_slice1.csv").writeText(Report.csv(r.values.flatten()))
        File(dir, "parameter_registry_v0.csv").writeText(
            "name,value,evidence,confidence,source\n" + ParameterRegistry.all.joinToString("\n") {
                listOf(it.name, it.value, it.evidence, it.confidence, it.source).joinToString(",") { f -> "\"" + f.toString().replace("\"", "'") + "\"" } })
        assertTrue(File(dir, "events_slice1.jsonl").length() > 0)
        assertNotNull(ParameterRegistry.all.firstOrNull { it.evidence == Evidence.HUMAN_CALIBRATION }?.let { null } ?: Unit)
        assertTrue(ParameterRegistry.all.none { it.evidence == Evidence.HUMAN_CALIBRATION })
    }
}
