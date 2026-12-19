package com.example.domain.engine

import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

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

/** These actions are a self-report or a deliberate return to the schedule, never a proficiency score. */
enum class LeechAction { REMEMBERED, MISSED, RETURN }

/** File-backed leech state, with backwards-readable card and release records. */
class LeechStore(private val dir: File) {
    private val lock: Any = lockFor(dir)
    private val file get() = File(dir, "leeches.tsv")
    private val released get() = File(dir, "leech_released.tsv")

    data class Leech(val cardId: String, val sinceMs: Long, val lapses: Int, val streak: Int, val lastActionId: String? = null)
    data class Attempt(val id: String, val expected: Leech, val action: LeechAction, val timeMs: Long)
    data class Receipt(val applied: Boolean, val returned: Boolean, val streakAfter: Int?, val cards: List<Leech>)

    private data class Acknowledgement(val key: String, val action: LeechAction, val streakAfter: Int?)
    private data class Snapshot(val cards: List<Leech>, val acknowledgements: Map<String, Acknowledgement>)

    fun suspended(): List<Leech> = synchronized(lock) { readSnapshot().cards }
    fun suspendedIds(): Set<String> = synchronized(lock) {
        // Keep the known paused cards out of the plan even if a damaged row needs attention in the tool.
        try { readSnapshot().cards.mapTo(HashSet()) { it.cardId } }
        catch (_: IllegalArgumentException) {
            if (file.isFile) file.readLines().mapNotNull(::parseCard).mapTo(HashSet()) { it.cardId } else emptySet()
        }
    }

    /** Scans the review log and suspends new leeches. Returns the cards newly suspended in this pass. */
    fun refresh(reviews: List<FsrsPersonalizer.Review>, nowMs: Long = System.currentTimeMillis()): List<Leech> = synchronized(lock) {
        val before = readSnapshot()
        val known = before.cards.mapTo(HashSet()) { it.cardId }
        val baseline = readReleased()
        // The shared log also feeds FSRS for grammar patterns and pronunciation. Neither
        // type is filtered by the vocabulary plan, so do not create vocabulary pauses for them.
        val vocabReviews = reviews.filterNot { it.cardId.startsWith(GrammarPatternCatalog.CARD_PREFIX) || it.cardId.startsWith("pron_") }
        val fresh = LeechPolicy.stats(vocabReviews, baseline)
            .filter { it.cardId !in known && LeechPolicy.isLeech(it) }
            .map { Leech(it.cardId, nowMs, it.lapses, 0) }
        if (fresh.isNotEmpty()) writeSnapshot(before.copy(cards = before.cards + fresh,
            acknowledgements = before.acknowledgements - fresh.map { it.cardId }.toSet()))
        fresh
    }

    /** One reveal/decision can count once. A stale answer cannot change a different pause or streak. */
    fun apply(attempt: Attempt): Receipt = synchronized(lock) { applyLocked(attempt, readSnapshot()) }

    /** Checks a captured action without applying it, for a recreation or lost response. */
    fun reconcile(attempt: Attempt): Receipt? = synchronized(lock) { reconcileLocked(attempt, readSnapshot()) }

    private fun reconcileLocked(attempt: Attempt, before: Snapshot): Receipt? {
        val card = attempt.expected
        val acknowledged = before.acknowledgements[card.cardId]
        if (acknowledged?.key?.substringBefore(':') == attempt.id) {
            val same = acknowledged.key == attemptKey(attempt) && acknowledged.action == attempt.action
            return Receipt(same, same && acknowledged.streakAfter == null, acknowledged.streakAfter.takeIf { same }, before.cards)
        }
        if (before.cards.firstOrNull { it.cardId == card.cardId } != card) return Receipt(false, false, null, before.cards)
        return null
    }

    private fun applyLocked(attempt: Attempt, before: Snapshot): Receipt {
        val card = attempt.expected
        reconcileLocked(attempt, before)?.let { return it }
        val key = attemptKey(attempt)
        val newStreak = when (attempt.action) {
            LeechAction.REMEMBERED -> (card.streak + 1).takeIf { it < LeechPolicy.RELEASE_STREAK }
            LeechAction.MISSED -> 0
            LeechAction.RETURN -> null
        }
        if (newStreak == null) {
            // Store the baseline first. If replacement of the card table fails, the card is still
            // paused, and retrying the same operation finishes without re-counting old lapses.
            val b = readReleased().toMutableMap()
            b[card.cardId] = maxOf(attempt.timeMs, card.sinceMs, b[card.cardId] ?: 0L)
            writeReleased(b)
        }
        val next = if (newStreak == null) before.cards.filterNot { it.cardId == card.cardId }
            else before.cards.map { c -> if (c.cardId == card.cardId) c.copy(streak = newStreak, lastActionId = key) else c }
        writeSnapshot(Snapshot(next, before.acknowledgements + (card.cardId to Acknowledgement(key, attempt.action, newStreak))))
        return Receipt(true, newStreak == null, newStreak, next)
    }

    /** Earlier callers without a captured card snapshot keep their previous return-value contract. */
    fun recordRemediation(cardId: String, success: Boolean, nowMs: Long = System.currentTimeMillis()): Boolean = synchronized(lock) {
        val before = readSnapshot()
        val card = before.cards.firstOrNull { it.cardId == cardId } ?: return false
        applyLocked(Attempt(UUID.randomUUID().toString(), card, if (success) LeechAction.REMEMBERED else LeechAction.MISSED, nowMs), before).returned
    }

    fun release(cardId: String, nowMs: Long = System.currentTimeMillis()): Boolean = synchronized(lock) {
        val before = readSnapshot()
        val card = before.cards.firstOrNull { it.cardId == cardId } ?: return false
        applyLocked(Attempt(UUID.randomUUID().toString(), card, LeechAction.RETURN, nowMs), before).returned
    }

    private fun parseCard(line: String): Leech? {
        val p = line.split('\t')
        if (p.size != 4 || p[0].isBlank()) return null
        val since = p[1].toLongOrNull() ?: return null
        val lapses = p[2].toIntOrNull()?.takeIf { it >= 0 } ?: return null
        val streak = p[3].toIntOrNull()?.takeIf { it in 0 until LeechPolicy.RELEASE_STREAK } ?: return null
        return Leech(p[0], since, lapses, streak)
    }

    private fun readSnapshot(): Snapshot {
        check(!dir.exists() || dir.isDirectory) { "Not an FSRS directory" }
        if (!file.exists()) return Snapshot(emptyList(), emptyMap())
        val cards = LinkedHashMap<String, Leech>()
        val acks = LinkedHashMap<String, Acknowledgement>()
        for (line in file.readLines()) {
            if (line.isEmpty()) continue
            if (line.startsWith("@attempt\t") && line.count { it == '\t' } == 4) {
                val p = line.split('\t')
                val action = LeechAction.entries.firstOrNull { it.name == p[3] }
                val streak = p[4].toIntOrNull()?.takeIf { it in 0 until LeechPolicy.RELEASE_STREAK }
                require(p[1].isNotBlank() && p[2].isNotBlank() && action != null && (streak != null || p[4] == "return"))
                require(acks.put(p[1], Acknowledgement(p[2], action, streak)) == null)
            } else {
                val card = requireNotNull(parseCard(line))
                require(cards.put(card.cardId, card) == null)
            }
        }
        require(acks.all { (id, record) ->
            val card = cards[id]
            if (record.streakAfter == null) card == null else card?.streak == record.streakAfter
        })
        return Snapshot(cards.values.map { c ->
            val record = acks[c.cardId]?.takeIf { it.streakAfter == c.streak }
            c.copy(lastActionId = record?.key)
        }, acks)
    }

    private fun writeSnapshot(s: Snapshot) {
        writeAtomic(file, buildString {
            s.cards.forEach { c -> appendLine("${safeKey(c.cardId)}\t${c.sinceMs}\t${c.lapses}\t${c.streak}") }
            // Older versions ignore extra lines with five columns; the card rows stay unchanged.
            s.acknowledgements.forEach { (card, ack) ->
                appendLine("@attempt\t${safeKey(card)}\t${safeKey(ack.key)}\t${ack.action.name}\t${ack.streakAfter ?: "return"}")
            }
        })
    }

    private fun readReleased(): Map<String, Long> {
        if (!released.exists()) return emptyMap()
        return buildMap {
            for (line in released.readLines()) {
                if (line.isEmpty()) continue
                val p = line.split('\t')
                require(p.size == 2 && p[0].isNotBlank() && p[0] !in this)
                put(p[0], requireNotNull(p[1].toLongOrNull()))
            }
        }
    }

    private fun attemptKey(a: Attempt): String {
        require(':' !in a.id)
        val c = a.expected
        val payload = listOf(safeKey(a.id), safeKey(c.cardId), c.sinceMs, c.lapses, c.streak,
            c.lastActionId?.let(::safeKey).orEmpty(), a.action.name, a.timeMs).joinToString("\t")
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> (byte.toInt() and 255).toString(16).padStart(2, '0') }
        return "${a.id}:$digest"
    }

    private fun writeReleased(m: Map<String, Long>) = writeAtomic(released, buildString {
        m.forEach { (card, time) -> appendLine("${safeKey(card)}\t$time") }
    })

    private fun safeKey(s: String): String = s.also { require(it.isNotBlank() && it.none { c -> c == '\t' || c == '\n' || c == '\r' }) }

    private fun writeAtomic(f: File, text: String) {
        check(dir.exists() || dir.mkdirs()) { "Cannot create FSRS directory" }
        val tmp = File.createTempFile("leech-state-", ".tmp", f.parentFile)
        try {
            FileOutputStream(tmp).use {
                it.write(text.toByteArray(Charsets.UTF_8))
                it.fd.sync()
            }
            check(tmp.renameTo(f)) { "Cannot replace leech state" }
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    private companion object {
        private val locks = HashMap<String, Any>()
        fun lockFor(dir: File): Any = synchronized(locks) {
            locks.getOrPut(runCatching { dir.canonicalPath }.getOrDefault(dir.path)) { Any() }
        }
    }
}
