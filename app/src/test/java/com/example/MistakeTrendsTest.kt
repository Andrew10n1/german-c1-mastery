package com.example

import com.example.data.backup.BackupScope
import com.example.data.local.MistakeLedgerEntity
import com.example.domain.engine.MistakeTrends
import com.example.domain.engine.MistakeTrends.Verdict
import com.example.domain.engine.MistakeWeekLog
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/** 12 Dec 2026: Fehlermuster, error patterns from both mistake stores and their weekly curve. */
class MistakeTrendsTest {
    private val week0 = 20_000L - (20_000L + 3) % 7 // a Monday epoch day

    private fun ledger(key: String, arch: String, occ: Int = 1, resolved: Boolean = false, seen: Long = 5) = MistakeLedgerEntity(
        mistakeKey = key, sourceItemId = key, pillarId = "p", archetypeId = arch, contextSnippet = "",
        wrongChoice = "w_$key", correctForm = "r_$key", explanationDe = "", occurrences = occ,
        remediationPasses = 0, isResolved = resolved, lastSeenAt = seen
    )

    private fun journal(key: String, cat: MistakeCategory, occ: Int, mastered: Boolean = false, seenSec: Long = 10) = MistakeRecord(
        key = key, category = cat, wrongForm = "weil ich habe", correctForm = "weil ich $key habe", exampleContext = "",
        occurrences = occ, skills = setOf(MistakeSkill.WRITING), firstSeenEpochSec = 1, lastSeenEpochSec = seenSec, mastered = mastered
    )

    @Test
    fun bothStoresBecomeRankedPatterns() {
        val p = MistakeTrends.patterns(
            listOf(ledger("a", "CASE_GOVERNMENT"), ledger("b", "CASE_GOVERNMENT", resolved = true)),
            listOf(journal("x", MistakeCategory.WORD_ORDER, 3), journal("y", MistakeCategory.WORD_ORDER, 1, seenSec = 20))
        )
        assertEquals(listOf("j:WORD_ORDER", "l:CASE_GOVERNMENT"), p.map { it.key })
        val wo = p.first()
        assertEquals("Wortstellung", wo.labelDe)
        assertEquals(MistakeTrends.Source.JOURNAL, wo.source)
        assertEquals(4, wo.totalOccurrences)
        assertEquals(1, wo.recurring)
        assertEquals("weil ich y habe", wo.latestRight)
        assertEquals(20_000L, wo.lastSeenMs)
        val cg = p.last()
        assertEquals("Kasus & Rektion", cg.labelDe)
        assertEquals(1, cg.open)
        assertEquals(1, cg.mastered)
    }

    private fun rows(vararg totals: Pair<Int, Int>) = totals.map { (weekIndex, total) ->
        MistakeWeekLog.Row(week0 + 7L * weekIndex, "j:WORD_ORDER", total, 1)
    }

    @Test
    fun weeklyCountsAreDifferencesOfStoredTotals() {
        val t = MistakeTrends.trend("j:WORD_ORDER", rows(0 to 10, 1 to 14, 2 to 17, 3 to 18, 4 to 18), week0 + 7L * 4)
        assertEquals(MistakeTrends.WEEKS, t.weekly.size)
        assertEquals(listOf<Int?>(null, null, null, null, 4, 3, 1, 0), t.weekly)
        assertEquals(1, t.recent)
        assertEquals(7, t.before)
        assertEquals(Verdict.SHRINKING, t.verdict)
        assertTrue(MistakeTrends.sentence(t).startsWith("Wird seltener"))
    }

    @Test
    fun tooFewWeeksGiveNoVerdictAndGapsStayEmpty() {
        val t = MistakeTrends.trend("j:WORD_ORDER", rows(0 to 3, 2 to 5), week0 + 7L * 2)
        assertNull(t.weekly[t.weekly.size - 2])
        assertEquals(2, t.weekly.last())
        assertEquals(Verdict.NOT_ENOUGH_WEEKS, t.verdict)
    }

    @Test
    fun risingQuietAndDroppedTotals() {
        assertEquals(Verdict.GROWING, MistakeTrends.trend("j:WORD_ORDER", rows(0 to 0, 1 to 1, 2 to 1, 3 to 4, 4 to 8), week0 + 28).verdict)
        assertEquals(Verdict.QUIET, MistakeTrends.trend("j:WORD_ORDER", rows(0 to 5, 1 to 5, 2 to 5, 3 to 5, 4 to 5), week0 + 28).verdict)
        // A total that went down (a journal entry removed) counts as 0, never negative.
        assertEquals(0, MistakeTrends.trend("j:WORD_ORDER", rows(0 to 5, 1 to 2), week0 + 7).weekly.last())
    }

    @Test
    fun weekLogKeepsOneSnapshotPerWeekAndLivesInTheBackedUpFolder() {
        val dir = Files.createTempDirectory("progress").toFile()
        val log = MistakeWeekLog(dir)
        val p = MistakeTrends.patterns(emptyList(), listOf(journal("x", MistakeCategory.WORD_ORDER, 2)))
        log.record(week0, p)
        log.record(week0, p.map { it.copy(totalOccurrences = 5) })
        log.record(week0 + 7, p.map { it.copy(totalOccurrences = 6) })
        val loaded = log.load()
        assertEquals(listOf(5, 6), loaded.map { it.totalOccurrences })
        assertTrue("progress/ must stay in the backup", "progress" in BackupScope.ALL_FILE_DIRS)
        assertTrue(java.io.File(dir, MistakeWeekLog.FILE_NAME).exists())
    }
}
