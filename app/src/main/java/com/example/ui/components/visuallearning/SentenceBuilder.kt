package com.example.ui.components.visuallearning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.ErrorMicroDrill
import com.example.domain.model.GrammarRole
import com.example.ui.components.grammarRoleColor
import com.example.ui.ds.DsShape
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.LocalVibePalette

/**
 * Interactive sentence builder — tap word chips into sentence slots in the
 * correct order (MASTER-SPEC §18.2/§18.3: APPLY / interactive practice).
 *
 * This is a NEW, standalone, data-driven builder in
 * `...ui.components.visuallearning`. It is deliberately NOT the existing
 * lesson-role `SentenceBuilder` in `...ui.components` (which delegates to
 * `InteractiveClauseSnapCard` and is owned by the reusable-lesson-roles
 * system): that role keeps working untouched, and the integration worker
 * decides whether/when this builder replaces or complements it at a
 * call site. Do not import the other `SentenceBuilder` into this file —
 * same simple name, different package.
 *
 * State & survival:
 * - The built order is kept in `rememberSaveable` as a comma-joined index
 *   string (a plain String is the most robust saveable payload — no
 *   custom Saver, no Parcelable model — so the state survives rotation
 *   and process death/interruption exactly like any other saveable state).
 *   The same applies to the checked / completed / attempts state below.
 *   The key is the puzzle id, so a new puzzle starts clean.
 * - Tapping a pool chip appends it to the slots; tapping a filled slot
 *   returns that word to the pool. "Prüfen" is enabled only when every
 *   slot is filled. A wrong check marks each slot right/wrong by text
 *   AND border AND icon (never colour alone), reports it once via
 *   [onFirstWrong], and leaves the order editable for a retry. A right
 *   check shows the completion state and calls [onSolved] once.
 * - Structural feedback (lane B push 3, directive §3.5 Üben rules):
 *   a puzzle may carry [StructuralFeedback]. Correct → the completion
 *   state reveals WHY the sentence works (rule + distinction, relevant
 *   words emphasised). Incorrect → the feedback names the linguistic
 *   difference: the learner's word against the correct word per
 *   differing slot. Difficult → a scaffold hint narrows the space
 *   without revealing the answer (shown after the first wrong attempt).
 *   Repeated error → the next exercise targets the misconception: the
 *   caller passes an [ErrorMicroDrill] (from
 *   ErrorPatternEngine.generateMicroDrills data, diagnosed elsewhere)
 *   and it is shown after the second wrong attempt. This file invents
 *   no error-tracking model; it only displays what the caller supplies.
 *
 * TalkBack: every chip announces its word, its position and (after a
 * check) whether it is right or wrong; feedback is an assertive live
 * region; the completion state announces the finished sentence.
 *
 * Motion: none — no animation at all, so there is nothing for reduced
 * motion to suppress and nothing that can stall a Robolectric test clock.
 *
 * Test tags: `grammar_builder`, `grammar_builder_pool_chip_<poolIndex>`,
 * `grammar_builder_slot_<slotIndex>`, `grammar_builder_check`,
 * `grammar_builder_reset`, `grammar_builder_feedback`,
 * `grammar_builder_complete`.
 */

// ---------------------------------------------------------------------------
// Data model — plain data, no Compose, no lesson content.
// ---------------------------------------------------------------------------

/** One word chip in the pool, optionally role-annotated for its label. */
data class BuilderWord(
    val text: String,
    val role: GrammarRole? = null
)

/**
 * Structural feedback for one puzzle (lane B push 3). Every field is
 * caller-supplied and optional — a puzzle without feedback behaves
 * exactly as before.
 *
 * - [whyCorrect] / [ruleDe]: shown on a correct solve, explaining WHY
 *   the sentence works (the rule, the pattern, the distinction — in the
 *   sentence, with [emphasisedWords] picked out). A green check alone
 *   teaches nothing.
 * - [scaffoldHint]: a hint that narrows the space without revealing the
 *   answer; shown only after a first wrong attempt.
 * - [nextDrill]: the next exercise targeting the misconception, shown
 *   after the second wrong attempt. The drill comes from
 *   ErrorPatternEngine.generateMicroDrills data (diagnosed elsewhere);
 *   this file tracks no error model of its own.
 * The incorrect-case difference itself needs no data: the builder
 * computes the differing slots (learner's word vs. correct word) and
 * shows them.
 */
data class StructuralFeedback(
    val whyCorrect: String? = null,
    val ruleDe: String? = null,
    val emphasisedWords: Set<String> = emptySet(),
    val scaffoldHint: String? = null,
    val nextDrill: ErrorMicroDrill? = null
)

/**
 * A builder puzzle. [words] is the SHUFFLED pool as shown to the learner;
 * [correctOrder] lists pool indices in the correct sentence order, so the
 * same pool can serve any sentence without the library knowing German.
 * [topic] ties the puzzle to one of the 16 §18.1 topics for progress
 * reporting; [hint] is shown under the instruction when present.
 * [feedback] carries the optional structural feedback (see
 * [StructuralFeedback]); null means the classic verdict-only behaviour.
 */
data class SentenceBuilderPuzzle(
    val id: String,
    val instruction: String,
    val words: List<BuilderWord>,
    val correctOrder: List<Int>,
    val topic: GrammarTopic? = null,
    val hint: String? = null,
    val feedback: StructuralFeedback? = null
) {
    init {
        require(words.isNotEmpty()) { "SentenceBuilderPuzzle needs at least one word" }
        require(correctOrder.size == words.size) {
            "correctOrder must list every pool index exactly once"
        }
        require(correctOrder.toSet() == words.indices.toSet()) {
            "correctOrder must be a permutation of the pool indices"
        }
    }

    /** The correct sentence, in reading order. */
    val correctSentence: String get() = correctOrder.joinToString(" ") { words[it].text }
}

// ---------------------------------------------------------------------------
// Composable
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)

/**
 * Parses a comma-separated list of pool indices saved by a builder
 * ([SentenceBuilder], [WordFormationBuilder]) back into the selected indices.
 *
 * The saved csv can outlive the content it was saved against: the same
 * puzzle/word key with changed content (or a corrupt restore) can carry
 * duplicates or more indices than the current target. Duplicates are dropped
 * and the result is capped at [maxCount], so the selection can never be
 * longer than the target — a longer selection made the empty-slot
 * `repeat(target - selected.size)` placeholder loop crash with a negative
 * count (same class as P0-1 `DsSkeletonLines`; bug-pattern sweep, 29 Nov 2026).
 */
internal fun parseSelectedIndices(csv: String, validCount: Int, maxCount: Int = validCount): List<Int> =
    csv.split(",")
        .mapNotNull { it.toIntOrNull() }
        .filter { it in 0 until validCount }
        .distinct()
        .take(maxCount.coerceAtLeast(0))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SentenceBuilder(
    puzzle: SentenceBuilderPuzzle,
    modifier: Modifier = Modifier,
    onSolved: () -> Unit = {},
    onFirstWrong: ((submittedOrder: List<String>) -> Unit)? = null,
    onSecondWrong: ((submittedOrder: List<String>) -> Unit)? = null
) {
    val palette = LocalVibePalette.current

    // rememberSaveable payloads are plain primitives/String/Boolean/Int so
    // rotation and process death restore them with no custom Saver.
    var selectedCsv by rememberSaveable(puzzle.id) { mutableStateOf("") }
    var checked by rememberSaveable(puzzle.id) { mutableStateOf(false) }
    var completed by rememberSaveable(puzzle.id) { mutableStateOf(false) }
    var attempts by rememberSaveable(puzzle.id) { mutableStateOf(0) }
    var firstWrongReported by rememberSaveable(puzzle.id) { mutableStateOf(false) }
    var secondWrongReported by rememberSaveable(puzzle.id) { mutableStateOf(false) }

    val selected: List<Int> = parseSelectedIndices(selectedCsv, puzzle.words.size)
    val remaining: List<Int> = puzzle.words.indices.filter { it !in selected }
    val isFull = selected.size == puzzle.words.size
    val builtSentence = selected.joinToString(" ") { puzzle.words[it].text }
    // Per-slot correctness is only meaningful after a check.
    val slotCorrect: List<Boolean> =
        if (!checked) List(selected.size) { true }
        else selected.mapIndexed { slot, poolIndex -> puzzle.correctOrder.getOrNull(slot) == poolIndex }

    fun setSelected(next: List<Int>) {
        selectedCsv = next.joinToString(",")
        // Editing after a check clears the verdict for the changed slots.
        if (checked) checked = false
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("grammar_builder")
            .semantics { contentDescription = "Satzbaukasten: ${puzzle.instruction}" },
        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(
            1.dp,
            if (completed) palette.tertiaryAccent else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "SATZBAUKASTEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(text = puzzle.instruction, style = DsArticleTitle, color = palette.textPrimary)
            puzzle.topic?.let {
                Text(
                    text = "Thema: ${it.labelDe}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }
            puzzle.hint?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }

            // --- Slots: the sentence being built, in order. ---
            Text(
                text = "Dein Satz (${selected.size} von ${puzzle.words.size} Wörtern)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textSecondary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selected.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                        color = palette.elevatedSurface,
                        border = BorderStroke(1.dp, palette.borderStroke)
                    ) {
                        Text(
                            text = "Tippe unten ein Wort an, um zu beginnen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                selected.forEachIndexed { slot, poolIndex ->
                    val word = puzzle.words[poolIndex]
                    val correct = slotCorrect.getOrNull(slot) == true
                    val verdict = when {
                        !checked -> "noch nicht geprüft"
                        correct -> "richtig"
                        else -> "falsch, gehört hier nicht hin"
                    }
                    SlotChip(
                        text = word.text,
                        role = word.role,
                        state = when {
                            !checked -> SlotState.NEUTRAL
                            correct -> SlotState.CORRECT
                            else -> SlotState.WRONG
                        },
                        contentDescription = "Position ${slot + 1} von ${puzzle.words.size}: ${word.text}, $verdict. Antippen, um das Wort zurückzulegen.",
                        onClick = { if (!completed) setSelected(selected - poolIndex) },
                        enabled = !completed,
                        testTag = "grammar_builder_slot_$slot"
                    )
                }
                // Empty slot placeholders, so the target length stays visible.
                repeat((puzzle.words.size - selected.size).coerceAtLeast(0)) { emptyIndex ->
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, palette.borderStroke)
                    ) {
                        Text(
                            text = "· · ·",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // --- Pool: remaining word chips. ---
            Text(
                text = "Wörter",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textSecondary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                remaining.forEach { poolIndex ->
                    val word = puzzle.words[poolIndex]
                    PoolChip(
                        text = word.text,
                        role = word.role,
                        contentDescription = "Wort ${word.text}" +
                            (word.role?.let { ", Rolle: ${it.labelDe}" } ?: "") +
                            ". Antippen, um es an Position ${selected.size + 1} einzusetzen.",
                        onClick = { if (!completed) setSelected(selected + poolIndex) },
                        enabled = !completed,
                        testTag = "grammar_builder_pool_chip_$poolIndex"
                    )
                }
                if (remaining.isEmpty() && !completed) {
                    Text(
                        text = "Alle Wörter eingesetzt — jetzt prüfen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }

            // --- Actions. ---
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (!isFull) return@Button
                        attempts += 1
                        checked = true
                        if (selected == puzzle.correctOrder) {
                            completed = true
                            onSolved()
                        } else {
                            if (!firstWrongReported) {
                                firstWrongReported = true
                                onFirstWrong?.invoke(selected.map { puzzle.words[it].text })
                            }
                            // Second wrong attempt: the error is repeating, so
                            // the misconception — not just this try — is the
                            // signal. Reported once; the drill itself is shown
                            // from puzzle.feedback below.
                            if (attempts >= 2 && !secondWrongReported) {
                                secondWrongReported = true
                                onSecondWrong?.invoke(selected.map { puzzle.words[it].text })
                            }
                        }
                    },
                    enabled = isFull && !completed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryAccent,
                        contentColor = palette.onPrimaryAccent,
                        disabledContainerColor = palette.elevatedSurface,
                        disabledContentColor = palette.textSecondary
                    ),
                    modifier = Modifier
                        .testTag("grammar_builder_check")
                        .semantics {
                            contentDescription = "Prüfen: Reihenfolge kontrollieren"
                            stateDescription = if (isFull) "bereit" else "erst alle Wörter einsetzen"
                        }
                ) {
                    Text("Prüfen", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = {
                        selectedCsv = ""
                        checked = false
                        completed = false
                        // B-P1-3 (29 Nov 2026): the old reset left the attempt
                        // counters standing, so the "Versuch N" label kept
                        // counting from the pre-reset tries, the "next drill"
                        // section could appear on the first wrong check of
                        // the new try, and onFirstWrong/onSecondWrong never
                        // fired again for the retried puzzle.
                        attempts = 0
                        firstWrongReported = false
                        secondWrongReported = false
                    },
                    modifier = Modifier
                        .testTag("grammar_builder_reset")
                        .semantics { contentDescription = "Zurücksetzen: Satz leeren und neu beginnen" }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("Zurücksetzen", style = MaterialTheme.typography.labelLarge)
                }
                if (attempts > 0) {
                    Text(
                        text = "Versuch $attempts",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            // --- Feedback: assertive live region, text + icon + border. ---
            // Structural feedback (lane B push 3): not a verdict — a lesson.
            // Incorrect exposes the linguistic difference (the learner's word
            // against the correct word per differing slot); a scaffold hint
            // narrows the space without revealing the answer; a repeated
            // error surfaces the next exercise targeting the misconception.
            if (checked && !completed) {
                val wrongCount = slotCorrect.count { !it }
                // Differing slots: learner's word vs. the word that belongs there.
                val differingSlots: List<Pair<String, String>> = selected.mapIndexedNotNull { slot, poolIndex ->
                    val correctPoolIndex = puzzle.correctOrder.getOrNull(slot)
                    if (correctPoolIndex != null && correctPoolIndex != poolIndex) {
                        puzzle.words[poolIndex].text to puzzle.words[correctPoolIndex].text
                    } else {
                        null
                    }
                }
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                    color = palette.warningRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .testTag("grammar_builder_feedback")
                            .semantics { liveRegion = LiveRegionMode.Assertive },
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Falsch",
                                tint = palette.warningRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Nicht ganz — $wrongCount von ${selected.size} Positionen stimmen nicht. " +
                                    "Tippe ein falsches Wort an, um es zurückzulegen, und versuche es erneut.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                        }
                        if (differingSlots.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "DER UNTERSCHIED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.warningRed
                                )
                                differingSlots.forEach { (learnerWord, correctWord) ->
                                    Text(
                                        text = "Dein Wort: „$learnerWord“ → richtig: „$correctWord“",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        modifier = Modifier.testTag("grammar_builder_diff")
                                    )
                                }
                            }
                        }
                        puzzle.feedback?.scaffoldHint?.takeIf { it.isNotBlank() }?.let { hint ->
                            Text(
                                text = "Hinweis: $hint",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("grammar_builder_scaffold")
                            )
                        }
                        if (attempts >= 2) {
                            puzzle.feedback?.nextDrill?.let { drill ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "NÄCHSTE ÜBUNG · ZIELT AUF DIESES MUSTER",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primaryAccent
                                    )
                                    Text(
                                        text = drill.instructionDe,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        modifier = Modifier.testTag("grammar_builder_next_drill")
                                    )
                                    Text(
                                        text = drill.retrievalPromptDe,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- Completion state. ---
            if (completed) {
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                    color = palette.tertiaryAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, palette.tertiaryAccent)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .testTag("grammar_builder_complete")
                            .semantics {
                                liveRegion = LiveRegionMode.Assertive
                                contentDescription = "Geschafft! Richtiger Satz: $builtSentence"
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Richtig",
                            tint = palette.tertiaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Geschafft — der Satz stimmt!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = builtSentence,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            // Why it works (lane B push 3): the rule and the
                            // distinction, in the sentence, with the relevant
                            // words emphasised. Not a green check — a lesson.
                            puzzle.feedback?.let { feedback ->
                                if (feedback.ruleDe != null || feedback.whyCorrect != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "WARUM ES STIMMT",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.primaryAccent,
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .testTag("grammar_builder_why")
                                        )
                                        feedback.ruleDe?.takeIf { it.isNotBlank() }?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.textPrimary
                                            )
                                        }
                                        feedback.whyCorrect?.takeIf { it.isNotBlank() }?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.textPrimary
                                            )
                                        }
                                        if (feedback.emphasisedWords.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                puzzle.correctOrder.forEach { poolIndex ->
                                                    val word = puzzle.words[poolIndex]
                                                    Text(
                                                        text = word.text,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = if (word.text in feedback.emphasisedWords) FontWeight.Bold else FontWeight.Normal
                                                        ),
                                                        color = if (word.text in feedback.emphasisedWords) palette.primaryAccent else palette.textPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class SlotState { NEUTRAL, CORRECT, WRONG }

@Composable
private fun SlotChip(
    text: String,
    role: GrammarRole?,
    state: SlotState,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean,
    testTag: String
) {
    val palette = LocalVibePalette.current
    val borderColor = when (state) {
        SlotState.NEUTRAL -> palette.primaryAccent
        SlotState.CORRECT -> palette.tertiaryAccent
        SlotState.WRONG -> palette.warningRed
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .testTag(testTag)
            // P2-2 (29 Nov 2026): 48 dp touch-target minimum (was ~37 dp).
            .heightIn(min = 48.dp)
            .semantics {
                this@semantics.contentDescription = contentDescription
                this@semantics.role = Role.Button
            },
        shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
        color = palette.elevatedSurface,
        border = BorderStroke(if (state == SlotState.NEUTRAL) 1.dp else 1.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = text, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
            when (state) {
                SlotState.CORRECT -> Text(text = "✓", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                SlotState.WRONG -> Text(text = "✕", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
                SlotState.NEUTRAL -> Unit
            }
            role?.let {
                Text(text = it.labelDe, style = MaterialTheme.typography.labelSmall, color = grammarRoleColor(it))
            }
        }
    }
}

@Composable
private fun PoolChip(
    text: String,
    role: GrammarRole?,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean,
    testTag: String
) {
    val palette = LocalVibePalette.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .testTag(testTag)
            // P2-2 (29 Nov 2026): 48 dp touch-target minimum (was ~37 dp).
            .heightIn(min = 48.dp)
            .semantics {
                this@semantics.contentDescription = contentDescription
                this@semantics.role = Role.Button
            },
        shape = DsShape.pill,
        color = palette.primaryAccent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = text, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
            role?.let {
                Text(text = it.labelDe, style = MaterialTheme.typography.labelSmall, color = palette.primaryAccent)
            }
        }
    }
}
