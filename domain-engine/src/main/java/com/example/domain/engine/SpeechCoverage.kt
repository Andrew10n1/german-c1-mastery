package com.example.domain.engine

import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * "Verstehen und Nachsprechen" (14 Dec 2026, owner decision): the only speaking-side measure next to the Check-in.
 *
 * Source: the learner's own Schnell-Hören and Hörbuch-Nachsprechen attempts. Each scored attempt stores how many words of
 * the model line the speech recogniser heard (`heard`) out of how many were scored (`total`). That is transcript coverage:
 * it says the recogniser could follow what was said, NOT how well it was pronounced (see GermanPhonemeAnalyzer: "Nur
 * Transkript-Abdeckung, keine Ausspracheevidenz"). Nothing here touches the network or the learner model.
 *
 * Honesty: the share is shown with a Wilson 80 % interval over the words. Two 28-day windows are compared, and a change
 * counts as real only when the two intervals do not overlap; otherwise it is called "im Rahmen der Messgenauigkeit".
 * Words from one learner's repeated attempts are not independent, so the interval is optimistic; the label says it is rough.
 */
object SpeechCoverage {
    const val Z80 = 1.2816
    const val WINDOW_DAYS = 28
    /** Below this many scored words a window gives no percentage at all. */
    const val MIN_WORDS = 30
    const val LABEL = "Verstehen und Nachsprechen"
    const val NOTE = "Transkript-Abdeckung, keine Ausspracheevidenz: das zeigt, wie viel die Spracherkennung von dir verstanden hat, " +
        "nicht deine Aussprache. Grobe Schätzung."
    private const val DAY_MS = 86_400_000L

    data class Attempt(val timeMs: Long, val heard: Int, val total: Int)

    /** Share of heard words in a window with its 80 % interval, all in whole percent. */
    data class Estimate(val percent: Int, val lowPercent: Int, val highPercent: Int, val words: Int, val attempts: Int)

    enum class Change { UP, DOWN, WITHIN_NOISE, NO_COMPARISON }

    data class Trend(val recent: Estimate?, val previous: Estimate?, val change: Change, val wordsRecent: Int, val attempts: Int)

    /** Wilson score interval for [heard] of [total]; null for total <= 0. */
    fun wilson(heard: Int, total: Int, z: Double = Z80): Pair<Double, Double>? {
        if (total <= 0) return null
        val h = heard.coerceIn(0, total)
        val n = total.toDouble()
        val p = h / n
        val z2 = z * z
        val denom = 1 + z2 / n
        val centre = (p + z2 / (2 * n)) / denom
        val half = z * sqrt(p * (1 - p) / n + z2 / (4 * n * n)) / denom
        return max(0.0, centre - half) to min(1.0, centre + half)
    }

    fun estimate(attempts: List<Attempt>): Estimate? {
        val heard = attempts.sumOf { it.heard.coerceAtLeast(0) }
        val total = attempts.sumOf { it.total.coerceAtLeast(0) }
        if (total < MIN_WORDS) return null
        val (lo, hi) = wilson(heard, total) ?: return null
        return Estimate(
            percent = Math.round(heard * 100.0 / total).toInt(),
            lowPercent = Math.floor(lo * 100).toInt(),
            highPercent = Math.ceil(hi * 100).toInt(),
            words = total,
            attempts = attempts.size
        )
    }

    /** Last 28 days against the 28 days before them. Attempts from the future are ignored. */
    fun trend(all: List<Attempt>, nowMs: Long): Trend {
        val valid = all.filter { it.total > 0 && it.timeMs <= nowMs }
        val cut = nowMs - WINDOW_DAYS * DAY_MS
        val recentList = valid.filter { it.timeMs > cut }
        val prevList = valid.filter { it.timeMs <= cut && it.timeMs > cut - WINDOW_DAYS * DAY_MS }
        val recent = estimate(recentList)
        val previous = estimate(prevList)
        val change = when {
            recent == null || previous == null -> Change.NO_COMPARISON
            recent.lowPercent > previous.highPercent -> Change.UP
            recent.highPercent < previous.lowPercent -> Change.DOWN
            else -> Change.WITHIN_NOISE
        }
        return Trend(recent, previous, change, recentList.sumOf { it.total }, recentList.size)
    }

    /** The compact row text, or null when the learner has no attempts at all in the last 56 days (nothing to say). */
    fun rowText(t: Trend): String? {
        val r = t.recent
        if (r == null) {
            if (t.attempts == 0) return null
            return "$LABEL: noch zu wenig für eine Aussage (${t.wordsRecent} von $MIN_WORDS Wörtern in 4 Wochen)."
        }
        val base = "$LABEL: ${r.percent} % der Wörter erkannt (${r.lowPercent} bis ${r.highPercent} %, ${r.words} Wörter)"
        val p = t.previous
        return when (t.change) {
            Change.UP -> "$base. Vor 4 Wochen ${p!!.percent} % (${p.lowPercent} bis ${p.highPercent} %): messbar höher."
            Change.DOWN -> "$base. Vor 4 Wochen ${p!!.percent} % (${p.lowPercent} bis ${p.highPercent} %): messbar niedriger."
            Change.WITHIN_NOISE -> "$base. Vor 4 Wochen ${p!!.percent} %: im Rahmen der Messgenauigkeit, kein sicherer Unterschied."
            Change.NO_COMPARISON -> "$base. Noch kein Vergleich mit den 4 Wochen davor."
        }
    }
}

/**
 * `progress/speech_coverage.tsv`: `timeMs \t source \t heard \t total`, one line per scored Nachsprechen attempt. Append-only,
 * compacted to the newest [KEEP_LINES] when large, in the backup with the rest of `progress/`. Every call is guarded.
 */
class SpeechCoverageStore(private val dir: File) {
    private val file get() = File(dir, FILE_NAME)

    fun append(timeMs: Long, source: String, heard: Int, total: Int) {
        if (total <= 0 || heard < 0 || heard > total) return
        val src = source.replace('\t', ' ').replace('\n', ' ')
        synchronized(lock) {
            runCatching {
                dir.mkdirs()
                file.appendText("$timeMs\t$src\t$heard\t$total\n")
                if (file.length() > MAX_BYTES) {
                    val kept = file.readLines().takeLast(KEEP_LINES)
                    val tmp = File(dir, "$FILE_NAME.tmp")
                    tmp.writeText(kept.joinToString("\n", postfix = "\n"))
                    if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
                }
            }
        }
    }

    fun load(): List<SpeechCoverage.Attempt> = synchronized(lock) {
        runCatching {
            if (!file.exists()) return@runCatching emptyList<SpeechCoverage.Attempt>()
            file.readLines().mapNotNull { line ->
                val p = line.split('\t')
                if (p.size != 4) return@mapNotNull null
                val t = p[0].toLongOrNull() ?: return@mapNotNull null
                val h = p[2].toIntOrNull() ?: return@mapNotNull null
                val n = p[3].toIntOrNull() ?: return@mapNotNull null
                if (n <= 0 || h < 0 || h > n) return@mapNotNull null
                SpeechCoverage.Attempt(t, h, n)
            }.sortedBy { it.timeMs }
        }.getOrDefault(emptyList())
    }

    companion object {
        const val FILE_NAME = "speech_coverage.tsv"
        private const val MAX_BYTES = 64 * 1024L
        private const val KEEP_LINES = 1500
        private val lock = Any()
    }
}
