package com.example.domain.engine

import java.io.File

/**
 * Leech handling (10 Dec 2026, Instinct; owner-approved 20/10 item 4). A leech is a card the learner keeps forgetting:
 * rescheduling it again only burns review time. Pure policy over the review log ([FsrsPersonalizer.Review], grade 1 = lapse),
 * so it needs no Room column. A leech is SUSPENDED (left out of the due queue) and routed to remediation: a short re-teach
 * with the card's example, from which it returns after [RELEASE_STREAK] successful recalls in a row.
 */
object LeechPolicy {
    /** Lapses (grade 1 after the first review of a card) since the last release that make a card a leech. */
    const val LEECH_LAPSES = 6
    /** Earlier flag: this many lapses when at least half of all counted reviews were lapses. */
    const val EARLY_LAPSES = 4
    const val EARLY_LAPSE_SHARE = 0.5
    const val RELEASE_STREAK = 3

    data class CardStats(val cardId: String, val reviews: Int, val lapses: Int)

    /** Lapses and review counts per card, counting only reviews after [sinceMs] for that card (0 = all). */
    fun stats(reviews: List<FsrsPersonalizer.Review>, sinceByCard: Map<String, Long> = emptyMap()): List<CardStats> =
        reviews.sortedBy { it.timeMs }.groupBy { it.cardId }.mapNotNull { (id, list) ->
            val since = sinceByCard[id] ?: 0L
            val counted = list.filter { it.timeMs > since }
            if (counted.isEmpty()) return@mapNotNull null
            // The very first review of a card is an introduction, not a lapse, even when graded 1.
            val lapses = counted.withIndex().count { (i, r) -> r.grade == 1 && (i > 0 || since > 0L) }
            CardStats(id, counted.size, lapses)
        }

    fun isLeech(s: CardStats): Boolean =
        s.lapses >= LEECH_LAPSES ||
            (s.lapses >= EARLY_LAPSES && s.lapses.toDouble() / s.reviews.coerceAtLeast(1) >= EARLY_LAPSE_SHARE)
}

/**
 * File-backed leech state: suspended card ids with the time they were suspended (the baseline for the next count after a
 * release) and the current remediation streak. Atomic writes, one lock per directory, no schema change.
 */
class LeechStore(private val dir: File) {
    private val lock: Any = lockFor(dir)
    private val file get() = File(dir, "leeches.tsv")
    private val released get() = File(dir, "leech_released.tsv")

    data class Leech(val cardId: String, val sinceMs: Long, val lapses: Int, val streak: Int)

    fun suspended(): List<Leech> = synchronized(lock) { readLeeches() }
    fun suspendedIds(): Set<String> = suspended().mapTo(HashSet()) { it.cardId }

    /** Scans the review log and suspends new leeches. Returns the cards newly suspended in this pass. */
    fun refresh(reviews: List<FsrsPersonalizer.Review>, nowMs: Long = System.currentTimeMillis()): List<Leech> = synchronized(lock) {
        val existing = readLeeches()
        val known = existing.mapTo(HashSet()) { it.cardId }
        val baseline = readReleased()
        val fresh = LeechPolicy.stats(reviews, baseline)
            .filter { it.cardId !in known && LeechPolicy.isLeech(it) }
            .map { Leech(it.cardId, nowMs, it.lapses, 0) }
        if (fresh.isNotEmpty()) writeLeeches(existing + fresh)
        fresh
    }

    /**
     * Records one remediation answer. A success raises the streak, a miss resets it. At [LeechPolicy.RELEASE_STREAK] the card is
     * released (back in the due queue) and its lapse count restarts from [nowMs]. Returns true when released.
     */
    fun recordRemediation(cardId: String, success: Boolean, nowMs: Long = System.currentTimeMillis()): Boolean = synchronized(lock) {
        val all = readLeeches()
        val l = all.firstOrNull { it.cardId == cardId } ?: return false
        val streak = if (success) l.streak + 1 else 0
        if (streak >= LeechPolicy.RELEASE_STREAK) {
            writeLeeches(all.filter { it.cardId != cardId })
            val b = readReleased().toMutableMap()
            b[cardId] = nowMs
            writeReleased(b)
            true
        } else {
            writeLeeches(all.map { if (it.cardId == cardId) it.copy(streak = streak) else it })
            false
        }
    }

    /** Learner override: returns the card to the queue at once. */
    fun release(cardId: String, nowMs: Long = System.currentTimeMillis()): Boolean = synchronized(lock) {
        val all = readLeeches()
        if (all.none { it.cardId == cardId }) return false
        writeLeeches(all.filter { it.cardId != cardId })
        val b = readReleased().toMutableMap()
        b[cardId] = nowMs
        writeReleased(b)
        true
    }

    private fun readLeeches(): List<Leech> {
        if (!file.exists()) return emptyList()
        return file.readLines().mapNotNull { line ->
            val p = line.split('\t')
            if (p.size != 4) return@mapNotNull null
            Leech(p[0], p[1].toLongOrNull() ?: return@mapNotNull null, p[2].toIntOrNull() ?: return@mapNotNull null,
                p[3].toIntOrNull() ?: return@mapNotNull null)
        }
    }

    private fun writeLeeches(list: List<Leech>) {
        dir.mkdirs()
        writeAtomic(file, list.joinToString("\n", postfix = if (list.isEmpty()) "" else "\n") {
            "${clean(it.cardId)}\t${it.sinceMs}\t${it.lapses}\t${it.streak}"
        })
    }

    private fun readReleased(): Map<String, Long> {
        if (!released.exists()) return emptyMap()
        return released.readLines().mapNotNull { line ->
            val p = line.split('\t')
            if (p.size != 2) null else (p[1].toLongOrNull() ?: return@mapNotNull null).let { p[0] to it }
        }.toMap()
    }

    private fun writeReleased(m: Map<String, Long>) {
        dir.mkdirs()
        writeAtomic(released, m.entries.joinToString("\n", postfix = if (m.isEmpty()) "" else "\n") { "${clean(it.key)}\t${it.value}" })
    }

    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ')

    private fun writeAtomic(f: File, text: String) {
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(f)) { f.writeText(text); tmp.delete() }
    }

    private companion object {
        private val locks = HashMap<String, Any>()
        fun lockFor(dir: File): Any = synchronized(locks) {
            locks.getOrPut(runCatching { dir.canonicalPath }.getOrDefault(dir.path)) { Any() }
        }
    }
}
