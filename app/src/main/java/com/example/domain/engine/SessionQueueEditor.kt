package com.example.domain.engine

/**
 * Stores only beat types, never copies of exercise content. Every rebuild resolves the user's
 * choices against the current controller candidates, so rejected/deleted content cannot be
 * kept alive by an edit. Unavailable choices are dropped, and an empty result falls back to
 * the controller queue rather than making the player unplayable.
 */
object SessionQueueEditor {
    fun resolve(
        order: List<DailyBeatType>?,
        available: List<DailySessionBeat>,
        automatic: List<DailySessionBeat>
    ): List<DailySessionBeat> {
        // A type-only edit cannot represent a durable ordered lesson. Preserve the
        // selected whole unit (or the explicit single-stage short mode) unchanged.
        if (order == null || automatic.any { it.authenticLessonId != null }) return automatic
        val byType = available.filter { it.authenticLessonId == null }.associateBy { it.beatType }
        val edited = order.distinct().mapNotNull(byType::get)
        return (edited.ifEmpty { automatic }).mapIndexed { index, beat ->
            beat.copy(sectorNumber = index + 1)
        }
    }

    fun move(order: List<DailyBeatType>, type: DailyBeatType, direction: Int): List<DailyBeatType> {
        val index = order.indexOf(type)
        val target = index + direction
        if (index < 0 || direction !in listOf(-1, 1) || target !in order.indices) return order
        return order.toMutableList().apply {
            this[index] = this[target]
            this[target] = type
        }
    }

    fun remove(order: List<DailyBeatType>, type: DailyBeatType): List<DailyBeatType> =
        if (order.size <= 1) order else order.filterNot { it == type }

    fun add(order: List<DailyBeatType>, type: DailyBeatType, available: Set<DailyBeatType>): List<DailyBeatType> =
        if (type !in available || type in order) order else order + type
}
