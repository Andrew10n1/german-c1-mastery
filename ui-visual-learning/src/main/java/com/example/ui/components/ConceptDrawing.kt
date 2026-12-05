package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.MentalDiagramArchetype

/**
 * Concept diagram, redesigned 5 Dec 2026 (redesign worker 1, UNCOMPILED). The drawn circles, rings and the
 * violet orb are gone (Andrew: no orbs, no big dots). The picture is now editorial type: one numeral
 * and one hairline per node, the focused node carries a thicker accent rule and full-strength label.
 * Up to three nodes sit side by side, more stack as numbered rows. [labels] are the node words; with
 * none given only the numeral strip draws (the words are already listed by the caller).
 * [accent] and [ink] stay for source compatibility, the colours come from PaletteB.
 */
@Composable
fun ConceptDrawing(
    diagramType: MentalDiagramArchetype,
    nodeCount: Int,
    highlightIndex: Int,
    accent: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 132.dp,
    labels: List<String> = emptyList()
) {
    val n = nodeCount.coerceIn(1, 6)
    val hi = highlightIndex.coerceIn(0, n - 1)
    val drawAccent = com.example.ui.ds.PaletteB.AccentVioletLight
    val text = com.example.ui.ds.PaletteB.TextPrimary
    val faint = text.copy(alpha = 0.22f)
    val hasLabels = labels.isNotEmpty()
    val minHeight = if (hasLabels) height.coerceAtMost(200.dp) else 0.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .semantics { contentDescription = "Skizze: ${diagramType.name.lowercase()} mit $n Teilen, Teil ${hi + 1} im Fokus" }
            .testTag("concept_drawing"),
        verticalArrangement = Arrangement.Center
    ) {
        if (n <= 3) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (i in 0 until n) {
                    val focused = i == hi
                    Column(Modifier.weight(1f)) {
                        Text(
                            "0${i + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (focused) drawAccent else text.copy(alpha = 0.5f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(if (focused) 3.dp else 1.dp).background(if (focused) drawAccent else faint))
                        if (hasLabels) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                labels.getOrElse(i) { "" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (focused) text else text.copy(alpha = 0.55f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            for (i in 0 until n) {
                val focused = i == hi
                if (i > 0) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(faint))
                }
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "0${i + 1}",
                        modifier = Modifier.width(36.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (focused) drawAccent else text.copy(alpha = 0.5f)
                    )
                    if (hasLabels) {
                        Text(
                            labels.getOrElse(i) { "" },
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (focused) text else text.copy(alpha = 0.55f),
                            textAlign = TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Box(Modifier.weight(1f).height(if (focused) 3.dp else 1.dp).background(if (focused) drawAccent else faint))
                    }
                }
            }
        }
    }
}
