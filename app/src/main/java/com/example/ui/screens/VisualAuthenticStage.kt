package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DailySessionBeat
import com.example.ui.AuthenticAssessmentUiState
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSkeletonLine
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette

@Composable
internal fun AuthenticStageResponseCard(
    beat: DailySessionBeat,
    assessmentState: AuthenticAssessmentUiState,
    pillarColor: Color,
    onSubmit: (String, com.example.domain.engine.AcceptedAuthenticSpeech?) -> Unit,
    onCompletePreparation: () -> Unit,
    onAdvance: () -> Unit
) {
    val palette = LocalVibePalette.current
    val stageId = beat.authenticLessonStageId ?: return
    var response by rememberSaveable(stageId) { mutableStateOf("") }
    val stageState = when (assessmentState) {
        is AuthenticAssessmentUiState.Loading -> assessmentState.takeIf { it.stageId == stageId }
        is AuthenticAssessmentUiState.PreparationComplete -> assessmentState.takeIf { it.stageId == stageId }
        is AuthenticAssessmentUiState.Success -> assessmentState.takeIf { it.stageId == stageId }
        is AuthenticAssessmentUiState.Error -> assessmentState.takeIf { it.stageId == stageId }
        AuthenticAssessmentUiState.Idle -> null
    }
    if (beat.authenticPracticeOnly) {
        val advanceState = stageState as? AuthenticAssessmentUiState.PreparationComplete
        androidx.compose.runtime.LaunchedEffect(advanceState) {
            if (advanceState != null) onAdvance()
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = DsSpace.lg, vertical = DsSpace.md)) {
            Text("Dieser Schritt zählt nicht zu deinem Lernstand.", style = MaterialTheme.typography.bodyMedium)
            (stageState as? AuthenticAssessmentUiState.Error)?.let {
                Text(it.message, color = palette.accentFor(DsMood.DANGER))
            }
            com.example.ui.ds.AppButton(
                "Ohne Wertung weiter", onCompletePreparation,
                enabled = stageState !is AuthenticAssessmentUiState.Loading && advanceState == null,
                tag = "authentic_prepare_continue"
            )
        }
        return
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DsSpace.lg, vertical = DsSpace.sm),
        shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageBg,
        border = null
    ) {
        Column(modifier = Modifier.padding(DsSpace.xl), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
            Text(
                "DEINE ANTWORT",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = pillarColor
            )
            when (stageState) {
                is AuthenticAssessmentUiState.Success -> {
                    val assessment = stageState.assessment
                    // Feedback is a lesson, not a verdict (directive §3.5,
                    // 29 Nov 2026): the feedback leads; the collapsed score
                    // is a quiet line underneath, never the headline.
                    Text(assessment.feedbackDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    if (assessment.nextStepDe.isNotBlank()) {
                        Text(assessment.nextStepDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Text(
                        "Bewertung: ${assessment.scorePercent}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    BeatPrimary(
                        text = "Weiter",
                        onClick = onAdvance,
                        mood = DsMood.SUCCESS
                    )
                }
                else -> {
                    val speaking = beat.adaptiveProductionPrompts.firstOrNull()?.skill == com.example.domain.model.C1SkillDomain.SPEAKING
                    if (speaking) {
                        AuthenticStageMic(stageId, busy = stageState is AuthenticAssessmentUiState.Loading) {
                            onSubmit(it.text, it)
                        }
                    } else OutlinedTextField(
                        value = response,
                        onValueChange = { response = it },
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        label = { Text("Schreibe deine Antwort auf Deutsch") },
                        enabled = stageState !is AuthenticAssessmentUiState.Loading
                    )
                    if (stageState is AuthenticAssessmentUiState.Loading) {
                        // Loading state (directive §5.3, 29 Nov 2026): skeleton
                        // lines, not a spinner — the state is designed, not a
                        // bare indicator.
                        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            Text("Dein Coach bewertet …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            DsSkeletonLine(widthFraction = 0.85f)
                            DsSkeletonLine(widthFraction = 0.6f)
                        }
                    }
                    if (stageState is AuthenticAssessmentUiState.Error) {
                        Text(
                            stageState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentFor(DsMood.DANGER)
                        )
                    }
                    if (!speaking) BeatPrimary(
                        text = if (stageState is AuthenticAssessmentUiState.Error) "Erneut bewerten" else "Antwort bewerten",
                        onClick = { onSubmit(response.trim(), null) },
                        mood = pillarMood(beat.targetPillar),
                        enabled = response.isNotBlank() && stageState !is AuthenticAssessmentUiState.Loading
                    )
                }
            }
        }
    }
}
