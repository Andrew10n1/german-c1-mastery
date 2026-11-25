package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.domain.model.C1QuizItem
import com.example.ui.ArenaMode
import com.example.ui.ArenaUiState
import com.example.ui.DrillGenUiState
import com.example.ui.TutorStreamUiState
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette

/**
 * KI-Training (wired 25 Nov 2026): surfaces the previously unreachable
 * ViewModel capabilities — AI custom drills (`generateAdaptiveAiDrills` +
 * the arena answer flow), the Socratic tutor stream (`askSocraticCoach`),
 * and visible recording errors — behind one learner-facing panel.
 */
@Composable
fun AiTrainingScreen(
    drillGenState: DrillGenUiState,
    tutorState: TutorStreamUiState,
    arenaState: ArenaUiState,
    onGenerateDrills: () -> Unit,
    onAskCoach: (String) -> Unit,
    onSelectArenaOption: (Int) -> Unit,
    onSubmitArenaAnswer: () -> Unit,
    onAdvanceArena: () -> Unit,
    onExit: () -> Unit,
) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(DsSpace.screenX),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        Text(
            "KI-TRAINING",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )

        // ---- AI drills ----
        DsCard {
            DsSectionHeader(title = "KI-DRILLS ZU DEINEN FEHLERN")
            // Generation status drives the card; the quiz itself comes from arenaState
            // (generateAdaptiveAiDrills hands its items to startArenaSession).
            val arena = arenaState
            when {
                drillGenState is DrillGenUiState.Error -> {
                    Text(drillGenState.message, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
                    DsGhostAction(text = "Erneut versuchen", onClick = onGenerateDrills)
                }
                drillGenState is DrillGenUiState.Loading -> Text(
                    "Der Coach stellt deine Übungen zusammen …",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                drillGenState is DrillGenUiState.Idle -> {
                    Text(
                        "Der Coach erstellt dir Übungen genau zu deinem häufigsten Fehlertyp — auf Basis deiner bewerteten Antworten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    DsGlowButton(text = "Drills generieren", onClick = onGenerateDrills, mood = DsMood.PRIMARY)
                }
                arena.mode == ArenaMode.AI_CUSTOM_DRILLS && !arena.sessionFinished -> {
                    val item = arena.currentItem
                    if (item == null) {
                        DsGhostAction(text = "Neue Drills generieren", onClick = onGenerateDrills)
                    } else {
                        Text(
                            "Aufgabe ${arena.questionNumber}/${arena.totalQuestions} · ${arena.correctInSession} richtig",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentFor(DsMood.PRIMARY)
                        )
                        Text(item.promptDe, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        if (item.contextSnippet.isNotBlank()) {
                            Text(item.contextSnippet, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        item.options.forEachIndexed { index, option ->
                            val selected = arena.selectedOptionIndex == index
                            val revealed = arena.isSubmitted
                            val mood = when {
                                revealed && index == item.correctIndex -> DsMood.SUCCESS
                                revealed && selected -> DsMood.DANGER
                                else -> DsMood.NEUTRAL
                            }
                            if (mood == DsMood.NEUTRAL) {
                                DsGhostAction(
                                    text = option,
                                    onClick = { if (!revealed) onSelectArenaOption(index) }
                                )
                            } else {
                                Text(
                                    (if (mood == DsMood.SUCCESS) "✓ " else "✗ ") + option,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (mood == DsMood.SUCCESS) palette.tertiaryAccent else palette.warningRed
                                )
                            }
                        }
                        if (arena.isSubmitted) {
                            Text(item.explanationDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            DsGlowButton(text = "Weiter", onClick = onAdvanceArena, mood = DsMood.PRIMARY)
                        } else if (arena.selectedOptionIndex != null) {
                            DsGlowButton(text = "Antwort prüfen", onClick = onSubmitArenaAnswer, mood = DsMood.PRIMARY)
                        }
                    }
                }
                else -> {
                    Text("Drills abgeschlossen.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    DsGhostAction(text = "Neue Drills generieren", onClick = onGenerateDrills)
                }
            }
        }

        // ---- Socratic tutor ----
        DsCard {
            DsSectionHeader(title = "FRAG DEN COACH")
            when (val t = tutorState) {
                is TutorStreamUiState.Idle -> Text(
                    "Frag alles zu deinen Fehlern, Grammatik oder Strategie — der Coach antwortet mit Begründung, nicht nur mit Lösung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                is TutorStreamUiState.Loading -> Text("Der Coach denkt …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                is TutorStreamUiState.Streaming -> Text(t.text, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                is TutorStreamUiState.Success -> Text(t.text, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                is TutorStreamUiState.Error -> Text(t.message, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
            }
            var question by remember { mutableStateOf("") }
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Deine Frage an den Coach …") },
                textStyle = MaterialTheme.typography.bodyMedium
            )
            DsGlowButton(
                text = "Senden",
                onClick = {
                    onAskCoach(question.trim())
                    question = ""
                },
                mood = DsMood.PRIMARY
            )
        }
    }
}
