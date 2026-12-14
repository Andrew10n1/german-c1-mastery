package com.example.domain.engine

/** Instinct, 2026-11-23. Preferences tune optional practice, never discard an ordered lesson. */
data class LearnerPracticePreferences(
    val feedbackIntensity: String = "Ausgewogen",
    val speakingIntensity: String = "Ausgewogen",
    val reviewFrequencyDays: Int = 1,
    val preferredFormats: Set<String> = setOf("Story", "Infografik", "Medien"),
    /** Learner's target memory retention for review timing (0.72–0.97, default 0.90). 3 Dec 2026, Instinct. */
    val targetRetention: Float = 0.90f
) {
    fun feedbackInstruction(): String = when (feedbackIntensity) {
        "Kompakt" -> "Give concise feedback: at most two prioritized issues, one example each. Preserve all required assessment fields."
        "Rigoros" -> "Give detailed explanations of the two highest-impact issues, with reasons and a transfer example. Preserve all required assessment fields."
        else -> "Explain the two highest-impact issues briefly, with a useful example. Preserve all required assessment fields."
    }

    fun orderOptionalPractice(queue: List<DailySessionBeat>): List<DailySessionBeat> {
        // Never break a connected unit or a required remediation/transfer sequence.
        if (queue.any { it.repoUnit != null || it.authenticLessonId != null || it.adaptiveTask != null }) return queue
        val speaking = setOf(DailyBeatType.SPONTANEOUS_SPEAKING, DailyBeatType.LIVE_TACTICAL_TRANSFER, DailyBeatType.NATIVE_SPEED_ECHO)
        fun weight(beat: DailySessionBeat): Int {
            val format = when (beat.beatType) {
                DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> "Infografik"
                DailyBeatType.NATIVE_MEDIA_IMMERSION -> "Medien"
                DailyBeatType.BLIND_LISTENING_SCENE -> "Story"
                else -> null
            }
            val formatWeight = if (format != null && format in preferredFormats) 1 else 0
            val speakingWeight = if (beat.beatType !in speaking) 0 else when (speakingIntensity) {
                "Fokus Sprechen" -> 2
                "Niedrig" -> -2
                else -> 0
            }
            return formatWeight + speakingWeight
        }
        return queue.sortedByDescending(::weight).mapIndexed { i, beat -> beat.copy(sectorNumber = i + 1) }
    }

    /** Review cadence governs early practice only. Overdue/weak words must never be suppressed. */
    fun includeUpcomingReview(lastReviewedAt: Long, now: Long): Boolean =
        lastReviewedAt <= 0 || now - lastReviewedAt >= reviewFrequencyDays.coerceIn(1, 7) * 86_400_000L
}
