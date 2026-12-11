package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1Pillar
import com.example.ui.SituationEvalUiState
import com.example.ui.components.VisualMediationFunnelCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

@Composable
internal fun renderVisualSituationBeat(
    beat: DailySessionBeat,
    evalState: SituationEvalUiState,
    pillarColor: Color,
    onEvaluate: (String, String, String, String, C1Pillar) -> Unit,
    onReset: () -> Unit,
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current

    // Each new scenario gets a clean draft and cannot inherit an old assessment.
    beat.mediationScenario?.let { med ->
        var response by rememberSaveable(med.id) { mutableStateOf("") }
        var showModel by rememberSaveable(med.id) { mutableStateOf(false) }
        LaunchedEffect(med.id) {
            response = ""
            showModel = false
            onReset()
        }
        val canAssess = response.trim().length >= 40 && evalState !is SituationEvalUiState.Loading &&
            evalState !is SituationEvalUiState.Success
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
        ) {
            VisualMediationFunnelCard(
                mediationType = med.mediationType.ifBlank { "Sprachmittlung" },
                title = med.title,
                sourceMaterial = med.sourceMaterial,
                recipientContext = med.recipientContext,
                pitfalls = med.criticalPitfallsToAvoid
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
                color = palette.imprintStageBg,
                border = null
            ) {
                Column(Modifier.padding(DsSpace.xl), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                    if (med.cefrDescriptor.isNotBlank()) {
                        Text("CEFR-BESCHREIBER: " + med.cefrDescriptor, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    if (med.targetRegister != "neutral") {
                        Text("REGISTER: " + med.targetRegister, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Text(med.sourceMaterial, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text("Adressat: " + med.recipientContext, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    if (med.criticalPitfallsToAvoid.isNotEmpty()) {
                        Text("Typische Fallstricke:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        med.criticalPitfallsToAvoid.forEach { pit ->
                            Text("· " + pit, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                    BeatGhost(
                        text = if (showModel) "Muster ausblenden" else "Musterreformulierung ansehen",
                        onClick = { showModel = !showModel },
                        background = palette.elevatedSurface
                    )
                    if (showModel) {
                        Text(med.targetReformulationModel, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }
            Text("DEINE VERMITTLUNG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
            Text(
                "Fasse die wesentlichen Informationen für den genannten Adressaten zusammen. Bewahre die Aussage, passe Register und Detailtiefe an und vermeide die markierten Fallstricke.",
                style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary
            )
            OutlinedTextField(
                value = response,
                onValueChange = {
                    response = it.take(5000)
                    if (evalState is SituationEvalUiState.Error) onReset()
                },
                modifier = Modifier.fillMaxWidth().testTag("situation_response_input"),
                minLines = 4,
                enabled = evalState !is SituationEvalUiState.Loading && evalState !is SituationEvalUiState.Success,
                label = { Text("Deine eigene Formulierung") }
            )
            when (evalState) {
                is SituationEvalUiState.Loading -> Text("Deine Antwort wird bewertet …", color = palette.textSecondary)
                is SituationEvalUiState.Error -> Text(evalState.message, color = palette.warningRed)
                else -> Unit
            }
            if (evalState !is SituationEvalUiState.Success) {
                BeatPrimary(
                    text = if (evalState is SituationEvalUiState.Error) "Erneut bewerten" else "Vermittlung bewerten",
                    onClick = { onEvaluate(med.title, med.sourceMaterial, med.recipientContext, response.trim(), beat.targetPillar) },
                    mood = DsMood.PRIMARY,
                    enabled = canAssess,
                    testTag = "situation_assess_btn"
                )
            }
            SituationAssessmentResult(evalState, pillarColor, onComplete)
        }
        return
    }

    beat.personalizedExercise?.let { exercise ->
        var response by rememberSaveable(exercise.id) { mutableStateOf("") }
        LaunchedEffect(exercise.id) {
            response = ""
            onReset()
        }
        var showHelp by rememberSaveable(exercise.id) { mutableStateOf(false) }
        val canAssess = response.trim().length >= 40 && evalState !is SituationEvalUiState.Loading &&
            evalState !is SituationEvalUiState.Success
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            val canvas = com.example.ui.ds.Immersive.Base
            Box(
                Modifier.fillMaxWidth().heightIn(min = 180.dp).clip(RoundedCornerShape(18.dp))
                    .background(canvas).testTag("situation_scene")
            ) {
                com.example.ui.ds.DaylightPhoto(
                    imageRes = com.example.R.drawable.photo_speak_munich,
                    wash = listOf(0f to canvas.copy(alpha = 0.16f), 1f to Color.Transparent),
                    scrim = listOf(0f to canvas.copy(alpha = 0.38f), 0.48f to canvas.copy(alpha = 0.63f), 1f to canvas),
                    modifier = Modifier.matchParentSize(), focusY = 0.53f
                )
                Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 54.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("SPRECHEN", style = com.example.ui.ds.DaylightLabel.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    Text(exercise.speakingTask.ifBlank { exercise.learningObjective },
                        style = com.example.ui.ds.daylightSerif(27.sp, lineHeightEm = 1.1f),
                        color = Color.White, modifier = Modifier.testTag("situation_task"))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text("DEIN ZUG", style = com.example.ui.ds.DaylightLabel, color = pillarColor)
                HorizontalDivider(Modifier.weight(1f), color = Color.White.copy(alpha = 0.17f))
            }
            OutlinedTextField(
                value = response,
                onValueChange = {
                    response = it.take(5000)
                    if (evalState is SituationEvalUiState.Error) onReset()
                },
                modifier = Modifier.fillMaxWidth().testTag("situation_response_input"),
                minLines = 2,
                enabled = evalState !is SituationEvalUiState.Loading && evalState !is SituationEvalUiState.Success,
                placeholder = { Text("Schreib, was du sagen würdest.") },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF15182C), unfocusedContainerColor = Color(0xFF111427),
                    focusedBorderColor = pillarColor, unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                )
            )
            when (evalState) {
                is SituationEvalUiState.Loading -> Text("Deine Antwort wird bewertet …", color = palette.textSecondary)
                is SituationEvalUiState.Error -> Text(evalState.message, color = palette.warningRed)
                else -> Unit
            }
            if (evalState !is SituationEvalUiState.Success) {
                BeatPrimary(
                    text = if (evalState is SituationEvalUiState.Error) "Erneut bewerten" else "Antwort bewerten",
                    onClick = { onEvaluate(exercise.title, exercise.interactionTask, exercise.learningObjective, response.trim(), exercise.mappedPillar) },
                    mood = DsMood.PRIMARY,
                    enabled = canAssess,
                    testTag = "situation_assess_btn"
                )
            }
            val hasHelp = listOf(exercise.context, exercise.subRegister, exercise.learningObjective,
                exercise.interactionTask).any(String::isNotBlank) || exercise.usefulExpressions.isNotEmpty()
            if (hasHelp) {
                com.example.ui.ds.AppButton(if (showHelp) "Hinweise ausblenden" else "Kontext und Hinweise",
                    { showHelp = !showHelp }, style = com.example.ui.ds.AppButtonStyle.Tertiary,
                    fullWidth = false, tag = "situation_help_toggle")
                if (showHelp) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        exercise.context.takeIf(String::isNotBlank)?.let { Text(it, color = palette.textPrimary) }
                        exercise.subRegister.takeIf(String::isNotBlank)?.let { Text("Sprachstil: $it", color = palette.textSecondary) }
                        exercise.learningObjective.takeIf { it.isNotBlank() && it != exercise.speakingTask }
                            ?.let { Text(it, color = palette.textSecondary) }
                        exercise.interactionTask.takeIf(String::isNotBlank)?.let { Text(it, color = palette.textPrimary) }
                        exercise.usefulExpressions.takeIf { it.isNotEmpty() }?.let {
                            Text("Nützliche Ausdrücke: ${it.take(5).joinToString(" · ")}", color = palette.textSecondary)
                        }
                    }
                }
            }
            SituationAssessmentResult(evalState, pillarColor, onComplete)
        }
    }
}
