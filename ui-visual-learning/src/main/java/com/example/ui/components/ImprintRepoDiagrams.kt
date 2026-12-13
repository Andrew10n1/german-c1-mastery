package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.unit.sp
import com.example.ui.ds.sonareGlass
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.example.domain.model.ClauseSnapPuzzle
import com.example.domain.model.GrammarRole
import com.example.domain.model.MentalDiagramArchetype
import com.example.domain.model.SentenceRoleSpan
import com.example.domain.model.SentenceSurgeryItem
import com.example.domain.model.UnitVisualMotionSpec
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.theme.contentColorOnAccent

/**
 * A text-first relationship map. Each node comes from the lesson, remains readable
 * at large font scales and is exposed to accessibility services in reading order.
 * Comparison archetypes use a neutral connector rather than implying a causal chain.
 */
@Composable
fun ImprintMentalModelCanvas(
    diagramType: MentalDiagramArchetype,
    modelTitle: String,
    visualHook: String,
    nodes: List<String>,
    highlightIndex: Int,
    motionSpec: UnitVisualMotionSpec,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val comparison = diagramType == MentalDiagramArchetype.MATRIX_2X2 ||
        diagramType == MentalDiagramArchetype.SCALE
    val heading = when (diagramType) {
        MentalDiagramArchetype.SPECTRUM -> "SPEKTRUM"
        MentalDiagramArchetype.MATRIX_2X2 -> "PERSPEKTIVEN VERGLEICHEN"
        MentalDiagramArchetype.SCALE -> "ABWÄGUNG"
        MentalDiagramArchetype.LOOP -> "KREISLAUF"
        MentalDiagramArchetype.FUNNEL -> "VOM AUSGANGSPUNKT ZUM ERGEBNIS"
        MentalDiagramArchetype.BRIDGE -> "VERBINDUNG"
        MentalDiagramArchetype.BRACKET -> "ZUSAMMENHANG"
        MentalDiagramArchetype.PIPELINE -> "ABLAUF"
    }
    // 3 Dec 2026, Instinct (lane A): the stage box is gone - the drawing sits directly on
    // the screen, no card. SCALE drawing marks use PaletteB tokens (owner direction via Main).
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // 3 Dec 2026, Instinct (lane A): modelTitle line removed - the host card already
            // shows the same title directly above; only the archetype heading stays.
            Text(heading, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageSubtext)
            if (nodes.isNotEmpty()) {
                ConceptDrawing(
                    diagramType = diagramType,
                    nodeCount = nodes.size,
                    highlightIndex = highlightIndex,
                    accent = accent,  // ConceptDrawing maps to PaletteB internally (3 Dec 2026, lane A)
                    ink = palette.imprintStageText
                )
            }
            nodes.forEachIndexed { index, node ->
                if (index > 0) {
                    // 3 Dec 2026, Instinct (lane A): no dotted connector for comparisons (it read as
                    // filler); arrows stay for flows and spectra.
                    if (!comparison) {
                        Text(
                            text = if (diagramType == MentalDiagramArchetype.SPECTRUM) "  ↕" else "  ↓",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.imprintStageSubtext
                        )
                    }
                }
                val highlighted = index == highlightIndex
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
                    // Only the focused node is boxed; the others are plain rows (no nested boxes).
                    color = if (highlighted) palette.imprintStageSurface else androidx.compose.ui.graphics.Color.Transparent,
                    border = null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = if (highlighted) accent else palette.elevatedSurface) {
                            Text(
                                text = "${index + 1}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (highlighted) contentColorOnAccent(accent) else palette.imprintStageText
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (highlighted) Text("IM FOKUS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageSubtext)
                            Text(node, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.imprintStageText)
                        }
                    }
                }
            }
            if (diagramType == MentalDiagramArchetype.LOOP && nodes.isNotEmpty()) {
                Text("↻  Erneut prüfen", style = MaterialTheme.typography.bodyMedium, color = palette.imprintStageSubtext)
            }
            Text(visualHook, style = MaterialTheme.typography.bodyLarge, color = palette.imprintStageText)
    }
}

fun stableNonSolvedTileIndices(puzzle: ClauseSnapPuzzle): List<Int> {
    val indices = puzzle.tiles.indices.toList()
    if (puzzle.tiles.size <= 1 || puzzle.tiles != puzzle.targetOrder) return indices
    val candidate = indices.shuffled(java.util.Random(puzzle.instruction.hashCode().toLong()))
    if (candidate.map { puzzle.tiles[it] } != puzzle.targetOrder) return candidate
    for (shift in 1 until indices.size) {
        val rotated = indices.drop(shift) + indices.take(shift)
        if (rotated.map { puzzle.tiles[it] } != puzzle.targetOrder) return rotated
    }
    return indices
}

/**
 * Interactive Clause Snap Puzzle from visualLessonDecks.ts.
 *
 * Premium wave 2 (12 Dec 2026): the tray is a lit sentence line (glass panel, numbered ghost slots
 * when empty, placed parts as violet tiles in the reading serif); the pool is glass pills with a
 * tick on each tap. Tags, texts asserted by tests and the evidence callbacks are unchanged.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClauseSnapTiles(
    puzzle: ClauseSnapPuzzle,
    displayIndices: List<Int>,
    selectedIndices: androidx.compose.runtime.snapshots.SnapshotStateList<Int>,
    onUncheck: () -> Unit,
    palette: VibePalette
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val trayShape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(trayShape)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(com.example.ui.ds.SonareColor.Surface2, com.example.ui.ds.SonareColor.Surface1)
                )
            )
            .border(
                1.dp,
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(com.example.ui.ds.SonareColor.Accent.copy(alpha = 0.55f), Color.White.copy(alpha = 0.04f))
                ),
                trayShape
            )
            .padding(12.dp)
            .animateContentSize(),
        contentAlignment = Alignment.CenterStart
    ) {
        if (selectedIndices.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val n = puzzle.targetOrder.size.coerceIn(2, 6)
                    repeat(n) { i ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${i + 1}",
                                style = com.example.ui.ds.DaylightLabel,
                                color = com.example.ui.ds.SonareColor.TextTertiary
                            )
                        }
                    }
                }
                Text(
                    "Tippe die Teile in der richtigen Reihenfolge an.",
                    style = MaterialTheme.typography.bodySmall,
                    color = com.example.ui.ds.SonareColor.TextSecondary
                )
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectedIndices.forEach { tileIdx ->
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onUncheck()
                                selectedIndices.remove(tileIdx)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(com.example.ui.ds.SonareColor.AccentText, com.example.ui.ds.SonareColor.Accent)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = puzzle.tiles[tileIdx],
                                style = com.example.ui.ds.daylightSerif(19.sp, lineHeightEm = 1.15f),
                                color = com.example.ui.ds.SonareColor.Canvas
                            )
                        }
                    }
                }
            }
        }
    }

    // Available Tile Pool
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        displayIndices.forEach { idx ->
            val tile = puzzle.tiles[idx]
            val used = idx in selectedIndices
            val pill = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(pill)
                    .then(
                        if (used) Modifier.background(Color.White.copy(alpha = 0.02f), pill)
                            .border(1.dp, Color.White.copy(alpha = 0.06f), pill)
                        else Modifier.sonareGlass(pill)
                    )
                    .clickable(enabled = !used, role = Role.Button) {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onUncheck()
                        selectedIndices.add(idx)
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("puzzle_tile_$idx"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tile,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (used) com.example.ui.ds.SonareColor.TextTertiary.copy(alpha = 0.45f)
                    else com.example.ui.ds.SonareColor.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun ClauseSnapActionRow(
    checkEnabled: Boolean,
    placed: Int,
    total: Int,
    onReset: () -> Unit,
    onCheck: () -> Unit,
    palette: VibePalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.example.ui.ds.AppButton(
            text = "Reset",
            onClick = onReset,
            style = com.example.ui.ds.AppButtonStyle.Tertiary,
            icon = Icons.Rounded.Refresh,
            fullWidth = false
        )
        Spacer(Modifier.weight(1f))
        if (checkEnabled) {
            com.example.ui.ds.AppButton(
                text = "Prüfen",
                onClick = onCheck,
                style = com.example.ui.ds.AppButtonStyle.Primary,
                fullWidth = false
            )
        } else if (placed < total) {
            // Not a dimmed dead button: an honest count of what is still missing.
            Text(
                "$placed von $total Teilen",
                style = com.example.ui.ds.DaylightLabel,
                color = com.example.ui.ds.SonareColor.TextSecondary,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    }
}

@Composable
private fun ClauseSnapResultCard(
    puzzle: ClauseSnapPuzzle,
    isSolved: Boolean,
    palette: VibePalette
) {
    val tone = if (isSolved) com.example.ui.ds.SonareColor.SuccessText else com.example.ui.ds.SonareColor.ErrorText
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tone.copy(alpha = 0.10f))
            .border(1.dp, tone.copy(alpha = 0.35f), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isSolved) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = if (isSolved) "Richtige Lösung" else "Noch einmal",
                tint = tone,
                modifier = Modifier
                    .size(20.dp)
                    .testTag(if (isSolved) "puzzle_feedback_icon_solved" else "puzzle_feedback_icon_wrong")
            )
            Text(
                text = if (isSolved) "Perfekte C1-Satzklammer!" else "Ziel-Reihenfolge:",
                style = com.example.ui.ds.DaylightLabel,
                color = tone
            )
        }
        if (!isSolved) {
            Text(
                text = puzzle.targetOrder.joinToString(" "),
                style = com.example.ui.ds.daylightSerif(20.sp, lineHeightEm = 1.2f),
                color = com.example.ui.ds.SonareColor.TextPrimary
            )
        }
        Text(
            text = "Regel: ${puzzle.syntaxRule}",
            style = MaterialTheme.typography.bodySmall,
            color = com.example.ui.ds.SonareColor.TextSecondary
        )
    }
}

@Composable
fun InteractiveClauseSnapCard(
    puzzle: ClauseSnapPuzzle,
    onSolved: () -> Unit,
    modifier: Modifier = Modifier,
    onFirstWrongCheck: ((submittedOrder: List<String>) -> Unit)? = null
) {
    val palette = com.example.ui.ds.daylightIvoryCardPalette(LocalVibePalette.current)
    val selectedIndices = remember(puzzle) { mutableStateListOf<Int>() }
    var checked by remember(puzzle) { mutableStateOf(false) }
    // First failed check is the only mistake evidence; later retries after seeing
    // the target order are not fresh evidence.
    var firstWrongReported by remember(puzzle) { mutableStateOf(false) }
    val displayIndices = remember(puzzle) { stableNonSolvedTileIndices(puzzle) }
    val rewardScope = androidx.compose.ui.platform.LocalView.current
    var rewardTrigger by remember(puzzle) { androidx.compose.runtime.mutableStateOf<SuccessToken?>(null) }
    val rewardAccent = palette.primaryAccent

    val builtPhrase = selectedIndices.mapNotNull { puzzle.tiles.getOrNull(it) }
    val isSolved = checked && builtPhrase == puzzle.targetOrder

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp),
        color = androidx.compose.ui.graphics.Color.Transparent,
        border = null
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            androidx.compose.foundation.layout.Box {
                SuccessBurst(
                    trigger = rewardTrigger,
                    accent = rewardAccent,
                    modifier = Modifier.matchParentSize()
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Extension, contentDescription = null, tint = com.example.ui.ds.SonareColor.AccentText, modifier = Modifier.size(16.dp))
                    Text(
                        text = "SATZKLAMMER SNAP-PUZZLE",
                        style = com.example.ui.ds.DaylightLabel,
                        color = com.example.ui.ds.SonareColor.AccentText
                    )
                }
                Text(
                    text = puzzle.instruction,
                    style = com.example.ui.ds.daylightSerif(24.sp, lineHeightEm = 1.12f),
                    color = com.example.ui.ds.SonareColor.TextPrimary
                )
            }

            // Constructed Sentence Tray
            ClauseSnapTiles(
                puzzle = puzzle,
                displayIndices = displayIndices,
                selectedIndices = selectedIndices,
                onUncheck = { checked = false },
                palette = palette
            )

            ClauseSnapActionRow(
                checkEnabled = selectedIndices.size == puzzle.tiles.size && !isSolved,
                placed = selectedIndices.size,
                total = puzzle.tiles.size,
                onReset = {
                    checked = false
                    selectedIndices.clear()
                },
                onCheck = {
                    checked = true
                    if (builtPhrase == puzzle.targetOrder) {
                        rewardTrigger = SuccessToken(System.nanoTime())
                        onSolved()
                    } else if (!firstWrongReported) {
                        firstWrongReported = true
                        onFirstWrongCheck?.invoke(builtPhrase)
                    }
                },
                palette = palette
            )

            if (checked) {
                ClauseSnapResultCard(puzzle = puzzle, isSolved = isSolved, palette = palette)
            }
        }
    }
}

/**
 * Visual Sentence Surgery Card from visualLessonDecks.ts.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun SentenceSurgeryVisualCard(
    surgery: SentenceSurgeryItem,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var selectedStep by remember(surgery.label) { mutableStateOf(-1) }
    val stepLink = surgery.stepSpanLinks.getOrNull(selectedStep)
    // 4 Dec 2026 (worker 4, UNCOMPILED): flat layout. The outer card and its
    // border are gone; before and after are tinted bands with a rail, no
    // nested bordered surfaces.
    run {
        Column(
            modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = palette.primaryAccent)
                Column {
                    Text(
                        text = "SATZ-CHIRURGIE · ${surgery.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    Text(
                        text = "Ausgangssatz → präzisere Formulierung",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                }
            }

            // Before
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                    .background(palette.warningRed.copy(alpha = 0.14f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AUSGANGSSATZ", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                    GrammarHighlight(
                        text = surgery.before,
                        spans = surgery.beforeSpans,
                        emphasis = stepLink?.before?.toSet(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("Diagnose: ${surgery.diagnosis}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }

            // Surgical Steps: tap a step to isolate exactly which spans it changes.
            surgery.steps.forEachIndexed { i, step ->
                val isSelected = selectedStep == i
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                        .clickable(enabled = surgery.stepSpanLinks.size == surgery.steps.size, role = Role.Button) { selectedStep = if (isSelected) -1 else i }
                        .background(if (isSelected) palette.primaryAccent.copy(alpha = 0.12f) else Color.Transparent)
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                        .testTag("surgery_step_$i")
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(palette.primaryAccent.copy(alpha = if (isSelected) 0.5f else 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${i + 1}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    }
                    Text(step, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                }
            }
            surgery.stepWhys.getOrNull(selectedStep)?.let { why ->
                Text(why, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.testTag("surgery_step_why"))
            }

            // After
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                    .background(palette.tertiaryAccent.copy(alpha = 0.16f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("MÖGLICHE FORMULIERUNG", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    GrammarHighlight(
                        text = surgery.after,
                        spans = surgery.afterSpans,
                        emphasis = stepLink?.after?.toSet(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                }
            }

            val usedRoles = (surgery.beforeSpans + surgery.afterSpans).map { it.role }.distinct()
            if (usedRoles.isNotEmpty()) {
                GrammarRoleLegend(
                    roles = usedRoles,
                    modifier = Modifier.testTag("surgery_role_legend")
                )
            }
        }
    }
}

/**
 * Fixed muted role colors for the grammar legend; readable on the dark canvas.
 * A local semantic palette, not theme tokens: the roles' colours are fixed
 * identities (also reused by the visual-learning GrammarDiagrams), and the
 * PRAEDIKAT amber must not follow the "Dein Stil" accent swap. Keep local
 * and fixed; do not "tokenise" into primaryAccent etc. (28 Nov 2026,
 * completion run, worker A — reviewed, deliberately unchanged.)
 */
fun grammarRoleColor(role: GrammarRole): Color = when (role) {
    GrammarRole.SUBJEKT -> Color(0xFF9EC1FF)
    GrammarRole.PRAEDIKAT -> Color(0xFF8B7BFF)
    GrammarRole.OBJEKT -> Color(0xFFFFB4A2)
    GrammarRole.ANGABE -> Color(0xFF8FE3B0)
    GrammarRole.KONNEKTOR -> Color(0xFF7FD6E8)
    GrammarRole.NOMINALSTIL -> Color(0xFFD7B4FF)
}

/** Colors each annotated role span's first occurrence inside the sentence. */
fun roleHighlightedSentence(
    sentence: String,
    spans: List<SentenceRoleSpan>,
    emphasis: Set<String>? = null,
    quoted: Boolean = true
) = buildAnnotatedString {
    if (quoted) append("„")
    append(sentence)
    if (quoted) append("“")
    val offset = if (quoted) 1 else 0
    spans.forEach { span ->
        val start = sentence.indexOf(span.text)
        if (start >= 0) {
            val dimmed = emphasis != null && span.text !in emphasis
            addStyle(
                style = SpanStyle(
                    color = grammarRoleColor(span.role).copy(alpha = if (dimmed) 0.30f else 1f),
                    fontWeight = FontWeight.Bold
                ),
                start = start + offset,
                end = start + offset + span.text.length
            )
        }
    }
}
