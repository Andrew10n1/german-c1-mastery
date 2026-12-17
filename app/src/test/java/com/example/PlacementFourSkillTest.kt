package com.example

import com.example.data.curriculum.DiktatBankLoader
import com.example.data.curriculum.PlacementBankLoader
import com.example.data.curriculum.PlacementSkillBanks
import com.example.domain.engine.CheckIn
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementDictation
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.PlacementEngine.PlacementSkill
import com.example.domain.model.C1Pillar
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random
import kotlin.math.abs
import kotlin.math.exp

/**
 * Placement with the shipped grammar and reading banks, the practice-only dictation hold, and the Check-in blend.
 */
class PlacementFourSkillTest {

    private fun asset(name: String): JSONObject {
        val f = listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }
        return JSONObject(f.readText())
    }

    private val grammar by lazy { PlacementBankLoader.parse(asset("c1_placement_bank.json").getJSONArray("placementItems")) }
    private val lesen by lazy { PlacementSkillBanks.parseLesen(asset("c1_placement_lesen_proto.json")) }
    private val hoeren by lazy { PlacementSkillBanks.parseHoeren(asset("c1_placement_hoeren_proto.json")) }
    private val bank by lazy { grammar + lesen + hoeren }

    private fun simulate(trueTheta: Double, seed: Long, config: PlacementCat.Config = PlacementCat.Config()): Pair<PlacementCat.State, List<PlacementEngine.PlacementItem>> {
        val rng = Random(seed * 7919L + 13)
        var state = PlacementCat.State(seed)
        val asked = mutableListOf<PlacementEngine.PlacementItem>()
        while (true) {
            val item = PlacementCat.nextItem(bank, state, config) ?: break
            asked += item
            val p = PlacementCat.params(item)
            val prob = p.c + (1 - p.c) / (1 + exp(-p.a * (trueTheta - p.b)))
            val chosen = if (rng.nextDouble() < prob) item.correctIndex
            else item.options.indices.filter { it != item.correctIndex }[rng.nextInt(item.options.size - 1)]
            state = state.with(PlacementCat.Response(item.id, chosen))
            assertTrue("runaway", asked.size <= 60)
        }
        return state to asked
    }

    // ------------------------------------------------------------ banks

    @Test fun `lesen items load from the real bank with source and shared testlets`() {
        assertTrue("lesen items: ${lesen.size}", lesen.size >= 18)
        assertEquals(lesen.size, lesen.map { it.id }.toSet().size)
        lesen.forEach {
            assertEquals(PlacementSkill.LESEN, it.skill)
            assertFalse(it.modelDrafted)
            assertTrue(it.passageDe.orEmpty().length > 100)
            assertTrue(it.options.size >= 3 && it.correctIndex in it.options.indices)
            assertTrue(it.sourceLabel.orEmpty().isNotBlank())
            assertTrue(it.testletId.orEmpty().isNotBlank())
            assertTrue(it.betaOverride!! in -0.8f..1.4f)
        }
        assertTrue(lesen.map { it.testletId }.toSet().size < lesen.size)
    }

    @Test fun `unreviewed dictations keep their stable ids and recordings only for practice`() {
        assertEquals(10, hoeren.size)
        val practice = DiktatBankLoader.parse(asset("c1_hoeren_diktat_tatoeba_proto.json"))
        assertTrue(practice.isNotEmpty())
        hoeren.forEach {
            assertEquals(PlacementSkill.HOEREN, it.skill)
            assertTrue(it.isDictation)
            assertTrue(it.excludeFromAssessment)
            val audio = requireNotNull(it.audioAsset)
            assertTrue(practice.any { p -> audio.substringAfterLast('/') == p.audioFile &&
                it.referenceTextDe == p.referenceTextDe })
            assertFalse(it.modelDrafted)
            assertEquals(PlacementDictation.RIGHT, it.correctIndex)
            val f = listOf("src/main/assets/${it.audioAsset}", "app/src/main/assets/${it.audioAsset}").map(::File)
            assertTrue("${it.id}: missing ${it.audioAsset}", f.any { x -> x.exists() })
            assertEquals(0.03f, it.guessingOverride!!, 1e-6f)
        }
    }

    @Test fun `a malformed skill bank drops only the bad entries`() {
        val warnings = mutableListOf<String>()
        val bad = JSONObject("""{"items":[{"id":"x:1","skill":"HOEREN","format":"DIKTAT","audioFile":"a.mp3","referenceTextDe":"Ich frage mich wer das war."},
            {"id":"ok_1","skill":"HOEREN","format":"DIKTAT","audioFile":"b.mp3","referenceTextDe":"Ich frage mich wer das war."},
            {"id":"short","skill":"HOEREN","format":"DIKTAT","audioFile":"c.mp3","referenceTextDe":"Hallo Welt"}]}""")
        val items = PlacementSkillBanks.parseHoeren(bad) { warnings += it }
        assertEquals(listOf("ok_1"), items.map { it.id })
        assertEquals(2, warnings.size)
        assertTrue(PlacementSkillBanks.parseLesen(JSONObject("{}")).isEmpty())
    }

    // ------------------------------------------------------------ CAT

    @Test fun `every run measures grammar and lesen with no repeat or unreviewed dictation`() {
        for (theta in listOf(-1.6, -0.5, 0.6, 1.6)) for (seed in 1L..6L) {
            val (state, asked) = simulate(theta, seed)
            val n = asked.size
            assertTrue("n=$n", n in 16..28)
            assertEquals(n, asked.map { it.id }.toSet().size)
            assertTrue("lesen<3 theta=$theta seed=$seed", asked.count { it.skill == PlacementSkill.LESEN } >= 3)
            assertTrue(asked.none { it.skill == PlacementSkill.HOEREN })
            val testlets = asked.filter { it.skill == PlacementSkill.LESEN }.map { it.testletId }
            assertEquals("two gaps of one text", testlets.size, testlets.toSet().size)
            val counts = C1Pillar.entries.map { p -> asked.count { it.skill == PlacementSkill.GRAMMATIK && it.pillar == p } }
            assertTrue("pillars $counts", counts.all { it >= 2 })
            val nonExhausted = C1Pillar.entries.mapIndexedNotNull { index, pillar ->
                counts[index].takeIf { it < grammar.count { item -> item.pillar == pillar && !item.excludeFromAssessment } }
            }
            assertTrue("non-exhausted pillars $nonExhausted", nonExhausted.max() - nonExhausted.min() <= 1)
            val est = PlacementCat.estimate(bank, state)
            assertTrue(est.skills.first { it.skill == PlacementSkill.LESEN }.answered >= 3)
        }
    }

    @Test fun `skill estimates follow true ability on the shared scale`() {
        fun lesenTheta(t: Double) = (1L..8L).map { s ->
            val (st, _) = simulate(t, s); PlacementCat.estimate(bank, st).skills.first { it.skill == PlacementSkill.LESEN }.theta
        }.average()
        assertTrue(lesenTheta(1.5) > lesenTheta(-1.5) + 0.5)
    }

    @Test fun `overall estimate still recovers the true ability with held dictations in the bank`() {
        for (theta in listOf(-1.2, 0.0, 1.0)) {
            val errs = (1L..10L).map { s -> val (st, _) = simulate(theta, s); PlacementCat.estimate(bank, st).theta - theta }
            assertTrue("bias at $theta: ${errs.average()}", abs(errs.average()) < 0.45)
        }
    }

    @Test fun `a resumed placement state asks the same next question and selection is deterministic`() {
        val (state, asked) = simulate(0.2, 9)
        for (cut in listOf(0, 2, 5, asked.size - 1)) {
            val resumed = PlacementCat.State.decode(state.truncated(cut).encode())!!
            assertEquals(asked[cut].id, PlacementCat.nextItem(bank, resumed)!!.id)
        }
        assertEquals(asked.map { it.id }, simulate(0.2, 9).second.map { it.id })
    }

    @Test fun `check-in config fits reading and grammar inside 16 questions`() {
        val cfg = CheckIn.config(emptySet())
        for (seed in 1L..8L) {
            val (_, asked) = simulate(0.0, seed, cfg)
            assertTrue("n=${asked.size}", asked.size in 12..16)
            assertTrue(asked.count { it.skill == PlacementSkill.LESEN } >= 2)
            assertTrue(asked.none { it.skill == PlacementSkill.HOEREN })
            assertTrue(C1Pillar.entries.all { p -> asked.any { it.skill == PlacementSkill.GRAMMATIK && it.pillar == p } })
        }
    }

    @Test fun `a grammar only bank behaves as before and reports no extra skills`() {
        val st = PlacementCat.State(5)
        val item = PlacementCat.nextItem(grammar, st)!!
        assertEquals(PlacementSkill.GRAMMATIK, item.skill)
        val est = PlacementCat.estimate(grammar, st.with(PlacementCat.Response(item.id, item.correctIndex)))
        assertEquals(0, est.skills.first { it.skill == PlacementSkill.LESEN }.answered)
        val assessed = PlacementCat.assessedBank(grammar).take(28)
        assertEquals(28, assessed.size)
        val retired = grammar.filter { it.excludeFromAssessment }.map { PlacementCat.Response(it.id, it.correctIndex) }
        val actual = assessed.map { PlacementCat.Response(it.id, it.correctIndex) }
        val rawMixed = PlacementCat.State(1, (1..28).map { PlacementCat.Response(grammar[it].id, 0) })
        assertEquals(14, PlacementCat.estimate(grammar, rawMixed).answered)
        assertEquals(null, PlacementCat.stopReason(grammar, rawMixed))
        val countOnly = PlacementCat.Config(seTarget = 0.0)
        assertEquals(null, PlacementCat.stopReason(grammar, PlacementCat.State(1, retired + actual.dropLast(1)), countOnly))
        assertEquals(PlacementCat.StopReason.BUDGET,
            PlacementCat.stopReason(grammar, PlacementCat.State(1, retired + actual), countOnly))
        assertEquals(PlacementCat.StopReason.BANK_EXHAUSTED,
            PlacementCat.stopReason(assessed.take(2), PlacementCat.State(1, actual.take(2)), countOnly))
    }

    @Test fun `result carries per skill estimates and counts real items`() {
        val (state, _) = simulate(0.3, 4)
        val r = PlacementCat.result(bank, state)
        val skills = r.cat!!.skills
        // Five skills are reported since the scored placement (15 Dec 2026); this bank measures two of them.
        assertEquals(PlacementSkill.entries.size, skills.size)
        assertTrue(skills.filter { it.skill in setOf(PlacementSkill.GRAMMATIK, PlacementSkill.LESEN) }.all { it.answered > 0 })
        assertTrue(skills.filter { it.skill in setOf(PlacementSkill.HOEREN, PlacementSkill.SCHREIBEN, PlacementSkill.SPRECHEN) }.all { it.answered == 0 })
        assertTrue(r.cat!!.realItems > 0)
    }

    // ------------------------------------------------------------ dictation

    @Test fun `dictation accepts the sentence regardless of case punctuation and eszett`() {
        val ref = "Ich frage mich, wer dieses Gerücht in Umlauf gebracht hat."
        assertEquals(1.0, PlacementDictation.wordShare(ref, "ich frage mich wer dieses gerücht in umlauf gebracht hat"), 1e-9)
        assertEquals(PlacementDictation.RIGHT, PlacementDictation.chosenIndex(ref, "Ich frage mich, wer dieses Geruecht in Umlauf gebracht hat"))
        assertEquals(1.0, PlacementDictation.wordShare("Er isst Maß", "er isst mass"), 1e-9)
    }

    @Test fun `dictation permits German keyboard digraphs but not arbitrary near words`() {
        assertEquals(1.0, PlacementDictation.wordShare("Das Gerücht verbreitet sich", "Das Geruecht verbreitet sich"), 1e-9)
        assertEquals(0.75, PlacementDictation.wordShare("Das Gerücht verbreitet sich", "Das Gerucht verbreitet sich"), 1e-9)
        assertEquals(PlacementDictation.WRONG, PlacementDictation.chosenIndex("Den Hund begleiten", "Dem Hund begleiten"))
        assertEquals(PlacementDictation.WRONG, PlacementDictation.chosenIndex("Er wollte heute kommen", "Er sollte heute kommen"))
    }

    @Test fun `a complete transcription with inserted negation is not a pass or a hundred percent`() {
        val ref = hoeren.first { it.id == "dikt_tat_06" }.referenceTextDe!!
        val addedNegation = ref.replace("hat.", "nicht hat.")
        assertEquals(10.0 / 11.0, PlacementDictation.wordShare(ref, addedNegation), 1e-9)
        assertEquals(PlacementDictation.WRONG, PlacementDictation.chosenIndex(ref, addedNegation))
        assertEquals(PlacementDictation.WRONG, PlacementDictation.chosenIndex(ref, ref.replace("dieses ", "")))
    }

    @Test fun `old dictations contribute zero evidence without losing the previous receipt identity`() {
        val item = hoeren.first()
        val answer = PlacementCat.Response(item.id, item.correctIndex)
        val old = PlacementCat.State(42L, listOf(answer))
        assertEquals(old, PlacementCat.preDictationHoldReceiptState(bank, old))
        val clean = PlacementCat.assessedState(bank, old)
        assertTrue(clean.responses.isEmpty())
        assertFalse(PlacementCat.result(PlacementCat.assessedBank(bank), clean).hasMeasuredEvidence)
        assertEquals(0, PlacementCat.estimate(bank, old).answered)
    }

    @Test fun `dictation rejects empty partial and scrambled answers`() {
        val ref = "Ich frage mich, wer dieses Gerücht in Umlauf gebracht hat."
        assertEquals(0.0, PlacementDictation.wordShare(ref, ""), 1e-9)
        assertEquals(PlacementDictation.WRONG, PlacementDictation.chosenIndex(ref, "   "))
        assertEquals(PlacementDictation.WRONG, PlacementDictation.chosenIndex(ref, "Ich frage mich"))
        assertEquals(PlacementDictation.WRONG, PlacementDictation.chosenIndex(ref, "hat gebracht Umlauf in Gerücht dieses wer mich frage Ich"))
    }

    // ------------------------------------------------------------ check-in blend

    private fun placed(p: C1Pillar, mastery: Float, sigma: Float, answered: Int) = PlacementEngine.PlacedPillar(
        p, mastery, sigma, 2, answered = answered
    )
    private fun result(vararg ps: PlacementEngine.PlacedPillar) = PlacementEngine.PlacementResult(ps.toList(), 50f, true)

    @Test fun `blend nudges toward the measurement, damped and capped`() {
        val cur = C1Pillar.entries.associateWith { 40f to 10f }
        val out = CheckIn.blend(cur, result(placed(C1Pillar.RHETORIK, 80f, 6f, 2)))
        val b = out.single()
        assertTrue(b.after > 40f && b.after < 80f)
        assertTrue("step capped: ${b.after}", b.after - 40f <= CheckIn.BLEND_MAX_STEP + 1e-4f)
        assertTrue(b.weight <= 0.35f)
        assertTrue(b.sigmaAfter < 10f)
    }

    @Test fun `blend moves down too, leaves unanswered pillars alone and never leaves the 25 to 95 range`() {
        val cur = C1Pillar.entries.associateWith { 28f to 10f }
        val out = CheckIn.blend(cur, result(placed(C1Pillar.KONJUNKTIV, 15f, 8f, 1), placed(C1Pillar.SATZGEFUEGE, 90f, 8f, 0)))
        assertEquals(listOf(C1Pillar.KONJUNKTIV), out.map { it.pillar })
        assertTrue(out.single().after < 28f && out.single().after >= 25f)
    }

    @Test fun `a noisy measurement moves the level less than a precise one`() {
        val cur = C1Pillar.entries.associateWith { 50f to 10f }
        val noisy = CheckIn.blend(cur, result(placed(C1Pillar.RHETORIK, 56f, 20f, 1))).single()
        val precise = CheckIn.blend(cur, result(placed(C1Pillar.RHETORIK, 56f, 5f, 3))).single()
        assertTrue(abs(noisy.after - 50f) < abs(precise.after - 50f))
    }

    @Test fun `blend sentence is honest about small moves`() {
        val cur = C1Pillar.entries.associateWith { 50f to 10f }
        assertTrue(CheckIn.blendSentence(CheckIn.blend(cur, result(placed(C1Pillar.RHETORIK, 50f, 6f, 2)))).contains("keine nennenswerte Änderung"))
        val moved = CheckIn.blendSentence(CheckIn.blend(cur, result(placed(C1Pillar.RHETORIK, 80f, 6f, 2))))
        assertTrue(moved.contains("leicht") && moved.contains("gedämpft"))
    }
}
