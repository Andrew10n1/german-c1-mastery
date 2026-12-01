package com.example.domain.engine

import com.example.data.local.DiscussionTurnEntity

/**
 * Durable [DiscussionProgress] persistence (completion run; MASTER-SPEC §19).
 *
 * The discussion turns the learner takes live in [DiscussionTurnEntity]
 * (`discussion_turns`, Room v25) — one row per turn, keyed by
 * (topicId, turnIndex). One row per turn instead of a JSON blob: the rows
 * are queryable, per-topic clearing is a single DELETE, and no JSON
 * encoder is needed.
 *
 * Honest limits of this mapping:
 * - [DiscussionTurn] carries no per-turn timestamp, so [recordedAt] is the
 *   time the progress was SAVED, not the time the turn was taken. All turns
 *   saved together share one timestamp.
 * - Turn ORDER inside a topic is the [DiscussionTurnEntity.turnIndex];
 *   restoring replays turns in that order, which is what
 *   [DiscussionProgress.recordTurn] recorded.
 * - Completion is always re-derived on restore ([DiscussionProgress.isTopicComplete]
 *   re-runs move detection on the restored reply texts), never stored as a
 *   flag — a stored "complete" can never disagree with the turns it came from.
 */

/** Turns of this progress as Room rows, in topic-then-turn order. */
fun DiscussionProgress.toTurnEntities(now: Long = System.currentTimeMillis()): List<DiscussionTurnEntity> =
    turnsByTopic.entries.sortedBy { it.key }.flatMap { (topicId, turns) ->
        turns.mapIndexed { index, turn ->
            DiscussionTurnEntity(
                topicId = topicId,
                turnIndex = index,
                perspectiveId = turn.perspectiveId,
                replyText = turn.replyText,
                recordedAt = now
            )
        }
    }

/** Rebuilds in-memory progress from Room rows (any order — rows are sorted by topic, then turn). */
fun List<DiscussionTurnEntity>.toDiscussionProgress(): DiscussionProgress {
    var progress = DiscussionProgress.EMPTY
    sortedWith(compareBy({ it.topicId }, { it.turnIndex })).forEach { entity ->
        progress = progress.recordTurn(
            DiscussionTurn(
                topicId = entity.topicId,
                perspectiveId = entity.perspectiveId,
                replyText = entity.replyText
            )
        )
    }
    return progress
}

/** Topic ids with at least one stored turn — the input the session generator rotates past. */
fun List<DiscussionTurnEntity>.discussedDiscussionTopicIds(): Set<String> =
    map { it.topicId }.toSet()

/** Topic ids whose stored turns satisfy the documented completion rule. */
fun List<DiscussionTurnEntity>.completedDiscussionTopicIds(): Set<String> {
    val progress = toDiscussionProgress()
    return progress.turnsByTopic.keys.filter { progress.isTopicComplete(it) }.toSet()
}
