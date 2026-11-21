package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
    onSpeak: () -> Unit,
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
            Text(card.expression, fontWeight = FontWeight.Bold)
            Text(card.exampleDe)
            Text("Abrufstabilität: ${stabilityDays.toInt()} Tage", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSpeak, modifier = Modifier.weight(1f)) { Text("Anhören") }
                Button(onClick = { onRate(3) }, modifier = Modifier.weight(1f)) { Text("Gewusst") }
                Button(onClick = { onRate(1) }, modifier = Modifier.weight(1f)) { Text("Nochmal") }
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
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(5) { index ->
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(3.dp),
                color = if (index < segments) accent else accent.copy(alpha = 0.16f)
            ) {}
        }
    }
}
