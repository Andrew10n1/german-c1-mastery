package com.example.domain.engine

import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

/**
 * Before/after for repeated attempts at the same sentence (12 Dec 2026, speaking-feedback upgrade). Pure comparison plus a
 * small file store that keeps the last attempt per sentence, so "Letztes Mal" survives across days. Only measured values
 * are compared (recognised words, tempo against the native recording, pauses); nothing is graded by a model.
 */
object SpeakingRetry {
    data class Snapshot(
        val heardPercent: Int,
        /** Learner span / native span; null when no loudness trace was usable. */
        val tempoRatio: Double?,
        val pauses: Int?,
        val missed: List<String>,
        val timeMs: Long
    )

    /** One row of the before/after card. [better] null = no direction (unchanged or not comparable). */
    data class Line(val labelDe: String, val before: String, val after: String, val better: Boolean?)

    data class Comparison(val lines: List<Line>, val nowRight: List<String>, val newlyMissed: List<String>) {
        val improvedCount: Int get() = lines.count { it.better == true }
        val worseCount: Int get() = lines.count { it.better == false }
    }

    private fun ratio(r: Double) = String.format(Locale.GERMANY, "%.1f×", r)

    fun compare(before: Snapshot, after: Snapshot): Comparison {
        val lines = ArrayList<Line>()
        val dh = after.heardPercent - before.heardPercent
        lines += Line("Erkannt", "${before.heardPercent} %", "${after.heardPercent} %", if (kotlin.math.abs(dh) < 5) null else dh > 0)
        if (before.tempoRatio != null && after.tempoRatio != null) {
            // Closer to the native length (1.0×) is better, whichever side it comes from.
            val db = kotlin.math.abs(before.tempoRatio - 1.0)
            val da = kotlin.math.abs(after.tempoRatio - 1.0)
            lines += Line("Tempo zum Vorbild", ratio(before.tempoRatio), ratio(after.tempoRatio), if (kotlin.math.abs(db - da) < 0.1) null else da < db)
        }
        if (before.pauses != null && after.pauses != null) {
            lines += Line("Pausen", "${before.pauses}", "${after.pauses}", if (before.pauses == after.pauses) null else after.pauses < before.pauses)
        }
        val b = before.missed.map { it.lowercase() }.toSet()
        val a = after.missed.map { it.lowercase() }.toSet()
        return Comparison(lines, before.missed.filter { it.lowercase() !in a }, after.missed.filter { it.lowercase() !in b })
    }

    fun sentenceKey(sentence: String): String {
        val norm = sentence.lowercase(Locale.GERMANY).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        val d = MessageDigest.getInstance("SHA-256").digest(norm.toByteArray(Charsets.UTF_8))
        return d.take(8).joinToString("") { "%02x".format(it) }
    }
}

/** Last attempt per sentence key, one TSV line each. Bounded to [MAX_ENTRIES]; the oldest entries drop first. */
class SentenceAttemptStore(private val dir: File) {
    private val file get() = File(dir, "speaking_last_attempts.tsv")

    fun load(key: String): SpeakingRetry.Snapshot? = synchronized(LOCK) {
        runCatching { readAll()[key] }.getOrNull()
    }

    fun save(key: String, s: SpeakingRetry.Snapshot) = synchronized(LOCK) {
        runCatching {
            dir.mkdirs()
            val all = LinkedHashMap(readAll())
            if ((all[key]?.timeMs ?: Long.MIN_VALUE) > s.timeMs) return@runCatching
            all.remove(key)
            all[key] = s
            val kept = all.entries.sortedBy { it.value.timeMs }.takeLast(MAX_ENTRIES)
            val tmp = File.createTempFile("speaking-last-", ".tmp", dir)
            try {
                FileOutputStream(tmp).use { stream ->
                    stream.write(kept.joinToString("") { (k, v) -> encode(k, v) + "\n" }.toByteArray(Charsets.UTF_8))
                    stream.fd.sync()
                }
                check(tmp.renameTo(file)) { "Could not replace speaking attempts" }
            } finally { if (tmp.exists()) tmp.delete() }
        }
        Unit
    }

    private fun encode(k: String, v: SpeakingRetry.Snapshot): String =
        listOf(
            k, v.timeMs.toString(), v.heardPercent.toString(), v.tempoRatio?.toString() ?: "-", v.pauses?.toString() ?: "-",
            v.missed.joinToString("|") { it.replace(Regex("[\\t\\n|]"), " ") }
        ).joinToString("\t")

    private fun readAll(): Map<String, SpeakingRetry.Snapshot> {
        if (!file.exists()) return emptyMap()
        val out = LinkedHashMap<String, SpeakingRetry.Snapshot>()
        file.readLines().forEach { line ->
            val p = line.split('\t')
            if (p.size != 6) return@forEach
            val t = p[1].toLongOrNull() ?: return@forEach
            val h = p[2].toIntOrNull() ?: return@forEach
            out[p[0]] = SpeakingRetry.Snapshot(h, p[3].toDoubleOrNull(), p[4].toIntOrNull(), p[5].split('|').filter { it.isNotBlank() }, t)
        }
        return out
    }

    private companion object {
        const val MAX_ENTRIES = 400
        val LOCK = Any()
    }
}
