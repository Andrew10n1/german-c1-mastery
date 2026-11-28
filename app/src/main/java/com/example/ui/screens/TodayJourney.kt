package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.engine.DailySessionBeat
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsIconAction
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsShape
import com.example.ui.ds.DsProgressRing
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.components.DomainHeroBand
import com.example.ui.components.variedPillarHero
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

/**
 * Heute redesign (26 Nov 2026, Instinct): the day reads as a visible path.
 * Daily-goal ring up top, today's session as a node timeline, a segmented
 * duration control, and a 2x2 action grid. Presentation only: all state
 * comes in through parameters.
 */

/** Fraction of the daily goal done, clamped. Pure, unit-testable. */
internal fun dailyGoalFraction(minutesToday: Int, goalMinutes: Int): Float =
    if (goalMinutes <= 0) 0f else (minutesToday.toFloat() / goalMinutes).coerceIn(0f, 1f)

@Composable
internal fun HomeMasthead(
    dateLabel: String,
    greeting: String,
    minutesToday: Int,
    goalMinutes: Int,
    streakDays: Int,
    sessionCount: Int,
    totalMinutes: Int,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val left = (goalMinutes - minutesToday).coerceAtLeast(0)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text(text = dateLabel.uppercase(), style = DsKickerStyle, color = palette.textSecondary)
            Text(
                text = greeting,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            Box(
                modifier = Modifier
                    .testTag("daily_goal_ring")
                    .semantics { contentDescription = "Tagesziel: $minutesToday von $goalMinutes Minuten" }
            ) {
                DsProgressRing(
                    progress = dailyGoalFraction(minutesToday, goalMinutes),
                    size = 108.dp,
                    strokeWidth = 7.dp,
                    mood = if (left == 0) DsMood.GOLD else DsMood.PRIMARY
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (left == 0) "✓" else "$left",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (left == 0) palette.goldAccent else palette.textPrimary
                        )
                        Text(
                            text = if (left == 0) "geschafft" else "Min. übrig",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
            DsIconAction(
                icon = AppIcon.SETTINGS,
                contentDescription = "Einstellungen öffnen",
                onClick = onOpenProfile,
                modifier = Modifier.testTag("open_profile_btn"),
                mood = DsMood.NEUTRAL,
                size = 36.dp
            )
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
    ) {
        DsPill(text = "$totalMinutes Min", mood = DsMood.PRIMARY, icon = AppIcon.TIMER)
        DsPill(text = "$sessionCount Einheiten", mood = DsMood.SECONDARY, icon = AppIcon.LEARN)
        if (streakDays > 0) DsPill(text = "$streakDays Tage Serie", mood = DsMood.GOLD, icon = AppIcon.STREAK)
    }
    }
}

/** One node on today's path. [last] hides the connector below it. */
@Composable
private fun PathNode(index: Int, beat: DailySessionBeat, last: Boolean) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(if (index == 0) DsMood.PRIMARY else DsMood.SECONDARY)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("today_path_node_$index"),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(40.dp)) {
            DsIconChip(icon = beat.targetPillar.icon, mood = if (index == 0) DsMood.PRIMARY else DsMood.SECONDARY, size = 40.dp)
            if (!last) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(accent.copy(alpha = 0.35f))
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (last) 0.dp else DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = beat.beatType.shortSectorLabel.uppercase() + "  ·  " + beat.estimatedMinutes + " MIN",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
                color = if (index == 0) accent else palette.textSecondary
            )
            Text(
                text = beat.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Hero: the session cover. One focal point — today's photograph with the
 * serif headline and the session length as a badge over it — and the rest of
 * the queue as a compact list below the fold of the image.
 */
@Composable
internal fun TodayPathHero(
    badgeText: String,
    headline: String,
    queue: List<DailySessionBeat>,
    topArt: Int?,
    modifier: Modifier = Modifier,
    anchorKey: String? = null,
    maxNodes: Int = 5,
    onStart: (() -> Unit)? = null,
    startLabel: String? = null,
    underCover: (@Composable () -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    val shown = queue.take(maxNodes)
    val hidden = queue.size - shown.size
    // The cover: first beat's pillar picks the photograph; headline + length
    // badge sit on the full-bleed band. Focal point of the screen.
    val lead = queue.firstOrNull()
    val hero = variedPillarHero(lead?.targetPillar, lead?.title.orEmpty())
    if (hero != null && lead != null) {
        DomainHeroBand(
            hero = hero,
            title = headline.ifBlank { lead.title },
            height = if (onStart != null && startLabel != null) 264.dp else 210.dp,
            badge = "${queue.sumOf { it.estimatedMinutes }} Min · ${queue.size} Schritte",
            action = if (onStart != null && startLabel != null) {
                { HeroStartAction(label = startLabel, onClick = onStart) }
            } else null
        )
        underCover?.invoke()
        Column(modifier = modifier.padding(top = DsSpace.md)) {
            QueueTail(shown.drop(1), hidden, hasLead = true)
        }
        return
    }
    // No pillar hero for this queue (empty queue: no lead beat): the editorial
    // brand graphic leads the cover instead of a bare gradient card.
    // hero_editorial_focus was unreferenced anywhere in the main repo (verified
    // by code search at HEAD d84940df); it is wired here rather than deleted.
    // The file is a drawn graphic (dark ground, lime arc, 1600x640), not a
    // photograph, so no photo credit applies and topArtCredit stays unset.
    DsHeroCard(modifier = modifier, mood = DsMood.PRIMARY, topArt = topArt ?: R.drawable.hero_editorial_focus, anchorKey = anchorKey) {
        if (badgeText.isNotBlank()) DsPill(text = badgeText, mood = DsMood.PRIMARY)
        Text(
            text = headline,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )
        if (onStart != null && startLabel != null) {
            DsGlowButton(
                text = startLabel,
                onClick = onStart,
                icon = AppIcon.PLAY,
                testTag = "start_session_btn"
            )
        }
        Column(modifier = Modifier.padding(top = DsSpace.xs)) {
            QueueTail(shown, hidden, hasLead = false)
        }
    }
}

/** Primary action rendered inside the photographic cover: one tap to start. */
@Composable
private fun HeroStartAction(label: String, onClick: () -> Unit) {
    val palette = LocalVibePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("start_session_btn")
            .semantics { contentDescription = label }
            // DsShape.pill (29 Nov 2026, visual pass): the 48dp start action is a
            // pill, not a circle — same rendering as CircleShape here, one token.
            .clip(DsShape.pill)
            .background(palette.primaryAccent)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.onPrimaryAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The path nodes under the cover (or inside the legacy hero card). */
@Composable
private fun QueueTail(shown: List<DailySessionBeat>, hidden: Int, hasLead: Boolean) {
    val palette = LocalVibePalette.current
    Column(modifier = Modifier.padding(top = if (hasLead) 0.dp else DsSpace.xs)) {
        shown.forEachIndexed { i, beat -> PathNode(i, beat, last = i == shown.lastIndex && hidden <= 0) }
        if (hidden > 0) {
            Text(
                text = "+ $hidden weitere Einheiten",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                modifier = Modifier.padding(start = 52.dp).testTag("today_path_more")
            )
        }
    }
}

/** Segmented duration control (single pill track, selected segment filled). */
@Composable
internal fun DurationSegments(
    options: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            // DsShape.pill (29 Nov 2026, visual pass): segmented track is a pill;
            // same rendering as CircleShape here, one token.
            .clip(DsShape.pill)
            .background(palette.cardSurface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { minutes ->
            val on = minutes == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(DsShape.pill)
                    .background(if (on) palette.primaryAccent else palette.cardSurface)
                    .clickable { onSelect(minutes) }
                    .semantics { contentDescription = "$minutes Minuten" }
                    .testTag("duration_$minutes"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$minutes′",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (on) palette.onPrimaryAccent else palette.textSecondary
                )
            }
        }
    }
}

/** Large action tile for the 2x2 grid. */
@Composable
internal fun HomeActionTile(
    title: String,
    caption: String,
    icon: AppIcon,
    mood: DsMood,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier, onClick = onClick, contentPadding = DsSpace.md) {
        DsIconChip(icon = icon, mood = mood, size = 44.dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
