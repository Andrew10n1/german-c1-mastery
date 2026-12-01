package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.R as ModelR
import com.example.domain.model.VisualSceneType
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

enum class VisualMetaphorType { TRANSFORM_FLOW, SPECTRUM, MATRIX, PIPELINE, PYRAMID, NETWORK }

data class VisualMetaphorStep(val label: String, val description: String, val icon: String = "", val color: Color)
data class VisualMetaphor(val type: VisualMetaphorType, val steps: List<VisualMetaphorStep>)
data class BeforeAfterTransform(val before: String, val after: String)
data class SpectrumVisualData(val zones: List<SpectrumZone>)
data class SpectrumZone(val label: String, val description: String, val color: Color)
data class MatrixVisualData(val cells: List<String>)
data class PipelineVisualData(val stages: List<String>)

@Composable
fun VisualStoryModule(
    sceneType: VisualSceneType,
    title: String,
    visualMetaphor: VisualMetaphor,
    keyInsight: String,
    beforeAfter: BeforeAfterTransform? = null,
    spectrumData: SpectrumVisualData? = null,
    matrixData: MatrixVisualData? = null,
    pipelineData: PipelineVisualData? = null,
    pillarColor: Color,
    onSceneComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val transition = rememberInfiniteTransition(label = "storyPulse")
    val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
    val pulse = if (reducedMotion) 1f else transition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "storyPulse"
    ).value
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.cardRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(sceneType.displayName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
            Surface(modifier = Modifier.fillMaxWidth().height(150.dp), shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp), color = palette.cardSurface) {
                Canvas(modifier = Modifier.fillMaxWidth().height(150.dp).padding(12.dp)) {
                    val count = visualMetaphor.steps.size.coerceAtLeast(1)
                    val xStep = size.width / (count + 1).toFloat()
                    val y = size.height / 2f
                    repeat(count) { index ->
                        val cx = xStep * (index + 1)
                        if (index > 0) drawLine(pillarColor.copy(alpha = 0.55f), Offset(xStep * index, y), Offset(cx, y), 4.dp.toPx(), StrokeCap.Round)
                        drawCircle(pillarColor.copy(alpha = 0.16f), 30.dp.toPx() * pulse, Offset(cx, y))
                        drawCircle(pillarColor, 13.dp.toPx(), Offset(cx, y))
                    }
                }
            }
            visualMetaphor.steps.forEachIndexed { index, step ->
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp), color = pillarColor.copy(alpha = 0.07f), border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.18f))) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = pillarColor, modifier = Modifier.size(28.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text("${index + 1}", color = contentColorOnAccent(pillarColor), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)) }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(step.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                            Text(step.description, style = MaterialTheme.typography.bodySmall, color = palette.imprintStageText)
                        }
                    }
                }
            }
            beforeAfter?.let {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp), color = palette.tertiaryAccent.copy(alpha = 0.08f)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Vorher: ${it.before}", style = MaterialTheme.typography.bodySmall, color = palette.imprintStageText)
                        Text("Nachher: ${it.after}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                    }
                }
            }
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp), color = pillarColor.copy(alpha = 0.1f)) {
                Text(keyInsight, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.imprintStageText)
            }
            Button(
                onClick = onSceneComplete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryAccent,
                    contentColor = contentColorOnAccent(palette.primaryAccent)
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Abschnitt abschließen") }
        }
    }
}

fun visualIllustrationResFor(sceneType: VisualSceneType): Int = when (sceneType) {
    VisualSceneType.POWERTRAIN_SIGNAL_FLOW -> ModelR.drawable.img_powertrain_cockpit
    VisualSceneType.FUNINO_PITCH_SPLIT -> ModelR.drawable.img_coaching_pitch
    VisualSceneType.MULTI_SPEAKER_TABLE, VisualSceneType.PARTICLE_TONE_DIAL, VisualSceneType.WAVEFORM_RADAR -> ModelR.drawable.img_visual_swabia_roundtable
    else -> ModelR.drawable.img_visual_kasse_alltag
}

val VisualSceneType.displayName: String
    get() = when (this) {
        VisualSceneType.RECEIPT_REGISTER_MORPH -> "Kasse und Alltag"
        VisualSceneType.MULTI_SPEAKER_TABLE -> "Runder Tisch"
        VisualSceneType.PARTICLE_TONE_DIAL -> "Partikelton"
        VisualSceneType.WAVEFORM_RADAR -> "Sprach-Radar"
        VisualSceneType.POWERTRAIN_SIGNAL_FLOW -> "Antriebsstrang"
        VisualSceneType.FUNINO_PITCH_SPLIT -> "FUNino-Platz"
        else -> "Fachkontext"
    }
