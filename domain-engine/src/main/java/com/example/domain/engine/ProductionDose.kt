package com.example.domain.engine

import com.example.domain.model.C1SkillDomain

/**
 * Production dose (4 Dec 2026, Instinct; learning-lane rec 6): 2-3 short timed writes per week
 * with per-piece feedback and a rewrite instead of one long weekly essay, and 4/3/2 speaking
 * repetition. Pure domain logic, no UI. All numeric parameters marked ASSUMED are evidence-guided
 * design values, not measured on learners:
 *  - 4/3/2: Nation 1989 (same talk told three times under shrinking time), de Jong and Perfetti 2011.
 *  - short timed writing + feedback + rewrite: Kang and Han 2015 (written corrective feedback), de Jong
 *    on repeated task performance. Piece length and timers are ASSUMED.
 */
enum class ProductionAddOnType { SHORT_WRITE, FOUR_THREE_TWO }

data class ProductionAddOn(
    val type: ProductionAddOnType,
    val reasonDe: String,
    /** Minutes this add-on needs inside the PRODUCE/REFINE phases (ASSUMED). */
    val minutes: Int
)

/** What the learner already did this week; supplied by the caller from stored sessions. */
data class ProductionHistory(
    val shortWritesThisWeek: Int = 0,
    val fourThreeTwoThisWeek: Int = 0,
    val daysSinceLastShortWrite: Int = Int.MAX_VALUE,
    val daysSinceLastFourThreeTwo: Int = Int.MAX_VALUE
)

object ProductionDosePolicy {
    const val SHORT_WRITES_PER_WEEK = 3          // ASSUMED, within the report's "2-3"
    const val MIN_SESSION_MINUTES_SHORT_WRITE = 15 // ~8 min write + feedback + rewrite
    const val SHORT_WRITE_MINUTES = 12
    const val FOUR_THREE_TWO_PER_WEEK = 1        // ASSUMED; 2 in a speaking-focus week
    const val FOUR_THREE_TWO_MIN_GAP_DAYS = 2    // spacing between runs, ASSUMED
    const val MIN_SESSION_MINUTES_432 = 20
    const val FOUR_THREE_TWO_MINUTES = 12        // 4+3+2 speaking plus set-up and wrap-up

    /**
     * At most one add-on per session. Speaking wins when its weakness is at least writing's
     * (speaking shows the dose cliff: 0 -> 9 min/week lifts it most), else writing. Null when
     * the session is too short or the weekly dose is already met.
     */
    fun recommend(
        profile: SessionProfile,
        sessionMinutes: Int,
        weaknessScores: Map<C1SkillDomain, Float>,
        history: ProductionHistory
    ): ProductionAddOn? {
        val speakTarget = if (profile == SessionProfile.SPEAKING) 2 else FOUR_THREE_TWO_PER_WEEK
        val canSpeak = sessionMinutes >= MIN_SESSION_MINUTES_432 &&
            history.fourThreeTwoThisWeek < speakTarget &&
            history.daysSinceLastFourThreeTwo >= FOUR_THREE_TWO_MIN_GAP_DAYS
        val canWrite = sessionMinutes >= MIN_SESSION_MINUTES_SHORT_WRITE &&
            history.shortWritesThisWeek < SHORT_WRITES_PER_WEEK &&
            history.daysSinceLastShortWrite >= 1
        val speakWeak = weaknessScores[C1SkillDomain.SPEAKING] ?: 0f
        val writeWeak = weaknessScores[C1SkillDomain.WRITING] ?: 0f
        val speaking = ProductionAddOn(
            ProductionAddOnType.FOUR_THREE_TWO,
            "Sprechen: dasselbe Thema dreimal erzählen, 4, 3 und 2 Minuten, jedes Mal flüssiger.",
            FOUR_THREE_TWO_MINUTES
        )
        val writing = ProductionAddOn(
            ProductionAddOnType.SHORT_WRITE,
            "Schreiben: ein kurzer Text mit Zeitlimit, Rückmeldung und Neufassung statt eines langen Aufsatzes.",
            SHORT_WRITE_MINUTES
        )
        return when {
            canSpeak && canWrite -> when {
                profile == SessionProfile.WRITING -> writing
                profile == SessionProfile.SPEAKING -> speaking
                speakWeak >= writeWeak -> speaking
                else -> writing
            }
            canSpeak -> speaking
            canWrite -> writing
            else -> null
        }
    }
}

/** One short timed piece: write under a limit, get feedback, rewrite (mandatory). */
class ShortWriteSession(
    val minWords: Int = MIN_WORDS,
    val maxWords: Int = MAX_WORDS,
    val timeLimitSeconds: Int = TIME_LIMIT_SECONDS
) {
    enum class Stage { WRITE, FEEDBACK, REWRITE, DONE }

    var stage: Stage = Stage.WRITE
        private set
    var draft: String = ""
        private set
    var rewrite: String = ""
        private set
    var elapsedSeconds: Int = 0
        private set

    /** Draft submitted by the learner or by the timer; empty drafts are rejected. */
    fun submitDraft(text: String, elapsedSeconds: Int): Boolean {
        if (stage != Stage.WRITE || text.isBlank()) return false
        draft = text.trim()
        this.elapsedSeconds = elapsedSeconds.coerceIn(0, timeLimitSeconds)
        stage = Stage.FEEDBACK
        return true
    }

    fun timedOut(elapsedSeconds: Int): Boolean = elapsedSeconds >= timeLimitSeconds

    /** Feedback is shown, then the rewrite is required before the piece counts. */
    fun feedbackShown(): Boolean {
        if (stage != Stage.FEEDBACK) return false
        stage = Stage.REWRITE
        return true
    }

    fun submitRewrite(text: String): Boolean {
        if (stage != Stage.REWRITE || !SpeakingReformulationLoop.canSubmit(draft, text)) return false
        rewrite = text.trim()
        stage = Stage.DONE
        return true
    }

    val wordCount: Int get() = countWords(draft)
    val withinLength: Boolean get() = wordCount in minWords..maxWords
    /** Words per minute of the draft; 0 until a draft exists. */
    val wordsPerMinute: Float get() =
        if (elapsedSeconds <= 0 || draft.isEmpty()) 0f else wordCount * 60f / elapsedSeconds

    companion object {
        const val MIN_WORDS = 60            // ASSUMED
        const val MAX_WORDS = 150           // ASSUMED
        const val TIME_LIMIT_SECONDS = 600  // ASSUMED: 10 minutes
        fun countWords(text: String): Int = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
}

/** 4/3/2: same topic, three retellings with 4, 3, then 2 minutes. */
class FourThreeTwoSession(val topic: String) {
    val roundSeconds: List<Int> = ROUND_SECONDS
    private val words = mutableListOf<Int>()
    private val usedSeconds = mutableListOf<Int>()

    val roundIndex: Int get() = words.size
    val isDone: Boolean get() = words.size == roundSeconds.size
    val currentLimitSeconds: Int? get() = roundSeconds.getOrNull(words.size)

    /** Records a finished round: words spoken (from the transcript) and seconds actually used. */
    fun completeRound(wordsSpoken: Int, secondsUsed: Int): Boolean {
        val limit = currentLimitSeconds ?: return false
        if (wordsSpoken < 0 || secondsUsed <= 0) return false
        words += wordsSpoken
        usedSeconds += secondsUsed.coerceAtMost(limit)
        return true
    }

    /** Words per minute per completed round. */
    fun wordsPerMinute(): List<Float> = words.indices.map { words[it] * 60f / usedSeconds[it] }

    /**
     * Fluency gain = last wpm / first wpm. Below 1.0 the learner got slower; the report says so
     * instead of calling it a success. Null until at least two rounds are done.
     */
    fun fluencyGain(): Float? {
        val w = wordsPerMinute()
        return if (w.size < 2 || w.first() <= 0f) null else w.last() / w.first()
    }

    companion object {
        val ROUND_SECONDS = listOf(240, 180, 120)
    }
}
