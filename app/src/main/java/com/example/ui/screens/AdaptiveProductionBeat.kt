package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.GeminiLiveVoiceController
import com.example.audio.LiveTranscriptTurn
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1SkillDomain
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.components.dimensionLabelDe
import com.example.ui.components.LiveVoiceRoleplayDeck
import com.example.ui.theme.LocalVibePalette

@Composable
internal fun EmbeddedAdaptiveProductionBeat(
    beat: DailySessionBeat,
    evalState: AdaptiveProductionEvalUiState,
    onEvaluate: (AdaptiveLearningTaskEntity, AdaptiveProductionPrompt, String) -> Unit,
    onResetEvaluation: () -> Unit,
    onSpeakPhrase: (String) -> Unit,
    onSectorDone: () -> Unit,
    liveVoiceController: GeminiLiveVoiceController = rememberGeminiLiveVoiceController()
) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    val task = beat.adaptiveTask ?: return
    val prompts = beat.adaptiveProductionPrompts
    if (prompts.size != 3) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.warningRed.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, palette.warningRed)
        ) {
            Text(
                text = "Die adaptive ${C1SkillDomain.fromId(task.skillId)?.labelDe ?: "Sprach"}-Aufgabe ist noch nicht bereit. Es wurde keine Multiple-Choice-Ersatzaufgabe eingesetzt.",
                modifier = Modifier.padding(16.dp),
                color = palette.warningRed,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    var promptIndex by remember(beat.id) { mutableIntStateOf(0) }
    val prompt = prompts[promptIndex]
    var draft by remember(prompt.promptId) { mutableStateOf("") }
    val isSpeaking = prompt.skill == C1SkillDomain.SPEAKING
    val currentEval = when (evalState) {
        is AdaptiveProductionEvalUiState.Loading ->
            evalState.takeIf { it.promptId == prompt.promptId }
        is AdaptiveProductionEvalUiState.Success ->
            evalState.takeIf { it.promptId == prompt.promptId }
        is AdaptiveProductionEvalUiState.Error ->
            evalState.takeIf { it.promptId == prompt.promptId }
        AdaptiveProductionEvalUiState.Idle -> null
    }
    val userTranscript = liveVoiceController.conversationTurns
        .filter(LiveTranscriptTurn::isUser)
        .joinToString("\n") { it.textDe }
        .trim()

    LaunchedEffect(prompt.promptId) {
        onResetEvaluation()
        liveVoiceController.stopSession(clearTranscript = true)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${if (task.stage == "DELAYED_TRANSFER" || task.stage == "WEEKLY_TRANSFER") "VERZÖGERTER TRANSFER" else "EVIDENZBASIERTE ${prompt.skill.labelDe.uppercase()}-PRAXIS"} · ${promptIndex + 1}/3",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.secondaryAccent
                )
                Text(
                    text = prompt.titleDe,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = beat.controllerReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Text(
                    text = prompt.contextDe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = prompt.instructionDe,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Ziel: ${prompt.targetObjectiveDe}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.secondaryAccent
                )
                val sourceTitle = prompt.sourceResourceTitle
                val sourceUrl = prompt.sourceResourceUrl
                if (!sourceTitle.isNullOrBlank() && !sourceUrl.isNullOrBlank() && task.stage != "DELAYED_TRANSFER" && task.stage != "WEEKLY_TRANSFER") {
                    Text(
                        text = buildString {
                            append("Themenimpuls aus einer externen Quelle; die Aufgabe nutzt Metadaten, nicht den Volltext.")
                            prompt.sourceResourceAccessNote?.takeIf { it.isNotBlank() }?.let {
                                append(" Zugriff: $it.")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    TextButton(onClick = { uriHandler.openUri(sourceUrl) }) {
                        Text(sourceTitle, maxLines = 1)
                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Quelle öffnen")
                    }
                }
            }
        }

        if (isSpeaking) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.elevatedSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = palette.primaryAccent)
                        Text("Sprich frei; die Antwort wird anhand des Gesprächstranskripts bewertet.", color = palette.textSecondary)
                    }
                    LiveVoiceRoleplayDeck(
                        liveController = liveVoiceController,
                        scenarioContextHint = "${prompt.contextDe}\n${prompt.instructionDe}\n${prompt.targetObjectiveDe}",
                        onSpeakWord = onSpeakPhrase
                    )
                }
            }
            if (userTranscript.isNotBlank()) {
                Text(
                    text = userTranscript,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 5,
                label = { Text("Deine C1-Antwort") }
            )
        }

        when (currentEval) {
            is AdaptiveProductionEvalUiState.Success -> {
                val result = currentEval.assessment
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.tertiaryAccent.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, palette.tertiaryAccent)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "BEWERTET · ${result.scorePercent}% · ${(result.confidence * 100).toInt()}% Konfidenz",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.tertiaryAccent
                        )
                        Text(result.feedbackDe, color = palette.textPrimary)
                        Text("Nächster Schritt: ${result.nextStepDe}", color = palette.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            result.dimensionScores.forEach { (dimension, score) ->
                                Text("${dimensionLabelDe(dimension)}: $score", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
            is AdaptiveProductionEvalUiState.Error -> Text(
                text = currentEval.message,
                color = palette.warningRed,
                style = MaterialTheme.typography.bodySmall
            )
            else -> Unit
        }

        if (currentEval is AdaptiveProductionEvalUiState.Success) {
            Button(
                onClick = {
                    if (promptIndex == prompts.lastIndex) {
                        onSectorDone()
                    } else {
                        promptIndex++
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (promptIndex == prompts.lastIndex) "Nächsten Trainingsschritt" else "Weiter zur nächsten Aufgabe")
            }
        } else {
            val isLoading = currentEval is AdaptiveProductionEvalUiState.Loading
            Button(
                onClick = {
                    val response = if (isSpeaking) userTranscript else draft
                    onEvaluate(task, prompt, response)
                },
                enabled = !isLoading && if (isSpeaking) userTranscript.isNotBlank() else draft.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (isLoading) CircularProgressIndicator()
                else Text(if (isSpeaking) "Gesprochene Antwort bewerten" else "Text bewerten")
            }
        }
    }

// ──────────────────────────────────────────────────────────────
// Delayed Transfer Beat
// ──────────────────────────────────────────────────────────────

@Composable
fun EmbeddedDelayedTransferBeat(
    beat: DailySessionBeat,
    adaptiveProductionEvalState: AdaptiveProductionEvalUiState,
    onEvaluate: (AdaptiveLearningTaskEntity, AdaptiveProductionPrompt, String) -> Unit,
    onResetEvaluation: () -> Unit,
    onSpeakPhrase: (String) -> Unit,
    onSectorDone: () -> Unit,
    liveVoiceController: GeminiLiveVoiceController = rememberGeminiLiveVoiceController()
) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    val task = beat.adaptiveTask ?: return
    val prompts = beat.adaptiveProductionPrompts
    if (prompts.size != 3) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.warningRed.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, palette.warningRed)
        ) {
            Text(
                text = "Die Transfer-Aufgabe ist noch nicht bereit.",
                modifier = Modifier.padding(16.dp),
                color = palette.warningRed,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    var promptIndex by remember(beat.id) { mutableIntStateOf(0) }
    val prompt = prompts[promptIndex]
    var draft by remember(prompt.promptId) { mutableStateOf("") }
    val isSpeaking = prompt.skill == C1SkillDomain.SPEAKING
    val currentEval = when (adaptiveProductionEvalState) {
        is AdaptiveProductionEvalUiState.Loading ->
            adaptiveProductionEvalState.takeIf { it.promptId == prompt.promptId }
        is AdaptiveProductionEvalUiState.Success ->
            adaptiveProductionEvalState.takeIf { it.promptId == prompt.promptId }
        is AdaptiveProductionEvalUiState.Error ->
            adaptiveProductionEvalState.takeIf { it.promptId == prompt.promptId }
        AdaptiveProductionEvalUiState.Idle -> null
    }
    val userTranscript = liveVoiceController.conversationTurns
        .filter(LiveTranscriptTurn::isUser)
        .joinToString("\n") { it.textDe }
        .trim()

    LaunchedEffect(prompt.promptId) {
        onResetEvaluation()
        liveVoiceController.stopSession(clearTranscript = true)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Transfer-specific header surface
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.tertiaryAccent.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, palette.tertiaryAccent.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "VERZÖGERTE ÜBERTRAGUNG · ${promptIndex + 1}/3",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.tertiaryAccent
                )
                Text(
                    text = prompt.titleDe,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = beat.controllerReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Text(
                    text = prompt.contextDe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = prompt.instructionDe,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Transfer-Ziel: ${prompt.targetObjectiveDe}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.tertiaryAccent
                )
                val sourceTitle = prompt.sourceResourceTitle
                val sourceUrl = prompt.sourceResourceUrl
                if (!sourceTitle.isNullOrBlank() && !sourceUrl.isNullOrBlank()) {
                    Text(
                        text = buildString {
                            append("Themenimpuls aus einer externen Quelle; die Aufgabe nutzt Metadaten, nicht den Volltext.")
                            prompt.sourceResourceAccessNote?.takeIf { it.isNotBlank() }?.let {
                                append(" Zugriff: $it.")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    TextButton(onClick = { uriHandler.openUri(sourceUrl) }) {
                        Text(sourceTitle, maxLines = 1)
                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Quelle öffnen")
                    }
                }
            }
        }

        if (isSpeaking) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.elevatedSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = palette.tertiaryAccent)
                        Text("Sprich frei; die Antwort wird anhand des Gesprächstranskripts bewertet.", color = palette.textSecondary)
                    }
                    LiveVoiceRoleplayDeck(
                        liveController = liveVoiceController,
                        scenarioContextHint = "${prompt.contextDe}\n${prompt.instructionDe}\n${prompt.targetObjectiveDe}",
                        onSpeakWord = onSpeakPhrase
                    )
                }
            }
            if (userTranscript.isNotBlank()) {
                Text(
                    text = userTranscript,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 5,
                label = { Text("Deine Transfer-Antwort") }
            )
        }

        when (currentEval) {
            is AdaptiveProductionEvalUiState.Success -> {
                val result = currentEval.assessment
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.tertiaryAccent.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, palette.tertiaryAccent)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TRANSFER BEWERTET · ${result.scorePercent}% · ${(result.confidence * 100).toInt()}% Konfidenz",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.tertiaryAccent
                        )
                        Text(result.feedbackDe, color = palette.textPrimary)
                        Text("Nächster Schritt: ${result.nextStepDe}", color = palette.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            result.dimensionScores.forEach { (dimension, score) ->
                                Text("${dimensionLabelDe(dimension)}: $score", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
            is AdaptiveProductionEvalUiState.Error -> Text(
                text = currentEval.message,
                color = palette.warningRed,
                style = MaterialTheme.typography.bodySmall
            )
            else -> Unit
        }

        if (currentEval is AdaptiveProductionEvalUiState.Success) {
            Button(
                onClick = {
                    if (promptIndex == prompts.lastIndex) {
                        onSectorDone()
                    } else {
                        promptIndex++
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (promptIndex == prompts.lastIndex) "Transfer abschließen" else "Weiter zur nächsten Transfer-Aufgabe")
            }
        } else {
            val isLoading = currentEval is AdaptiveProductionEvalUiState.Loading
            Button(
                onClick = {
                    val response = if (isSpeaking) userTranscript else draft
                    onEvaluate(task, prompt, response)
                },
                enabled = !isLoading && if (isSpeaking) userTranscript.isNotBlank() else draft.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (isLoading) CircularProgressIndicator()
                else Text(if (isSpeaking) "Gesprochene Transfer-Antwort bewerten" else "Transfer-Text bewerten")
            }
        }
    }
}
}
