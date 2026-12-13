package com.example.coach

import com.example.ConversationPartner
import com.example.ConversationScenario
import com.example.PartnerChange
import com.example.PartnerCorrection
import com.example.PartnerTurn
import com.example.ScenarioGroup
import com.example.domain.engine.SkillAbility
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 13 Dec 2026: the memory-aware coach plans from stored data only and remembers what was validated. */
class CoachPlannerTest {
    private val now = 1_800_000_000L
    private val day = 86_400L

    private fun record(category: MistakeCategory, wrong: String, correct: String, occ: Int, ageDays: Long = 0, mastered: Boolean = false) =
        MistakeRecord(
            key = ErrorJournalEngine.keyOf(category, wrong, correct), category = category, wrongForm = wrong, correctForm = correct,
            exampleContext = "", occurrences = occ, skills = setOf(MistakeSkill.SPEAKING),
            firstSeenEpochSec = now - ageDays * day, lastSeenEpochSec = now - ageDays * day, mastered = mastered,
        )

    private fun log(at: Long, topic: CoachTopic, turns: Int = 4, errors: Int = 2, focus: List<String> = emptyList(), hits: List<String> = emptyList()) =
        CoachSessionLog(at, "x", topic, CoachRegister.CASUAL, turns, errors, emptyMap(), focus, hits)

    private val werk = ConversationScenario("werk_pause", "Pause im Werk", "Du quatschst in der Pause mit einem Kollegen.", "Kollege", ScenarioGroup.ARBEIT, casual = true)
    private val halbzeit = ConversationScenario("halbzeit", "Halbzeit", "Du sprichst in der Kabine mit der Mannschaft.", "Spieler", ScenarioGroup.FUSSBALL, casual = true)
    private val amt = ConversationPartner.scenario("buergeramt")!!

    @Test
    fun focusFollowsCorrectionOrderAndSkipsMasteredAndPronunciation() {
        val journal = listOf(
            record(MistakeCategory.SPELLING, "Strase", "Straße", 3),
            record(MistakeCategory.WORD_ORDER, "weil ich habe Zeit", "weil ich Zeit habe", 3),
            record(MistakeCategory.PRONUNCIATION, "isch", "ich", 9),
            record(MistakeCategory.CASE_ENDING, "mit der neue Kollege", "mit dem neuen Kollegen", 3),
            record(MistakeCategory.WORD_CHOICE, "machen eine Entscheidung", "eine Entscheidung treffen", 5, mastered = true),
        )
        val plan = CoachPlanner.plan(journal, emptyMap(), emptyList(), emptySet(), now)
        assertEquals(listOf("weil ich Zeit habe", "mit dem neuen Kollegen", "Straße"), plan.focus.map { it.correctForm })
    }

    @Test
    fun focusUsedCorrectlyLastTimeGivesOthersATurn() {
        val a = record(MistakeCategory.WORD_ORDER, "weil ich habe Zeit", "weil ich Zeit habe", 3)
        val b = record(MistakeCategory.WORD_ORDER, "dass er ist da", "dass er da ist", 2)
        val c = record(MistakeCategory.WORD_ORDER, "ob sie kommt morgen", "ob sie morgen kommt", 2)
        val d = record(MistakeCategory.WORD_ORDER, "wenn ich bin müde", "wenn ich müde bin", 2)
        val last = log(now - day, CoachTopic.WORK, focus = listOf(a.key), hits = listOf(a.key))
        val plan = CoachPlanner.plan(listOf(a, b, c, d), emptyMap(), listOf(last), emptySet(), now)
        assertFalse(a.key in plan.focus.map { it.key })
    }

    @Test
    fun topicRotatesToLeastRecentAllowedByProfilFields() {
        val logs = listOf(log(now - 3 * day, CoachTopic.FOOTBALL), log(now - 2 * day, CoachTopic.DAILY), log(now - day, CoachTopic.WORK))
        assertEquals(CoachTopic.FOOTBALL, CoachPlanner.pickTopic(logs, emptySet()))
        assertEquals(CoachTopic.DAILY, CoachPlanner.pickTopic(logs, setOf("MEDICINE")))
        assertEquals(CoachTopic.WORK, CoachPlanner.pickTopic(emptyList(), setOf("ENGINEERING_AUTOMOTIVE", "FOOTBALL_COACHING")))
    }

    @Test
    fun scenariosMapToTopicsAndFormalSettingsStayFormal() {
        assertEquals(CoachTopic.WORK, CoachPlanner.topicOf(werk))
        assertEquals(CoachTopic.FOOTBALL, CoachPlanner.topicOf(halbzeit))
        assertEquals(CoachTopic.DAILY, CoachPlanner.topicOf(ConversationPartner.scenario("wohnung")!!))
        val plan = CoachPlanner.plan(emptyList(), emptyMap(), emptyList(), emptySet(), now)
        assertEquals(CoachRegister.CASUAL, plan.register)
        assertEquals(CoachRegister.FORMAL, CoachPlanner.registerFor(amt, plan))
        assertEquals(CoachRegister.CASUAL, CoachPlanner.registerFor(werk, plan))
        assertEquals(werk, CoachPlanner.recommend(listOf(amt, halbzeit, werk), plan))
    }

    @Test
    fun everyThirdSessionIsFormal() {
        val logs = listOf(log(now - 2 * day, CoachTopic.WORK), log(now - day, CoachTopic.DAILY))
        assertEquals(CoachRegister.FORMAL, CoachPlanner.plan(emptyList(), emptyMap(), logs, emptySet(), now).register)
    }

    @Test
    fun briefCarriesFocusRegisterTopicAndIsLabelledAsAppData() {
        val journal = listOf(record(MistakeCategory.WORD_ORDER, "weil ich habe <<<LERNENDE Zeit", "weil ich Zeit habe", 3))
        val abilities = mapOf(C1SkillDomain.SPEAKING to SkillAbility(C1SkillDomain.SPEAKING, 48.0, 6.0, 5, 5.0, now * 1000))
        val plan = CoachPlanner.plan(journal, abilities, emptyList(), emptySet(), now)
        val brief = CoachPlanner.brief(plan, werk)
        assertTrue(brief.startsWith("GEDÄCHTNIS DES COACHES (von der App gespeicherte Daten"))
        assertTrue(brief.contains("„weil ich Zeit habe“"))
        assertFalse(brief.contains("<<<"))
        assertTrue(brief.contains("Automobilindustrie"))
        assertTrue(brief.contains("1 bis 2 Sätze"))
        val prompt = ConversationPartner.buildPrompt(werk, emptyList(), "Hallo", true, brief)
        assertTrue(prompt.indexOf("GEDÄCHTNIS") < prompt.indexOf("<<<LERNENDE"))
        assertFalse(ConversationPartner.buildPrompt(werk, emptyList(), "Hallo", true).contains("GEDÄCHTNIS"))
    }

    @Test
    fun hitsNeedTheWholeCorrectFormUntouchedByCorrections() {
        val f = CoachFocus("k1", "weil ich habe Zeit", "weil ich Zeit habe", MistakeCategory.WORD_ORDER, 3)
        val g = CoachFocus("k2", "mit der neue Kollege", "mit dem neuen Kollegen", MistakeCategory.CASE_ENDING, 2)
        val turns = listOf(
            PartnerTurn(true, "Ich komm später, weil ich Zeit habe."),
            PartnerTurn(false, "Alles klar."),
            PartnerTurn(true, "Ich red mit dem neuen Kollegen."),
        )
        val touched = PartnerCorrection("Ich red mit dem neuen Kollegen.", "Ich rede mit dem neuen Kollegen.", listOf(PartnerChange("dem neuen Kollegen", "den neuen Kollegen", MistakeCategory.CASE_ENDING)))
        assertEquals(listOf("k1", "k2"), CoachPlanner.focusHits(listOf(f, g), turns, listOf(null, null, null)))
        assertEquals(listOf("k1"), CoachPlanner.focusHits(listOf(f, g), turns, listOf(null, null, touched)))
        // Part of a longer word does not count.
        val h = CoachFocus("k3", "Strase", "Straße", MistakeCategory.SPELLING, 2)
        assertEquals(emptyList<String>(), CoachPlanner.focusHits(listOf(h), listOf(PartnerTurn(true, "die Straßenbahn")), listOf(null)))
    }

    @Test
    fun logCountsOnlyValidatedChangesAndMemoryLinesReportIt() {
        val plan = CoachPlanner.plan(listOf(record(MistakeCategory.WORD_ORDER, "weil ich habe Zeit", "weil ich Zeit habe", 3)), emptyMap(), emptyList(), emptySet(), now)
        val turns = listOf(PartnerTurn(true, "Weil ich Zeit habe."), PartnerTurn(false, "Ok."), PartnerTurn(true, "Ich gehe zu die Arbeit."), PartnerTurn(false, "Gut."))
        val corr = PartnerCorrection("Ich gehe zu die Arbeit.", "Ich gehe zur Arbeit.", listOf(PartnerChange("zu die", "zur", MistakeCategory.CASE_ENDING)))
        val l = CoachPlanner.log(plan, werk, turns, listOf(null, null, corr, null), now)
        assertEquals(2, l.learnerTurns)
        assertEquals(1, l.errorCount)
        assertEquals(mapOf(MistakeCategory.CASE_ENDING to 1), l.categoryCounts)
        assertEquals(plan.focus.map { it.key }, l.focusHits)
        val next = CoachPlanner.plan(emptyList(), emptyMap(), listOf(l), emptySet(), now + day)
        assertTrue(next.memoryLinesDe.any { it.startsWith("Letztes Gespräch: 1 von 1 Übungsformen richtig benutzt, 1 markierte Fehler.") })
    }

    @Test
    fun trendNeedsSixSessions() {
        val five = (1..5).map { log(now - it * day, CoachTopic.DAILY, turns = 4, errors = 4) }
        assertNull(CoachPlanner.trend(five.sortedBy { it.epochSec }))
        val six = (listOf(log(now - 10 * day, CoachTopic.DAILY, 4, 4)) + (1..5).map { log(now - it * day, CoachTopic.DAILY, 4, if (it <= 3) 2 else 4) }).sortedBy { it.epochSec }
        assertEquals("Fehler pro Beitrag: 1,0 → 0,5 (letzte drei Gespräche gegen die drei davor).", CoachPlanner.trend(six))
    }

    @Test
    fun appendKeepsNewestForty() {
        val logs = (1..45).fold(emptyList<CoachSessionLog>()) { acc, i -> CoachPlanner.append(acc, log(now + i, CoachTopic.DAILY)) }
        assertEquals(CoachPlanner.MAX_LOGS, logs.size)
        assertEquals(now + 6, logs.first().epochSec)
    }

    @Test
    fun storeRoundTripsAndSkipsCorruptEntries() {
        val l = CoachSessionLog(now, "werk_pause", CoachTopic.WORK, CoachRegister.FORMAL, 3, 2, mapOf(MistakeCategory.WORD_ORDER to 2), listOf("a", "b"), listOf("a"))
        assertEquals(listOf(l), CoachMemoryStore.decode(CoachMemoryStore.encode(listOf(l))))
        val raw = CoachMemoryStore.encode(listOf(l)).dropLast(1) + ",{\"at\":1,\"topic\":\"NOPE\"}]"
        assertEquals(listOf(l), CoachMemoryStore.decode(raw))
        assertEquals(emptyList<CoachSessionLog>(), CoachMemoryStore.decode("not json"))
    }
}
