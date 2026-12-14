package com.example.domain.engine

import kotlin.math.ceil

/**
 * Converts the configured learner work into an expected playable duration.
 *
 * Explicit seconds are set by the content composer after it has fixed the
 * transcript excerpt, item count, audio replay count and response target.
 * Legacy beat types use content quantities where available, then the authored
 * estimate as a compatibility fallback. This is a planning estimate, not a
 * measurement of wall-clock time.
 */
object SessionActivityDurationEstimator {

    fun estimateSeconds(beat: DailySessionBeat): Int {
        beat.playableDurationSeconds?.takeIf { it > 0 }?.let { return it }
        beat.writingPrompt?.let { prompt ->
            return secondsForWords(prompt.minWords, 24) + 90
        }
        beat.readingPassage?.let { return estimateReadingSeconds(it) }
        beat.authenticListeningMission?.let { mission ->
            val audio = (mission.segmentEndSec - mission.segmentStartSec).coerceAtLeast(0)
            val replayCount = Regex("(?i)([1-4])-mal").find(beat.adaptation?.modifiedConstraintDe.orEmpty())
                ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
            return audio * replayCount + beat.quizProbes.size * 35 + 45
        }
        if (beat.srsCards.isNotEmpty()) return beat.srsCards.size * 32 + 25
        if (beat.quizProbes.isNotEmpty()) return beat.quizProbes.size * 40 + 30
        if (beat.adaptiveProductionPrompts.isNotEmpty()) {
            val promptCount = beat.adaptiveProductionPrompts.size
            val phaseSeconds = when (beat.sessionPhase) {
                SessionPhase.DISCOVER -> 90
                SessionPhase.INPUT -> 150
                SessionPhase.LANGUAGE -> 150
                SessionPhase.LISTEN -> 120
                SessionPhase.PRODUCE -> 180
                SessionPhase.REFINE -> 210
                SessionPhase.RETAIN -> 90
                null -> 150
            }
            return phaseSeconds * promptCount
        }
        if (beat.mediationScenario != null) return 180
        if (beat.footballScenario != null) return 150
        if (beat.personalizedExercise != null) return 180
        return beat.estimatedMinutes.coerceAtLeast(0) * 60
    }

    fun estimateReadingSeconds(passage: com.example.domain.model.C1ReadingPassage): Int {
        val words = passage.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        return secondsForWords(words, 210) + passage.comprehensionTasks.size * 35 + 30
    }

    fun totalSeconds(beats: List<DailySessionBeat>): Int =
        beats.sumOf(::estimateSeconds)

    fun ceilMinutes(seconds: Int): Int =
        ceil(seconds.coerceAtLeast(0) / 60.0).toInt()

    private fun secondsForWords(words: Int, wordsPerMinute: Int): Int =
        ceil(words.coerceAtLeast(0) * 60.0 / wordsPerMinute.coerceAtLeast(1)).toInt()
}
