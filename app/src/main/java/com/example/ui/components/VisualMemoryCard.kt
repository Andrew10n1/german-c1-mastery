package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.C1VocabCard
import com.example.ui.theme.LocalVibePalette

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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(card.grammarTag, style = MaterialTheme.typography.labelSmall, color = pillarColor)
            Text(card.expression, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = pillarColor.copy(alpha = 0.08f)) {
                Text(card.exampleDe, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
            }
            VisualMemoryBatteryBar(stabilityDays, pillarColor, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Tight content padding + single-line labels: default Button
                // padding (24dp each side) squeezed weighted buttons until
                // labels broke mid-word on device ("Gewuss t").
                if (onSpeak != null) Button(onClick = onSpeak, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 2.dp)) { Text("Anhören", maxLines = 1, softWrap = false) }
                Button(onClick = { onRate(3) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 2.dp)) { Text("Gewusst", maxLines = 1, softWrap = false) }
                Button(onClick = { onRate(1) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 2.dp)) { Text("Nochmal", maxLines = 1, softWrap = false) }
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
