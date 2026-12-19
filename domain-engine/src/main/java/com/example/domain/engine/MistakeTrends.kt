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
    /** Four comparable past intervals: the running week never decides a verdict. */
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

    /** Differences require adjacent saved snapshots with nondecreasing running totals. */
    fun trend(key: String, log: List<MistakeWeekLog.Row>, currentWeek: Long): Trend {
        val totals = log.filter { it.key == key }.associate { it.weekStart to it.totalOccurrences }
        val weeks = (WEEKS - 1 downTo 0).map { currentWeek - 7L * it }
        val weekly = weeks.map { w ->
            val now = totals[w] ?: return@map null
            val prev = totals[w - 7L] ?: return@map null
            if (now < prev) null else now - prev
        }
        val comparable = weekly.dropLast(1).takeLast(MIN_WEEKS_FOR_VERDICT)
        if (comparable.size != MIN_WEEKS_FOR_VERDICT || comparable.any { it == null }) {
            return Trend(key, weekly, 0, 0, Verdict.NOT_ENOUGH_WEEKS)
        }
        val counted = comparable.filterNotNull()
        val recent = counted.takeLast(2).sum()
        val before = counted.take(2).sum()
        val verdict = when {
            recent == 0 && before == 0 -> Verdict.QUIET
            recent < before -> Verdict.SHRINKING
            recent > before -> Verdict.GROWING
            else -> Verdict.STEADY
        }
        return Trend(key, weekly, recent, before, verdict)
    }

    /** Describes only differences between saved counters, not activity or mastery. */
    fun sentence(t: Trend): String = when (t.verdict) {
        Verdict.NOT_ENOUGH_WEEKS -> "Noch kein Vergleich. Es fehlen lückenlose Wochenstände."
        Verdict.QUIET -> "Zwischen den verglichenen Wochenständen wurde kein neuer Fall gezählt."
        Verdict.SHRINKING -> "Seltener gezählt: zuletzt ${t.recent}×, davor ${t.before}×."
        Verdict.GROWING -> "Häufiger gezählt: zuletzt ${t.recent}×, davor ${t.before}×."
        Verdict.STEADY -> "Gleich oft gezählt: jeweils ${t.recent}×."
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

    fun load(): List<Row> = runCatching { loadChecked() }.getOrDefault(emptyList())

    fun loadChecked(): List<Row> = synchronized(lock) {
        if (!file.exists()) emptyList() else file.readLines().filter(String::isNotBlank).map {
            parse(it) ?: throw java.io.IOException("Unreadable saved week")
        }
    }

    fun record(weekStart: Long, patterns: List<MistakeTrends.Pattern>) {
        runCatching { recordChecked(weekStart, patterns) }
    }

    /** Same-directory replacement. A failed commit leaves the previous observations in place. */
    fun recordChecked(weekStart: Long, patterns: List<MistakeTrends.Pattern>) = synchronized(lock) {
        if (!dir.isDirectory && !dir.mkdirs()) throw java.io.IOException("Cannot create progress directory")
        val kept = loadChecked().filter { it.weekStart != weekStart && it.weekStart >= weekStart - 7L * KEEP_WEEKS }
        val now = patterns.map { Row(weekStart, it.key, it.totalOccurrences, it.open) }
        val text = (kept + now).sortedWith(compareBy({ it.weekStart }, { it.key }))
            .joinToString("") { "${it.weekStart}\t${it.key}\t${it.totalOccurrences}\t${it.open}\n" }
        val tmp = File(dir, "$FILE_NAME.tmp")
        try {
            tmp.writeText(text)
            if (!tmp.renameTo(file)) throw java.io.IOException("Could not save week")
        } finally { if (tmp.exists()) tmp.delete() }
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
