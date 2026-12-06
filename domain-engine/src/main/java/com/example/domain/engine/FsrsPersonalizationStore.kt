package com.example.domain.engine

import java.io.File

/**
 * File-backed review log + FSRS weight store (7 Dec 2026, Instinct). Pure JVM, so it is
 * unit-testable; no Room schema change. Keeps the CURRENT and PREVIOUS weights so a
 * learner-visible rollback is one call. All methods are safe to call from any thread.
 */
class FsrsPersonalizationStore(private val dir: File) {
    private val lock = Any()
    private val log get() = File(dir, "fsrs_review_log.tsv")
    private val cur get() = File(dir, "fsrs_weights_current.txt")
    private val prev get() = File(dir, "fsrs_weights_previous.txt")

    fun appendReview(cardId: String, timeMs: Long, grade: Int) { synchronized(lock) {
        dir.mkdirs()
        val id = cardId.replace('\t', ' ').replace('\n', ' ')
        log.appendText("$id\t$timeMs\t${grade.coerceIn(1, 4)}\n")
        if (log.length() > MAX_BYTES) {
            val kept = log.readLines().takeLast(KEEP_LINES)
            log.writeText(kept.joinToString("\n", postfix = "\n"))
        }
    } }

    fun loadReviews(): List<FsrsPersonalizer.Review> = synchronized(lock) {
        if (!log.exists()) return emptyList()
        log.readLines().mapNotNull { line ->
            val p = line.split('\t')
            if (p.size != 3) return@mapNotNull null
            val t = p[1].toLongOrNull() ?: return@mapNotNull null
            val g = p[2].toIntOrNull() ?: return@mapNotNull null
            FsrsPersonalizer.Review(p[0], t, g)
        }
    }

    fun currentWeights(): FsrsWeights = read(cur) ?: FsrsWeights.DEFAULT
    fun previousWeights(): FsrsWeights? = read(prev)

    /** Stores [w] as current and keeps the old current as previous (rollback target). */
    fun saveAccepted(w: FsrsWeights) { synchronized(lock) {
        dir.mkdirs()
        write(prev, currentWeights())
        write(cur, w)
    } }

    /** Restores the previous weights; returns false when there is nothing to roll back to. */
    fun rollback(): Boolean = synchronized(lock) {
        val p = read(prev) ?: return false
        write(cur, p)
        prev.delete()
        true
    }

    /** One personalisation pass; returns the fitter's verdict (also when rejected). */
    fun runPersonalization(): FsrsPersonalizer.Result {
        val reviews = loadReviews()
        val result = FsrsPersonalizer.personalize(reviews, currentWeights())
        if (result.accepted) saveAccepted(result.weights)
        return result
    }

    private fun write(f: File, w: FsrsWeights) {
        f.writeText(listOf(w.initS1, w.initS2, w.initS3, w.initS4, w.growth, w.lapseFactor, w.hardPenalty, w.easyBonus).joinToString(","))
    }

    private fun read(f: File): FsrsWeights? = synchronized(lock) {
        if (!f.exists()) return null
        val v = f.readText().trim().split(',').mapNotNull { it.toFloatOrNull() }
        if (v.size != 8 || v.any { it.isNaN() || it <= 0f }) return null
        FsrsWeights(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7])
    }

    private companion object {
        const val MAX_BYTES = 400_000L
        const val KEEP_LINES = 4000
    }
}
