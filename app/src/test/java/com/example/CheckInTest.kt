package com.example

import com.example.data.curriculum.PlacementBankLoader
import com.example.domain.engine.CheckIn
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.PlacementResponseLog
import com.example.domain.engine.ProgressSeries
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random
import kotlin.math.exp

/** Check-in logic (config, schedule, de-prioritisation, confidence band) and the placement response log. */
class CheckInTest {
    private val bank: List<PlacementEngine.PlacementItem> by lazy {
        val f = listOf("src/main/assets/c1_placement_bank.json", "app/src/main/assets/c1_placement_bank.json")
            .map(::File).first { it.exists() }
        PlacementBankLoader.parse(JSONObject(f.readText()).getJSONArray("placementItems"))
    }
    private val day = 86_400_000L
    private fun tmp() = File.createTempFile("plog", "dir").let { it.delete(); it.mkdirs(); it }
    private fun m(t: Long) = ProgressSeries.LevelMeasurement(t, 0.0, 0.3, "B2.2", true)

    private fun run(theta: Double, seed: Long, config: PlacementCat.Config): List<PlacementEngine.PlacementItem> {
        val rng = Random(seed)
        var state = PlacementCat.State(seed)
        val asked = mutableListOf<PlacementEngine.PlacementItem>()
        while (true) {
            val item = PlacementCat.nextItem(bank, state, config) ?: break
            asked += item
            val p = PlacementCat.params(item)
            val correct = rng.nextDouble() < p.c + (1 - p.c) / (1 + exp(-p.a * (theta - p.b)))
            val chosen = if (correct) item.correctIndex else item.options.indices.first { it != item.correctIndex }
            state = state.with(PlacementCat.Response(item.id, chosen))
        }
        return asked
    }

    // ---------------------------------------------------------------- schedule

    @Test fun `no history means no baseline and no card`() {
        assertEquals(CheckIn.Status.NoBaseline, CheckIn.status(emptyList(), 1_000L * day))
    }

    @Test fun `due exactly at 28 days and not at 27`() {
        val t0 = 1_000L * day
        assertEquals(CheckIn.Status.NotYet(27, 1), CheckIn.status(listOf(m(t0)), t0 + 27 * day + 5))
        assertEquals(CheckIn.Status.Due(28), CheckIn.status(listOf(m(t0)), t0 + 28 * day))
        assertEquals(CheckIn.Status.Due(40), CheckIn.status(listOf(m(t0)), t0 + 40 * day))
    }

    @Test fun `latest measurement counts and a clock set back is not due`() {
        val t0 = 1_000L * day
        val hist = listOf(m(t0), m(t0 + 30 * day))
        assertEquals(CheckIn.Status.NotYet(3, 25), CheckIn.status(hist, t0 + 33 * day))
        assertEquals(CheckIn.Status.NotYet(0, 28), CheckIn.status(hist, t0))
    }

    // ---------------------------------------------------------------- engine

    @Test fun `check-in is shorter than the placement and still covers every pillar`() {
        val full = run(0.2, 3, PlacementCat.Config()).size
        for (seed in 1L..6L) {
            val asked = run(0.2, seed, CheckIn.config(emptySet()))
            assertTrue("check-in length ${asked.size}", asked.size in 12..16)
            assertTrue(asked.size < full || full <= 16)
            assertEquals(8, asked.map { it.pillar }.toSet().size)
            assertEquals(asked.size, asked.map { it.id }.toSet().size)
        }
    }

    @Test fun `already seen items are de-prioritised but never required to be unseen`() {
        val first = run(0.2, 11, PlacementCat.Config()).map { it.id }.toSet()
        val asked = run(0.2, 12, CheckIn.config(first))
        val eligible = PlacementCat.assessedBank(bank)
        val alreadyAsked = mutableSetOf<String>()
        val repeatedIds = mutableSetOf<String>()
        for (item in asked) {
            if (item.id in first) {
                repeatedIds += item.id
                assertTrue("${item.id} repeated despite an unused unseen ${item.pillar} item",
                    eligible.none { it.pillar == item.pillar && it.id !in first && it.id !in alreadyAsked })
            }
            assertTrue(alreadyAsked.add(item.id))
        }
        assertEquals(setOf("plc-adjn-1", "plc-adjn-2"), repeatedIds)
    }

    @Test fun `unseen morphology is preferred independent of the historical walk seed`() {
        val only = PlacementCat.assessedBank(bank).filter {
            it.pillar == com.example.domain.model.C1Pillar.ADJEKTIV_NOMEN
        }
        val fresh = PlacementCat.State(125L)
        val cfg = CheckIn.config(setOf("plc-adjn-2"))
        assertEquals("plc-adjn-1", PlacementCat.nextItem(only, fresh, cfg)?.id)
        val beforeRepeat = fresh.with(PlacementCat.Response("plc-adjn-1", only.single { it.id == "plc-adjn-1" }.correctIndex))
        assertEquals("plc-adjn-2", PlacementCat.nextItem(only, beforeRepeat, cfg)?.id)
    }

    @Test fun `a pillar with only seen items left still gets asked`() {
        val pillar = bank.first().pillar
        val seen = bank.filter { it.pillar == pillar }.map { it.id }.toSet()
        val asked = run(0.0, 4, CheckIn.config(seen))
        assertTrue(asked.any { it.pillar == pillar })
        assertEquals(asked.size, asked.map { it.id }.toSet().size)
    }

    @Test fun `avoid set does not change the estimate of the same answers`() {
        val items = PlacementCat.assessedBank(bank).take(6)
        var s = PlacementCat.State(9)
        items.forEach { s = s.with(PlacementCat.Response(it.id, it.correctIndex)) }
        val a = PlacementCat.estimate(bank, s, PlacementCat.Config())
        val b = PlacementCat.estimate(bank, s, PlacementCat.Config(avoidItemIds = items.map { it.id }.toSet()))
        assertEquals(a.theta, b.theta, 1e-12)
    }

    @Test fun `check-in result is calibrated with one answer per pillar`() {
        val cfg = CheckIn.config(emptySet())
        var s = PlacementCat.State(21)
        while (true) {
            val it = PlacementCat.nextItem(bank, s, cfg) ?: break
            s = s.with(PlacementCat.Response(it.id, it.correctIndex))
        }
        val r = PlacementCat.result(bank, s, cfg)
        assertTrue(r.calibrated)
        assertNotNull(r.cat)
    }

    // ---------------------------------------------------------------- confidence band

    @Test fun `confidence range widens with the standard error`() {
        val (lo1, hi1) = CheckIn.bandRange(0.5, 0.05)
        assertEquals(PlacementCat.Band.C1_1, lo1); assertEquals(lo1, hi1)
        val (lo2, hi2) = CheckIn.bandRange(0.5, 0.6)
        assertTrue(lo2.ordinal < hi2.ordinal)
        assertTrue(CheckIn.rangeSentence(0.5, 0.05)!!.contains("innerhalb von C1.1"))
        assertTrue(CheckIn.rangeSentence(0.5, 0.6)!!.contains("zwischen"))
        assertNull(CheckIn.rangeSentence(Double.NaN, 0.3))
        assertNull(CheckIn.rangeSentence(0.1, Double.POSITIVE_INFINITY))
    }

    // ---------------------------------------------------------------- response log

    @Test fun `log appends lines, reloads them and reports seen items`() {
        val dir = tmp()
        val log = PlacementResponseLog(dir)
        assertTrue(log.load().isEmpty())
        val s0 = PlacementCat.State(5)
        val i1 = PlacementCat.nextItem(bank, s0)!!
        val s1 = s0.with(PlacementCat.Response(i1.id, i1.correctIndex))
        val i2 = PlacementCat.nextItem(bank, s1)!!
        val s2 = s1.with(PlacementCat.Response(i2.id, (i2.correctIndex + 1) % i2.options.size))
        val e1 = PlacementResponseLog.entryFor(bank, s0, s1, PlacementResponseLog.Kind.PLACEMENT, 1_000L, 4_200L)!!
        val e2 = PlacementResponseLog.entryFor(bank, s1, s2, PlacementResponseLog.Kind.CHECK_IN, 2_000L, -7L)!!
        log.append(e1); log.append(e2)
        val back = PlacementResponseLog(dir).load()
        assertEquals(listOf(e1, e2), back)
        assertTrue(back[0].correct); assertFalse(back[1].correct)
        assertEquals(1, back[0].answeredNo); assertEquals(2, back[1].answeredNo)
        assertEquals(-1L, back[1].responseMs)
        assertEquals(back[0].thetaAfter, back[1].thetaBefore, 1e-9)
        assertTrue(back[0].thetaAfter > back[0].thetaBefore)
        assertEquals(setOf(i1.id, i2.id), log.seenItemIds())
    }

    @Test fun `log skips damaged lines and is append only`() {
        val dir = tmp()
        val log = PlacementResponseLog(dir)
        val s0 = PlacementCat.State(8)
        val it = PlacementCat.nextItem(bank, s0)!!
        val e = PlacementResponseLog.entryFor(bank, s0, s0.with(PlacementCat.Response(it.id, 0)), PlacementResponseLog.Kind.PLACEMENT, 1L, 10L)!!
        log.append(e)
        File(dir, PlacementResponseLog.FILE_NAME).appendText("garbage\n1\tx\n")
        log.append(e.copy(timeMs = 2L))
        assertEquals(listOf(1L, 2L), log.load().map { l -> l.timeMs })
    }

    @Test fun `entryFor ignores unknown items and non finite values are not written`() {
        val s0 = PlacementCat.State(1)
        assertNull(PlacementResponseLog.entryFor(bank, s0, s0.with(PlacementCat.Response("nope", 0)), PlacementResponseLog.Kind.PLACEMENT, 1L, 1L))
        assertNull(PlacementResponseLog.entryFor(bank, s0, s0, PlacementResponseLog.Kind.PLACEMENT, 1L, 1L))
        val dir = tmp()
        val it = bank.first()
        val e = PlacementResponseLog.entryFor(bank, s0, s0.with(PlacementCat.Response(it.id, 0)), PlacementResponseLog.Kind.PLACEMENT, 1L, 1L)!!
        PlacementResponseLog(dir).append(e.copy(thetaAfter = Double.NaN))
        assertTrue(PlacementResponseLog(dir).load().isEmpty())
    }
}
