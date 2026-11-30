package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.C1VocabCard
import com.example.ui.ds.DsShape
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualMemoryCard(
    card: C1VocabCard,
    pillarColor: Color,
    stabilityDays: Float,
    onRate: (Int) -> Unit,
    onSpeak: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var showMeaning by rememberSaveable(card.id) { mutableStateOf(false) }
    val hasDetails = card.meaningEn.isNotBlank() || card.visualHint.isNotBlank() || card.trapWarning.isNotBlank()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = grammarTagDisplayLabel(card.grammarTag).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = pillarColor,
                    modifier = Modifier.weight(1f)
                )
                if (card.isAiGenerated) {
                    Surface(
                        shape = DsShape.pill,
                        color = palette.goldAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "KI-generiert",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.goldAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = card.expression,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.imprintStageText
            )
            card.sourceTitle?.takeIf { it.isNotBlank() }?.let { source ->
                Text(
                    text = "GESPEICHERT AUS · $source",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            // Drawn scene anchor: a deterministic mini-visual per word, so the recall
            // cue is a picture, not just typography.
            androidx.compose.foundation.Canvas(
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                val seed = kotlin.math.abs(card.expression.hashCode())
                val rnd = kotlin.random.Random(seed)
                val yBase = size.height * (0.55f + rnd.nextFloat() * 0.3f)
                var x = 0f
                while (x < size.width) {
                    val seg = size.width * (0.05f + rnd.nextFloat() * 0.12f)
                    val y = yBase - rnd.nextFloat() * size.height * 0.4f
                    drawLine(
                        pillarColor.copy(alpha = 0.25f + rnd.nextFloat() * 0.5f),
                        Offset(x, yBase),
                        Offset(x + seg, y),
                        strokeWidth = 3.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    drawCircle(pillarColor.copy(alpha = 0.5f), radius = 2.5.dp.toPx(), center = Offset(x + seg, y))
                    x += seg + size.width * 0.04f
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
                color = palette.imprintStageSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Text(
                    text = card.exampleDe,
                    color = palette.imprintStageText,
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (hasDetails) {
                OutlinedButton(
                    onClick = { showMeaning = !showMeaning },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (showMeaning) "Bedeutung ausblenden" else "Bedeutung & Hinweis zeigen",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showMeaning) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                        color = palette.elevatedSurface
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (card.meaningEn.isNotBlank()) {
                                Text(
                                    text = card.meaningEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryAccent
                                )
                            }
                            if (card.visualHint.isNotBlank()) {
                                Text(
                                    text = card.visualHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                            }
                            if (card.trapWarning.isNotBlank()) {
                                Text(
                                    text = "Hinweis: ${card.trapWarning}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.goldAccent
                                )
                            }
                        }
                    }
                }
            }
            VisualMemoryBatteryBar(stabilityDays, pillarColor, modifier = Modifier.fillMaxWidth())
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onSpeak != null) {
                    OutlinedButton(
                        onClick = onSpeak,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Anhören", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = { onRate(1) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Nochmal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = { onRate(3) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryAccent,
                        contentColor = contentColorOnAccent(palette.primaryAccent)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Gewusst", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun VisualMemoryBatteryBar(
    stabilityDays: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val segments = when {
        stabilityDays >= 21f -> 5
        stabilityDays >= 12f -> 4
        stabilityDays >= 6f -> 3
        stabilityDays >= 2f -> 2
        else -> 1
    }
    Canvas(modifier = modifier.height(24.dp)) {
        val gap = 8.dp.toPx()
        val segmentWidth = (size.width - gap * 4f) / 5f
        repeat(5) { index ->
            val left = index * (segmentWidth + gap)
            val brush = if (index < segments)
                Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), accent))
            else
                Brush.horizontalGradient(listOf(accent.copy(alpha = 0.08f), accent.copy(alpha = 0.12f)))
            drawRoundRect(
                brush = brush,
                topLeft = Offset(left, 5.dp.toPx()),
                size = Size(segmentWidth, 14.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
    }
}
