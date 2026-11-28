package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SourceInsight
import com.example.domain.engine.SourceInsightNode
import com.example.ui.ds.DsCard
import com.example.ui.theme.LocalVibePalette

/**
 * Text-first teaching visual grounded in the actual source (feature review #1).
 * Renders labelled nodes from [SourceInsight] with their provenance, using the
 * neutral "· · ·" connector so no causation is implied. No decorative artwork:
 * the value is that it answers with the source's own words.
 *
 * Static by construction — no animation, so reduced motion is respected.
 */
@Composable
fun SourceInsightVisual(
    insight: SourceInsight,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("source_insight_visual")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "AUS DIESER QUELLE LERNEN",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            Text(
                text = insight.titleDe,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            insight.nodes.forEachIndexed { index, node ->
                if (index > 0) {
                    Text(
                        text = "·  ·  ·",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(start = 14.dp)
                    )
                }
                SourceInsightNodeRow(node = node)
            }
            Text(
                text = "AUS DER QUELLE · NICHT VOM ANBIETER ILLUSTRIERT",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun SourceInsightNodeRow(node: SourceInsightNode) {
    val palette = LocalVibePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                // No radius token (28 Nov 2026): 4.dp is half of the 8dp dot; derived from its size, not a scale step.
                .clip(RoundedCornerShape(4.dp))
                .background(palette.primaryAccent.copy(alpha = 0.65f))
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = node.labelDe,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            Text(
                text = node.text,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
            Text(
                text = node.provenanceDe,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}
