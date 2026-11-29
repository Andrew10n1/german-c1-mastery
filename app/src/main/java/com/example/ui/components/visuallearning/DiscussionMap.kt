package com.example.ui.components.visuallearning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.ArgumentMove
import com.example.domain.engine.DiscussionEngine
import com.example.domain.engine.DiscussionFeedback
import com.example.domain.engine.DiscussionFeedbackEvaluator
import com.example.domain.engine.DiscussionProgress
import com.example.domain.engine.DiscussionTopic
import com.example.domain.engine.DiscussionTurn
import com.example.domain.engine.Perspective
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette

/**
 * Discussion visual (worker B, completion run; MASTER-SPEC §19, §21).
 *
 * The discussion track's own visual — deliberately NOT the speaking
 * scaffold reused: a multi-perspective argument map. The topic's three
 * curated perspectives ([DiscussionEngine.topics]) are columns; the
 * learner's turns land under the perspective they argued (UI-recorded
 * choice, never inferred from text); the 11 argument moves
 * ([ArgumentMove] + [DiscussionEngine.moveStems]) are tappable chips,
 * with detected moves marked by border + text, never colour alone; the
 * discussion-specific feedback ([DiscussionFeedback]) scores concession
 * and counter-argument use, not generic production dimensions.
 *
 * The collapsed move score ([DiscussionFeedback.scorePercent]) is computed
 * by the evaluator but deliberately NOT rendered: no %, no stars, no ring,
 * no bar. The feedback section leads with the four real discussion concepts
 * instead (concession, counter-argument, perspectives, detected moves),
 * each with the learner's own verbatim evidence (29 Nov 2026).
 *
 * Data comes only from the engine's curated topics and the learner's own
 * turns. No perspective, claim or move is ever invented: with no turns
 * yet the map still shows the real topic (perspectives + move stems) and
 * says honestly that no contributions exist yet.
 *
 * Accessibility: every perspective, turn and move also exists as a real
 * Text node (same data), so TalkBack and tests never depend on layout.
 * Interactive chips keep a 48 dp minimum touch height.
 */

data class DiscussionMapData(
    val topic: DiscussionTopic,
    val turns: List<DiscussionTurn> = emptyList(),
    val progress: DiscussionProgress = DiscussionProgress.EMPTY,
    /** Discussion-specific feedback; null until the first turn is evaluated. */
    val feedback: DiscussionFeedback? = null,
    /** Perspective the learner is currently arguing; null = none chosen. */
    val selectedPerspectiveId: String? = null
)

/**
 * Build map data for a topic from the learner's turns. Feedback is
 * evaluated from the turns on this topic only; the progress record is
 * carried through so the card can show completion.
 */
fun discussionMapFromTopic(
    topic: DiscussionTopic,
    turns: List<DiscussionTurn>,
    progress: DiscussionProgress = DiscussionProgress.EMPTY,
    selectedPerspectiveId: String? = null
): DiscussionMapData {
    val topicTurns = turns.filter { it.topicId == topic.id }
    val feedback = if (topicTurns.isEmpty()) null
    else DiscussionFeedbackEvaluator.evaluate(topic, topicTurns)
    return DiscussionMapData(
        topic = topic,
        turns = topicTurns,
        progress = progress,
        feedback = feedback,
        selectedPerspectiveId = selectedPerspectiveId
    )
}

@Composable
fun DiscussionMapCard(
    data: DiscussionMapData,
    modifier: Modifier = Modifier,
    onPerspectiveClick: (Perspective) -> Unit = {},
    onMoveClick: (ArgumentMove) -> Unit = {}
) {
    val palette = LocalVibePalette.current
    val detectedMoves = data.feedback?.detectedMoves?.map { it.move }?.toSet().orEmpty()
    val turnsByPerspective = data.turns.groupBy { it.perspectiveId }
    // Per-turn move evidence, detected once per turns change — not on
    // every recomposition. `feedback.detectedMoves` cannot supply it: the
    // evaluator aggregates across turns and drops which turn each move
    // came from (P2-12).
    val evidenceByTurn = remember(data.turns) {
        data.turns.associateWith { DiscussionFeedbackEvaluator.detectMoves(it.replyText) }
    }
    DsCard(modifier = modifier.testTag("discussion_map")) {
        Text(
            text = "DISKUSSION · §19",
            style = DsKickerStyle,
            color = palette.primaryAccent
        )
        Text(
            text = data.topic.titleDe,
            style = DsArticleTitle,
            color = palette.textPrimary
        )
        Text(
            text = "Mehrere Perspektiven, keine vorgegebene Meinung. " +
                "Vertrete bewusst auch eine Gegenposition.",
            style = DsReadingBody,
            color = palette.textSecondary
        )
        // Progression: turns taken, moves used, completion.
        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            DsPill(
                text = "${data.turns.size}/3 Beiträge",
                mood = DsMood.NEUTRAL
            )
            DsPill(
                text = "${detectedMoves.size} Moves nachgewiesen",
                mood = DsMood.NEUTRAL
            )
            if (data.progress.isTopicComplete(data.topic.id)) {
                DsPill(text = "Thema diskutiert", mood = DsMood.GOLD)
            }
        }
        // Perspective columns: label + curated claim + turns arguing it.
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            for (perspective in data.topic.perspectives) {
                val selected = data.selectedPerspectiveId == perspective.id
                val turns = turnsByPerspective[perspective.id].orEmpty()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discussion_perspective_${perspective.id}")
                        .clickable { onPerspectiveClick(perspective) }
                        .semantics {
                            contentDescription = "Perspektive ${perspective.labelDe}: " +
                                "${perspective.claimDe}. ${turns.size} Beiträge."
                        },
                    shape = RoundedCornerShape(DsSpace.md),
                    color = palette.elevatedSurface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) palette.primaryAccent else palette.borderStroke
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = DsSpace.md, vertical = DsSpace.sm
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = perspective.labelDe,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            if (selected) {
                                DsPill(text = "Gewählt", mood = DsMood.PRIMARY)
                            }
                            DsPill(
                                text = "${turns.size} Beiträge",
                                mood = DsMood.NEUTRAL
                            )
                        }
                        Text(
                            text = perspective.claimDe,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        for ((index, turn) in turns.withIndex()) {
                            val evidence = evidenceByTurn[turn].orEmpty()
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "„${turn.replyText.trim().take(240)}“",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.testTag(
                                        "discussion_turn_${perspective.id}_$index"
                                    )
                                )
                                if (evidence.isNotEmpty()) {
                                    Text(
                                        text = "Nachgewiesen: " + evidence.joinToString(", ") {
                                            it.move.labelDe
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.primaryAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // Turns without a chosen perspective (argued, but not assigned).
        val unassigned = turnsByPerspective[null].orEmpty()
        if (unassigned.isNotEmpty()) {
            Text(
                text = "Beiträge ohne gewählte Perspektive: ${unassigned.size}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.testTag("discussion_turns_unassigned")
            )
        }
        if (data.turns.isEmpty()) {
            Text(
                text = "Noch keine Beiträge — wähle eine Perspektive und antworte.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("discussion_map_empty")
            )
        }
        // Argument moves: all 11 starters as tappable chips; detected ones
        // are marked by border + the word "Nachgewiesen", never colour alone.
        Text(
            text = "Argumentations-Moves",
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            for (move in ArgumentMove.entries) {
                val detected = move in detectedMoves
                val stem = DiscussionEngine.moveStems[move].orEmpty()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("discussion_move_${move.name}")
                        .clickable { onMoveClick(move) },
                    shape = RoundedCornerShape(DsSpace.md),
                    color = palette.elevatedSurface,
                    border = BorderStroke(
                        1.dp,
                        if (detected) palette.primaryAccent else palette.borderStroke
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = DsSpace.md, vertical = DsSpace.sm
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            Text(
                                text = move.labelDe,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (detected) {
                                Text(
                                    text = "Nachgewiesen",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primaryAccent
                                )
                            }
                        }
                        if (stem.isNotBlank()) {
                            Text(
                                text = stem,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
        // Discussion-specific feedback (never the generic 5-dimension text).
        // The collapsed move score (feedback.scorePercent) is computed by the
        // evaluator but deliberately NOT rendered here — no %, no stars, no
        // ring, no bar. The section leads with the four real discussion
        // concepts instead, each with the learner's own verbatim evidence.
        data.feedback?.let { feedback ->
            Column(
                modifier = Modifier.testTag("discussion_feedback"),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text(
                    text = "Diskussions-Rückmeldung",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                // 1 · Zugeständnis — with the verbatim CONCEDE excerpt when present.
                val concession = feedback.detectedMoves.firstOrNull {
                    it.move == ArgumentMove.CONCEDE
                }
                Text(
                    text = "Zugeständnis: " + if (feedback.concessionUsed) "nachgewiesen" else "fehlt noch",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("discussion_feedback_concession")
                )
                if (concession != null) {
                    Text(
                        text = "„${concession.replyExcerpt}“",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("discussion_feedback_concession_excerpt")
                    )
                }
                // 2 · Gegenargument — with the verbatim COUNTER excerpt when present.
                val counter = feedback.detectedMoves.firstOrNull {
                    it.move == ArgumentMove.COUNTER
                }
                Text(
                    text = "Gegenargument: " + if (feedback.counterUsed) "nachgewiesen" else "fehlt noch",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("discussion_feedback_counter")
                )
                if (counter != null) {
                    Text(
                        text = "„${counter.replyExcerpt}“",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("discussion_feedback_counter_excerpt")
                    )
                }
                // 3 · Perspektiven — count, which are argued, which are still open.
                val addressed = data.topic.perspectives.filter {
                    it.id in feedback.perspectivesAddressed
                }
                val unargued = data.topic.perspectives.filter {
                    it.id !in feedback.perspectivesAddressed
                }
                Text(
                    text = "Perspektiven: ${addressed.size} von ${data.topic.perspectives.size}" +
                        if (addressed.isEmpty()) " — keine gewählt"
                        else " — " + addressed.joinToString(", ") { it.labelDe },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("discussion_feedback_perspectives")
                )
                if (unargued.isNotEmpty()) {
                    Text(
                        text = "Fehlt noch: " + unargued.joinToString(", ") { it.labelDe },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.testTag("discussion_feedback_perspectives_missing")
                    )
                }
                // 4 · Nachgewiesene Moves — per move: label + matched phrase + verbatim excerpt.
                Text(
                    text = "Moves nachgewiesen: ${feedback.detectedMoves.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("discussion_feedback_moves")
                )
                if (feedback.detectedMoves.isEmpty()) {
                    Text(
                        text = "Keine Moves nachgewiesen",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                for (evidence in feedback.detectedMoves) {
                    Text(
                        text = "${evidence.move.labelDe} — „${evidence.replyExcerpt}“ " +
                            "(${evidence.matchedPhrase})",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag(
                            "discussion_feedback_move_${evidence.move.name}"
                        )
                    )
                }
                Text(
                    text = "Nächster Schritt: ${feedback.nextStepDe}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = feedback.limitationDe,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                // Cross-topic profile: real learner history, already in scope.
                Text(
                    text = "Themen diskutiert: ${data.progress.completedTopicCount} " +
                        "von ${data.progress.discussedTopicCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    modifier = Modifier.testTag("discussion_feedback_topics")
                )
            }
        }
        // Move stems scroll note: the chips above already carry the stems;
        // the horizontal strip is the compact overview for small screens.
        Row(
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            for (move in ArgumentMove.entries) {
                val detected = move in detectedMoves
                DsPill(
                    // Detected moves are marked by text as well as colour:
                    // colour alone is not a marker (P2-12).
                    text = if (detected) "${move.labelDe} · Nachgewiesen" else move.labelDe,
                    mood = if (detected) DsMood.PRIMARY else DsMood.NEUTRAL
                )
            }
        }
    }
}
