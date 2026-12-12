package com.example.domain.engine

import java.io.File

/**
 * File-backed review log + FSRS weight store (7 Dec 2026, Instinct). Pure JVM, so it is
 * unit-testable; no Room schema change. Keeps the CURRENT and PREVIOUS weights so a
 * learner-visible rollback is one call. All methods are safe to call from any thread.
 */
class FsrsPersonalizationStore(private val dir: File) {
    // One lock per directory for the whole process: the ViewModel and the 24 h worker each build
    // their own store over the same folder, so a per-instance lock did not protect anything.
    private val lock: Any = lockFor(dir)
    private val log get() = File(dir, "fsrs_review_log.tsv")
    private val cur get() = File(dir, "fsrs_weights_current.txt")
    private val prev get() = File(dir, "fsrs_weights_previous.txt")
    // Fit records (M3 follow-up, 7 Dec 2026): the last pass, and the accepted fit behind the
    // current / previous weights, so the learner-visible status can state facts.
    private val lastFit get() = File(dir, "fsrs_fit_last.txt")
    private val activeFit get() = File(dir, "fsrs_fit_active.txt")
    private val prevActiveFit get() = File(dir, "fsrs_fit_active_previous.txt")
    private val pausedMarker get() = File(dir, "fsrs_personalization_paused")

    fun appendReview(cardId: String, timeMs: Long, grade: Int) { synchronized(lock) {
        dir.mkdirs()
        val id = cardId.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')
        // Bug sweep 12 Dec 2026 (BA-19): a kill mid-append can leave the last line without its newline; the next record
        // was glued onto it and both reviews were lost. Start on a fresh line in that case.
        val torn = log.length() > 0 && java.io.RandomAccessFile(log, "r").use { f -> f.seek(f.length() - 1); f.read() != '\n'.code }
        log.appendText((if (torn) "\n" else "") + "$id\t$timeMs\t${grade.coerceIn(1, 4)}\n")
        if (log.length() > MAX_BYTES) {
            val kept = log.readLines().takeLast(KEEP_LINES)
            writeAtomic(log, kept.joinToString("\n", postfix = "\n"))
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

    /**
     * Stores [w] as current and keeps the old current as previous (rollback target). [fit], when
     * given, is the accepted fit record behind [w]; it is kept alongside the weights.
     */
    fun saveAccepted(w: FsrsWeights, fit: FsrsFitRecord? = null) { synchronized(lock) {
        dir.mkdirs()
        write(prev, currentWeights())
        write(cur, w)
        moveFile(activeFit, prevActiveFit)
        if (fit != null) activeFit.writeText(fit.encode())
    } }

    /** Restores the previous weights; returns false when there is nothing to roll back to. */
    fun rollback(): Boolean = synchronized(lock) {
        val p = read(prev) ?: return false
        write(cur, p)
        prev.delete()
        moveFile(prevActiveFit, activeFit)
        true
    }

    /**
     * Learner-initiated reset to the standard weights. The review log is untouched. The fitted
     * weights are kept as the rollback target (so [rollback] undoes a reset), and further fitting
     * is paused until [setPaused] (false): otherwise the daily pass would re-fit from the same log
     * and silently undo the reset. Returns false when the standard weights are already active.
     */
    fun resetToDefaults(): Boolean = synchronized(lock) {
        val now = currentWeights()
        if (now == FsrsWeights.DEFAULT) return false
        dir.mkdirs()
        write(prev, now)
        moveFile(activeFit, prevActiveFit)
        cur.delete()
        pausedMarker.writeText("1")
        true
    }

    fun isPaused(): Boolean = synchronized(lock) { pausedMarker.exists() }

    fun setPaused(paused: Boolean) { synchronized(lock) {
        if (paused) { dir.mkdirs(); pausedMarker.writeText("1") } else pausedMarker.delete()
    } }

    /** One personalisation pass; returns the fitter's verdict (also when rejected). */
    fun runPersonalization(nowMs: Long = System.currentTimeMillis()): FsrsPersonalizer.Result {
        val reviews = loadReviews()
        val current = currentWeights()
        if (isPaused()) {
            return FsrsPersonalizer.Result(
                FsrsPersonalizer.stageFor(reviews.size), false, current, Double.NaN, Double.NaN,
                "paused by the learner: no fit"
            )
        }
        val result = FsrsPersonalizer.personalize(reviews, current)
        val record = FsrsFitRecord.from(result, nowMs)
        synchronized(lock) {
            dir.mkdirs()
            lastFit.writeText(record.encode())
        }
        if (result.accepted) saveAccepted(result.weights, record)
        return result
    }

    /** Facts for the learner-visible status surface (reads only; safe from any thread). */
    fun status(): FsrsPersonalizationStatus {
        val count = loadReviews().size
        return synchronized(lock) {
            FsrsPersonalizationStatus.build(
                reviewCount = count,
                currentWeights = currentWeights(),
                activeFit = readFit(activeFit),
                lastRun = readFit(lastFit),
                paused = pausedMarker.exists()
            )
        }
    }

    private fun readFit(f: File): FsrsFitRecord? =
        if (f.exists()) FsrsFitRecord.decode(f.readText()) else null

    /** Moves [from] over [to]; if [from] is absent, [to] is removed so the pair never goes stale. */
    private fun moveFile(from: File, to: File) {
        if (from.exists()) { to.writeText(from.readText()); from.delete() } else to.delete()
    }

    private fun write(f: File, w: FsrsWeights) {
        writeAtomic(f, FORMAT_PREFIX + listOf(w.initS1, w.initS2, w.initS3, w.initS4, w.growth, w.lapseFactor, w.hardPenalty, w.easyBonus).joinToString(","))
    }

    /** Writes to a temp file and renames it over [f], so a kill mid-write never leaves half a file. */
    private fun writeAtomic(f: File, text: String) {
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(f)) { f.writeText(text); tmp.delete() }
    }

    private fun read(f: File): FsrsWeights? = synchronized(lock) {
        if (!f.exists()) return null
        // 12 Dec 2026: weights fitted for the pre-FSRS-4.5 transition (no prefix) mean something else now;
        // they are ignored, so the learner falls back to the FSRS-4.5 defaults and re-fits from the same log.
        val text = f.readText().trim()
        if (!text.startsWith(FORMAT_PREFIX)) return null
        val v = text.removePrefix(FORMAT_PREFIX).split(',').mapNotNull { it.toFloatOrNull() }
        if (v.size != 8 || v.any { it.isNaN() || it <= 0f }) return null
        FsrsWeights(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7])
    }

    private companion object {
        private val locks = HashMap<String, Any>()
        fun lockFor(dir: File): Any = synchronized(locks) {
            locks.getOrPut(runCatching { dir.canonicalPath }.getOrDefault(dir.path)) { Any() }
        }
        /** Weight-file format: FSRS-4.5 parameters (12 Dec 2026). */
        const val FORMAT_PREFIX = "fsrs45:"
        const val MAX_BYTES = 400_000L
        const val KEEP_LINES = 4000
    }
}
