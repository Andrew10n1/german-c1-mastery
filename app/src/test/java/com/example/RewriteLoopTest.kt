package com.example

import com.example.ai.AIProvider
import com.example.ai.AIRequest
import com.example.ai.AIResponse
import com.example.domain.writing.RewriteLoop
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RewriteLoopTest {
    private val text = "Ich denke dass das Homeoffice gut ist wegen dem Verkehr."

    private class P(val body: String?, val boom: Boolean = false) : AIProvider {
        var calls = 0
        override suspend fun generate(request: AIRequest): AIResponse {
            calls++
            if (boom) throw java.io.IOException("x")
            return AIResponse(body!!, request.model, 1, 1)
        }
    }

    @Test fun `parse drops invented quotes, identical fixes and caps at three`() {
        val json = """{"fixes":[
          {"original":"wegen dem Verkehr","better":"wegen des Verkehrs","label":"KASUS_FALSCH","whyDe":"wegen + Genitiv"},
          {"original":"Satz der nicht vorkommt","better":"x","label":"L","whyDe":""},
          {"original":"gut","better":"gut","label":"L","whyDe":""},
          {"original":"Ich denke dass","better":"Ich denke, dass","label":"KOMMA","whyDe":"Komma"},
          {"original":"das Homeoffice","better":"Homeoffice","label":"STIL","whyDe":""},
          {"original":"ist","better":"bleibt","label":"X","whyDe":""}]}"""
        val fixes = RewriteLoop.parse(json, text)
        assertEquals(listOf("KASUS_FALSCH", "KOMMA", "STIL"), fixes.map { it.label })
    }

    @Test fun `no provider or failure gives no fixes and no invented feedback`() = runTest {
        assertEquals("unavailable", RewriteLoop.fastFeedback(null, "t", text).source)
        val r = RewriteLoop.fastFeedback(P(null, boom = true), "t", text)
        assertTrue(r.fixes.isEmpty())
        assertEquals("unavailable", r.source)
        val p = P("{}")
        assertEquals("unavailable", RewriteLoop.fastFeedback(p, "t", "  ").source)
        assertEquals(0, p.calls)
    }

    @Test fun `rewrite check separates applied adopted and untouched fixes`() {
        val fixes = listOf(
            RewriteLoop.Fix("wegen dem Verkehr", "wegen des Verkehrs", "KASUS_FALSCH", ""),
            RewriteLoop.Fix("Ich denke dass", "Ich denke, dass", "KOMMA", "")
        )
        val rewrite = "Ich denke dass das Homeoffice gut ist, weil es Verkehr spart."
        val c = RewriteLoop.checkRewrite(text, rewrite, fixes)
        assertEquals(listOf("KASUS_FALSCH"), c.applied.map { it.label })
        assertTrue(c.adopted.isEmpty())
        assertEquals(listOf("KOMMA"), c.notApplied.map { it.label })
        assertEquals(0.5, c.appliedShare, 1e-9)
        assertFalse(c.unchanged)
    }

    @Test fun `identical rewrite is flagged unchanged`() {
        val fixes = listOf(RewriteLoop.Fix("wegen dem Verkehr", "wegen des Verkehrs", "K", ""))
        val c = RewriteLoop.checkRewrite(text, text, fixes)
        assertTrue(c.unchanged)
        assertEquals(0.0, c.appliedShare, 1e-9)
    }
}
