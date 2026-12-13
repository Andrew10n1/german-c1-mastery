package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.model.ErrorArchetype
import java.io.File

/**
 * Mistake insights over weeks (12 Dec 2026, owner wave 4): which error patterns keep coming back and whether they shrink.
 *
 * Neither the mistake ledger nor the Fehler-Journal keeps one row per occurrence, only running totals. So once a week
 * (whenever the app is used) [MistakeWeekLog] stores each pattern's running total; the difference between two stored
 * weeks is how often the pattern came up in between. Nothing is back-filled: the curve starts with the first stored week.
 */
object MistakeTrends {
    /** Weeks shown on the screen. */
    const val WEEKS = 8
    /** Stored weeks needed before a pattern gets a verdict (two to compare against two). */
    const val MIN_WEEKS_FOR_VERDICT = 4

    enum class Source { JOURNAL, LEDGER }

    /** One error pattern now: from the Fehler-Journal (own sentences, by category) or the ledger (exercises, by type). */
    data class Pattern(
        /** "j:<MistakeCategory>" or "l:<ErrorArchetype id>"; stable, stored in the week log. */
        val key: String,
        val labelDe: String,
        val source: Source,
        val totalOccurrences: Int,
        val open: Int,
        val mastered: Int,
        /** Open mistakes that already came back at least once. */
        val recurring: Int,
        val latestWrong: String?,
        val latestRight: String?,
        val lastSeenMs: Long,
        val journalCategory: MistakeCategory? = null,
        val archetypeId: String? = null
    )

    enum class Verdict { NOT_ENOUGH_WEEKS, SHRINKING, STEADY, GROWING, QUIET }

    /** [weekly] holds new occurrences per week, oldest first; null = no stored week to compare (app not used). */
    data class Trend(val key: String, val weekly: List<Int?>, val recent: Int, val before: Int, val verdict: Verdict)

    fun journalKey(category: MistakeCategory) = "j:${category.name}"
    fun ledgerKey(archetypeId: String) = "l:$archetypeId"

    fun journalLabel(category: MistakeCategory): String = when (category) {
        MistakeCategory.GRAMMAR -> "Grammatik"
        MistakeCategory.GENDER_ARTICLE -> "Genus und Artikel"
        MistakeCategory.CASE_ENDING -> "Kasus und Endungen"
        MistakeCategory.WORD_ORDER -> "Wortstellung"
        MistakeCategory.WORD_CHOICE -> "Wortwahl"
        MistakeCategory.SPELLING -> "Rechtschreibung"
        MistakeCategory.REGISTER -> "Register"
        MistakeCategory.PRONUNCIATION -> "Aussprache"
    }

    /** All patterns, the ones that keep coming back first. Pure. */
    fun patterns(ledger: List<MistakeLedgerEntity>, journal: List<MistakeRecord>): List<Pattern> {
        val fromJournal = journal.groupBy { it.category }.map { (cat, list) ->
            val open = list.filterNot { it.mastered }
            val newest = open.maxByOrNull { it.lastSeenEpochSec } ?: list.maxByOrNull { it.lastSeenEpochSec }
            Pattern(
                key = journalKey(cat), labelDe = journalLabel(cat), source = Source.JOURNAL,
                totalOccurrences = list.sumOf { it.occurrences.coerceAtLeast(1) },
                open = open.size, mastered = list.size - open.size, recurring = open.count { it.occurrences >= 2 },
                latestWrong = newest?.wrongForm, latestRight = newest?.correctForm,
                lastSeenMs = (list.maxOf { it.lastSeenEpochSec }) * 1000, journalCategory = cat
            )
        }
        val fromLedger = ledger.groupBy { it.archetypeId }.map { (arch, list) ->
            val open = list.filterNot { it.isResolved }
            val newest = open.maxByOrNull { it.lastSeenAt } ?: list.maxByOrNull { it.lastSeenAt }
            Pattern(
                key = ledgerKey(arch),
                labelDe = ErrorArchetype.entries.firstOrNull { it.id == arch }?.labelDe ?: arch,
                source = Source.LEDGER,
                totalOccurrences = list.sumOf { it.occurrences.coerceAtLeast(1) },
                open = open.size, mastered = list.size - open.size, recurring = open.count { it.occurrences >= 2 },
                latestWrong = newest?.wrongChoice?.takeIf { it.isNotBlank() },
                latestRight = newest?.correctForm?.takeIf { it.isNotBlank() },
                lastSeenMs = list.maxOf { it.lastSeenAt }, archetypeId = arch
            )
        }
        return (fromJournal + fromLedger).sortedWith(
            compareByDescending<Pattern> { it.recurring }.thenByDescending { it.open }.thenByDescending { it.totalOccurrences }
        )
    }

    /**
     * Weekly new occurrences for [key] over the [WEEKS] weeks ending with [currentWeek] (a Monday epoch day), from the
     * stored running totals. A week counts only when it and an earlier week are stored; a gap (weeks without the app)
     * is credited to the next stored week, which is what the totals can tell. Totals that went down count as 0.
     */
    fun trend(key: String, log: List<MistakeWeekLog.Row>, currentWeek: Long): Trend {
        val totals = log.filter { it.key == key }.associate { it.weekStart to it.totalOccurrences }.toSortedMap()
        val weeks = (WEEKS - 1 downTo 0).map { currentWeek - 7L * it }
        val weekly = weeks.map { w ->
            val now = totals[w] ?: return@map null
            val prev = totals.headMap(w).values.lastOrNull() ?: return@map null
            (now - prev).coerceAtLeast(0)
        }
        val known = weekly.filterNotNull()
        val recent = weekly.takeLast(2).sumOf { it ?: 0 }
        val before = weekly.dropLast(2).takeLast(2).sumOf { it ?: 0 }
        val verdict = when {
            known.size < MIN_WEEKS_FOR_VERDICT - 1 -> Verdict.NOT_ENOUGH_WEEKS
            recent == 0 && before == 0 -> Verdict.QUIET
            recent < before -> Verdict.SHRINKING
            recent > before -> Verdict.GROWING
            else -> Verdict.STEADY
        }
        return Trend(key, weekly, recent, before, verdict)
    }

    /** One honest German line for a trend: counts, not a promise. */
    fun sentence(t: Trend): String = when (t.verdict) {
        Verdict.NOT_ENOUGH_WEEKS -> "Verlauf startet: nach vier Wochen mit der App kann Sonare sagen, ob das Muster seltener wird."
        Verdict.QUIET -> "In den letzten vier Wochen nicht mehr aufgetreten."
        Verdict.SHRINKING -> "Wird seltener: zuletzt ${t.recent}× in zwei Wochen, davor ${t.before}×."
        Verdict.GROWING -> "Kommt häufiger: zuletzt ${t.recent}× in zwei Wochen, davor ${t.before}×."
        Verdict.STEADY -> "Gleich häufig: ${t.recent}× in den letzten zwei Wochen wie davor."
    }
}

/**
 * `progress/mistake_weeks.tsv`: one line per week and pattern, `weekStart \t key \t totalOccurrences \t open`.
 * [record] replaces the current week's lines, so calling it every app start keeps one snapshot per week (the last one).
 * Lives in `filesDir/progress`, which is in the backup (BackupScope.OPTIONAL_FILE_DIRS) and in the wipe.
 */
class MistakeWeekLog(private val dir: File) {
    data class Row(val weekStart: Long, val key: String, val totalOccurrences: Int, val open: Int)

    private val file get() = File(dir, FILE_NAME)

    fun load(): List<Row> = synchronized(lock) {
        runCatching {
            if (!file.exists()) return@runCatching emptyList<Row>()
            file.readLines().mapNotNull { parse(it) }
        }.getOrDefault(emptyList())
    }

    fun record(weekStart: Long, patterns: List<MistakeTrends.Pattern>) {
        synchronized(lock) {
            runCatching {
                dir.mkdirs()
                val kept = (if (file.exists()) file.readLines().mapNotNull { parse(it) } else emptyList())
                    .filter { it.weekStart != weekStart && it.weekStart >= weekStart - 7L * KEEP_WEEKS }
                val now = patterns.map { Row(weekStart, it.key, it.totalOccurrences, it.open) }
                val text = (kept + now).sortedWith(compareBy({ it.weekStart }, { it.key }))
                    .joinToString("") { "${it.weekStart}\t${it.key}\t${it.totalOccurrences}\t${it.open}\n" }
                val tmp = File(dir, "$FILE_NAME.tmp")
                tmp.writeText(text)
                if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
            }
        }
    }

    private fun parse(line: String): Row? {
        val p = line.split('\t')
        if (p.size != 4) return null
        val w = p[0].toLongOrNull() ?: return null
        if (p[1].isBlank()) return null
        return Row(w, p[1], p[2].toIntOrNull() ?: return null, p[3].toIntOrNull() ?: return null)
    }

    companion object {
        const val FILE_NAME = "mistake_weeks.tsv"
        const val KEEP_WEEKS = 104
        private val lock = Any()
    }
}
