package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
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
import com.example.ui.ds.DaylightExerciseCard
import com.example.ui.ds.DaylightSkill
import com.example.ui.ds.ExerciseRowState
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
    val ivory = palette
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
            shape = RoundedCornerShape(ivory.visualStyle.cardRadiusDp.dp),
            color = ivory.cardSurface,
            border = BorderStroke(1.dp, ivory.borderStroke)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when (stage) { 0 -> "Idee"; 1 -> "Vergleich"; else -> "Abruf" },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ivory.textPrimary
                )
                Text(deck.modelTitle, style = MaterialTheme.typography.titleLarge.copy(fontFamily = com.example.ui.ds.InstrumentSerifFamily, fontWeight = FontWeight.Bold), color = ivory.textPrimary)
                if (stage == 0) {
                    if (steps.isNotEmpty()) {
                        Text("Idee ${stepIndex.coerceIn(0, steps.lastIndex) + 1} von ${steps.size}", style = MaterialTheme.typography.bodySmall, color = ivory.textSecondary)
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
                    val hi = deck.motionSpec.highlightSequence.getOrElse(safeIndex) { step.highlightIndex }
                    ConceptStage(
                        deck = deck,
                        step = step,
                        highlightIndex = hi,
                        position = safeIndex,
                        total = steps.size,
                        ivory = ivory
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
                ConceptDrawing(
                    diagramType = deck.diagramType,
                    nodeCount = (deck.steps.lastOrNull()?.nodes?.size ?: 3).coerceAtLeast(2),
                    highlightIndex = 0,
                    accent = com.example.ui.ds.DaylightColors.Ember,
                    ink = com.example.ui.ds.DaylightColors.Ivory,
                    height = 150.dp
                )
                DaylightExerciseCard(
                    skill = DaylightSkill.LESEN,
                    kicker = "Abruf",
                    prompt = check.prompt,
                    options = check.options,
                    rowStates = check.options.indices.map { i ->
                        when {
                            recallChoice == -1 -> ExerciseRowState.IDLE
                            i != recallChoice -> ExerciseRowState.IDLE
                            i == check.correctIndex -> ExerciseRowState.FITS
                            else -> ExerciseRowState.RETRY
                        }
                    },
                    onSelect = { index ->
                        if (recallChoice == -1) {
                            recallChoice = index
                            onRecallFirstChoice?.invoke(index, index == check.correctIndex)
                            if (index == check.correctIndex && !recallRecorded) {
                                recallRecorded = true
                                onRecallCompleted()
                            }
                        } else if (recallChoice != check.correctIndex) {
                            // A second tap after "Noch einmal" starts the question again.
                            recallChoice = -1
                        }
                    },
                    answerTagPrefix = "visual_recall_"
                )
                if (recallChoice != -1) {
                    Text(
                        text = if (recallChoice == check.correctIndex) check.explanation else "Tippe eine andere Antwort.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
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
    val phrases = if (targetIndex == 0) listOf(context.c1Phrase, context.avoidPhrase) else listOf(context.avoidPhrase, context.c1Phrase)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            context.sceneLabel.uppercase(),
            style = com.example.ui.ds.DaylightLabel,
            color = palette.textSecondary
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            phrases.forEachIndexed { i, phrase ->
                val lit = choice != -1 && i == choice && i == targetIndex
                val picked = choice != -1 && i == choice
                val ember = com.example.ui.ds.DaylightColors.Ember
                val ivoryC = com.example.ui.ds.DaylightColors.Ivory
                val tileShape = RoundedCornerShape(22.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 190.dp)
                        .clip(tileShape)
                        .background(if (lit) ember.copy(alpha = 0.16f) else com.example.ui.ds.DaylightColors.Night.copy(alpha = 0.38f))
                        .border(if (picked) 2.dp else 1.dp, if (picked) ember else ivoryC.copy(alpha = 0.22f), tileShape)
                        .clickable { onChoose(i) }
                        .padding(16.dp)
                        .testTag("visual_comparison_$i"),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(56.dp)) {
                        val y = size.height / 2
                        val stroke = 3.dp.toPx()
                        drawLine(ivoryC.copy(alpha = 0.35f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        val x = if (i == 0) size.width * 0.28f else size.width * 0.72f
                        drawCircle(if (lit) ember else ivoryC.copy(alpha = 0.85f), radius = 14.dp.toPx(), center = androidx.compose.ui.geometry.Offset(x, y), style = if (lit || choice == -1) androidx.compose.ui.graphics.drawscope.Fill else androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    }
                    Text(
                        phrase,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = com.example.ui.ds.InstrumentSerifFamily),
                        color = palette.textPrimary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
        run {
            if (choice != -1) {
                Surface(shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp), color = palette.imprintStageSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (choice == targetIndex) "Diese Zeile trägt die Situation" else "Die andere Zeile trägt die Situation", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        Text("${context.avoidLabel}. ${context.grammarHint}", style = MaterialTheme.typography.bodyMedium, color = palette.imprintStageText)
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

/**
 * One idea per screen (Lane J, 3 Dec 2026 Berlin, Instinct): a big drawn diagram with the focused part
 * lit, one focus word and one caption line. No text rows.
 */
@Composable
private fun ConceptStage(
    deck: UnitVisualDeck,
    step: com.example.domain.model.VisualStepCard,
    highlightIndex: Int,
    position: Int,
    total: Int,
    ivory: com.example.ui.theme.VibePalette
) {
    val focus = step.nodes.getOrNull(highlightIndex.coerceIn(0, (step.nodes.size - 1).coerceAtLeast(0))).orEmpty()
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("concept_stage"),
        shape = RoundedCornerShape(ivory.visualStyle.cardRadiusDp.dp),
        color = ivory.cardSurface,
        border = BorderStroke(1.dp, ivory.borderStroke)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(total) { i ->
                    androidx.compose.foundation.layout.Box(
                        Modifier.size(if (i == position) 22.dp else 8.dp, 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (i == position) com.example.ui.ds.DaylightColors.Ember else ivory.textSecondary.copy(alpha = 0.3f))
                    )
                }
            }
            ConceptDrawing(
                diagramType = deck.diagramType,
                nodeCount = step.nodes.size.coerceAtLeast(2),
                highlightIndex = highlightIndex,
                accent = com.example.ui.ds.DaylightColors.Ember,
                ink = com.example.ui.ds.DaylightColors.Ivory,
                height = 280.dp
            )
            if (focus.isNotBlank()) {
                Text(focus, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = com.example.ui.ds.InstrumentSerifFamily, fontWeight = FontWeight.Bold), color = ivory.textPrimary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            Text(step.caption, style = MaterialTheme.typography.bodyLarge, color = ivory.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
