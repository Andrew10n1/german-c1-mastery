package com.example.domain.engine

/** The learner's choice before starting today's session (8 Dec 2026). */
enum class SessionLength(val id: String, val labelDe: String) {
    QUICK("quick", "Kurz"),
    STANDARD("standard", "Standard"),
    LONG("long", "Lang");

    /**
     * Label with the real estimate, e.g. "Kurz · ca. 7 Min" (owner decision 12 Dec 2026: the old "5 Min" promised a
     * length the plan did not keep, and useful reviews are not cut to reach it). Standard and Lang show their own
     * estimate the same way; a missing or zero estimate shows the bare label.
     */
    fun labelWithEstimate(estimatedMinutes: Int?): String =
        if (estimatedMinutes == null || estimatedMinutes <= 0) labelDe else "$labelDe · ca. $estimatedMinutes Min"

    companion object {
        fun fromId(id: String?): SessionLength = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

data class SessionLengthPlan(
    val length: SessionLength,
    val beats: List<DailySessionBeat>,
    /** False when the queue came back unchanged (Standard, a locked unit, or nothing to add or drop). */
    val changed: Boolean,
    val estimatedMinutes: Int,
    /** Why nothing changed, or what changed, in one German sentence; null for Standard. */
    val noteDe: String?
)

/**
 * Trims or extends the optimizer's own daily queue for "Kurz" / "Standard" / "Lang". It never creates a beat and
 * never adds a beat type: every beat it returns is one the optimizer produced (queue or availableBeats), so content
 * rules (provenance, ContentGate) were already applied. Pure; no clock, no storage.
 *
 * - QUICK keeps at most [QUICK_MAX_BEATS] beats: one due-review beat (SRS beat with a genuinely due card) when one
 *   exists, then the queue beats with the highest EV per minute, while the total stays within [QUICK_MINUTE_CAP]
 *   (at least two beats are kept regardless). Original order is preserved; a due-review beat that was only an
 *   available candidate goes last.
 * - LONG appends up to [LONG_EXTRA_MAX_BEATS] candidates from availableBeats whose beat type is not already in the
 *   queue (best EV per minute first, at most [LONG_EXTRA_MINUTE_CAP] extra minutes). Beats of the Behalten phase
 *   stay at the end of the session.
 * - A queue with a connected unit (repoUnit, authentic lesson) or a remediation task is returned unchanged, the same
 *   guard LearnerPracticePreferences.orderOptionalPractice uses: trimming it would break a required sequence.
 */
object SessionLengthPlanner {

    const val QUICK_MAX_BEATS = 3
    const val QUICK_MINUTE_CAP = 8
    const val LONG_EXTRA_MAX_BEATS = 3
    const val LONG_EXTRA_MINUTE_CAP = 15

    fun plan(
        length: SessionLength,
        queue: List<DailySessionBeat>,
        available: List<DailySessionBeat>
    ): SessionLengthPlan {
        if (length == SessionLength.STANDARD || queue.isEmpty()) return unchanged(length, queue, null)
        if (queue.any(::isLocked)) {
            return unchanged(length, queue, "Heute läuft ein zusammenhängender Pfad; er bleibt ganz.")
        }
        return when (length) {
            SessionLength.QUICK -> quick(queue, available)
            SessionLength.LONG -> long(queue, available)
            SessionLength.STANDARD -> unchanged(length, queue, null)
        }
    }

    /** Heute's "Dauer" chip is the daily goal and applies only to STANDARD; Kurz / Lang must not rewrite it. */
    fun durationToApply(length: SessionLength, selectedMinutes: Int): Int? =
        if (length == SessionLength.STANDARD) selectedMinutes.coerceIn(5, 60) else null

    /** Chip option nearest the stored goal (ties to the smaller); falls back to [fallbackMinutes] when no goal is stored. */
    fun seedDuration(options: List<Int>, goalMinutes: Int, fallbackMinutes: Int): Int {
        val target = if (goalMinutes > 0) goalMinutes else fallbackMinutes
        return options.minByOrNull { kotlin.math.abs(it - target) } ?: 35
    }

    fun isDueReviewBeat(beat: DailySessionBeat): Boolean =
        beat.beatType == DailyBeatType.SRS_VOCAB_BURST && beat.srsCards.any { it.isDue && it.state != null }

    private fun isLocked(beat: DailySessionBeat): Boolean =
        beat.repoUnit != null || beat.authenticLessonId != null || beat.adaptiveTask != null

    private fun quick(queue: List<DailySessionBeat>, available: List<DailySessionBeat>): SessionLengthPlan {
        val review = queue.firstOrNull(::isDueReviewBeat)
            ?: available.firstOrNull { !isLocked(it) && isDueReviewBeat(it) && queue.none { q -> q.id == it.id } }
        val picked = ArrayList<DailySessionBeat>()
        if (review != null) picked += review
        val ranked = queue.withIndex()
            .filter { (_, beat) -> beat.id != review?.id }
            .sortedWith(compareByDescending<IndexedValue<DailySessionBeat>> { it.value.evPerMinute }.thenBy { it.index })
            .map { it.value }
        for (beat in ranked) {
            if (picked.size >= QUICK_MAX_BEATS) break
            val minutes = picked.sumOf { it.estimatedMinutes } + beat.estimatedMinutes
            if (picked.size >= 2 && minutes > QUICK_MINUTE_CAP) continue
            picked += beat
        }
        val queueIds = queue.map { it.id }.toSet()
        val fromQueue = queue.filter { q -> picked.any { it.id == q.id } }
        val appended = picked.filter { it.id !in queueIds }
        val result = (fromQueue + appended).mapIndexed { i, beat -> beat.copy(sectorNumber = i + 1) }
        val changed = result.map { it.id } != queue.map { it.id }
        return SessionLengthPlan(
            length = SessionLength.QUICK,
            beats = if (changed) result else queue,
            changed = changed,
            estimatedMinutes = result.sumOf { it.estimatedMinutes },
            noteDe = if (changed) {
                "Kurz: ${result.size} wichtigste Schritte" + if (review != null) ", mit Wiederholung." else "."
            } else {
                "Heute ist der Plan schon kurz."
            }
        )
    }

    private fun long(queue: List<DailySessionBeat>, available: List<DailySessionBeat>): SessionLengthPlan {
        val queueIds = queue.map { it.id }.toSet()
        val queueTypes = queue.map { it.beatType }.toSet()
        val extras = ArrayList<DailySessionBeat>()
        val seenTypes = HashSet<DailyBeatType>()
        var extraMinutes = 0
        available
            .filter { !isLocked(it) && it.id !in queueIds && it.beatType !in queueTypes }
            .sortedByDescending { it.evPerMinute }
            .forEach { beat ->
                if (extras.size >= LONG_EXTRA_MAX_BEATS) return@forEach
                if (beat.beatType in seenTypes) return@forEach
                if (extras.isNotEmpty() && extraMinutes + beat.estimatedMinutes > LONG_EXTRA_MINUTE_CAP) return@forEach
                extras += beat
                seenTypes += beat.beatType
                extraMinutes += beat.estimatedMinutes
            }
        if (extras.isEmpty()) {
            return unchanged(SessionLength.LONG, queue, "Heute gibt es keine weiteren passenden Schritte.")
        }
        val (retain, body) = queue.partition { it.sessionPhase == SessionPhase.RETAIN }
        val orderedExtras = extras.sortedBy { it.sessionPhase?.ordinal ?: SessionPhase.entries.size }
        val result = (body + orderedExtras + retain).mapIndexed { i, beat -> beat.copy(sectorNumber = i + 1) }
        return SessionLengthPlan(
            length = SessionLength.LONG,
            beats = result,
            changed = true,
            estimatedMinutes = result.sumOf { it.estimatedMinutes },
            noteDe = "Lang: ${extras.size} " + if (extras.size == 1) "zusätzlicher Schritt." else "zusätzliche Schritte."
        )
    }

    private fun unchanged(length: SessionLength, queue: List<DailySessionBeat>, note: String?) = SessionLengthPlan(
        length = length,
        beats = queue,
        changed = false,
        estimatedMinutes = queue.sumOf { it.estimatedMinutes },
        noteDe = note
    )
}
