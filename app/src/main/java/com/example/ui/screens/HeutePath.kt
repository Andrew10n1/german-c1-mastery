package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionLength
import com.example.ui.ds.DsMood
import com.example.ui.ds.accentFor
import com.example.ui.ds.PaletteB
import com.example.ui.theme.LocalVibePalette

/**
 * Heute as one daily path (8 Dec 2026): a single primary card "Heute: <what>, ca. <n> Min", progress through today's
 * beats, the streak in honest words and the session-length choice made before starting.
 *
 * The decisions are pure ([heutePath]) so they can be unit tested without Compose. Nothing here invents numbers:
 * minutes are the beats' own estimates, "erledigt" is the persisted session progress for today's exact queue.
 */
internal enum class PathStepState { DONE, NEXT, OPEN }

internal data class HeutePathStep(val label: String, val state: PathStepState)

internal data class HeutePath(
    val headline: String,
    val steps: List<HeutePathStep>,
    val doneCount: Int,
    val remainingMinutes: Int,
    val progressLine: String,
    val allDone: Boolean
)

/**
 * Null with an empty queue (the cover then offers "Geschichte entdecken" and the card has nothing to say).
 * [completedBeatIds] are the beats already finished in today's session; ids not in the queue are ignored.
 * The headline names the distinct step kinds in plan order ("Hören · Spontan · Satzrahmen"), at most three.
 */
internal fun heutePath(queue: List<DailySessionBeat>, completedBeatIds: Set<String>): HeutePath? {
    if (queue.isEmpty()) return null
    val done = queue.filter { it.id in completedBeatIds }
    val remaining = queue.filter { it.id !in completedBeatIds }
    val nextId = remaining.firstOrNull()?.id
    val steps = queue.map { beat ->
        HeutePathStep(
            label = beat.beatType.shortSectorLabel,
            state = when {
                beat.id in completedBeatIds -> PathStepState.DONE
                beat.id == nextId -> PathStepState.NEXT
                else -> PathStepState.OPEN
            }
        )
    }
    val kinds = (if (remaining.isEmpty()) queue else remaining)
        .map { it.beatType.shortSectorLabel }.distinct().take(3).joinToString(" · ")
    val minutes = remaining.sumOf { it.estimatedMinutes }.coerceAtLeast(if (remaining.isEmpty()) 0 else 1)
    val allDone = remaining.isEmpty()
    return HeutePath(
        headline = if (allDone) "Heute geschafft: $kinds" else "Heute: $kinds, ca. $minutes Min",
        steps = steps,
        doneCount = done.size,
        remainingMinutes = minutes,
        progressLine = when {
            allDone -> "Alle ${queue.size} Schritte erledigt"
            done.isEmpty() -> "${queue.size} ${if (queue.size == 1) "Schritt" else "Schritte"}"
            else -> "${done.size} von ${queue.size} Schritten erledigt"
        },
        allDone = allDone
    )
}

@Composable
internal fun HeutePathCard(
    path: HeutePath,
    streakLine: String?,
    streakRules: String,
    length: SessionLength,
    lengthNote: String?,
    onSelectLength: (SessionLength) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var showStreakRules by rememberSaveable { mutableStateOf(false) }
    // Open editorial block, not a boxed card: one hairline above it, no nested surface (design direction: no nested cards).
    Column(
        modifier = modifier.fillMaxWidth().testTag("heute_path_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = palette.textSecondary.copy(alpha = 0.18f))
        SbeKicker("Dein Weg heute")
        SbeTitle(path.headline.substringAfter(": ").substringBefore(", ca. "),
            size = 30.sp, modifier = Modifier.testTag("heute_path_headline"))
        // One segment per beat: done = violet, the next one = white, the rest = glass.
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = path.progressLine }
                .testTag("heute_path_steps")
        ) {
            path.steps.forEach { step ->
                Box(
                    Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(
                        when (step.state) {
                            PathStepState.DONE -> PaletteB.AccentVioletLight
                            PathStepState.NEXT -> Color.White
                            PathStepState.OPEN -> Color.White.copy(alpha = 0.16f)
                        }
                    )
                )
            }
        }
        Text(
            text = if (path.allDone) path.progressLine else "${path.progressLine} · ca. ${path.remainingMinutes} Min",
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
            modifier = Modifier.testTag("heute_path_progress")
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SessionLength.entries.forEach { option ->
                LengthChip(
                    option = option,
                    selected = option == length,
                    onClick = { onSelectLength(option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        lengthNote?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("heute_length_note")
            )
        }
        // Plain text row, not a boxed button: the streak explanation is secondary to the path (design: no nested boxes).
        Text(
            text = if (showStreakRules) "Serienregeln ausblenden" else (streakLine ?: "So zählt deine Serie"),
            style = MaterialTheme.typography.labelLarge,
            color = palette.accentFor(DsMood.PRIMARY),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { showStreakRules = !showStreakRules }
                .padding(vertical = 12.dp)
                .testTag("heute_path_streak")
        )
        if (showStreakRules) Text(
            text = streakRules,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.testTag("heute_path_streak_rules")
        )
    }
}

@Composable
private fun LengthChip(
    option: SessionLength,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(DsMood.PRIMARY)
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.20f) else palette.elevatedSurface)
            .border(
                BorderStroke(1.dp, if (selected) accent else palette.textSecondary.copy(alpha = 0.22f)),
                shape
            )
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = "Länge ${option.labelDe}"
            }
            .testTag("heute_length_${option.id}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = option.labelDe,
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary,
            maxLines = 1
        )
    }
}
