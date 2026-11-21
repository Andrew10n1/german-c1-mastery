package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.WritingPromptSpec
import com.example.ui.WritingEvalUiState
import com.example.ui.theme.LocalVibePalette

@Composable
fun WritingWorkflowScreen(
    prompts: List<WritingPromptSpec>,
    evalState: WritingEvalUiState,
    onEvaluate: (String, String) -> Unit,
    onSaveSubmission: (String, String, String, String?, com.example.domain.model.WritingDiagnosticResult) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val types = prompts.map { it.writingType }.distinct()
    var selectedTypeIndex by remember { mutableIntStateOf(0) }
    val filtered = prompts.filter { it.writingType == types.getOrNull(selectedTypeIndex) }
    var promptIndex by remember { mutableIntStateOf(0) }
    val prompt = filtered.getOrNull(promptIndex) ?: prompts.firstOrNull()
    var draft by remember(prompt?.id) { mutableStateOf("") }
    var rewrite by remember(prompt?.id) { mutableStateOf("") }
    var rewriteMode by remember(prompt?.id) { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SCHREIBWERKSTATT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
        Text("Texttypen, Feedback und Überarbeitung", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            types.take(6).forEachIndexed { index, type ->
                FilterChip(selected = selectedTypeIndex == index, onClick = {
                    selectedTypeIndex = index
                    promptIndex = 0
                }, label = { Text(type.replace('_', ' ')) })
            }
        }

        prompt?.let { current ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(current.topic, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                    Text(current.promptDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text("Register: ${current.requiredRegister}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Text("Mindestens ${current.minWords} Wörter", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            }

            OutlinedTextField(
                value = if (rewriteMode) rewrite else draft,
                onValueChange = { if (rewriteMode) rewrite = it else draft = it },
                modifier = Modifier.fillMaxWidth().height(260.dp),
                label = { Text(if (rewriteMode) "Überarbeitete Fassung" else "Erste Fassung") }
            )

            val wordCount = (if (rewriteMode) rewrite else draft).trim().split(Regex("\\s+")).count { it.isNotBlank() }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onEvaluate(if (rewriteMode) rewrite else draft, current.topic) },
                    enabled = wordCount >= current.minWords && evalState !is WritingEvalUiState.Loading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (rewriteMode) "Überarbeitung bewerten" else "Feedback abrufen")
                }
                if (filtered.size > 1) {
                    Button(onClick = { promptIndex = (promptIndex + 1) % filtered.size }) {
                        Text("Nächste")
                    }
                }
            }
            Text("$wordCount / ${current.minWords} Wörter", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)

            when (evalState) {
                WritingEvalUiState.Loading -> CircularProgressIndicator()
                is WritingEvalUiState.Error -> Text(evalState.message, color = palette.warningRed)
                is WritingEvalUiState.Success -> {
                    val result = evalState.result
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.imprintStageBg,
                        border = BorderStroke(1.dp, palette.tertiaryAccent.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Feedback · ${result.c1Score}/100 · ${result.estimatedLevel}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.tertiaryAccent)
                            Text(result.diagnosticFeedback, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            result.transformations.take(5).forEach {
                                Text("${it.ruleTag}: ${it.originalPhrase} → ${it.upgradedPhrase}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            }
                            Button(onClick = {
                                rewrite = result.upgradedText
                                rewriteMode = true
                            }) { Text("Mit Feedback neu schreiben") }
                        }
                    }
                    Button(onClick = {
                        onSaveSubmission(current.id, current.writingType, draft, if (rewriteMode) rewrite else null, result)
                    }) { Text("Fassung speichern") }
                }
                WritingEvalUiState.Idle -> Unit
            }
        }
        Button(onClick = onBack) { Text("Zurück") }
    }
}
