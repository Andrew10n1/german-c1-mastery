package com.example.domain.engine

import com.example.domain.model.C1ReadingPassage

/**
 * Narrow reading (owner-approved, 4 Dec 2026, Instinct; vocab-yield item 4):
 * staying with one topic and one author across a series recycles vocabulary,
 * so a started series continues with its next unread part before any other
 * selection (interest ranking, coverage band) gets a say.
 */
object NarrowReadingPolicy {

    /** The next unread part of any series the learner has started, lowest order first. */
    fun nextInSeries(
        passages: List<C1ReadingPassage>,
        completedIds: Set<String>
    ): C1ReadingPassage? = passages
        .filter { it.seriesId != null && it.id !in completedIds }
        .filter { next ->
            passages.any {
                it.seriesId == next.seriesId && it.seriesOrder == next.seriesOrder - 1 &&
                    it.id in completedIds
            }
        }
        .minByOrNull { it.seriesOrder }
}
