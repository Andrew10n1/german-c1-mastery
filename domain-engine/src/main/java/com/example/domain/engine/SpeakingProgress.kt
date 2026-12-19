package com.example.domain.engine

import java.io.File
import java.util.TimeZone

/**
 * "Sprechen im Verlauf" (9 Dec 2026): per-attempt speaking measures aggregated into weekly trends. Pure and deterministic;
 * every number is computed on the device from what the recogniser returned for a Nachsprechen or Nacherzählen attempt
 * ([WordAlignment.Report], [RetellDelivery.Result]). No AI score is used and nothing here is a CEFR level or a grade.
 *
 * Dimensions are the measurable counterparts of a CEFR speaking rubric; Kohärenz (coherence) is deliberately not tracked
 * because nothing the app produces measures it without a model. Pausenanteil is not tracked either: the recogniser only
 * reports the speaking time, not pauses.
 */
object SpeakingProgress {
    const val MIN_ATTEMPTS = 3
    const val MIN_WEEKS = 2
    const val TREND_WINDOW_DAYS = 28
    private const val DAY_MS = ProgressSeries.DAY_MS

    enum class Kind(val code: String) { SHADOWING("S"), RETELL("R") }

    /** Keep the pronunciation column for legacy file format only; no stored source can support it. */
    enum class Dimension(
        val labelDe: String,
        val unitDe: String,
        val measured: Boolean,
        /** null = neither direction is "better" (tempo). */
        val higherIsBetter: Boolean?,
        val trendThreshold: Double,
        val hintDe: String
    ) {
        ACCURACY("Genauigkeit", "%", true, true, 5.0, "Anteil der Vorlagen- bzw. Schlüsselwörter, die die Spracherkennung genau so verstanden hat."),
        PRONUNCIATION("Aussprache", "%", false, true, 5.0, "Für den Verlauf fehlt eine belastbare Lautmessung. Erkannte Wörter sind keine Aussprachebewertung."),
        TEMPO("Tempo", "Wörter/Min", true, null, 10.0, "Nacherzählen: gesprochene Wörter pro gemessener Sprechminute."),
        FILLERS("Füllwörter", "pro 100 Wörter", true, false, 1.0, "Nacherzählen: erkannte Füllwörter (äh, ähm, also …) je 100 Wörter."),
        RANGE("Wortvielfalt", "verschiedene Wörter", true, true, 5.0, "Nacherzählen: Anzahl verschiedener Wörter in der Nacherzählung.")
    }

    /** One finished attempt. [values] holds only the dimensions that could be measured for it. */
    data class Attempt(val timeMs: Long, val kind: Kind, val key: String, val values: Map<Dimension, Double>)

    enum class Direction { UP, DOWN, FLAT }

    data class DimensionTrend(
        val dimension: Dimension,
        val series: ProgressSeries.Series,
        val attempts: Int,
        /** Mean over the last [TREND_WINDOW_DAYS] days, null when under [MIN_ATTEMPTS] attempts there. */
        val recentMean: Double?,
        val direction: Direction?,
        val delta: Double?
    )

    data class Summary(val totalAttempts: Int, val dimensions: List<DimensionTrend>) {
        val enough: Boolean get() = totalAttempts >= MIN_ATTEMPTS
    }

    private fun pct(n: Int, d: Int): Double? = if (d <= 0) null else n * 100.0 / d

    /**
     * Shadowing. Null when nothing was recognised at all (far more likely a microphone problem than a real result; the
     * Fehler-Journal makes the same call).
     */
    fun fromShadowing(timeMs: Long, key: String, r: WordAlignment.Report): Attempt? {
        if (r.entries.isEmpty() || r.missed.size == r.entries.size) return null
        val exact = r.hit.size
        val unclear = r.unclear.size
        val v = mutableMapOf<Dimension, Double>()
        pct(exact + unclear, r.entries.size)?.let { v[Dimension.ACCURACY] = it }
        return Attempt(timeMs, Kind.SHADOWING, key, v)
    }

    /** Retelling. Null under 10 spoken words (too little to measure anything). */
    fun fromRetell(timeMs: Long, key: String, r: WordAlignment.Report, d: RetellDelivery.Result, spoken: String): Attempt? {
        if (r.entries.isEmpty() || d.words < MIN_RETELL_WORDS) return null
        val v = mutableMapOf<Dimension, Double>()
        pct(r.entries.size - r.missed.size, r.entries.size)?.let { v[Dimension.ACCURACY] = it }
        d.wordsPerMinute?.let { v[Dimension.TEMPO] = it.toDouble() }
        v[Dimension.FILLERS] = d.fillers.size * 100.0 / d.words
        v[Dimension.RANGE] = WordAlignment.words(spoken).toSet().size.toDouble()
        return Attempt(timeMs, Kind.RETELL, key, v)
    }
    private const val MIN_RETELL_WORDS = 10

    private fun mean(xs: List<Double>) = xs.sum() / xs.size

    fun series(attempts: List<Attempt>, dim: Dimension, nowMs: Long, tz: TimeZone, weeks: Int = ProgressSeries.DEFAULT_WEEKS): ProgressSeries.Series {
        val with = attempts.mapNotNull { a -> trustedValue(a, dim)?.let { a.timeMs to it } }
        if (with.isEmpty()) return ProgressSeries.Series(ProgressSeries.State.NO_DATA, emptyList(), "Noch keine Versuche mit dieser Messung.")
        val starts = ProgressSeries.weekStarts(nowMs, tz, weeks)
        val byWeek = with.groupBy { ProgressSeries.weekStart(ProgressSeries.epochDay(it.first, tz)) }
        val points = starts.map { s -> byWeek[s]?.let { l -> ProgressSeries.WeekPoint(s, mean(l.map { it.second }), l.size) } ?: ProgressSeries.WeekPoint(s, null, 0) }
        val filled = points.count { it.value != null }
        return if (with.size >= MIN_ATTEMPTS && filled >= MIN_WEEKS) {
            ProgressSeries.Series(ProgressSeries.State.OK, points, "Wochenmittel aus ${with.size} Versuchen; Wochen ohne Versuch bleiben leer.")
        } else {
            ProgressSeries.Series(ProgressSeries.State.NOT_ENOUGH, points,
                "Zu wenig Daten: ${with.size} Versuch(e) in $filled Woche(n). Ab $MIN_ATTEMPTS Versuchen in $MIN_WEEKS Wochen zeige ich den Verlauf.")
        }
    }

    fun summarize(attempts: List<Attempt>, nowMs: Long, tz: TimeZone): Summary {
        val window = TREND_WINDOW_DAYS * DAY_MS
        val dims = Dimension.entries.map { dim ->
            val all = attempts.mapNotNull { a -> trustedValue(a, dim)?.let { a.timeMs to it } }
            val recent = all.filter { it.first in (nowMs - window)..nowMs }.map { it.second }
            val prior = all.filter { it.first in (nowMs - 2 * window) until (nowMs - window) }.map { it.second }
            val recentMean = if (recent.size >= MIN_ATTEMPTS) mean(recent) else null
            val delta = if (recentMean != null && prior.size >= MIN_ATTEMPTS) recentMean - mean(prior) else null
            val dir = delta?.let { when { it >= dim.trendThreshold -> Direction.UP; it <= -dim.trendThreshold -> Direction.DOWN; else -> Direction.FLAT } }
            DimensionTrend(dim, series(attempts, dim, nowMs, tz), all.size, recentMean, dir, delta)
        }
        return Summary(attempts.size, dims)
    }

    private fun trustedValue(a: Attempt, dim: Dimension): Double? =
        if (dim == Dimension.PRONUNCIATION) null else a.values[dim]

    val EMPTY = Summary(0, emptyList())
}

/**
 * Append-only speaking attempts under `filesDir/progress/speaking_attempts.tsv`: key, timeMs, kind, then one column per
 * [SpeakingProgress.Dimension] ("-" = not measured). Same folder and rules as [ListeningTimeStore]: wiped with "Alle
 * Lerndaten löschen", not in the backup scope. A key already stored is not appended again (screen rotation re-runs effects).
 */
class SpeakingAttemptStore(private val dir: File) {
    private val file get() = File(dir, "speaking_attempts.tsv")

    fun append(a: SpeakingProgress.Attempt) {
        if (a.values.isEmpty() || a.key.isBlank()) return
        synchronized(lockFor(dir)) {
            runCatching {
                dir.mkdirs()
                if (file.exists() && file.readLines().takeLast(DEDUPE_LINES).any { it.substringBefore('\t') == a.key.cleanKey() }) return@runCatching
                val cols = SpeakingProgress.Dimension.entries.joinToString("\t") { d -> a.values[d]?.takeIf { d != SpeakingProgress.Dimension.PRONUNCIATION && it.isFinite() }?.toString() ?: "-" }
                file.appendText("${a.key.cleanKey()}\t${a.timeMs}\t${a.kind.code}\t$cols\n")
                if (file.length() > MAX_BYTES) {
                    val kept = file.readLines().takeLast(KEEP_LINES)
                    val tmp = File(dir, "speaking_attempts.tsv.tmp")
                    tmp.writeText(kept.joinToString("\n", postfix = "\n"))
                    if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
                }
            }
        }
    }

    /** Oldest first. Malformed lines are skipped. */
    fun load(): List<SpeakingProgress.Attempt> = synchronized(lockFor(dir)) {
        runCatching {
            if (!file.exists()) return@runCatching emptyList<SpeakingProgress.Attempt>()
            val dims = SpeakingProgress.Dimension.entries
            file.readLines().mapNotNull { line ->
                val p = line.split('\t')
                if (p.size != 3 + dims.size) return@mapNotNull null
                val t = p[1].toLongOrNull() ?: return@mapNotNull null
                val kind = SpeakingProgress.Kind.entries.firstOrNull { it.code == p[2] } ?: return@mapNotNull null
                val values = dims.indices.mapNotNull { i -> p[3 + i].toDoubleOrNull()?.takeIf { dims[i] != SpeakingProgress.Dimension.PRONUNCIATION && it.isFinite() }?.let { dims[i] to it } }.toMap()
                if (values.isEmpty()) null else SpeakingProgress.Attempt(t, kind, p[0], values)
            }.sortedBy { it.timeMs }
        }.getOrDefault(emptyList())
    }

    private fun String.cleanKey() = replace('\t', ' ').replace('\n', ' ')

    private companion object {
        const val MAX_BYTES = 200 * 1024L
        const val KEEP_LINES = 1500
        const val DEDUPE_LINES = 100
        val locks = HashMap<String, Any>()
        fun lockFor(dir: File): Any = synchronized(locks) { locks.getOrPut(dir.absolutePath) { Any() } }
    }
}
