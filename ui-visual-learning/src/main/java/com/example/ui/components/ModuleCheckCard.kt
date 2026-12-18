package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.example.domain.engine.ModuleCheckEngine
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.ImmersiveButton
import com.example.ui.theme.LocalVibePalette

/**
 * Compact module check UI (feature review #15). Renders tasks from
 * [ModuleCheckEngine] with first-tap-only evidence and routes each answer to
 * the existing recording callbacks — no exam framing, no fake score.
 */
@Composable
fun ModuleCheckCard(
    check: ModuleCheckEngine.Check,
    onQuizAnswer: (C1QuizItem, Int) -> Unit,
    onCheckpointAnswer: (C1Pillar, Int, Boolean) -> Unit,
    onFinished: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    onTaggedCheckpointAnswer: ((C1Pillar, Int, Boolean, com.example.domain.model.C1SkillDomain) -> Unit)? = null,
    inWorkshop: Boolean = false,
    onStageChanged: () -> Unit = {},
    onCancel: (() -> Unit)? = null,
) {
    val palette = LocalVibePalette.current
    var index by remember(check.moduleId) { mutableStateOf(0) }
    val firstChoice = remember(check.moduleId) { mutableStateMapOf<String, Boolean>() }

    val task = check.tasks.getOrNull(index)
    val content: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            if (!inWorkshop) DsSectionHeader(title = "MODUL-CHECK · ${check.titleDe}")
            Text(check.noteDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)

            if (check.tasks.isEmpty()) {
                Text(
                    "Für dieses Modul liegen noch keine Prüfaufgaben vor.",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                )
            } else if (task == null) {
                val result = ModuleCheckEngine.scorePercent(firstChoice.toMap(), check)
                Text("Ergebnis", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                Text(
                    result?.let { "$it% der Aufgaben beim ersten Versuch richtig." }
                        ?: "Nicht alle Aufgaben wurden beantwortet – kein Ergebnis.",
                    style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary
                )
                DsGhostAction(text = "Nochmal", onClick = {
                    index = 0
                    firstChoice.clear()
                    onStageChanged()
                })
                DsGhostAction(text = "Fertig", onClick = { onFinished(result) })
            } else {
                val choice = task as ModuleCheckEngine.Task.Choice
                var selected by remember(check.moduleId, choice.id) { mutableStateOf<Int?>(null) }
                Text("AUFGABE ${index + 1}/${check.tasks.size}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                InteractiveExercise(
                    prompt = choice.prompt,
                    options = choice.options,
                    correctIndex = choice.correctIndex,
                    selectedIndex = selected,
                    explanation = choice.explanation.takeIf { it.isNotBlank() },
                    kicker = null,
                    lockAfterSelection = inWorkshop,
                    showLetterPrefixes = inWorkshop,
                    optionTestTagPrefix = if (inWorkshop) "uben_choice" else null,
                    onSelect = { picked ->
                        if (inWorkshop && selected != null) return@InteractiveExercise
                        if (selected == null) {
                            val correct = picked == choice.correctIndex
                            firstChoice[choice.id] = correct
                            when (choice.source) {
                                ModuleCheckEngine.Source.QUIZ_PROBE -> choice.quizItem?.let { onQuizAnswer(it, picked) }
                                ModuleCheckEngine.Source.SLIDE_CHECKPOINT -> {
                                    choice.slideIndex?.let { index ->
                                        val skill = choice.checkpoint?.assessedSkill
                                        if (skill != null && onTaggedCheckpointAnswer != null) {
                                            onTaggedCheckpointAnswer(choice.pillar, index, correct, skill)
                                        } else onCheckpointAnswer(choice.pillar, index, correct)
                                    }
                                }
                            }
                        }
                        selected = picked
                    },
                    footer = {
                        if (selected != null) {
                            DsGlowButton(
                                text = if (index < check.tasks.lastIndex) "Nächste Aufgabe" else "Auswerten",
                                onClick = {
                                    index++
                                    onStageChanged()
                                }
                            )
                        }
                    }
                )
            }
            if (onCancel != null && (check.tasks.isEmpty() || task != null)) {
                ImmersiveButton(text = "Check beenden", onClick = onCancel, primary = false, tag = "uben_check_end")
            }
        }
    }
    val card = modifier.fillMaxWidth().testTag("module_check_card")
    if (inWorkshop) Column(card) { content() } else DsCard(modifier = card) { content() }
}
