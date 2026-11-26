package com.example.domain.engine

/**
 * Keeps the connected journey intact and in order. It selects only a prefix
 * whose configured activities fit the requested duration. No partial activity
 * is cut, and later stages remain persisted for resumption.
 */
object AuthenticLessonQueuePolicy {
    fun select(
        ordinary: List<DailySessionBeat>,
        lesson: List<DailySessionBeat>,
        minutes: Int,
        maxBeats: Int,
        acuteOverride: Boolean
    ): List<DailySessionBeat>? {
        if (acuteOverride || lesson.isEmpty() || minutes <= 0 || maxBeats <= 0) return null
        val ordered = lesson.sortedBy { it.authenticLessonStageOrdinal ?: Int.MAX_VALUE }
        val limit = minutes * 60
        val selected = mutableListOf<DailySessionBeat>()
        var spent = 0
        ordered.take(maxBeats).forEach { beat ->
            val seconds = SessionActivityDurationEstimator.estimateSeconds(beat)
            if (spent + seconds > limit) return@forEach
            selected += beat
            spent += seconds
        }
        if (selected.isEmpty()) return null
        val isUnderfilled = selected.size < ordered.size
        return if (isUnderfilled) {
            selected.mapIndexed { index, beat ->
                beat.copy(
                    controllerReason = beat.controllerReason +
                        " · Teil der zusammenhängenden Lektion; weitere Schritte bleiben für die Fortsetzung gespeichert",
                    title = if (index == 0) "Kurzlektion: " + beat.title else beat.title
                )
            }
        } else selected
    }
}
