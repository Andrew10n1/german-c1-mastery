package com.example

import com.example.domain.engine.MistakeActivityPolicy

import com.example.data.local.MistakeLedgerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 12 Dec 2026 engine audit, finding 1: production mistakes must age out of the plan and be repairable. */
class MistakeActivityPolicyTest {
    private val day = 86_400_000L
    private val now = 100 * day

    private fun m(
        key: String,
        archetype: String = "REGISTER_COLLOCATION",
        lastSeen: Long = now,
        resolved: Boolean = false,
        occurrences: Int = 1
    ) = MistakeLedgerEntity(
        mistakeKey = key, sourceItemId = key, pillarId = "rhetorik", archetypeId = archetype,
        contextSnippet = "", wrongChoice = "", correctForm = "", explanationDe = "",
        occurrences = occurrences, remediationPasses = 0, isResolved = resolved, lastSeenAt = lastSeen
    )

    @Test
    fun activeKeepsOnlyRecentUnresolvedMistakes() {
        val fresh = m("quiz_a", lastSeen = now - 2 * day)
        val edge = m("pf_b", lastSeen = now - MistakeActivityPolicy.ACTIVE_WINDOW_DAYS * day)
        val stale = m("writing_c", lastSeen = now - (MistakeActivityPolicy.ACTIVE_WINDOW_DAYS + 1) * day)
        val resolved = m("quiz_d", resolved = true)
        assertEquals(listOf(fresh, edge), MistakeActivityPolicy.active(listOf(fresh, edge, stale, resolved), now))
    }

    @Test
    fun productionKeysAreRecognised() {
        assertTrue(MistakeActivityPolicy.isProductionMistake(m("writing_1_0")))
        assertTrue(MistakeActivityPolicy.isProductionMistake(m("sit_42")))
        assertTrue(MistakeActivityPolicy.isProductionMistake(m("pf_x_grammar")))
        assertFalse(MistakeActivityPolicy.isProductionMistake(m("quiz_q1")))
        assertFalse(MistakeActivityPolicy.isProductionMistake(m("vocab_v1")))
        assertFalse(MistakeActivityPolicy.isProductionMistake(m("pilot_recall_u1")))
    }

    @Test
    fun repairTargetIsOldestOpenProductionMistakeOfTheArchetype() {
        val older = m("pf_old", archetype = "MOOD_MODALITY", lastSeen = now - 5 * day)
        val newer = m("sit_new", archetype = "MOOD_MODALITY", lastSeen = now - day)
        val otherArchetype = m("writing_x", archetype = "CASE_GOVERNMENT", lastSeen = now - 9 * day)
        val quiz = m("quiz_q", archetype = "MOOD_MODALITY", lastSeen = now - 20 * day)
        val done = m("pf_done", archetype = "MOOD_MODALITY", lastSeen = now - 30 * day, resolved = true)
        val all = listOf(newer, otherArchetype, quiz, older, done)
        assertEquals(older, MistakeActivityPolicy.productionRepairTarget(all, "MOOD_MODALITY"))
        assertNull(MistakeActivityPolicy.productionRepairTarget(all, "WORD_ORDER_KLAMMER"))
    }

    @Test
    fun masteryNeedsSeveralIndependentCorrectUses() {
        // 12 Dec 2026 (learner's diagnosis): a production mistake is mastered only after correct use in several
        // independent contexts: 3 clean passes, 4 when it has already come back.
        var single = m("pf_a")
        repeat(MistakeActivityPolicy.PRODUCTION_PASSES - 1) {
            single = MistakeActivityPolicy.applyRepairPass(single, now)
            assertFalse(single.isResolved)
        }
        single = MistakeActivityPolicy.applyRepairPass(single, now)
        assertTrue(single.isResolved)
        assertEquals(3, single.remediationPasses)
        assertEquals(now, single.lastSeenAt)

        var recurring = m("sit_b", occurrences = 2)
        assertEquals(4, MistakeActivityPolicy.requiredProductionPasses(recurring))
        repeat(3) { recurring = MistakeActivityPolicy.applyRepairPass(recurring, now) }
        assertFalse(recurring.isResolved)
        assertTrue(MistakeActivityPolicy.applyRepairPass(recurring, now).isResolved)
    }

    @Test
    fun aRepeatedProductionErrorCountsAsRecurrenceAndReopens() {
        val first = MistakeActivityPolicy.recordOccurrence(null, m("writing_x"))
        assertEquals(1, first.occurrences)
        val mastered = first.copy(remediationPasses = 3, isResolved = true)
        val again = MistakeActivityPolicy.recordOccurrence(mastered, m("writing_x"))
        assertEquals(2, again.occurrences)
        assertEquals(0, again.remediationPasses)
        assertFalse(again.isResolved)
        assertEquals(4, MistakeActivityPolicy.requiredProductionPasses(again))
    }
}
