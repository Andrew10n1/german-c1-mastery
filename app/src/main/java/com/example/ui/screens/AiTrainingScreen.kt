package com.example.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ArenaMode
import com.example.ui.ArenaUiState
import com.example.ui.DrillGenUiState
import com.example.ui.TutorStreamUiState
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily

/**
 * KI-Training (wired 25 Nov 2026): surfaces the previously unreachable
 * ViewModel capabilities — AI custom drills (`generateAdaptiveAiDrills` +
 * the arena answer flow), the Socratic tutor stream (`askSocraticCoach`),
 * and visible recording errors — behind one learner-facing panel.
 *
 * 29 Nov 2026 (lane D): the visual-pass DsScreen change passed
 * `modifier = modifier` to [DsScreen] without declaring a `modifier`
 * parameter, so the file did not compile at HEAD `a7ac5317` (unresolved
 * reference `:50`). The parameter is now declared (defaulted, so the
 * existing call site is unaffected).
 *
 * Redesign 29 Nov 2026 (W6a, directive §3.5): Üben rules — one task, one
 * focus; feedback as a lesson, not a verdict (correct → WHY it works;
 * wrong → the linguistic difference). Sprechen rules where the coach is
 * conversational: the Socratic coach asks ONE question at a time and
 * waits; it does not lecture in a bubble. [TutorStreamUiState] holds a
 * single current turn (no turn history exists), so there is no chat wall
 * to delete — the change is presentational: one focused coach turn as
 * the centrepiece, the answer field beneath it, waiting.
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
    modifier: Modifier = Modifier,
) {
    val palette = LocalVibePalette.current
    // 29 Nov 2026 (visual pass, worker E): DsScreen scaffold — capped measure,
    // section rhythm and ambient backdrop like the other hub screens. The
    // kicker keeps the "KI-TRAINING" label the interaction tests assert.
    DsScreen(modifier = modifier) {
        // (KI-Training, 29 Nov 2026 — device feedback.) The back control
        // was a bare centred word at the bottom of the screen
        // (DsGhostAction is text-only). Proper back control: arrow +
        // label, top-left, same pattern as the study card; the bottom
        // ghost is deleted.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DsIconAction(
                icon = AppIcon.CHEVRON_LEFT,
                contentDescription = "Zurück",
                onClick = onExit,
                size = 44.dp
            )
            Text(
                text = "Zurück",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary
            )
        }

        DsScreenHeader(
            kicker = "KI-Training",
            title = "Trainiere deine Fehler.",
            subtitle = "Drills zu deinen häufigsten Fehlern — und Antworten mit Begründung."
        )

        // ---- AI drills ----
        DsCard {
            DsSectionHeader(title = "KI-DRILLS ZU DEINEN FEHLERN")
            // Generation status drives the card; the quiz itself comes from arenaState
            // (generateAdaptiveAiDrills hands its items to startArenaSession).
            val arena = arenaState
            when {
                // (Bug scan A-09, 29 Nov 2026.) The live quiz is checked
                // FIRST: drillGenState used to be checked before the arena,
                // so a (re-)generation while a quiz was in progress hid the
                // live quiz behind a loading line. Error/Loading/Idle only
                // render when no session is running.
                arena.mode == ArenaMode.AI_CUSTOM_DRILLS && !arena.sessionFinished -> {
                    val item = arena.currentItem
                    if (item == null) {
                        DsGhostAction(text = "Neue Drills generieren", onClick = onGenerateDrills)
                    } else {
                        Text(
                            "Aufgabe ${arena.questionNumber}/${arena.totalQuestions}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentFor(DsMood.PRIMARY)
                        )
                        // One task, one focus (§3.5): the German prompt is the
                        // centrepiece; the session tally is a quiet line, not
                        // a score to chase.
                        Text(
                            item.promptDe,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpectralReadingFamily),
                            color = palette.textPrimary
                        )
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
                            // Feedback is a lesson, not a verdict (§3.5): the
                            // explanation says WHY the correct form works, in
                            // the sentence's own terms — the ✓/✗ marking above
                            // already shows the learner's form against the
                            // correct one.
                            Text(
                                "WARUM DAS STIMMT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentFor(DsMood.PRIMARY)
                            )
                            Text(item.explanationDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            DsGlowButton(text = "Weiter", onClick = onAdvanceArena, mood = DsMood.PRIMARY)
                        } else if (arena.selectedOptionIndex != null) {
                            DsGlowButton(text = "Antwort prüfen", onClick = onSubmitArenaAnswer, mood = DsMood.PRIMARY)
                        }
                    }
                }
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
                else -> {
                    Text("Drills abgeschlossen.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    DsGhostAction(text = "Neue Drills generieren", onClick = onGenerateDrills)
                }
            }
        }

        // ---- Socratic tutor ----
        // §3.5 (29 Nov 2026, W6a): one question at a time, and the coach
        // waits. The coach's current turn is the centrepiece — a single
        // question to answer, not a lecture in a bubble — and the input
        // beneath it is the learner's answer, not a chat box. The state
        // holds one turn only, so nothing scrolls away into a history.
        DsCard {
            DsSectionHeader(title = "FRAG DEN COACH")
            when (val t = tutorState) {
                is TutorStreamUiState.Idle -> Text(
                    "Stell eine Frage zu deinen Fehlern, Grammatik oder Strategie — der Coach antwortet mit einer Gegenfrage, nicht mit einem Vortrag. Antworte, dann fragt er weiter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                is TutorStreamUiState.Loading -> Text("Der Coach denkt …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                is TutorStreamUiState.Streaming -> {
                    Text(
                        "DIE FRAGE DES COACHS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                    Text(t.text, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = SpectralReadingFamily), color = palette.textPrimary)
                }
                is TutorStreamUiState.Success -> {
                    Text(
                        "DIE FRAGE DES COACHS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                    Text(t.text, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = SpectralReadingFamily), color = palette.textPrimary)
                }
                is TutorStreamUiState.Error -> Text(t.message, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
            }
            // (Bug scan A-08, 29 Nov 2026.) The question was plain
            // remember, so rotation discarded a half-typed question.
            var question by rememberSaveable { mutableStateOf("") }
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Deine Antwort …") },
                textStyle = MaterialTheme.typography.bodyMedium
            )
            // (Bug scan A-08, 29 Nov 2026.) The button was always enabled
            // and fired a coach request with a blank question. It is
            // disabled while the question is blank (the guard in onClick
            // is belt-and-braces).
            DsGlowButton(
                text = "Antworten",
                onClick = {
                    if (question.isNotBlank()) {
                        onAskCoach(question.trim())
                        question = ""
                    }
                },
                mood = DsMood.PRIMARY,
                enabled = question.isNotBlank()
            )
        }
    }
}
