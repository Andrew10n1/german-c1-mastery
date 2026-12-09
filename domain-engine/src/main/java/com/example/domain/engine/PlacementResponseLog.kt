package com.example.domain.engine

import java.io.File

/**
 * Append-only log of every placement / check-in answer (9 Dec 2026, slice placement-checkin), kept so item difficulty can be
 * calibrated against real answers later. The bank's item parameters are uncalibrated priors today (docs/design/placement-cat.md);
 * nothing reads this log for scoring yet.
 *
 * File: `filesDir/progress/placement_responses.tsv`, one line per answer, tab separated, never rewritten:
 * `timeMs, kind, seed, itemId, chosenIndex, correct(0/1), responseMs (-1 unknown), thetaBefore, seBefore, thetaAfter, seAfter, answeredNo`.
 * Lives next to the other progress files, so it is covered by whatever backs that folder up (backup schema 2 lists
 * `filesDir/progress` as an optional directory) and removed by "Alle Lerndaten löschen". The scope is not changed here.
 * Every call is guarded: a broken file never breaks a placement.
 */
class PlacementResponseLog(private val dir: File) {
    private val file get() = File(dir, FILE_NAME)

    enum class Kind(val code: String) { PLACEMENT("placement"), CHECK_IN("checkin") }

    data class Entry(
        val timeMs: Long,
        val kind: Kind,
        val seed: Long,
        val itemId: String,
        val chosenIndex: Int,
        val correct: Boolean,
        /** Milliseconds between the question appearing and the answer; -1 when unknown (for example after a restart). */
        val responseMs: Long,
        val thetaBefore: Double,
        val seBefore: Double,
        val thetaAfter: Double,
        val seAfter: Double,
        /** 1-based position of this answer in its run. */
        val answeredNo: Int
    )

    fun append(e: Entry) {
        val nums = listOf(e.thetaBefore, e.seBefore, e.thetaAfter, e.seAfter)
        if (nums.any { !it.isFinite() } || e.itemId.isBlank()) return
        synchronized(lockFor(dir)) {
            runCatching {
                dir.mkdirs()
                val id = e.itemId.replace('\t', ' ').replace('\n', ' ')
                file.appendText(
                    "${e.timeMs}\t${e.kind.code}\t${e.seed}\t$id\t${e.chosenIndex}\t${if (e.correct) 1 else 0}\t${e.responseMs}\t" +
                        "${e.thetaBefore}\t${e.seBefore}\t${e.thetaAfter}\t${e.seAfter}\t${e.answeredNo}\n"
                )
            }
        }
    }

    /** Oldest first. Malformed lines are skipped. */
    fun load(): List<Entry> = synchronized(lockFor(dir)) {
        runCatching {
            if (!file.exists()) return@runCatching emptyList<Entry>()
            file.readLines().mapNotNull { parse(it) }
        }.getOrDefault(emptyList())
    }

    /** Every item the learner has ever answered in a placement or check-in. */
    fun seenItemIds(): Set<String> = load().mapTo(HashSet()) { it.itemId }

    private fun parse(line: String): Entry? {
        val p = line.split('\t')
        if (p.size != 12) return null
        val kind = Kind.entries.firstOrNull { it.code == p[1] } ?: return null
        fun d(i: Int) = p[i].toDoubleOrNull()?.takeIf { it.isFinite() }
        return Entry(
            timeMs = p[0].toLongOrNull() ?: return null,
            kind = kind,
            seed = p[2].toLongOrNull() ?: return null,
            itemId = p[3].takeIf { it.isNotBlank() } ?: return null,
            chosenIndex = p[4].toIntOrNull() ?: return null,
            correct = p[5] == "1",
            responseMs = p[6].toLongOrNull() ?: return null,
            thetaBefore = d(7) ?: return null,
            seBefore = d(8) ?: return null,
            thetaAfter = d(9) ?: return null,
            seAfter = d(10) ?: return null,
            answeredNo = p[11].toIntOrNull() ?: return null
        )
    }

    companion object {
        const val FILE_NAME = "placement_responses.tsv"
        private val locks = HashMap<String, Any>()
        private fun lockFor(dir: File): Any = synchronized(locks) { locks.getOrPut(dir.absolutePath) { Any() } }

        /**
         * The log line for the answer that turns [before] into [after] (states of the same run, [after] holding one more
         * response). Pure. Null when [after]'s last response is not an answer to a bank item.
         */
        fun entryFor(
            bank: List<PlacementEngine.PlacementItem>,
            before: PlacementCat.State,
            after: PlacementCat.State,
            kind: Kind,
            timeMs: Long,
            responseMs: Long,
            config: PlacementCat.Config = PlacementCat.Config()
        ): Entry? {
            val r = after.responses.lastOrNull() ?: return null
            val item = bank.firstOrNull { it.id == r.itemId } ?: return null
            val b = PlacementCat.estimate(bank, before, config)
            val a = PlacementCat.estimate(bank, after, config)
            return Entry(
                timeMs, kind, after.seed, item.id, r.chosenIndex, PlacementCat.isCorrect(item, r.chosenIndex),
                responseMs.coerceAtLeast(-1), b.theta, b.se, a.theta, a.se, after.responses.size
            )
        }
    }
}
