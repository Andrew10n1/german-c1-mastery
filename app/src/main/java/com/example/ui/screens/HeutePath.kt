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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.domain.engine.SessionController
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
internal enum class PathStepState { DONE, SKIPPED, NEXT, OPEN }

internal data class HeutePathStep(val label: String, val state: PathStepState)

internal data class HeutePath(
    val headline: String,
    val steps: List<HeutePathStep>,
    val doneCount: Int,
    val remainingMinutes: Int,
    val progressLine: String,
    val allDone: Boolean,
    val nextBeat: DailySessionBeat? = null,
    val nextStepNumber: Int? = null,
    val skippedCount: Int = 0
)

/**
 * Null with an empty queue (the cover then offers "Geschichte entdecken" and the card has nothing to say).
 * [completedBeatIds] are the beats already finished in today's session; ids not in the queue are ignored.
 * The headline names the distinct step kinds in plan order ("Hören · Spontan · Satzrahmen"), at most three.
 */
internal fun heutePath(
    queue: List<DailySessionBeat>, completedBeatIds: Set<String>, skippedBeatIds: Set<String> = emptySet()
): HeutePath? {
    if (queue.isEmpty()) return null
    val done = queue.filter { it.id in completedBeatIds }
    val session = SessionController(queue, restoredCompletedBeatIds = completedBeatIds, restoredSkippedBeatIds = skippedBeatIds)
    val skipped = session.skippedBeatIds
    val remaining = queue.filter { it.id !in completedBeatIds && it.id !in skipped }
    val next = session.activeBeat
    val nextId = next?.id
    val steps = queue.map { beat ->
        HeutePathStep(
            label = beat.beatType.shortSectorLabel,
            state = when {
                beat.id in completedBeatIds -> PathStepState.DONE
                beat.id in skipped -> PathStepState.SKIPPED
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
            skipped.isNotEmpty() -> "${done.size} von ${queue.size} Schritten erledigt · ${skipped.size} übersprungen"
            allDone -> "Alle ${queue.size} Schritte erledigt"
            done.isEmpty() -> "${queue.size} ${if (queue.size == 1) "Schritt" else "Schritte"}"
            else -> "${done.size} von ${queue.size} Schritten erledigt"
        },
        allDone = allDone,
        nextBeat = next,
        nextStepNumber = nextId?.let { id -> queue.indexOfFirst { it.id == id } + 1 },
        skippedCount = skipped.size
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
    modifier: Modifier = Modifier,
    // The week dots, placed directly above the streak line they illustrate (12 Dec 2026).
    weekContent: (@Composable () -> Unit)? = null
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
        // Say what comes next in plain words; the rail below carries every step, so the kinds are not repeated.
        val next = path.steps.firstOrNull { it.state == PathStepState.NEXT }
        SbeTitle(
            if (path.allDone) {
                if (path.skippedCount > 0) "Plan beendet" else "Heute geschafft"
            } else "Als Nächstes: ${path.nextBeat?.let { SessionStepTitles.cover(it.beatType, it.title) } ?: next?.label ?: "weiter"}",
            size = 26.sp, modifier = Modifier.testTag("heute_path_headline")
        )
        // A rail, not a bar: one node per step, joined by a hairline; done = filled violet tick, now = open ring
        // with a violet core, later = faint outline. Labels sit under their node.
        HeutePathRail(
            steps = path.steps,
            modifier = Modifier
                // One or two beats stay left-aligned at a quarter of the width each, not stretched across the card.
                .fillMaxWidth(if (path.steps.size >= 4) 1f else path.steps.size / 4f)
                .semantics { contentDescription = path.progressLine }
                .testTag("heute_path_steps")
        )
        Text(
            text = if (path.allDone) path.progressLine else "${path.progressLine} · ca. ${path.remainingMinutes} Min",
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
            modifier = Modifier.testTag("heute_path_progress")
        )
        // The length choice lives in the "Dauer" control above (one control for session length). The planner's
        // SessionLength stays as stored; its note still shows below when the planner sets one.
        lengthNote?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("heute_length_note")
            )
        }
        if (weekContent != null) {
            Spacer(Modifier.height(4.dp))
            weekContent()
        }
        // The one place the streak is stated (gold = semantic highlight). Tap explains the rules.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { showStreakRules = !showStreakRules }
                .testTag("heute_path_streak")
        ) {
            if (streakLine != null && !showStreakRules) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(PaletteB.AchievementGold))
            }
            Text(
                text = if (showStreakRules) "Serienregeln ausblenden" else (streakLine ?: "So zählt deine Serie"),
                style = MaterialTheme.typography.labelLarge,
                color = if (streakLine != null && !showStreakRules) PaletteB.AchievementGold else palette.accentFor(DsMood.PRIMARY)
            )
        }
        if (showStreakRules) Text(
            text = streakRules,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.testTag("heute_path_streak_rules")
        )
    }
}

/** Step rail: nodes joined by a line; the line is violet up to the current node. */
@Composable
private fun HeutePathRail(steps: List<HeutePathStep>, modifier: Modifier = Modifier) {
    val node = 22.dp
    Row(modifier = modifier) {
        steps.forEachIndexed { i, step ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.fillMaxWidth().height(node), contentAlignment = Alignment.Center) {
                    val left = i > 0
                    val right = i < steps.lastIndex
                    Row(Modifier.fillMaxWidth().align(Alignment.Center)) {
                        Box(
                            Modifier.weight(1f).height(2.dp).background(
                                if (!left) Color.Transparent
                                else if (step.state == PathStepState.OPEN) Color.White.copy(alpha = 0.12f)
                                else PaletteB.AccentVioletLight.copy(alpha = 0.7f)
                            )
                        )
                        Box(Modifier.width(node))
                        Box(
                            Modifier.weight(1f).height(2.dp).background(
                                if (!right) Color.Transparent
                                else if (step.state == PathStepState.DONE) PaletteB.AccentVioletLight.copy(alpha = 0.7f)
                                else Color.White.copy(alpha = 0.12f)
                            )
                        )
                    }
                    when (step.state) {
                        PathStepState.DONE -> Box(
                            Modifier.size(node).clip(CircleShape).background(PaletteB.AccentVioletLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = PaletteB.BgBase, modifier = Modifier.size(14.dp))
                        }
                        PathStepState.NEXT -> Box(
                            Modifier.size(node).clip(CircleShape).background(PaletteB.BgBase)
                                .border(2.dp, PaletteB.AccentVioletLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(PaletteB.AccentVioletLight))
                        }
                        PathStepState.SKIPPED, PathStepState.OPEN -> Box(
                            Modifier.size(node).clip(CircleShape).background(PaletteB.BgBase)
                                .border(1.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        )
                    }
                }
                Text(
                    text = step.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                    color = when (step.state) {
                        PathStepState.NEXT -> PaletteB.TextPrimary
                        PathStepState.DONE -> PaletteB.TextPrimary.copy(alpha = 0.8f)
                        PathStepState.SKIPPED, PathStepState.OPEN -> PaletteB.TextPrimary.copy(alpha = 0.5f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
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
