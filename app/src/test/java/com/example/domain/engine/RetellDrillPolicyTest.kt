package com.example.domain.engine

import com.example.domain.model.C1SkillDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 4/3/2 repeat-retell drill (owner-approved teaching fix, 4 Dec 2026, Instinct). */
class RetellDrillPolicyTest {

    private val drill = RetellDrillPolicy.drillPrompt(
        sourceTitle = "Stadt im Wandel",
        stimulusDe = "Ein Text über Stadtentwicklung, Bürgerbeteiligung und Verkehr.",
        promptIndex = 1,
        idSuffix = "p1_0"
    )

    @Test
    fun `rounds shrink 4-3-2 minutes`() {
        assertEquals(listOf(4, 3, 2), RetellDrillPolicy.ROUND_MINUTES)
        assertTrue(drill.instructionDe.contains("4 Minuten"))
        assertTrue(drill.instructionDe.contains("3"))
        assertTrue(drill.instructionDe.contains("2"))
    }

    @Test
    fun `drill is a speaking prompt carrying the source title`() {
        assertEquals(C1SkillDomain.SPEAKING, drill.skill)
        assertTrue(drill.titleDe.contains("Stadt im Wandel"))
        assertEquals("Stadt im Wandel", drill.sourceResourceTitle)
        assertEquals("retell_p1_0", drill.promptId)
        assertEquals(1, drill.promptIndex)
    }

    @Test
    fun `instruction is calm du-form and asks for three recorded rounds`() {
        assertTrue(drill.instructionDe.contains("Erzähle"))
        assertTrue(drill.instructionDe.contains("dreimal"))
        assertTrue(drill.instructionDe.contains("Nimm dich"))
        assertTrue(drill.targetObjectiveDe.isNotBlank())
    }

    @Test
    fun `long stimulus is capped`() {
        val long = RetellDrillPolicy.drillPrompt("t", "x".repeat(2000), 0, "z")
        assertTrue(long.contextDe.length <= 600)
    }
}
