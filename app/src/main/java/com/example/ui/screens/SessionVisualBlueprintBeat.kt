package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.ContextTrack
import com.example.ui.components.InteractiveClauseSnapCard
import com.example.ui.components.UnitVisualLearningExperience
import com.example.ui.components.pillarAccentColor
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent
import kotlin.random.Random

/** The textbook beat is a real lesson, followed by the same required sentence task. */
@Composable
internal fun SessionVisualBlueprintBeat(
    beat: DailySessionBeat,
    activeTrack: ContextTrack,
    onSpeakPhrase: (String) -> Unit,
    onRecordStep: (String, String) -> Unit,
    onSectorDone: () -> Unit,
    onLessonPageChanged: () -> Unit = {}
) {
    val unit = beat.repoUnit?.unit
    val deck = unit?.visualDeck
    if (unit == null || deck == null || deck.steps.isEmpty() ||
        deck.microCheck.options.isEmpty() || deck.microCheck.correctIndex !in deck.microCheck.options.indices
    ) {
        // Preserve the existing textbook behavior for incomplete or absent visual decks.
        EmbeddedTextbookBlueprintBeat(beat, activeTrack, onSpeakPhrase, onRecordStep, onSectorDone)
        return
    }

    val palette = LocalVibePalette.current
    var inPuzzle by rememberSaveable(beat.id, unit.id) { mutableStateOf(false) }
    var storyRecorded by rememberSaveable(beat.id, unit.id) { mutableStateOf(false) }
    var puzzleSolved by rememberSaveable(beat.id, unit.id) { mutableStateOf(false) }
    // Keep the answer order separate from the displayed tiles; duplicates remain distinct.
    val puzzle = remember(beat.id, deck.clausePuzzle) {
        deck.clausePuzzle.copy(tiles = deck.clausePuzzle.tiles.shuffled(Random(beat.id.hashCode())))
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!inPuzzle) {
            UnitVisualLearningExperience(
                deck = deck,
                activeContextTrack = activeTrack,
                accent = pillarAccentColor(unit.mappedPillar),
                onSpeakLine = onSpeakPhrase,
                onVisualStoryCompleted = {
                    if (!storyRecorded) {
                        storyRecorded = true
                        onRecordStep(unit.id, "VISUAL")
                    }
                },
                // The recall is formative; only the actual puzzle records PUZZLE.
                onRecallCompleted = {},
                onProceedToPractice = { inPuzzle = true },
                onPageChanged = onLessonPageChanged
            )
        } else {
            Text("SATZBAU ANWENDEN", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text("Setze die Bausteine zusammen und prüfe deine Reihenfolge.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            InteractiveClauseSnapCard(
                puzzle = puzzle,
                onSolved = {
                    if (!puzzleSolved) {
                        puzzleSolved = true
                        onRecordStep(unit.id, "PUZZLE")
                        onSpeakPhrase(puzzle.targetOrder.joinToString(" "))
                    }
                }
            )
            if (puzzleSolved) {
                OutlinedButton(onClick = { onSpeakPhrase(puzzle.targetOrder.joinToString(" ")) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Satz noch einmal anhören")
                }
                Button(
                    onClick = onSectorDone,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent, contentColor = contentColorOnAccent(palette.primaryAccent)),
                    modifier = Modifier.fillMaxWidth().testTag("next_sector_btn")
                ) { Text("Weiter zum nächsten Schritt") }
            }
        }
    }
}
