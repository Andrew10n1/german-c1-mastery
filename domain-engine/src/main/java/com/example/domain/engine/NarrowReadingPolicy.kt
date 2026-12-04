package com.example.domain.engine

import com.example.domain.model.C1ReadingPassage

/**
 * Narrow reading (owner-approved, 4 Dec 2026, Instinct; vocab-yield item 4):
 * staying with one topic and one author across a series recycles vocabulary,
 * so a started series continues with its next unread part before any other
 * selection (interest ranking, coverage band) gets a say.
 */
object NarrowReadingPolicy {

    /**
     * The next unread part of any series the learner has started, lowest order first.
     * Continuation only follows a contiguous completed prefix: part 1 read unlocks
     * part 2, parts 1-2 read unlock part 3. A gap (part 2 read without part 1) is
     * not a started series, so nothing is forced; the unread part is picked by the
     * normal selection path instead.
     */
    fun nextInSeries(
        passages: List<C1ReadingPassage>,
        completedIds: Set<String>
    ): C1ReadingPassage? = passages
        .filter { it.seriesId != null && it.seriesOrder > 1 && it.id !in completedIds }
        .filter { next ->
            passages
                .filter { it.seriesId == next.seriesId && it.seriesOrder < next.seriesOrder }
                .all { it.id in completedIds }
        }
        .minByOrNull { it.seriesOrder }
}
