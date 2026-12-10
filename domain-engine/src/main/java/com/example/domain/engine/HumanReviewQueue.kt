package com.example.domain.engine

import java.io.File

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
        val queues = items.filter { it.id !in decisions }
            .groupBy { it.bank }
            .toSortedMap(compareBy { it.ordinal })
            .map { (_, list) -> ArrayDeque(list.sortedBy { it.id }) }
        val out = ArrayList<ReviewItem>()
        while (out.size < left && queues.any { it.isNotEmpty() }) {
            for (q in queues) if (out.size < left && q.isNotEmpty()) out += q.removeFirst()
        }
        return out
    }

    fun progress(items: List<ReviewItem>, decisions: Map<String, ReviewDecision>, bank: ReviewBank? = null): Progress {
        val scope = items.filter { bank == null || it.bank == bank }
        val ids = scope.mapTo(HashSet()) { it.id }
        val mine = decisions.values.filter { it.id in ids }
        return Progress(scope.size, mine.count { it.verdict == ReviewVerdict.APPROVED }, mine.count { it.verdict == ReviewVerdict.NEEDS_FIX })
    }

    /** Local midnight of the day containing [nowMs], for a zone whose offset at that time is [zoneOffsetMs]. */
    fun dayStartMs(nowMs: Long, zoneOffsetMs: Int): Long {
        val local = nowMs + zoneOffsetMs
        return local - Math.floorMod(local, 86_400_000L) - zoneOffsetMs
    }
}

/** File-backed decisions, one line per item (a later decision for the same id replaces the earlier one). No schema change. */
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

    /** Takes a decision back (the learner's "Rückgängig"); true when there was one. */
    fun undo(id: String): Boolean = synchronized(lock) {
        val m = LinkedHashMap(read())
        if (m.remove(id) == null) return false
        write(m)
        true
    }

    private fun read(): Map<String, ReviewDecision> {
        if (!file.exists()) return emptyMap()
        val out = LinkedHashMap<String, ReviewDecision>()
        for (line in file.readLines()) {
            val p = line.split('\t')
            if (p.size != 4) continue
            val bank = ReviewBank.entries.firstOrNull { it.code == p[1] } ?: continue
            val verdict = ReviewVerdict.entries.firstOrNull { it.name == p[2] } ?: continue
            val t = p[3].toLongOrNull() ?: continue
            out[p[0]] = ReviewDecision(p[0], bank, verdict, t)
        }
        return out
    }

    private fun write(m: Map<String, ReviewDecision>) {
        dir.mkdirs()
        val text = m.values.joinToString("\n", postfix = if (m.isEmpty()) "" else "\n") {
            "${it.id.replace('\t', ' ').replace('\n', ' ')}\t${it.bank.code}\t${it.verdict.name}\t${it.timeMs}"
        }
        val tmp = File(dir, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) { file.writeText(text); tmp.delete() }
    }

    private companion object {
        private val locks = HashMap<String, Any>()
        fun lockFor(dir: File): Any = synchronized(locks) {
            locks.getOrPut(runCatching { dir.canonicalPath }.getOrDefault(dir.path)) { Any() }
        }
    }
}
