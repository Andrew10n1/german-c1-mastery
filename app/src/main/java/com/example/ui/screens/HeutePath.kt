package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionLength
import com.example.ui.ds.DsKickerStyle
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
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PaletteB.ElevatedSurface)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)), shape)
            .padding(16.dp)
            .testTag("heute_path_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("DEIN WEG HEUTE", style = DsKickerStyle, color = palette.textSecondary)
        Text(
            text = path.headline,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("heute_path_headline")
        )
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
            text = path.progressLine,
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
        if (streakLine != null) {
            Text(
                text = streakLine,
                style = MaterialTheme.typography.labelLarge,
                color = PaletteB.AchievementGold,
                modifier = Modifier.testTag("heute_path_streak")
            )
        }
        Text(
            text = streakRules,
            style = MaterialTheme.typography.labelSmall,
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
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) PaletteB.AccentVioletLight.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f))
            .border(
                BorderStroke(1.dp, if (selected) PaletteB.AccentVioletLight else Color.White.copy(alpha = 0.16f)),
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
            color = PaletteB.TextPrimary,
            maxLines = 1
        )
    }
}
