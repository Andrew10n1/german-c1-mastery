package com.example.domain.engine

import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId

/**
 * Human-review queue for model-drafted content banks (10 Dec 2026, Instinct; owner-approved 20/10 item 8). The learner, who reads
 * German, approves or flags a few items a day with one swipe. An approved item flips from "KI-generiert" to "von Menschen geprüft"
 * provenance; a flagged item stays flagged (it is NOT deleted or edited automatically) and is listed for repair. Pure JVM.
 *
 * Honesty: "approved" means this learner read the item and found the German and the answer correct. It is a person's check, not a
 * teacher's or editor's, and the label says so ([APPROVED_LABEL_DE]).
 */
enum class ReviewBank(val code: String, val labelDe: String) {
    GRAMMAR("grammar", "Grammatik"),
    SPEAKING("speaking", "Sprechen")
}

enum class ReviewVerdict { APPROVED, NEEDS_FIX }

/** One labelled line of what the reviewer must check, e.g. ("Aufgabe", "Er hat sich ___ beworben."). */
data class ReviewLine(val label: String, val text: String, val emphasis: Boolean = false)

data class ReviewItem(val id: String, val bank: ReviewBank, val titleDe: String, val lines: List<ReviewLine>)

data class ReviewDecision(val id: String, val bank: ReviewBank, val verdict: ReviewVerdict, val timeMs: Long)

object HumanReviewQueue {
    const val DEFAULT_DAILY_QUOTA = 5
    const val APPROVED_LABEL_DE = "Von dir geprüft"
    const val APPROVED_SOURCE_TITLE_DE = "C1-Grammatikübung, von dir als Lernender geprüft"

    data class Progress(val total: Int, val approved: Int, val needsFix: Int) {
        val pending: Int get() = (total - approved - needsFix).coerceAtLeast(0)
    }

    /**
     * Today's cards: the undecided items, interleaved across banks so both keep moving (stable order by id inside a bank), limited
     * to [quota] minus what was already decided since [dayStartMs]. Empty once the daily quota is used.
     */
    fun today(
        items: List<ReviewItem>,
        decisions: Map<String, ReviewDecision>,
        dayStartMs: Long,
        quota: Int = DEFAULT_DAILY_QUOTA
    ): List<ReviewItem> {
        val left = quota - decisions.values.count { it.timeMs >= dayStartMs }
        if (left <= 0) return emptyList()
        // Interleave first, then remove decided items. A refreshed list must not jump
        // from the first grammar card straight to the second one ahead of speaking.
        val queues = items.groupBy { it.bank }
            .toSortedMap(compareBy { it.ordinal })
            .map { (_, list) -> ArrayDeque(list.sortedBy { it.id }) }
        val out = ArrayList<ReviewItem>()
        while (out.size < left && queues.any { it.isNotEmpty() }) {
            for (q in queues) if (out.size < left && q.isNotEmpty()) {
                val item = q.removeFirst()
                if (item.id !in decisions) out += item
            }
        }
        return out
    }

    fun progress(items: List<ReviewItem>, decisions: Map<String, ReviewDecision>, bank: ReviewBank? = null): Progress {
        val scope = items.filter { bank == null || it.bank == bank }
        val ids = scope.mapTo(HashSet()) { it.id }
        val mine = decisions.values.filter { it.id in ids }
        return Progress(scope.size, mine.count { it.verdict == ReviewVerdict.APPROVED }, mine.count { it.verdict == ReviewVerdict.NEEDS_FIX })
    }

    /** Local midnight with the zone rules in effect at midnight, including DST transition days. */
    fun dayStartMs(nowMs: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    /** Fixed-offset variant for callers without a region timezone. */
    fun dayStartMs(nowMs: Long, zoneOffsetMs: Int): Long {
        val local = nowMs + zoneOffsetMs
        return local - Math.floorMod(local, 86_400_000L) - zoneOffsetMs
    }
}

/** One acknowledged operation and the exact local snapshot used for the next queue. */
data class ReviewStoreReceipt(val decisions: Map<String, ReviewDecision>, val applied: Boolean)

/** File-backed decisions, one line per item. Mutations check the expected record on disk. */
class HumanReviewStore(private val dir: File) {
    private val lock: Any = lockFor(dir)
    private val file get() = File(dir, "human_review_decisions.tsv")

    fun decisions(): Map<String, ReviewDecision> = synchronized(lock) { read() }

    fun approvedIds(bank: ReviewBank? = null): Set<String> = decisions().values
        .filter { it.verdict == ReviewVerdict.APPROVED && (bank == null || it.bank == bank) }
        .mapTo(HashSet()) { it.id }

    fun needsFixIds(): Set<String> = decisions().values.filter { it.verdict == ReviewVerdict.NEEDS_FIX }.mapTo(HashSet()) { it.id }

    fun decide(id: String, bank: ReviewBank, verdict: ReviewVerdict, nowMs: Long = System.currentTimeMillis()) { synchronized(lock) {
        val m = LinkedHashMap(read())
        m[id] = ReviewDecision(id, bank, verdict, nowMs)
        write(m)
    } }

    /** An unchanged retry returns a receipt. A different existing verdict is never overwritten. */
    fun decideIfPending(decision: ReviewDecision): ReviewStoreReceipt = synchronized(lock) {
        val m = LinkedHashMap(read())
        val existing = m[decision.id]
        if (existing != null) return@synchronized ReviewStoreReceipt(m, existing == decision)
        m[decision.id] = decision
        write(m)
        ReviewStoreReceipt(m, true)
    }

    /** Undo can remove only the exact acknowledged record, and retrying it is safe. */
    fun undoIfUnchanged(expected: ReviewDecision): ReviewStoreReceipt = synchronized(lock) {
        val m = LinkedHashMap(read())
        val existing = m[expected.id] ?: return@synchronized ReviewStoreReceipt(m, true)
        if (existing != expected) return@synchronized ReviewStoreReceipt(m, false)
        m.remove(expected.id)
        write(m)
        ReviewStoreReceipt(m, true)
    }

    fun undo(id: String): Boolean = synchronized(lock) {
        val m = LinkedHashMap(read())
        if (m.remove(id) == null) return false
        write(m)
        true
    }

    private fun read(): Map<String, ReviewDecision> {
        if (!dir.exists()) return emptyMap()
        check(dir.isDirectory) { "Not a review directory" }
        if (!file.exists()) return emptyMap()
        val out = LinkedHashMap<String, ReviewDecision>()
        for (line in file.readLines()) {
            if (line.isEmpty()) continue
            val p = line.split('\t')
            require(p.size == 4 && p[0].isNotBlank() && p[0] !in out) { "Invalid review decision" }
            val bank = ReviewBank.entries.firstOrNull { it.code == p[1] } ?: error("Invalid review bank")
            val verdict = ReviewVerdict.entries.firstOrNull { it.name == p[2] } ?: error("Invalid review verdict")
            val t = p[3].toLongOrNull() ?: error("Invalid review time")
            out[p[0]] = ReviewDecision(p[0], bank, verdict, t)
        }
        return out
    }

    private fun write(m: Map<String, ReviewDecision>) {
        check(dir.exists() || dir.mkdirs()) { "Cannot create review directory" }
        val text = m.values.joinToString("\n", postfix = if (m.isEmpty()) "" else "\n") {
            require(it.id.isNotBlank() && it.id.none { c -> c == '\n' || c == '\r' || c == '\t' })
            "${it.id}\t${it.bank.code}\t${it.verdict.name}\t${it.timeMs}"
        }
        val tmp = File.createTempFile("human-review-", ".tmp", dir)
        try {
            FileOutputStream(tmp).use {
                it.write(text.toByteArray(Charsets.UTF_8))
                it.fd.sync()
            }
            // Never truncate the prior file if replacement fails.
            check(tmp.renameTo(file)) { "Cannot replace review decisions" }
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
