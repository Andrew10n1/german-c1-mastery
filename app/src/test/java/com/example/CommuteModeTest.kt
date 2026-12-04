package com.example

import com.example.domain.engine.CommuteBlockKind
import com.example.domain.engine.CommuteCommand
import com.example.domain.engine.CommuteContentGate
import com.example.domain.engine.CommuteItem
import com.example.domain.engine.CommuteLicense
import com.example.domain.engine.CommuteMinutesLedger
import com.example.domain.engine.CommuteSessionPlanner
import com.example.domain.engine.CommuteSource
import com.example.domain.engine.CommuteVoiceCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommuteModeTest {
    private val owned = CommuteSource("Sonare", CommuteLicense.OWNED_TTS)
    private fun item(id: String, text: String, src: CommuteSource = owned) = CommuteItem(id, text, src)

    @Test
    fun `attribution licence without credit line is rejected`() {
        val bare = item("a", "Hallo Welt", CommuteSource("X", CommuteLicense.CC_BY))
        val credited = item("b", "Hallo Welt", CommuteSource("X", CommuteLicense.CC_BY, "Autor, CC BY 4.0"))
        assertFalse(CommuteContentGate.accepts(bare))
        assertTrue(CommuteContentGate.accepts(credited))
    }

    @Test
    fun `listen only by default has no shadow block`() {
        val blocks = CommuteSessionPlanner.plan(listOf(item("1", "Das Wetter ist heute gut")))
        assertEquals(1, blocks.size)
        assertEquals(CommuteBlockKind.LISTEN, blocks[0].kind)
    }

    @Test
    fun `shadow block comes second and puts weak word sentences first`() {
        val pool = listOf(item("1", "Das Wetter ist heute gut"), item("2", "Ich möchte Brötchen kaufen"))
        val blocks = CommuteSessionPlanner.plan(pool, weakWords = listOf("Brötchen"), shadowingEnabled = true)
        assertEquals(listOf(CommuteBlockKind.LISTEN, CommuteBlockKind.SHADOW), blocks.map { it.kind })
        assertEquals("2", blocks[1].items.first().id)
        assertEquals(720, blocks.sumOf { it.targetSeconds })
    }

    @Test
    fun `long sentences are not shadow material`() {
        val long = item("L", (1..20).joinToString(" ") { "wort$it" })
        val blocks = CommuteSessionPlanner.plan(listOf(long), shadowingEnabled = true)
        assertEquals(1, blocks.size)
    }

    @Test
    fun `empty or unlicensed pool plans nothing`() {
        assertTrue(CommuteSessionPlanner.plan(emptyList()).isEmpty())
        val bad = item("x", "Text", CommuteSource("X", CommuteLicense.CC_BY_SA))
        assertTrue(CommuteSessionPlanner.plan(listOf(bad)).isEmpty())
    }

    @Test
    fun `ledger gives half credit for listening and full for shadowing`() {
        val l = CommuteMinutesLedger()
        assertEquals(5, l.record(CommuteBlockKind.LISTEN, 600))
        assertEquals(10, l.record(CommuteBlockKind.SHADOW, 300))
    }

    @Test
    fun `ledger caps the day and ignores non positive time`() {
        val l = CommuteMinutesLedger(dailyCapMinutes = 20)
        l.record(CommuteBlockKind.SHADOW, 3600)
        assertEquals(20, l.creditedMinutes())
        assertEquals(20, l.record(CommuteBlockKind.SHADOW, -5))
        l.resetForNewDay()
        assertEquals(0, l.creditedMinutes())
    }

    @Test
    fun `voice commands parse short utterances only`() {
        assertEquals(CommuteCommand.REPEAT, CommuteVoiceCommandParser.parse("Wiederholen!"))
        assertEquals(CommuteCommand.SLOWER, CommuteVoiceCommandParser.parse("bitte langsamer"))
        assertEquals(CommuteCommand.STOP, CommuteVoiceCommandParser.parse("Stopp"))
        assertNull(CommuteVoiceCommandParser.parse("ich muss gleich weiter zur Arbeit fahren"))
        assertNull(CommuteVoiceCommandParser.parse(""))
    }
}
