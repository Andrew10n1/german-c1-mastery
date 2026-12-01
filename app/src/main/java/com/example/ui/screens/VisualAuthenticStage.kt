package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.ui.AuthenticAssessmentUiState
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSkeletonLine
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.aspectRatio

@Composable
internal fun AuthenticStageResponseCard(
    beat: DailySessionBeat,
    assessmentState: AuthenticAssessmentUiState,
    pillarColor: Color,
    onSubmit: (String) -> Unit,
    onAdvance: () -> Unit
) {
    val palette = LocalVibePalette.current
    val stageId = beat.authenticLessonStageId ?: return
    var response by rememberSaveable(stageId) { mutableStateOf("") }
    val stageState = when (assessmentState) {
        is AuthenticAssessmentUiState.Loading -> assessmentState.takeIf { it.stageId == stageId }
        is AuthenticAssessmentUiState.Success -> assessmentState.takeIf { it.stageId == stageId }
        is AuthenticAssessmentUiState.Error -> assessmentState.takeIf { it.stageId == stageId }
        AuthenticAssessmentUiState.Idle -> null
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DsSpace.lg, vertical = DsSpace.sm),
        shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(1.5.dp, palette.borderStroke)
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
                    DsGlowButton(
                        text = "Weiter",
                        onClick = onAdvance,
                        mood = DsMood.SUCCESS
                    )
                }
                else -> {
                    OutlinedTextField(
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
                    DsGlowButton(
                        text = if (stageState is AuthenticAssessmentUiState.Error) "Erneut bewerten" else "Antwort bewerten",
                        onClick = { onSubmit(response.trim()) },
                        mood = pillarMood(beat.targetPillar),
                        enabled = response.isNotBlank() && stageState !is AuthenticAssessmentUiState.Loading
                    )
                }
            }
        }
    }
}
