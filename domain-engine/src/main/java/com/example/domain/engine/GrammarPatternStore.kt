package com.example.domain.engine

import java.io.File
import java.io.IOException

/**
 * File-backed grammar-pattern card states (8 Dec 2026, Claude Code). Lives in `filesDir/fsrs/grammar_patterns.tsv`,
 * i.e. inside the directory that backup and "Alle Lerndaten löschen" already cover (BackupScope.FILE_DIRS), so no
 * scope change is needed. Pure JVM, no Room migration. Each review also goes to [reviewObserver], which in the app is
 * `FsrsPersonalizationStore.appendReview`, so grammar reviews join the same observation stream as vocabulary.
 */
class GrammarPatternStore(
    private val dir: File,
    private val reviewObserver: ((cardId: String, timeMs: Long, grade: Int) -> Unit)? = null
) {
    private val lock: Any = lockFor(dir)
    private val file get() = File(dir, FILE_NAME)

    fun load(): Map<String, GrammarCardState> = synchronized(lock) {
        if (!file.exists()) return emptyMap()
        val out = linkedMapOf<String, GrammarCardState>()
        file.readLines().forEach { line ->
            val p = line.split('\t')
            if (p.size != 7) return@forEach
            val id = p[0]
            if (GrammarPatternCatalog.byId(id) == null) return@forEach
            val st = p[1].toFloatOrNull(); val d = p[2].toFloatOrNull()
            val last = p[3].toLongOrNull(); val due = p[4].toLongOrNull()
            val n = p[5].toIntOrNull(); val lap = p[6].toIntOrNull()
            if (st == null || d == null || last == null || due == null || n == null || lap == null) return@forEach
            out[id] = GrammarCardState(id, st, d, last, due, n, lap)
        }
        out
    }

    /**
     * Records one round for [patternId]: [correct] of [total] answers right. Returns the new state, or null when
     * [total] is 0 or the pattern is not in the catalogue (nothing is written then).
     */
    fun recordRound(
        patternId: String,
        correct: Int,
        total: Int,
        nowMs: Long,
        targetRetention: Float = 0.90f,
        weights: FsrsWeights = FsrsWeights.DEFAULT
    ): GrammarCardState? {
        val pattern = GrammarPatternCatalog.byId(patternId) ?: return null
        val grade = GrammarPatternScheduler.gradeForRound(correct, total) ?: return null
        return commitReviewedPatterns(mapOf(pattern to grade), nowMs, targetRetention, weights)[patternId]
    }

    /** Save all patterns in a finished round in one replacement, before notifying observers. */
    fun recordRoundBatch(
        tally: Map<String, Pair<Int, Int>>,
        nowMs: Long,
        targetRetention: Float = 0.90f,
        weights: FsrsWeights = FsrsWeights.DEFAULT,
    ): Map<String, GrammarCardState> {
        require(tally.isNotEmpty())
        val grades = tally.entries.associate { (id, count) ->
            val pattern = requireNotNull(GrammarPatternCatalog.byId(id))
            require(count.first in 0..count.second)
            pattern to requireNotNull(GrammarPatternScheduler.gradeForRound(count.first, count.second))
        }
        return commitReviewedPatterns(grades, nowMs, targetRetention, weights)
    }

    private fun commitReviewedPatterns(
        grades: Map<GrammarPattern, Int>, nowMs: Long, targetRetention: Float, weights: FsrsWeights,
    ): Map<String, GrammarCardState> {
        val next = synchronized(lock) {
            val states = load().toMutableMap()
            val updated = grades.entries.associate { (pattern, grade) ->
                pattern.id to GrammarPatternScheduler.review(states[pattern.id], pattern.id, grade, nowMs, targetRetention, weights)
            }
            states.putAll(updated)
            if (!dir.isDirectory && !dir.mkdirs()) throw IOException("Grammar state directory unavailable")
            val tmp = File(dir, "$FILE_NAME.tmp")
            try {
                tmp.writeText(states.values.joinToString("\n", postfix = "\n") {
                    "${it.patternId}\t${it.stabilityDays}\t${it.difficulty}\t${it.lastReviewedMs}\t${it.dueMs}\t${it.reviews}\t${it.lapses}"
                })
                if (!tmp.renameTo(file)) throw IOException("Grammar state could not be replaced")
            } finally {
                if (tmp.isFile) tmp.delete()
            }
            updated
        }
        grades.forEach { (pattern, grade) ->
            try { reviewObserver?.invoke(pattern.cardId, nowMs, grade) } catch (_: Exception) {}
        }
        return next
    }

    companion object {
        const val FILE_NAME = "grammar_patterns.tsv"
        private val locks = HashMap<String, Any>()
        private fun lockFor(dir: File): Any = synchronized(locks) { locks.getOrPut(dir.absolutePath) { Any() } }
    }
}
