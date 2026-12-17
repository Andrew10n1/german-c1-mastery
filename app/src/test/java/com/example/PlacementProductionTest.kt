package com.example

import com.example.data.curriculum.PlacementSkillBanks
import com.example.domain.engine.CheckIn
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.PlacementEngine.PlacementSkill
import com.example.domain.engine.PlacementProduction
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random
import kotlin.math.exp

/**
 * Scored Schreiben/Sprechen placement (15 Dec 2026): the production banks load with provenance, the
 * deterministic production scorer passes and fails honestly, and the CAT measures all five skills
 * with no repeats and no fake scores (a skill without items or answers is simply not measured).
 */
class PlacementProductionTest {

    private fun asset(name: String): JSONObject {
        val f = listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }
        return JSONObject(f.readText())
    }

    private val grammar by lazy {
        com.example.data.curriculum.PlacementBankLoader.parse(asset("c1_placement_bank.json").getJSONArray("placementItems"))
    }
    private val lesen by lazy { PlacementSkillBanks.parseLesen(asset("c1_placement_lesen_proto.json")) }
    private val hoeren by lazy { PlacementSkillBanks.parseHoeren(asset("c1_placement_hoeren_proto.json")) }
    private val schreiben by lazy { PlacementSkillBanks.parseSchreiben(asset("c1_placement_schreiben_proto.json")) }
    private val sprechen by lazy { PlacementSkillBanks.parseSprechen(asset("c1_placement_sprechen_proto.json")) }
    private val bank by lazy { grammar + lesen + hoeren + schreiben + sprechen }

    // ------------------------------------------------------------ banks

    @Test fun `schreiben items load with acceptable answers required forms and original wording`() {
        assertTrue("schreiben items: ${schreiben.size}", schreiben.size >= 6)
        assertEquals(schreiben.size, schreiben.map { it.id }.toSet().size)
        schreiben.forEach {
            assertEquals(PlacementSkill.SCHREIBEN, it.skill)
            assertTrue(it.isProduction)
            // 15 Dec 2026 integrator rule: no bundled third-party text. Sentences, tasks and answers are
            // original (written and checked for this bank), so there is no source label and nothing is
            // presented as a real source: everything carries the honest "modellgeschätzt" label.
            assertTrue(it.modelDrafted)
            assertTrue(it.id, it.sourceLabel == null && it.sourceUrl == null)
            assertTrue(it.id, it.acceptableAnswersDe.isNotEmpty())
            assertEquals(0.03f, it.guessingOverride!!, 1e-6f)
            it.requiredWordsDe.forEach { req ->
                assertTrue("$req in no answer of ${it.id}",
                    it.acceptableAnswersDe.any { a -> PlacementProduction.requiredPresent(listOf(req), a) })
            }
        }
    }

    @Test fun `sprechen items load as read aloud or guided answer`() {
        assertTrue("sprechen items: ${sprechen.size}", sprechen.size >= 6)
        assertEquals(sprechen.size, sprechen.map { it.id }.toSet().size)
        val vorlesen = sprechen.filter { it.referenceTextDe != null }
        assertTrue(vorlesen.size >= 4)
        vorlesen.forEach {
            assertEquals(listOf(it.referenceTextDe), it.acceptableAnswersDe)
            assertEquals(it.referenceTextDe, it.passageDe)
        }
        sprechen.forEach {
            assertEquals(PlacementSkill.SPRECHEN, it.skill)
            assertTrue(it.isProduction)
            // Original sentences only (integrator rule, 15 Dec 2026): no bundled source text, no source link.
            assertTrue(it.modelDrafted)
            assertTrue(it.id, it.sourceLabel == null && it.sourceUrl == null)
        }
    }

    @Test fun `a malformed production bank drops only the bad entries`() {
        val warnings = mutableListOf<String>()
        val bad = JSONObject("""{"items":[
            {"id":"bad_required","skill":"SCHREIBEN","format":"UMFORMUNG","promptDe":"p","acceptableAnswersDe":["Wir sind hoch verschuldet."],"requiredWordsDe":["Unmoeglich"]},
            {"id":"ok_1","skill":"SCHREIBEN","format":"UMFORMUNG","promptDe":"p","acceptableAnswersDe":["Wir sind hoch verschuldet."],"requiredWordsDe":["verschuldet"]},
            {"id":"bad_format","skill":"SCHREIBEN","format":"VORLESEN","referenceTextDe":"Ich frage mich wer das war."},
            {"id":"ok_2","skill":"SPRECHEN","format":"VORLESEN","referenceTextDe":"Ich frage mich wer das war."}
            ]}""")
        val schr = PlacementSkillBanks.parseSchreiben(bad) { warnings += it }
        assertEquals(listOf("ok_1"), schr.map { it.id })
        val spr = PlacementSkillBanks.parseSprechen(JSONObject("""{"items":[
            {"id":"ok_2","skill":"SPRECHEN","format":"VORLESEN","referenceTextDe":"Ich frage mich wer das war."}
            ]}""")) { warnings += it }
        assertEquals(listOf("ok_2"), spr.map { it.id })
        assertTrue(warnings.size >= 2)
    }

    // ------------------------------------------------------------ scorer

    private val answers = listOf(
        "Wir müssen alles zur Verhinderung einer vierten Welle versuchen.",
        "Wir müssen alles versuchen, zur Verhinderung einer vierten Welle."
    )
    private val required = listOf("Verhinderung")

    @Test fun `production accepts exact and variant answers regardless of case punctuation and eszett`() {
        assertEquals(PlacementProduction.RIGHT, PlacementProduction.chosenIndex(answers, required, answers[0]))
        assertEquals(PlacementProduction.RIGHT, PlacementProduction.chosenIndex(answers, required, answers[1]))
        assertEquals(PlacementProduction.RIGHT,
            PlacementProduction.chosenIndex(answers, required, "wir müssen alles zur verhinderung einer vierten welle versuchen"))
        assertEquals(PlacementProduction.RIGHT,
            PlacementProduction.chosenIndex(listOf("Die Tatsache lässt sich nicht bestreiten."), listOf("lässt"),
                "die tatsache lasst sich nicht bestreiten"))
    }

    @Test fun `production forgives one letter in long words`() {
        assertEquals(PlacementProduction.RIGHT,
            PlacementProduction.chosenIndex(answers, required, "Wir müssen alles zur Verhinderung einer vierten Wele versuchen."))
    }

    @Test fun `production rejects empty partial scrambled and keyword stuffed answers`() {
        assertEquals(PlacementProduction.WRONG, PlacementProduction.chosenIndex(answers, required, ""))
        assertEquals(PlacementProduction.WRONG, PlacementProduction.chosenIndex(answers, required, "Verhinderung"))
        assertEquals(PlacementProduction.WRONG, PlacementProduction.chosenIndex(answers, required, "Wir müssen alles versuchen."))
        assertEquals(PlacementProduction.WRONG,
            PlacementProduction.chosenIndex(answers, required, "versuchen Welle vierten einer Verhinderung zur alles müssen Wir"))
        // Keyword stuffing: every target word present, in order, but buried in a much longer text.
        assertEquals(PlacementProduction.WRONG,
            PlacementProduction.chosenIndex(answers, required,
                "Wir müssen alles und noch sehr viel mehr Wörter ohne Sinn und Verstand zur Verhinderung einer vierten Welle versuchen " +
                    "und dann reden wir noch lange weiter über ganz andere Dinge des Lebens"))
    }

    @Test fun `production rejects a fluent answer that dodges the required target form`() {
        // Grammatically fine paraphrase, but without the nominalisation the task asked for.
        assertEquals(PlacementProduction.WRONG,
            PlacementProduction.chosenIndex(answers, required,
                "Wir müssen alles versuchen, damit es keine vierte Welle gibt."))
        val v = PlacementProduction.verdict(answers, required, "Wir müssen alles versuchen, damit es keine vierte Welle gibt.")
        assertFalse(v.requiredPresent)
        assertFalse(v.passed)
    }

    @Test fun `production verdict reports the evidence`() {
        val v = PlacementProduction.verdict(answers, required, answers[0])
        assertEquals(1.0, v.share, 1e-9)
        assertEquals(1.0, v.precision, 1e-9)
        assertTrue(v.requiredPresent)
        assertTrue(v.passed)
    }

    @Test fun `read aloud scoring uses the reference as the single answer`() {
        val ref = "Ich frage mich, wer dieses Gerücht in Umlauf gebracht hat."
        assertEquals(PlacementProduction.RIGHT, PlacementProduction.chosenIndexReadAloud(ref, ref))
        // ASR misheard one long word and lowercases everything: still a pass.
        assertEquals(PlacementProduction.RIGHT, PlacementProduction.chosenIndexReadAloud(ref, "ich frage mich wer dieses gerucht in umlauf gebracht hat"))
        assertEquals(PlacementProduction.WRONG, PlacementProduction.chosenIndexReadAloud(ref, "ich frage mich"))
        assertEquals(PlacementProduction.WRONG, PlacementProduction.chosenIndexReadAloud(ref, ""))
    }

    @Test fun `shipped transcript tasks reject meaning reversals and unusable recognition without writing a wrong answer`() {
        val read = sprechen.single { it.id == "spr_vor_01" }
        val guided = sprechen.single { it.id == "spr_ant_01" }
        val reference = requireNotNull(read.referenceTextDe)
        val answer = guided.acceptableAnswersDe.first()
        val negatedRead = reference.replace("Forschenden angezweifelt", "Forschenden nicht angezweifelt")
        val negatedAnswer = answer.replace("Fenster zu öffnen", "Fenster nicht zu öffnen")
        assertTrue(reference != negatedRead)
        assertTrue(answer != negatedAnswer)
        assertEquals(PlacementProduction.RIGHT, PlacementProduction.confirmedTranscript(read, reference, null))
        assertEquals(PlacementProduction.RIGHT, PlacementProduction.confirmedTranscript(guided, answer, null))
        assertEquals(null, PlacementProduction.confirmedTranscript(read, negatedRead, null))
        assertEquals(null, PlacementProduction.confirmedTranscript(guided, negatedAnswer, null))
        assertEquals(null, PlacementProduction.confirmedTranscript(read, null, "Unavailable"))
        assertEquals(null, PlacementProduction.confirmedTranscript(read, reference, "Recognition interrupted"))
        assertEquals(null, PlacementProduction.confirmedTranscript(guided, "ich", null))
        assertEquals(PlacementProduction.WRONG, PlacementProduction.chosenIndex(guided.acceptableAnswersDe, guided.requiredWordsDe, negatedAnswer))
    }

    @Test fun `recognized demonstrations and legacy speech responses never enter the assessed bank or precision`() {
        val item = sprechen.single { it.id == "spr_vor_01" }
        val confirmed = requireNotNull(PlacementProduction.confirmedTranscript(item, item.referenceTextDe, null))
        val precise = grammar.first { !it.excludeFromAssessment }
        val scored = PlacementCat.State(301L, listOf(PlacementCat.Response(precise.id, precise.correctIndex)))
        val legacyWithConfirmation = scored.with(PlacementCat.Response(item.id, confirmed))
        val eligible = PlacementCat.assessedBank(bank)
        assertTrue(eligible.none { it.skill == PlacementSkill.SPRECHEN })
        val stripped = PlacementCat.assessedState(bank, legacyWithConfirmation)
        assertEquals(scored, stripped)
        assertEquals(PlacementCat.estimate(eligible, scored), PlacementCat.estimate(eligible, stripped))
        val cat = requireNotNull(PlacementCat.result(eligible, stripped).cat)
        assertEquals(1, cat.answered)
        assertTrue(cat.skills.none { it.skill == PlacementSkill.SPRECHEN && it.answered > 0 })
        assertEquals(null, PlacementProduction.confirmedTranscript(item, "ich", "Unavailable"))
    }

    @Test fun `retired placement rows are not selectable and old mixed drafts match valid-only evidence`() {
        val eligible = PlacementCat.assessedBank(bank)
        val retired = grammar.filter { it.excludeFromAssessment }
        assertEquals(65, retired.size)
        assertTrue(retired.map { it.id }.containsAll(listOf("wp-265682777-1106", "wp-244919819-1216", "plc-gen-d09")))
        val kept = eligible.filter { it.skill == PlacementSkill.GRAMMATIK }
        assertEquals(126, kept.size)
        val morphology = kept.filter { it.pillar == com.example.domain.model.C1Pillar.ADJEKTIV_NOMEN }
        assertEquals(setOf("plc-adjn-1", "plc-adjn-2"), morphology.map { it.id }.toSet())
        assertEquals(setOf(2, 3), morphology.map { it.difficultyTier }.toSet())
        listOf(lesen, schreiben).forEach { assertTrue(eligible.containsAll(it)) }
        assertTrue(eligible.none { it.skill == PlacementSkill.HOEREN })

        val keptItem = morphology.first()
        val entry = PlacementCat.Response(keptItem.id, keptItem.correctIndex)
        val clean = PlacementCat.State(301L, listOf(entry))
        val decoys = retired.map { PlacementCat.Response(it.id, it.correctIndex) }
        val legacy = requireNotNull(PlacementCat.State.decode(clean.copy(responses = decoys + entry).encode()))
        val cleaned = PlacementCat.assessedState(bank, legacy)
        assertEquals(clean, cleaned)
        val unrecognized = PlacementCat.Response("stale-unknown-fixture", 0)
        assertEquals(clean.with(unrecognized), PlacementCat.assessedState(bank, legacy.with(unrecognized)))
        val archivedOnly = PlacementCat.State(clean.seed, decoys)
        val fresh = PlacementCat.State(clean.seed)
        assertEquals(fresh, PlacementCat.assessedState(bank, archivedOnly))
        assertEquals(0, PlacementCat.estimate(retired, archivedOnly).answered)
        assertEquals(null, PlacementCat.nextItem(retired, archivedOnly))
        for (cfg in listOf(PlacementCat.Config(), CheckIn.config(emptySet()))) {
            assertEquals(PlacementCat.estimate(eligible, clean, cfg), PlacementCat.estimate(eligible, cleaned, cfg))
            assertEquals(PlacementCat.estimate(eligible, clean, cfg), PlacementCat.estimate(PlacementCat.assessedBank(bank) + retired, legacy, cfg))
            assertEquals(PlacementCat.nextItem(eligible, clean, cfg), PlacementCat.nextItem(eligible, cleaned, cfg))
            assertEquals(PlacementCat.nextItem(eligible, fresh, cfg), PlacementCat.nextItem(eligible, PlacementCat.assessedState(bank, archivedOnly), cfg))
            val kind = com.example.domain.engine.PlacementResponseLog.Kind.CHECK_IN
            val cleanLog = com.example.domain.engine.PlacementResponseLog.entryFor(eligible, fresh, clean, kind, 1L, 1L, cfg)
            val restoredLog = com.example.domain.engine.PlacementResponseLog.entryFor(eligible, PlacementCat.assessedState(bank, archivedOnly), cleaned, kind, 1L, 1L, cfg)
            assertEquals(cleanLog, restoredLog)
        }
    }

    @Test fun `scarce vetted morphology choices are still reachable under placement and check-in budgets`() {
        val eligible = PlacementCat.assessedBank(bank)
        val expected = setOf("plc-adjn-1", "plc-adjn-2")
        val selectedAcrossChecks = mutableSetOf<String>()
        listOf(PlacementCat.Config(), CheckIn.config(emptySet()), CheckIn.config(setOf("plc-adjn-2"))).forEach { cfg ->
            val selectedAcrossSeeds = mutableSetOf<String>()
            (1L..6L).forEach { seed ->
                var state = PlacementCat.State(seed)
                while (true) {
                    val item = PlacementCat.nextItem(eligible, state, cfg) ?: break
                    assertTrue(!item.excludeFromAssessment)
                    state = state.with(PlacementCat.Response(item.id, item.correctIndex))
                }
                assertTrue(state.responses.size <= cfg.maxItems)
                val used = state.responses.map { it.itemId }.filter { it in expected }.toSet()
                assertTrue("seed=$seed min=${cfg.minPerPillar} used=$used", used.size >= cfg.minPerPillar)
                selectedAcrossSeeds.addAll(used)
            }
            if (cfg.minPerPillar == 2) assertEquals(expected, selectedAcrossSeeds)
            else selectedAcrossChecks.addAll(selectedAcrossSeeds)
        }
        assertEquals(expected, selectedAcrossChecks)
    }

    // ------------------------------------------------------------ CAT with all five skills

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

    @Test fun `engine simulation fits the other skills without unreviewed hearing items`() {
        for (theta in listOf(-1.2, 0.0, 1.2)) for (seed in 1L..4L) {
            val (state, asked) = simulate(theta, seed)
            val n = asked.size
            assertTrue("n=$n", n in 16..28)
            assertEquals(n, asked.map { it.id }.toSet().size)
            PlacementSkill.entries.filter { it != PlacementSkill.GRAMMATIK && it != PlacementSkill.HOEREN }.forEach { skill ->
                assertTrue("$skill missing theta=$theta seed=$seed", asked.count { it.skill == skill } >= 2)
            }
            val est = PlacementCat.estimate(bank, state)
            assertEquals(PlacementSkill.entries.size, est.skills.size)
            assertTrue(est.skills.all { if (it.skill == PlacementSkill.HOEREN) it.answered == 0 else it.answered > 0 })
        }
    }

    @Test fun `production skill estimates follow true ability`() {
        fun skillTheta(t: Double, skill: PlacementSkill) = (1L..6L).map { s ->
            val (st, _) = simulate(t, s); PlacementCat.estimate(bank, st).skills.first { it.skill == skill }.theta
        }.average()
        assertTrue(skillTheta(1.5, PlacementSkill.SCHREIBEN) > skillTheta(-1.5, PlacementSkill.SCHREIBEN) + 0.5)
        assertTrue(skillTheta(1.5, PlacementSkill.SPRECHEN) > skillTheta(-1.5, PlacementSkill.SPRECHEN) + 0.5)
    }

    @Test fun `a resumed multi-skill state asks the same next question`() {
        val (state, asked) = simulate(0.2, 9)
        for (cut in listOf(0, 3, 7, asked.size - 1)) {
            val resumed = PlacementCat.State.decode(state.truncated(cut).encode())!!
            assertEquals(asked[cut].id, PlacementCat.nextItem(bank, resumed)!!.id)
        }
    }

    @Test fun `check in fits production skills inside its budget when the bank has them`() {
        val cfg = CheckIn.config(emptySet())
        for (seed in 1L..6L) {
            val (_, asked) = simulate(0.0, seed, cfg)
            assertTrue("n=${asked.size}", asked.size in 12..16)
            assertTrue(asked.count { it.skill == PlacementSkill.SCHREIBEN } >= 1)
            assertTrue(asked.count { it.skill == PlacementSkill.SPRECHEN } >= 1)
        }
    }

    @Test fun `a bank without production items runs as before and reports the skills as not measured`() {
        val threeSkillBank = grammar + lesen + hoeren
        val (state, asked) = run {
            val rng = Random(7)
            var st = PlacementCat.State(7)
            val items = mutableListOf<PlacementEngine.PlacementItem>()
            while (true) {
                val item = PlacementCat.nextItem(threeSkillBank, st) ?: break
                items += item
                st = st.with(PlacementCat.Response(item.id, item.correctIndex))
                assertTrue(items.size <= 60)
                rng.nextBoolean()
            }
            st to items
        }
        assertTrue(asked.none { it.skill == PlacementSkill.SCHREIBEN || it.skill == PlacementSkill.SPRECHEN })
        val est = PlacementCat.estimate(threeSkillBank, state)
        assertEquals(0, est.skills.first { it.skill == PlacementSkill.SCHREIBEN }.answered)
        assertEquals(0, est.skills.first { it.skill == PlacementSkill.SPRECHEN }.answered)
        assertTrue(est.stopReason != null)
    }

    @Test fun `skipping sprechen mid run preserves given answers and lets the placement finish`() {
        // The learner declines the microphone after the first Sprechen answer: unanswered Sprechen items leave the
        // bank (the answered one stays and still counts); the run must finish and the skill shows its one answer.
        var state = PlacementCat.State(11)
        var bankNow = bank
        val asked = mutableListOf<PlacementEngine.PlacementItem>()
        var skipped = false
        while (true) {
            val item = PlacementCat.nextItem(bankNow, state) ?: break
            asked += item
            state = state.with(PlacementCat.Response(item.id, item.correctIndex))
            if (!skipped && item.skill == PlacementSkill.SPRECHEN) {
                skipped = true
                val answeredIds = state.responses.map { it.itemId }.toSet()
                bankNow = bank.filter { it.skill != PlacementSkill.SPRECHEN || it.id in answeredIds }
            }
            assertTrue("runaway", asked.size <= 60)
        }
        assertTrue("the run did reach a Sprechen item", skipped)
        assertTrue(asked.count { it.skill == PlacementSkill.SPRECHEN } == 1)
        val est = PlacementCat.estimate(bankNow, state)
        assertTrue(est.stopReason != null)
        assertEquals(1, est.skills.first { it.skill == PlacementSkill.SPRECHEN }.answered)
    }

    @Test fun `skipping sprechen before any answer finishes with the skill honestly unmeasured`() {
        val noSpeech = bank.filter { it.skill != PlacementSkill.SPRECHEN }
        val (state, asked) = run {
            var st = PlacementCat.State(12)
            val items = mutableListOf<PlacementEngine.PlacementItem>()
            while (true) {
                val item = PlacementCat.nextItem(noSpeech, st) ?: break
                items += item
                st = st.with(PlacementCat.Response(item.id, item.correctIndex))
                assertTrue("runaway", items.size <= 60)
            }
            st to items
        }
        assertTrue(asked.none { it.skill == PlacementSkill.SPRECHEN })
        val est = PlacementCat.estimate(noSpeech, state)
        assertTrue(est.stopReason != null)
        assertEquals(0, est.skills.first { it.skill == PlacementSkill.SPRECHEN }.answered)
        assertTrue(est.skills.first { it.skill == PlacementSkill.SCHREIBEN }.answered >= 2)
    }

    @Test fun `draft store keeps the skip flag with the state across saves clears and corruption`() {
        val dir = java.io.File.createTempFile("placement_draft_test", "").let { it.delete(); it.mkdirs(); it }
        val store = com.example.domain.engine.PlacementDraftStore(dir)
        assertEquals(null, store.load(com.example.domain.engine.PlacementDraftStore.Kind.PLACEMENT))
        store.save(com.example.domain.engine.PlacementDraftStore.Kind.PLACEMENT,
            com.example.domain.engine.PlacementDraftStore.Draft("v1;42;", true))
        store.save(com.example.domain.engine.PlacementDraftStore.Kind.CHECK_IN,
            com.example.domain.engine.PlacementDraftStore.Draft("v1;43;a:1", false))
        assertEquals(true, store.load(com.example.domain.engine.PlacementDraftStore.Kind.PLACEMENT)?.skipSpeaking)
        assertEquals("v1;43;a:1", store.load(com.example.domain.engine.PlacementDraftStore.Kind.CHECK_IN)?.encodedState)
        store.clear(com.example.domain.engine.PlacementDraftStore.Kind.PLACEMENT)
        assertEquals(null, store.load(com.example.domain.engine.PlacementDraftStore.Kind.PLACEMENT))
        assertTrue(store.load(com.example.domain.engine.PlacementDraftStore.Kind.CHECK_IN) != null)
        java.io.File(dir, com.example.domain.engine.PlacementDraftStore.FILE_NAME).writeText("garbage\n")
        assertEquals(null, store.load(com.example.domain.engine.PlacementDraftStore.Kind.PLACEMENT))
    }

    @Test fun `result summary carries five skills and the placement stops only with production evidence`() {
        val (state, _) = simulate(0.3, 4)
        val r = PlacementCat.result(bank, state)
        val skills = r.cat!!.skills
        assertEquals(PlacementSkill.entries.size, skills.size)
        assertTrue(skills.first { it.skill == PlacementSkill.SCHREIBEN }.answered >= 2)
        assertTrue(skills.first { it.skill == PlacementSkill.SPRECHEN }.answered >= 2)
        assertTrue(r.cat!!.stopReason != null)
    }
}
