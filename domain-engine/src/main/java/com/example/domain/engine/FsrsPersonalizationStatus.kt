package com.example.domain.engine

/**
 * Learner-visible status of the on-device FSRS personaliser (7 Dec 2026, Instinct, M3
 * follow-up). Pure JVM and free of I/O: [FsrsPersonalizationStore.status] gathers the
 * facts, this class only states them, so the screen can stay honest and the logic is
 * unit-testable. Nothing here changes any scheduling behaviour.
 */

/** One personalisation pass as it is persisted: when, which stage, verdict, held-out result. */
data class FsrsFitRecord(
    val stage: FsrsPersonalizer.Stage,
    val accepted: Boolean,
    val atMs: Long,
    /** Held-out log-loss of the weights that were active before the pass (null = not scoreable). */
    val heldOutLossBefore: Double?,
    /** Held-out log-loss of the candidate weights (null = not scoreable). */
    val heldOutLossAfter: Double?
) {
    fun encode(): String = listOf(
        stage.name,
        accepted.toString(),
        atMs.toString(),
        heldOutLossBefore?.toString() ?: "-",
        heldOutLossAfter?.toString() ?: "-"
    ).joinToString(",")

    companion object {
        /** Returns null for anything that is not a well-formed record (corrupt file => treated as absent). */
        fun decode(text: String): FsrsFitRecord? {
            val p = text.trim().split(',')
            if (p.size != 5) return null
            val stage = FsrsPersonalizer.Stage.values().firstOrNull { it.name == p[0] } ?: return null
            val accepted = when (p[1]) {
                "true" -> true
                "false" -> false
                else -> return null
            }
            val at = p[2].toLongOrNull() ?: return null
            return FsrsFitRecord(stage, accepted, at, finiteOrNull(p[3].toDoubleOrNull()), finiteOrNull(p[4].toDoubleOrNull()))
        }

        fun from(result: FsrsPersonalizer.Result, atMs: Long) = FsrsFitRecord(
            stage = result.stage,
            accepted = result.accepted,
            atMs = atMs,
            heldOutLossBefore = finiteOrNull(result.currentHeldOutLoss),
            heldOutLossAfter = finiteOrNull(result.candidateHeldOutLoss)
        )

        private fun finiteOrNull(v: Double?): Double? = v?.takeIf { !it.isNaN() && !it.isInfinite() }
    }
}

data class FsrsPersonalizationStatus(
    /** Reviews currently in the log (the log keeps at most the 4000 most recent). */
    val reviewCount: Int,
    /** The stage the log size would allow at the next pass. */
    val availableStage: FsrsPersonalizer.Stage,
    /** Reviews still missing for the next stage; null at the top stage. */
    val reviewsToNextStage: Int?,
    /** True only when the stored current weights differ from [FsrsWeights.DEFAULT]. */
    val personalised: Boolean,
    /**
     * Stage the ACTIVE weights were fitted at: NONE for defaults, null when personalised weights
     * are active but no fit record exists (stored before records were kept).
     */
    val activeStage: FsrsPersonalizer.Stage?,
    /** The accepted fit that produced the active weights (null for defaults / unknown). */
    val activeFit: FsrsFitRecord?,
    /** The most recent pass, accepted or not (null if the personaliser never ran). */
    val lastRun: FsrsFitRecord?,
    /** True after a learner reset: no new fit runs until it is allowed again. */
    val paused: Boolean
) {
    /** Resetting is only meaningful while personalised weights are active. */
    val canReset: Boolean get() = personalised

    companion object {
        fun build(
            reviewCount: Int,
            currentWeights: FsrsWeights,
            activeFit: FsrsFitRecord?,
            lastRun: FsrsFitRecord?,
            paused: Boolean
        ): FsrsPersonalizationStatus {
            val count = reviewCount.coerceAtLeast(0)
            val available = FsrsPersonalizer.stageFor(count)
            val toNext = when (available) {
                FsrsPersonalizer.Stage.NONE -> FsrsPersonalizer.STAGE1_MIN - count
                FsrsPersonalizer.Stage.LIGHT -> FsrsPersonalizer.STAGE2_MIN - count
                FsrsPersonalizer.Stage.MEDIUM -> FsrsPersonalizer.STAGE3_MIN - count
                FsrsPersonalizer.Stage.FULL -> null
            }
            val personalised = currentWeights != FsrsWeights.DEFAULT
            return FsrsPersonalizationStatus(
                reviewCount = count,
                availableStage = available,
                reviewsToNextStage = toNext,
                personalised = personalised,
                activeStage = if (personalised) activeFit?.stage else FsrsPersonalizer.Stage.NONE,
                activeFit = if (personalised) activeFit else null,
                lastRun = lastRun,
                paused = paused
            )
        }
    }
}
