package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.example.R
import com.example.domain.model.VisualSceneType
import com.example.ui.theme.LocalVibePalette

enum class VisualMetaphorType { TRANSFORM_FLOW, SPECTRUM, MATRIX, PIPELINE, PYRAMID, NETWORK }

data class VisualMetaphorStep(
    val label: String,
    val description: String,
    val icon: String = "",
    val color: Color
)

data class VisualMetaphor(
    val type: VisualMetaphorType,
    val steps: List<VisualMetaphorStep>
)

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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.dp, pillarColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(keyInsight)
            beforeAfter?.let { Text("${it.before} -> ${it.after}") }
            visualMetaphor.steps.forEach { step ->
                Text("${step.label}: ${step.description}")
            }
            Button(onClick = onSceneComplete) { Text("Abschnitt abschließen") }
        }
    }
}

fun visualIllustrationResFor(sceneType: VisualSceneType): Int = when (sceneType) {
    VisualSceneType.POWERTRAIN_SIGNAL_FLOW -> R.drawable.img_amg_911_cockpit
    VisualSceneType.FUNINO_PITCH_SPLIT -> R.drawable.img_bvb_yellow_pitch
    VisualSceneType.MULTI_SPEAKER_TABLE,
    VisualSceneType.PARTICLE_TONE_DIAL,
    VisualSceneType.WAVEFORM_RADAR -> R.drawable.img_visual_swabia_roundtable
    else -> R.drawable.img_visual_kasse_alltag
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
