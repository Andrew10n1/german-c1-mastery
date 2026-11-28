package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ContextTrack
import com.example.domain.model.ContextTransformPair
import com.example.domain.model.UnitVisualDeck
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

/**
 * A short lesson built from the actual unit deck. The stages deliberately separate
 * explanation, contextual comparison and retrieval so that the answer is not sitting
 * next to the recall question. Completion callbacks describe activity, not a score.
 */
@Composable
fun UnitVisualLearningExperience(
    deck: UnitVisualDeck,
    activeContextTrack: ContextTrack,
    accent: Color,
    onSpeakLine: (String) -> Unit,
    onVisualStoryCompleted: () -> Unit,
    onRecallCompleted: () -> Unit,
    onProceedToPractice: (() -> Unit)? = null,
    // Scoreable first-attempt evidence: fires exactly once on the learner's first
    // recall selection, correct or not. Retries after the explanation are not evidence.
    onRecallFirstChoice: ((selectedIndex: Int, isCorrect: Boolean) -> Unit)? = null,
    // Same for the register comparison: the first C1-vs-avoid pick is scoreable.
    onContextFirstChoice: ((chosenText: String, correctText: String, sceneLabel: String, grammarHint: String, isCorrect: Boolean) -> Unit)? = null,
    onPageChanged: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val steps = remember(deck) {
        val validOrder = deck.motionSpec.revealOrder.filter { it in deck.steps.indices }.distinct()
        (validOrder + deck.steps.indices.filterNot { it in validOrder }).map { deck.steps[it] }
    }
    var stage by rememberSaveable(deck.unitId) { mutableIntStateOf(0) }
    var stepIndex by rememberSaveable(deck.unitId) { mutableIntStateOf(0) }
    var storyRecorded by rememberSaveable(deck.unitId) { mutableStateOf(false) }
    var branchChoice by rememberSaveable(deck.unitId, activeContextTrack.id) { mutableIntStateOf(-1) }
    var recallChoice by rememberSaveable(deck.unitId) { mutableIntStateOf(-1) }
    var recallRecorded by rememberSaveable(deck.unitId) { mutableStateOf(false) }
    var showSurgery by rememberSaveable(deck.unitId) { mutableStateOf(false) }
    var showInlinePuzzle by rememberSaveable(deck.unitId) { mutableStateOf(false) }
    val context = deck.contextTransforms[activeContextTrack] ?: deck.contextTransforms.values.firstOrNull()
    val targetIndex = remember(deck.unitId, activeContextTrack) {
        (deck.unitId.hashCode() xor activeContextTrack.id.hashCode()) and 1
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.borderStroke)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when (stage) { 0 -> "1 · IDEE VERSTEHEN"; 1 -> "2 · FORMULIERUNGEN VERGLEICHEN"; else -> "3 · AKTIV ERINNERN" },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(deck.modelTitle, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                if (stage == 0) {
                    Text(deck.visualHook, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                    if (steps.isNotEmpty()) {
                        Text("Idee ${stepIndex.coerceIn(0, steps.lastIndex) + 1} von ${steps.size}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }
        }

        when (stage) {
            0 -> {
                if (steps.isEmpty()) {
                    Text("Für diese Einheit sind keine Konzeptschritte verfügbar.", color = palette.textPrimary)
                    OutlinedButton(
                        onClick = { stage = if (context == null) 2 else 1; onPageChanged() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Zum Beispiel", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                } else {
                    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
                    val step = steps[safeIndex]
                    ConceptVisual(
                        diagramType = deck.diagramType,
                        modelTitle = step.title,
                        visualHook = step.caption,
                        nodes = step.nodes,
                        highlightIndex = deck.motionSpec.highlightSequence.getOrElse(safeIndex) { step.highlightIndex },
                        motionSpec = deck.motionSpec,
                        accent = accent
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { stepIndex = safeIndex - 1; onPageChanged() },
                            enabled = safeIndex > 0,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Zurück", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                if (safeIndex < steps.lastIndex) {
                                    stepIndex = safeIndex + 1
                                } else {
                                    if (!storyRecorded) {
                                        storyRecorded = true
                                        onVisualStoryCompleted()
                                    }
                                    stage = if (context == null) 2 else 1
                                }
                                onPageChanged()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent, contentColor = contentColorOnAccent(palette.primaryAccent)),
                            modifier = Modifier.weight(1.6f).heightIn(min = 48.dp).testTag("visual_next_idea")
                        ) {
                            Text(if (safeIndex < steps.lastIndex) "Nächste Idee" else "Zum Vergleich", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            1 -> if (context != null) {
                ContextComparison(
                    context = context,
                    choice = branchChoice,
                    targetIndex = targetIndex,
                    onChoose = { choice ->
                        if (branchChoice == -1) {
                            onContextFirstChoice?.invoke(
                                if (choice == targetIndex) context.c1Phrase else context.avoidPhrase,
                                context.c1Phrase,
                                context.sceneLabel,
                                context.grammarHint,
                                choice == targetIndex
                            )
                        }
                        branchChoice = choice
                        onSpeakLine(if (choice == targetIndex) context.c1Phrase else context.avoidPhrase)
                    },
                    onSpeakLine = onSpeakLine
                )
                if (branchChoice != -1) {
                    OutlinedButton(
                        onClick = { showSurgery = !showSurgery },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (showSurgery) "Satzumbau ausblenden" else "Satzumbau genauer ansehen",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (showSurgery) SentenceTransformation(surgery = deck.surgery)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { stage = 0; onPageChanged() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Zu den Ideen", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Button(
                        onClick = { stage = 2; onPageChanged() },
                        enabled = branchChoice != -1,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent, contentColor = contentColorOnAccent(palette.primaryAccent)),
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("visual_to_recall")
                    ) { Text("Zum Abruf", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            } else {
                // A missing context must not prevent the learner accessing the check.
                OutlinedButton(
                    onClick = { stage = 2; onPageChanged() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Zum Abruf", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            else -> {
                val check = deck.microCheck
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        InteractiveExercise(
                            kicker = "OHNE VORLAGE",
                            prompt = check.prompt,
                            subtitle = "Ein Übungsabruf, kein benoteter Test.",
                            options = check.options,
                            correctIndex = check.correctIndex,
                            selectedIndex = recallChoice.takeIf { it != -1 },
                            explanation = check.explanation,
                            lockAfterSelection = true,
                            showLetterPrefixes = true,
                            correctMessagePrefix = "Richtig. ",
                            wrongMessagePrefix = "Noch nicht ganz. ",
                            optionTestTagPrefix = "visual_recall_",
                            onSelect = { index ->
                                if (recallChoice == -1) {
                                    recallChoice = index
                                    onRecallFirstChoice?.invoke(index, index == check.correctIndex)
                                    if (index == check.correctIndex && !recallRecorded) {
                                        recallRecorded = true
                                        onRecallCompleted()
                                    }
                                }
                            },
                            onRetry = { recallChoice = -1 }
                        )
                    }
                }
                if (recallChoice == check.correctIndex) {
                    LessonSummaryVisual(
                        deck = deck,
                        accent = accent,
                        kicker = "KERNSTRUKTUR AUF EINEN BLICK"
                    )
                }
                if (deck.clausePuzzle.tiles.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showInlinePuzzle = !showInlinePuzzle },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("visual_toggle_inline_puzzle")
                    ) {
                        Text(
                            text = if (showInlinePuzzle) "Satzklammer-Übung ausblenden" else "Satzklammer direkt üben",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (showInlinePuzzle) {
                        SentenceBuilder(
                            puzzle = deck.clausePuzzle,
                            onSolved = {}
                        )
                    }
                }
                OutlinedButton(
                    onClick = { stage = if (context == null) 0 else 1; onPageChanged() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Beispiel noch einmal ansehen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (onProceedToPractice != null) {
                    Button(
                        onClick = { onProceedToPractice(); onPageChanged() },
                        enabled = recallChoice != -1,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent, contentColor = contentColorOnAccent(palette.primaryAccent)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("visual_to_puzzle")
                    ) { Text("Weiter zum Satzpuzzle", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

/** The two phrases are presented neutrally before feedback, rather than revealing the answer. */
@Composable
private fun ContextComparison(
    context: ContextTransformPair,
    choice: Int,
    targetIndex: Int,
    onChoose: (Int) -> Unit,
    onSpeakLine: (String) -> Unit
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(context.sceneLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
            Text("Welche Formulierung passt besser zur Situation?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            val phrases = if (targetIndex == 0) listOf(context.c1Phrase, context.avoidPhrase) else listOf(context.avoidPhrase, context.c1Phrase)
            phrases.forEachIndexed { index, phrase ->
                val selected = choice == index
                Surface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp)).clickable { onChoose(index) }.testTag("visual_comparison_$index"),
                    shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
                    color = palette.elevatedSurface,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.primaryAccent else palette.borderStroke)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("VARIANTE ${if (index == 0) "A" else "B"}${if (selected) " · GEWÄHLT" else ""}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Text(phrase, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                    }
                }
            }
            if (choice != -1) {
                Surface(shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp), color = palette.imprintStageSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val targetLabel = if (targetIndex == 0) "A" else "B"
                        val avoidLabel = if (targetIndex == 0) "B" else "A"
                        Text(if (choice == targetIndex) "Passend: Variante $targetLabel" else "Vergleiche noch einmal: Variante $targetLabel passt besser", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        Text("Variante $avoidLabel: ${context.avoidLabel}. ${context.grammarHint}", style = MaterialTheme.typography.bodyMedium, color = palette.imprintStageText)
                    }
                }
                OutlinedButton(
                    onClick = { onSpeakLine(context.c1Phrase) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Passende Variante anhören", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
