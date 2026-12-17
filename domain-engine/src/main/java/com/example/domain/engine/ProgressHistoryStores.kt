package com.example.domain.engine

import java.io.File
import java.util.TimeZone
import java.util.concurrent.Executors

/**
 * Small append-only history files behind the "Verlauf" charts (8 Dec 2026). Plain text, one line per event, under
 * `filesDir/progress/`. Not part of the backup scope on purpose (see docs/instinct/2026-12-07-claude-code-checklist.md), but
 * "Alle Lerndaten löschen" removes the folder. Every call is guarded: a broken file never breaks playback or placement.
 */
class ListeningTimeStore(private val dir: File) {
    private val file get() = File(dir, "listening_seconds.tsv")

    /** Appends [seconds] of playback to [epochDay]. Values under one second are ignored. */
    fun add(epochDay: Long, seconds: Long) {
        if (seconds < 1) return
        synchronized(lockFor(dir)) {
            runCatching {
                dir.mkdirs()
                file.appendText("$epochDay\t$seconds\n")
                if (file.length() > COMPACT_BYTES) compact()
            }
        }
    }

    /** One entry per day (lines of the same day are summed), oldest first. Malformed lines are skipped. */
    fun load(): List<ProgressSeries.DayAmount> = synchronized(lockFor(dir)) {
        runCatching { read() }.getOrDefault(emptyList())
    }

    private fun read(): List<ProgressSeries.DayAmount> {
        if (!file.exists()) return emptyList()
        val sums = java.util.TreeMap<Long, Long>()
        file.forEachLine { line ->
            val p = line.split('\t')
            if (p.size != 2) return@forEachLine
            val d = p[0].toLongOrNull() ?: return@forEachLine
            val s = p[1].toLongOrNull() ?: return@forEachLine
            if (s > 0) sums[d] = (sums[d] ?: 0L) + s
        }
        return sums.map { (d, s) -> ProgressSeries.DayAmount(d, s) }
    }

    /** Rewrites the file as one line per day, atomically (temp file, then rename). Totals do not change. */
    private fun compact() {
        val merged = read().joinToString("") { "${it.epochDay}\t${it.seconds}\n" }
        val tmp = File(dir, "listening_seconds.tsv.tmp")
        tmp.writeText(merged)
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    private companion object {
        const val COMPACT_BYTES = 64 * 1024L
        val locks = HashMap<String, Any>()
        fun lockFor(dir: File): Any = synchronized(locks) { locks.getOrPut(dir.absolutePath) { Any() } }
    }
}

/**
 * Append-only list of the learner's placement estimates (theta on the placement's logit scale, "Schätzung"). One line per
 * finished adaptive placement; nothing is back-filled, so the first point is the first placement made after this existed.
 */
class LevelHistoryStore(private val dir: File) {
    private val file get() = File(dir, "level_history.tsv")

    fun append(timeMs: Long, theta: Double, standardError: Double, bandLabelDe: String, calibrated: Boolean, completionId: String? = null, coverageKey: String? = null) {
        if (!theta.isFinite() || !standardError.isFinite()) return
        synchronized(lockFor(dir)) {
            runCatching {
                dir.mkdirs()
                if (completionId != null && file.exists() && file.useLines { lines ->
                        lines.any { it.split('\t').getOrNull(5) == completionId }
                    }) return@runCatching
                val label = bandLabelDe.replace('\t', ' ').replace('\n', ' ')
                file.appendText("$timeMs\t$theta\t$standardError\t$label\t${if (calibrated) 1 else 0}" +
                    (if (completionId != null || coverageKey != null) "\t${completionId.orEmpty()}" else "") +
                    (coverageKey?.let { "\t$it" } ?: "") + "\n")
                if (file.length() > MAX_BYTES) {
                    val kept = file.readLines().takeLast(KEEP_LINES)
                    val tmp = File(dir, "level_history.tsv.tmp")
                    tmp.writeText(kept.joinToString("\n", postfix = "\n"))
                    if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
                }
            }
        }
    }

    /** Oldest first. Malformed lines are skipped. */
    fun load(): List<ProgressSeries.LevelMeasurement> = synchronized(lockFor(dir)) {
        runCatching {
            if (!file.exists()) return@runCatching emptyList<ProgressSeries.LevelMeasurement>()
            file.readLines().mapNotNull { line ->
                val p = line.split('\t')
                if (p.size !in 5..7) return@mapNotNull null
                val t = p[0].toLongOrNull() ?: return@mapNotNull null
                val th = p[1].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null
                val se = p[2].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null
                ProgressSeries.LevelMeasurement(t, th, se, p[3], p[4] == "1", p.getOrNull(6)?.takeIf { it.isNotBlank() })
            }.sortedBy { it.timeMs }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val MAX_BYTES = 32 * 1024L
        const val KEEP_LINES = 200
        val locks = HashMap<String, Any>()
        fun lockFor(dir: File): Any = synchronized(locks) { locks.getOrPut(dir.absolutePath) { Any() } }
    }
}

/**
 * Turns "is playing" changes of any player into seconds per local day. Wall-clock between start and stop, so pauses,
 * buffering stalls the player reports as not playing, and background time with the player stopped are not counted.
 * One running stretch per [source]; a stretch longer than [MAX_STRETCH_MS] (a missed stop event) is capped.
 * A stretch is attributed to the day it ended on; a stretch across midnight is not split.
 */
class ListeningRecorder(
    private val sink: (epochDay: Long, seconds: Long) -> Unit,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val zone: () -> TimeZone = { TimeZone.getDefault() }
) {
    private val started = HashMap<String, Long>()

    @Synchronized
    fun onPlayingChanged(source: String, playing: Boolean) {
        val now = clock()
        if (playing) {
            if (!started.containsKey(source)) started[source] = now
            return
        }
        val from = started.remove(source) ?: return
        val ms = (now - from).coerceIn(0L, MAX_STRETCH_MS)
        val seconds = (ms + 500) / 1000
        if (seconds > 0) sink(ProgressSeries.epochDay(now, zone()), seconds)
    }

    companion object {
        const val MAX_STRETCH_MS = 3L * 60 * 60 * 1000
    }
}

/**
 * Process-wide entry point the players call. [attach] once with `filesDir` (idempotent); until then calls are ignored, so a
 * player in a unit test or a preview never touches disk. Writes go through one background thread.
 */
object ListeningTime {
    @Volatile private var recorder: ListeningRecorder? = null
    @Volatile private var attachedTo: String? = null
    private val writer by lazy { Executors.newSingleThreadExecutor { r -> Thread(r, "listening-time").apply { isDaemon = true } } }

    fun progressDir(filesDir: File): File = File(filesDir, "progress")

    @Synchronized
    fun attach(filesDir: File) {
        val dir = progressDir(filesDir)
        if (attachedTo == dir.absolutePath) return
        val store = ListeningTimeStore(dir)
        recorder = ListeningRecorder(sink = { day, sec -> writer.execute { store.add(day, sec) } })
        attachedTo = dir.absolutePath
    }

    fun setPlaying(source: String, playing: Boolean) {
        runCatching { recorder?.onPlayingChanged(source, playing) }
    }
}
