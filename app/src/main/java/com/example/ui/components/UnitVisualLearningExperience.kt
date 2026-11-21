package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
    val context = deck.contextTransforms[activeContextTrack] ?: deck.contextTransforms.values.firstOrNull()
    val targetIndex = remember(deck.unitId, activeContextTrack) {
        (deck.unitId.hashCode() xor activeContextTrack.id.hashCode()) and 1
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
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
                    OutlinedButton(onClick = { stage = if (context == null) 2 else 1; onPageChanged() }) { Text("Zum Beispiel") }
                } else {
                    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
                    val step = steps[safeIndex]
                    ImprintMentalModelCanvas(
                        diagramType = deck.diagramType,
                        modelTitle = step.title,
                        visualHook = step.caption,
                        nodes = step.nodes,
                        highlightIndex = deck.motionSpec.highlightSequence.getOrElse(safeIndex) { step.highlightIndex },
                        motionSpec = deck.motionSpec,
                        accent = accent
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { stepIndex = safeIndex - 1; onPageChanged() }, enabled = safeIndex > 0, modifier = Modifier.weight(1f)) {
                            Text("Zurück")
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
                            modifier = Modifier.weight(1.6f).testTag("visual_next_idea")
                        ) {
                            Text(if (safeIndex < steps.lastIndex) "Nächste Idee" else "Zum Vergleich")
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
                        branchChoice = choice
                        onSpeakLine(if (choice == targetIndex) context.c1Phrase else context.avoidPhrase)
                    },
                    onSpeakLine = onSpeakLine
                )
                if (branchChoice != -1) {
                    OutlinedButton(onClick = { showSurgery = !showSurgery }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showSurgery) "Satzumbau ausblenden" else "Satzumbau genauer ansehen")
                    }
                    if (showSurgery) SentenceSurgeryVisualCard(surgery = deck.surgery)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { stage = 0; onPageChanged() }, modifier = Modifier.weight(1f)) { Text("Zu den Ideen") }
                    Button(
                        onClick = { stage = 2; onPageChanged() },
                        enabled = branchChoice != -1,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent, contentColor = contentColorOnAccent(palette.primaryAccent)),
                        modifier = Modifier.weight(1.3f).testTag("visual_to_recall")
                    ) { Text("Zum Abruf") }
                }
            } else {
                // A missing context must not prevent the learner accessing the check.
                OutlinedButton(onClick = { stage = 2; onPageChanged() }) { Text("Zum Abruf") }
            }
            else -> {
                RecallExercise(
                    deck = deck,
                    selectedIndex = recallChoice,
                    onSelect = { index ->
                        if (index == -1) {
                            recallChoice = -1
                        } else if (recallChoice == -1) {
                            recallChoice = index
                            if (index == deck.microCheck.correctIndex && !recallRecorded) {
                                recallRecorded = true
                                onRecallCompleted()
                            }
                        }
                    }
                )
                OutlinedButton(onClick = { stage = if (context == null) 0 else 1; onPageChanged() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Beispiel noch einmal ansehen")
                }
                if (onProceedToPractice != null) {
                    Button(
                        onClick = { onProceedToPractice(); onPageChanged() },
                        enabled = recallChoice != -1,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent, contentColor = contentColorOnAccent(palette.primaryAccent)),
                        modifier = Modifier.fillMaxWidth().testTag("visual_to_puzzle")
                    ) { Text("Weiter zum Satzpuzzle") }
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
        shape = RoundedCornerShape(20.dp),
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
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onChoose(index) }.testTag("visual_comparison_$index"),
                    shape = RoundedCornerShape(14.dp),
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
                Surface(shape = RoundedCornerShape(14.dp), color = palette.imprintStageSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val targetLabel = if (targetIndex == 0) "A" else "B"
                        val avoidLabel = if (targetIndex == 0) "B" else "A"
                        Text(if (choice == targetIndex) "Passend: Variante $targetLabel" else "Vergleiche noch einmal: Variante $targetLabel passt besser", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        Text("Variante $avoidLabel: ${context.avoidLabel}. ${context.grammarHint}", style = MaterialTheme.typography.bodyMedium, color = palette.imprintStageText)
                    }
                }
                OutlinedButton(onClick = { onSpeakLine(context.c1Phrase) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Passende Variante anhören")
                }
            }
        }
    }
}

@Composable
private fun RecallExercise(deck: UnitVisualDeck, selectedIndex: Int, onSelect: (Int) -> Unit) {
    val palette = LocalVibePalette.current
    val check = deck.microCheck
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = palette.cardSurface, border = BorderStroke(1.dp, palette.borderStroke)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("OHNE VORLAGE", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
            Text(check.prompt, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            Text("Ein Übungsabruf, kein benoteter Test.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            check.options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                val correct = index == check.correctIndex
                val status = if (selectedIndex == -1) "" else when {
                    correct -> " · RICHTIGE ANTWORT"
                    selected -> " · DEINE ANTWORT"
                    else -> ""
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = selectedIndex == -1) { onSelect(index) }.testTag("visual_recall_$index"),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.elevatedSurface,
                    border = BorderStroke(if (selected || (selectedIndex != -1 && correct)) 2.dp else 1.dp, if (selected || (selectedIndex != -1 && correct)) palette.primaryAccent else palette.borderStroke)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${('A'.code + index).toChar()}$status", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Text(option, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                    }
                }
            }
            if (selectedIndex != -1) {
                Text(if (selectedIndex == check.correctIndex) "Richtig." else "Noch nicht ganz.", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                Text(check.explanation, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                if (selectedIndex != check.correctIndex) {
                    OutlinedButton(onClick = { onSelect(-1) }) { Text("Noch einmal versuchen") }
                }
            }
        }
    }
}
