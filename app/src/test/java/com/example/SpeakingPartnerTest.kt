package com.example

import com.example.ai.AIProvider
import com.example.ai.AIRequest
import com.example.ai.AIResponse
import com.example.domain.speaking.SpeakingPartner
import com.example.domain.speaking.SpeakingPartner.Turn
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class SpeakingPartnerTest {
    private val sc = SpeakingPartner.scenarios.first()

    private class Fake(val body: String? = null, val boom: Boolean = false) : AIProvider {
        var lastPrompt = ""
        override suspend fun generate(request: AIRequest): AIResponse {
            lastPrompt = request.prompt
            if (boom) throw java.io.IOException("offline")
            return AIResponse(body!!, request.model, 10, 10)
        }
    }

    @Test
    fun `prompt carries rules, focus labels and transcript`() {
        val p = SpeakingPartner.buildPrompt(sc, listOf(Turn(false, "Hallo"), Turn(true, "Ich wohne klein.")), "C1", listOf("KASUS_FALSCH"))
        assertTrue(p.contains("KASUS_FALSCH"))
        assertTrue(p.contains("LERNER: Ich wohne klein."))
        assertTrue(p.contains("höchstens ${SpeakingPartner.MAX_REPLY_WORDS} Wörter"))
    }

    @Test
    fun `parse keeps at most two real corrections and drops identical ones`() {
        val json = """{"reply":"Spannend! Und wie ist die Nachbarschaft?","corrections":[
          {"original":"ich bin gegangen zu","better":"ich bin gegangen zu","label":"X"},
          {"original":"mit dem Auto fahren","better":"mit dem Auto zu fahren","label":"INFINITIV_ZU"},
          {"original":"wegen dem Lärm","better":"wegen des Lärms","label":"KASUS_FALSCH"},
          {"original":"a","better":"b","label":"DRITTE"}]}"""
        val r = SpeakingPartner.parse(json)
        assertEquals(2, r.corrections.size)
        assertEquals("INFINITIV_ZU", r.corrections[0].label)
        assertEquals("gemini", r.source)
    }

    @Test
    fun `provider failure falls back to the offline script`() = runTest {
        val r = SpeakingPartner.reply(Fake(boom = true), sc, listOf(Turn(false, sc.openingDe), Turn(true, "Gut.")))
        assertEquals("offline-script", r.source)
        assertEquals(sc.followUpsDe[0], r.replyDe)
        assertTrue(r.corrections.isEmpty())
    }

    @Test
    fun `no provider means opening line first and no spend`() = runTest {
        val r = SpeakingPartner.reply(null, sc, emptyList())
        assertEquals(sc.openingDe, r.replyDe)
    }

    @Test
    fun `malformed model output falls back instead of crashing`() = runTest {
        val r = SpeakingPartner.reply(Fake("{\"reply\":\"\"}"), sc, listOf(Turn(true, "Hallo")))
        assertEquals("offline-script", r.source)
    }

    @Test
    fun `summary counts learner words and ranks labels`() {
        val h = listOf(Turn(false, "Frage?"), Turn(true, "Ich finde es gut so"), Turn(true, "Ja genau"))
        val c = listOf(
            SpeakingPartner.Correction("a", "b", "KASUS_FALSCH"),
            SpeakingPartner.Correction("c", "d", "KASUS_FALSCH"),
            SpeakingPartner.Correction("e", "f", "WORTSTELLUNG")
        )
        val s = SpeakingPartner.summarize(h, c, aiUsed = true)
        assertEquals(2, s.turns)
        assertEquals(6, s.learnerWords)
        assertEquals("KASUS_FALSCH", s.topLabels.first().first)
        assertFalse(SpeakingPartner.summarize(h, emptyList(), false).correctionsAvailable)
    }

    @Test
    fun `session finishes after the turn limit`() {
        val h = List(SpeakingPartner.DEFAULT_MAX_TURNS) { Turn(true, "x") }
        assertTrue(SpeakingPartner.isFinished(h))
        assertFalse(SpeakingPartner.isFinished(h.drop(1)))
    }
}

class SpeakingPartnerSessionTest {
    private val sc = com.example.domain.speaking.SpeakingPartner.scenarios.first()

    @Test
    fun `offline session runs to the turn limit and finishes`() = runTest {
        val s = com.example.domain.speaking.SpeakingPartnerSession(sc, null, maxTurns = 2)
        s.start()
        s.onLearnerSpoke("Ich wohne in Stuttgart.")
        val st = s.onLearnerSpoke("Es gefällt mir gut.")
        assertEquals(com.example.domain.speaking.SpeakingPartnerSession.Phase.Finished, st.phase)
        assertEquals(2, s.summary().turns)
        assertFalse(s.summary().correctionsAvailable)
    }

    @Test
    fun `empty recognition does not count as a turn`() = runTest {
        val s = com.example.domain.speaking.SpeakingPartnerSession(sc, null)
        s.start()
        val st = s.onLearnerSpoke("   ")
        assertEquals(1, st.history.size)
        assertEquals(com.example.domain.speaking.SpeakingPartnerSession.Phase.WaitingForLearner, st.phase)
    }

    @Test
    fun `speech before start is ignored`() = runTest {
        val s = com.example.domain.speaking.SpeakingPartnerSession(sc, null)
        assertEquals(0, s.onLearnerSpoke("Hallo").history.size)
    }
}

class SpeakingPartnerReviewTest {
    private val turns = listOf(
        com.example.domain.speaking.SpeakingPartner.Turn(false, "Wie wohnst du?"),
        com.example.domain.speaking.SpeakingPartner.Turn(true, "Ich wohne mit mein Bruder.")
    )

    private class P(val body: String?, val boom: Boolean = false) : com.example.ai.AIProvider {
        var prompt = ""
        override suspend fun generate(request: com.example.ai.AIRequest): com.example.ai.AIResponse {
            prompt = request.prompt
            if (boom) throw java.io.IOException("x")
            return com.example.ai.AIResponse(body!!, request.model, 1, 1)
        }
    }

    @Test fun `review returns parsed corrections capped at six`() = runTest {
        val items = (1..9).joinToString(",") { """{"original":"a$it","better":"b$it","label":"L"}""" }
        val p = P("""{"corrections":[$items]}""")
        val r = com.example.domain.speaking.SpeakingPartner.reviewTranscript(p, turns)
        assertEquals(6, r.corrections.size)
        assertEquals("gemini", r.source)
        assertTrue(p.prompt.contains("LERNER: Ich wohne mit mein Bruder."))
    }

    @Test fun `no provider or failure never invents corrections`() = runTest {
        assertEquals("unavailable", com.example.domain.speaking.SpeakingPartner.reviewTranscript(null, turns).source)
        val r = com.example.domain.speaking.SpeakingPartner.reviewTranscript(P(null, boom = true), turns)
        assertTrue(r.corrections.isEmpty())
        assertEquals("unavailable", r.source)
    }

    @Test fun `no learner turn means no call`() = runTest {
        val p = P("""{"corrections":[]}""")
        val r = com.example.domain.speaking.SpeakingPartner.reviewTranscript(p, turns.take(1))
        assertEquals("unavailable", r.source)
        assertEquals("", p.prompt)
    }
}
