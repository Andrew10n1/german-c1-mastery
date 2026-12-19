package com.example.domain.engine

import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Proves the learner's debrief answer is translated into concrete next-session
 * changes (skill weights, session length, difficulty) and round-trips through
 * the DataStore encoding.
 */
class CoachFeedbackPolicyTest {

    @Test
    fun `mehr Sprechen raises speaking beat weight`() {
        val a = CoachFeedbackPolicy.adjustments(
            listOf(CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("mehr Sprechen"))),
            nowMs = now()
        )
        assertTrue(a.skillBonuses.getValue(C1SkillDomain.SPEAKING) > 0f)
        assertFalse(a.easierDifficulty)
        assertEquals(0, a.goalMinutesDelta)
    }

    @Test
    fun `weniger Grammatik lowers grammar weight below zero`() {
        val a = CoachFeedbackPolicy.adjustments(
            listOf(CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("weniger Grammatik"))),
            nowMs = now()
        )
        assertTrue(a.skillBonuses.getValue(C1SkillDomain.GRAMMAR) < 0f)
    }

    @Test
    fun `kürzere Sessions shrinks the plan by five minutes`() {
        val a = CoachFeedbackPolicy.adjustments(
            listOf(CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("kürzere Sessions"))),
            nowMs = now()
        )
        assertEquals(-5, a.goalMinutesDelta)
    }

    @Test
    fun `leichteres Hören and schwerere Inhalte set difficulty flags`() {
        val a = CoachFeedbackPolicy.adjustments(
            listOf(
                CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("leichteres Hören", "schwerere Inhalte"))
            ),
            nowMs = now()
        )
        assertTrue(a.easierDifficulty)
        assertTrue(a.harderDifficulty)
    }

    @Test
    fun `a free-text note does not reweight Sprechen or turn a negation into consent`() {
        val a = CoachFeedbackPolicy.adjustments(
            listOf(
                CoachFeedbackRequest(now(), accepted = false, disagreementDe = "Ich will nicht mehr Sprechen üben")
            ),
            nowMs = now()
        )
        assertTrue(a.skillBonuses.isEmpty())
    }

    @Test
    fun `stale requests older than 14 days no longer steer the plan`() {
        val stale = now() - 15L * 24 * 60 * 60 * 1000
        val a = CoachFeedbackPolicy.adjustments(
            listOf(CoachFeedbackRequest(stale, accepted = false, requestedChanges = listOf("mehr Sprechen"))),
            nowMs = now()
        )
        assertTrue(a.skillBonuses.isEmpty())
    }

    @Test
    fun `plain accept changes nothing`() {
        val a = CoachFeedbackPolicy.adjustments(
            listOf(CoachFeedbackRequest(now(), accepted = true)),
            nowMs = now()
        )
        assertTrue(a.skillBonuses.isEmpty())
        assertEquals(0, a.goalMinutesDelta)
        assertEquals("Aus den Antworten ergibt sich keine Planänderung.", a.summaryDe(20))
    }

    @Test
    fun `repeated requests accumulate but stay capped`() {
        val req = CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("mehr Sprechen"))
        val a = CoachFeedbackPolicy.adjustments(listOf(req, req, req, req), nowMs = now())
        assertTrue(a.skillBonuses.getValue(C1SkillDomain.SPEAKING) <= 3f)
    }

    @Test
    fun `summary names the changed session length and skill`() {
        val a = CoachFeedbackPolicy.adjustments(
            listOf(CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("mehr Sprechen", "kürzere Sessions"))),
            nowMs = now()
        )
        val s = a.summaryDe(20)
        assertTrue(s.contains("15 Min statt 20 Min"))
        assertTrue(s.contains("mehr Sprechen"))
    }

    @Test
    fun `request encoding round-trips including multiple requests`() {
        val requests = listOf(
            CoachFeedbackRequest(1_000L, true, emptyList(), null),
            CoachFeedbackRequest(2_000L, false, listOf("mehr Sprechen", "weniger Grammatik"), "zu schwer")
        )
        val decoded = CoachFeedbackRequest.decodeAll(CoachFeedbackRequest.encodeAll(requests))
        assertEquals(requests, decoded)
    }

    @Test
    fun `sessionId round-trips through encoding and is preserved`() {
        val request = CoachFeedbackRequest(
            3_000L, false, listOf("mehr Sprechen"), null, "session-1732550400000"
        )
        val decoded = CoachFeedbackRequest.decode(request.encode())
        assertNotNull(decoded)
        assertEquals("session-1732550400000", decoded!!.sessionId)
        assertEquals(listOf("mehr Sprechen"), decoded.requestedChanges)
    }

    @Test
    fun `sessionId is null for requests encoded without it`() {
        val request = CoachFeedbackRequest(4_000L, true, emptyList(), null)
        val decoded = CoachFeedbackRequest.decode(request.encode())
        assertNotNull(decoded)
        assertNull(decoded!!.sessionId)
    }

    @Test
    fun `same-title sessions stay distinguishable by sessionId`() {
        // Regression guard for the stale-answer bug: debrief titles repeat
        // ("Session · Nominalstil"), so answers must key on the session id.
        val monday = CoachFeedbackRequest(1_000L, true, emptyList(), null, "session-1000")
        val tuesday = CoachFeedbackRequest(2_000L, false, listOf("mehr Sprechen"), null, "session-2000")
        val decoded = CoachFeedbackRequest.decodeAll(
            listOf(monday, tuesday).joinToString("~") { it.encode() }
        )
        assertEquals(2, decoded.size)
        assertEquals(setOf("session-1000", "session-2000"), decoded.map { it.sessionId }.toSet())
        assertNotEquals(decoded[0].sessionId, decoded[1].sessionId)
    }

    @Test
    fun `decode of garbage and empty returns safe fallbacks`() {
        assertTrue(CoachFeedbackRequest.decodeAll(null).isEmpty())
        assertTrue(CoachFeedbackRequest.decodeAll("").isEmpty())
        assertNull(CoachFeedbackRequest.decode("nonsense|not-a-number|1|"))
        assertNull(CoachFeedbackRequest.decode(null))
    }

    @Test
    fun `debrief codec round-trips plan and feedback`() {
        val debrief = CoachDebrief(
            sessionTitleDe = "Session vom Montag",
            durationMinutes = 18,
            feedback = CoachFeedback(
                strength = "Starke Lesegeschwindigkeit",
                weakness = "Konjunktiv II im Hören",
                pattern = "3 Fehler bei Nominalisierung",
                correction = null,
                retention = "82% nach 7 Tagen",
                action = "Wiederhole Konjunktiv-II-Hördialoge"
            ),
            plan = listOf(
                CoachPlanItem(CoachPlanKind.MORE_SPEAKING, "Mehr Sprechen", "Dialoge zuerst"),
                CoachPlanItem(CoachPlanKind.SHORTER_SESSION, "Kürzere Sessions", "12 Minuten Ziel")
            ),
            assessedSkills = listOf(C1SkillDomain.SPEAKING, C1SkillDomain.GRAMMAR),
            nextSessionSummaryDe = "Fokus Sprechen",
            sessionId = "session-1732550400000"
        )
        assertEquals(debrief, CoachDebriefCodec.decode(CoachDebriefCodec.encode(debrief)))
    }

    @Test
    fun `debrief codec decodes legacy records without sessionId as blank`() {
        val debrief = CoachDebrief(
            sessionTitleDe = "Titel",
            durationMinutes = 10,
            feedback = CoachFeedback("stark", null, "muster", null, null, "aktion"),
            plan = emptyList(),
            assessedSkills = emptyList(),
            nextSessionSummaryDe = "nächste"
        )
        val legacy = CoachDebriefCodec.encode(debrief).split("|").take(11).joinToString("|")
        val decoded = CoachDebriefCodec.decode(legacy)
        assertNotNull(decoded)
        assertEquals("", decoded!!.sessionId)
    }

    @Test
    fun `debrief codec handles empty plan and null fields`() {
        val debrief = CoachDebrief(
            sessionTitleDe = "Titel",
            durationMinutes = 10,
            feedback = CoachFeedback("stark", null, "muster", null, null, "aktion"),
            plan = emptyList(),
            assessedSkills = emptyList(),
            nextSessionSummaryDe = "nächste"
        )
        assertEquals(debrief, CoachDebriefCodec.decode(CoachDebriefCodec.encode(debrief)))
    }

    @Test
    fun `debrief codec returns null for garbage`() {
        assertNull(CoachDebriefCodec.decode(null))
        assertNull(CoachDebriefCodec.decode(""))
        assertNull(CoachDebriefCodec.decode("a|b|c"))
    }

    @Test
    fun `debrief codec keeps later fields intact when free text contains the field separator`() {
        // Regression (5 Dec 2026 audit): a pipe in a note shifted every later field.
        val debrief = CoachDebrief(
            sessionTitleDe = "Titel | Teil 2",
            durationMinutes = 10,
            feedback = CoachFeedback("stark | klar", "schwach | unklar", "muster", "wegen | dem", "a | b", "aktion | jetzt"),
            plan = listOf(CoachPlanItem(CoachPlanKind.MORE_SPEAKING, "Mehr Sprechen", "Dialoge")),
            assessedSkills = listOf(C1SkillDomain.SPEAKING),
            nextSessionSummaryDe = "nächste | Schritt",
            sessionId = "session-1",
            skillScores = mapOf(C1SkillDomain.SPEAKING to 61)
        )
        val decoded = CoachDebriefCodec.decode(CoachDebriefCodec.encode(debrief))
        assertNotNull(decoded)
        assertEquals("session-1", decoded!!.sessionId)
        assertEquals(mapOf(C1SkillDomain.SPEAKING to 61), decoded.skillScores)
        assertEquals(listOf(C1SkillDomain.SPEAKING), decoded.assessedSkills)
        assertEquals(1, decoded.plan.size)
        assertEquals("aktion   jetzt", decoded.feedback.action)
        assertEquals("nächste   Schritt", decoded.nextSessionSummaryDe)
    }

    @Test
    fun `feedback request with separator characters in a change survives a round trip`() {
        val request = CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("mehr ~ Sprechen"),
            disagreementDe = "Einwand: ö | ä; ß ~ zwei Zeilen\nokay", sessionId = "s1")
        val all = CoachFeedbackRequest.decodeAllChecked(CoachFeedbackRequest.encodeAll(listOf(request, request)))
        assertEquals(listOf(request, request), all)
    }

    @Test
    fun `a revised response replaces same-session changes without touching other sessions`() {
        val old = CoachFeedbackRequest(now() - 100L, false, listOf("kürzere Sessions"), sessionId = "s1")
        val other = CoachFeedbackRequest(now() - 50L, false, listOf("mehr Schreiben"), sessionId = "s2")
        val new = CoachFeedbackRequest(now(), false, listOf("mehr Sprechen"), sessionId = "s1")
        val accepted = new.copy(accepted = true, requestedChanges = emptyList())
        val history = listOf(old, other, new)
        assertEquals(0, CoachFeedbackPolicy.adjustments(history, now()).goalMinutesDelta)
        assertEquals(setOf(C1SkillDomain.WRITING, C1SkillDomain.SPEAKING), CoachFeedbackPolicy.adjustments(history, now()).skillBonuses.keys)
        assertEquals(accepted, CoachFeedbackRequest.latestFor(history + accepted, "s1"))
        assertEquals(setOf(C1SkillDomain.WRITING), CoachFeedbackPolicy.adjustments(history + accepted, now()).skillBonuses.keys)
    }

    @Test
    fun `v1 is still readable but malformed history cannot be overwritten`() {
        val old = "1|1700000000000|0|mehr Schreiben|notiert|session-v1"
        assertEquals("session-v1", CoachFeedbackRequest.decodeAllChecked(old)?.single()?.sessionId)
        assertNull(CoachFeedbackRequest.decodeAllChecked("$old~broken"))
    }

    private fun now(): Long = 1_700_000_000_000L
}
