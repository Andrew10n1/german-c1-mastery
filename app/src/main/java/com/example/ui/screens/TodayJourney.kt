package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsHeroCard
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsShape
import com.example.ui.ds.DsSpace
import com.example.ui.components.DomainHeroBand
import com.example.ui.components.variedPillarHero
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

/**
 * Heute redesign (29 Nov 2026, W1 — directive §3.1): the day reads as an
 * issue prepared for today's learner, not a dashboard. Dateline, headline,
 * one-line focus, lead item, three-item route. Presentation only: all state
 * comes in through parameters; the route order is the engine queue's order
 * (the session player consumes that same order — a display-only reorder
 * would misrepresent the session that actually runs). The issue is dynamic
 * because its inputs are: the focus line (weakest pillar in words, from
 * the diagnostic snapshots), the lead beat's pillar imagery, the review
 * backlog line, and each beat's own controller reason. Two learners with
 * different weaknesses get different issues.
 *
 * Dominant element: the focus line + the first route item (large pillar
 * photograph, or large type when no photograph exists).
 */

/** Today's route shows three timed items, never an open-ended list. */
private const val ROUTE_SIZE = 3

/** The issue's fixed editorial headline (directive §3.1, model composition). */
private const val HEUTE_HEADLINE = "Dein Deutsch. Eine Stufe höher."

/**
 * Editorial masthead: dateline, a small time-of-day greeting, the fixed
 * headline, the one-line focus (standfirst), and one quiet line on today's
 * goal progress. No goal ring, no stat pills, no settings gear: the ring
 * and the pills did not change what the learner does next, and Profile is
 * reached from the quiet dock.
 */
@Composable
internal fun HomeMasthead(
    dateline: String,
    greeting: String,
    focusLine: String?,
    minutesToday: Int,
    goalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Text(text = dateline.uppercase(), style = DsKickerStyle, color = palette.textSecondary)
        Text(
            text = greeting,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Text(
            text = HEUTE_HEADLINE,
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )
        if (!focusLine.isNullOrBlank()) {
            Text(
                text = focusLine,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = if (minutesToday > 0) {
                "$minutesToday von $goalMinutes Min heute geschafft"
            } else {
                "Tagesziel: $goalMinutes Min — noch nichts heute"
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
    }
}

/**
 * Why a beat is on today's route, in the engine's own words when it has
 * them; otherwise the pillar it serves. Pure, unit-testable. Never invented:
 * the fallback names real diagnostic data (the pillar's German title).
 */
internal fun routeWhyToday(beat: DailySessionBeat): String =
    beat.controllerReason.ifBlank { "Fokus: ${beat.targetPillar.titleDe}" }

/**
 * Today's route — the editorial issue's body. The lead beat dominates:
 * large pillar photograph (the strongest imagery follows the lead beat's
 * pillar, so a listening-led day looks listening-led), the session start
 * on the cover, and its reason as a standfirst underneath. Items 02/03 are
 * ruled text rows: number, sector · minutes, title, why today. A queue
 * longer than three items ends in one quiet "+ N weitere Einheiten" line.
 *
 * Empty queue: an editorial moment, not a blank card — the composed cover
 * (hero_editorial_focus, already wired) with the directive's headline and
 * one next step (Entdecken). No photograph for the queue: the lead is set
 * in large type instead (type-led treatment, never a grey icon block).
 */
@Composable
internal fun TodayRoute(
    queue: List<DailySessionBeat>,
    onStart: (() -> Unit)?,
    startLabel: String?,
    emptyHeadline: String,
    emptyBadgeText: String,
    onExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val shown = queue.take(ROUTE_SIZE)
    val hidden = queue.size - shown.size
    val routeMinutes = queue.sumOf { it.estimatedMinutes }
    val lead = shown.firstOrNull()
    val hero = variedPillarHero(lead?.targetPillar, lead?.title.orEmpty())

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        if (lead != null && hero != null) {
            Text(
                text = "TODAY'S ROUTE · $routeMinutes MIN",
                style = DsKickerStyle,
                color = palette.textSecondary
            )
            // The cover: the lead beat's pillar picks the photograph; the
            // session length badge and the start action sit on it, so the
            // primary action is in the first viewport.
            DomainHeroBand(
                hero = hero,
                title = lead.title,
                height = 264.dp,
                badge = "01 · ${lead.targetPillar.shortLabel} · ${lead.estimatedMinutes} Min",
                action = if (onStart != null && startLabel != null) {
                    { HeroStartAction(label = startLabel, onClick = onStart) }
                } else null
            )
            Text(
                text = routeWhyToday(lead),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            shown.drop(1).forEachIndexed { i, beat -> RouteRow(index = i + 1, beat = beat) }
            if (hidden > 0) {
                Text(
                    text = "+ $hidden weitere Einheiten",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(start = 52.dp).testTag("today_path_more")
                )
            }
        } else if (queue.isEmpty()) {
            // No pillar hero for this queue (empty queue: no lead beat): the
            // editorial brand graphic leads the cover instead of a bare
            // gradient card. hero_editorial_focus was unreferenced anywhere
            // in the main repo (verified by code search at HEAD d84940df);
            // it is wired here rather than deleted. The file is a drawn
            // graphic (dark ground, lime arc, 1600x640), not a photograph,
            // so no photo credit applies and topArtCredit stays unset.
            DsHeroCard(mood = DsMood.PRIMARY, topArt = R.drawable.hero_editorial_focus) {
                if (emptyBadgeText.isNotBlank()) DsPill(text = emptyBadgeText, mood = DsMood.PRIMARY)
                Text(
                    text = emptyHeadline.ifBlank { HEUTE_HEADLINE },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Heute ist noch kein Pfad da — entdecke Artikel, Podcasts und Videos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                DsGhostAction(
                    text = "Entdecken",
                    onClick = onExplore,
                    testTag = "empty_explore_btn"
                )
            }
        } else {
            // Queue without a pillar photograph: type-led lead. The German
            // title is the largest thing on the screen; no icon block.
            Text(
                text = "TODAY'S ROUTE · $routeMinutes MIN",
                style = DsKickerStyle,
                color = palette.textSecondary
            )
            Text(
                text = "01 · ${lead!!.targetPillar.shortLabel}",
                style = DsKickerStyle,
                color = palette.goldAccent
            )
            Text(
                text = lead.title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = routeWhyToday(lead),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (onStart != null && startLabel != null) {
                DsGlowButton(
                    text = startLabel,
                    onClick = onStart,
                    icon = AppIcon.PLAY,
                    testTag = "start_session_btn"
                )
            }
            shown.drop(1).forEachIndexed { i, beat -> RouteRow(index = i + 1, beat = beat) }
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
}

/** One subordinate route item: number, sector · minutes, title, why today. */
@Composable
private fun RouteRow(index: Int, beat: DailySessionBeat) {
    val palette = LocalVibePalette.current
    Column(modifier = Modifier.fillMaxWidth().testTag("today_path_node_$index")) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.textSecondary.copy(alpha = 0.25f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = DsSpace.md),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            Text(
                text = "0${index + 1}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.goldAccent
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = beat.beatType.shortSectorLabel.uppercase() + "  ·  " + beat.estimatedMinutes + " MIN",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
                    color = palette.textSecondary
                )
                Text(
                    text = beat.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = routeWhyToday(beat),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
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

/**
 * Segmented duration control (single pill track, selected segment filled).
 * Unchanged internals (29 Nov 2026, W1): the recomposition is placement —
 * it now sits under the route, labelled "Wie lange heute?" by the caller,
 * as the session-length decision for the route above it.
 */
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
                    // (Bug scan A-04, 29 Nov 2026.) 44 dp was 4 dp under
                    // the 48 dp touch-target directive.
                    .heightIn(min = 48.dp)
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
