package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.ui.ds.DsKickerStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.ds.DsShape
import com.example.ui.ds.DsSpace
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
 * the diagnostic snapshots), the lead beat's German title, the review
 * backlog line, and each beat's own controller reason. Two learners with
 * different weaknesses get different issues.
 *
 * Dominant element: the focus line + the first route item, set in large
 * type. There is deliberately no photograph on the cover: the only images
 * this layer could reach are the eight generic credited heroes rotated by
 * hash (variedPillarHero), which cannot match the lesson — the device
 * screenshot of 29 Nov 2026 showed a laboratory stock photo over a
 * reading lesson ("Leseverstehen: Authentischer Kontext"). A beat carries
 * no lesson imagery of its own (DailySessionBeat has no image field; the
 * reading passage, media mission and authentic lesson carry none either),
 * so the lead is a typographic cover: the German title is the largest
 * thing on the screen. When lesson imagery exists one day, it — not a
 * rotated generic hero — belongs here. (Visual-first de-text, 29 Nov 2026.)
 *
 * Experience direction §01 (29 Nov 2026): TODAY assembles one experience,
 * not a list — the cover story in type plus exactly one next step (the
 * session start; rows 02/03 are that one session's own beats, not
 * separate tasks). Fux greets beside the focus line (mascot lane, merged
 * here — he only appears when there is real focus data) and keeps the
 * empty queue company; he adds no copy. The focus line itself arrives as
 * a parameter from CoachHomeScreen, which strips any synthesised estimate
 * ("Schätzung N %") before passing it in — this file renders it verbatim
 * and contains no percentage of its own.
 */

/** Today's route shows three timed items, never an open-ended list. */
private const val ROUTE_SIZE = 3

/** The issue's fixed editorial headline (directive §3.1, model composition). */
private const val HEUTE_HEADLINE = "Dein Deutsch. Eine Stufe höher."

/**
 * Why a beat is on today's route, in the engine's own words when it has
 * them; otherwise the pillar it serves. Pure, unit-testable. Never invented:
 * the fallback names real diagnostic data (the pillar's German title).
 */
internal fun routeWhyToday(beat: DailySessionBeat): String =
    beat.controllerReason.ifBlank { "Fokus: ${beat.targetPillar.titleDe}" }

/**
 * Today's route — the editorial issue's body. The lead beat is the cover
 * story, set in type, never under a photograph: no lesson imagery exists
 * at this layer (see the file header), so a photo here could only be a
 * generic rotated hero that does not match the lesson. The lead carries
 * the section kicker, the German title at headline size, its reason as a
 * one-line standfirst, and the session start. Items 02/03 are ruled text
 * rows in the National Geographic board manner: big numeral, sector ·
 * minutes, title — no per-row explanation. A queue longer than three
 * items ends in one quiet "+ N weitere Einheiten" line.
 *
 * Empty queue: an editorial moment, not a card — the directive's headline
 * in large type with its badge as a kicker, and one next step (Entdecken).
 * No photograph, no explanatory sentence: the headline and the action
 * already say what to do next.
 */
@Composable
internal fun TodayRoute(
    queue: List<DailySessionBeat>,
    onStart: (() -> Unit)?,
    startLabel: String?,
    emptyHeadline: String,
    emptyBadgeText: String,
    onExplore: () -> Unit,
    /** True when the caller already renders the lead beat on the Exam Stage
     *  hero: this list then only indexes what comes after it, and renders
     *  nothing at all for an empty queue (the stage owns that moment). */
    leadInHero: Boolean = false,
    // Nocturne timeline (15 Dec 2026, owner mockup): persisted progress of today's exact queue,
    // so rows show done / next / open instead of a flat index.
    completedBeatIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val shown = queue.take(ROUTE_SIZE)
    val hidden = queue.size - shown.size
    val routeMinutes = queue.sumOf { it.estimatedMinutes }
    val lead = shown.firstOrNull()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        if (queue.isEmpty() && !leadInHero) {
            // Typographic cover, no card: the badge is a kicker, the
            // headline is the largest thing on the screen, Entdecken is
            // the one next step. (Visual-first de-text, 29 Nov 2026:
            // the DsHeroCard + pill + "Heute ist noch kein Pfad da …"
            // sentence are gone — the sentence restated the action.)
            if (emptyBadgeText.isNotBlank()) {
                Text(
                    text = emptyBadgeText.uppercase(),
                    style = DsKickerStyle,
                    color = com.example.ui.ds.HubAccent.Coach.glow
                )
            }
            // 6 Dec 2026 (worker 2, owner direction): the mascot is retired;
            // headline + one honest next step carry the empty queue.
            Text(
                text = emptyHeadline.ifBlank { HEUTE_HEADLINE },
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            com.example.ui.ds.AppButton(
                text = "Entdecken",
                onClick = onExplore,
                style = com.example.ui.ds.AppButtonStyle.Primary,
                tag = "empty_explore_btn"
            )
        } else if (lead != null) {
            // Nocturne (15 Dec 2026): with the lead on the hero card this list is the mockup's
            // day timeline under "DEIN WEG HEUTE", showing every step including the lead.
            val indexHeader = if (leadInHero) "DEIN WEG HEUTE" else "HEUTE · $routeMinutes MIN"
            // A one-beat queue has nothing to index after the stage, so the
            // "DANACH" header would head an empty list.
            if (!leadInHero || shown.size > 1 || hidden > 0) {
                Text(
                    text = indexHeader,
                    style = DsKickerStyle,
                    color = palette.textSecondary
                )
            }
            if (!leadInHero) {
                // The cover story in type: number · sector · minutes, the
                // German title as the focal element, the engine's reason as
                // a one-line standfirst, then the start action.
                Text(
                    text = "01 · ${lead.targetPillar.shortLabel} · ${lead.estimatedMinutes} Min",
                    style = DsKickerStyle,
                    color = com.example.ui.ds.HubAccent.Coach.glow
                )
                Text(
                    text = lead.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = routeWhyToday(lead),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onStart != null && startLabel != null) {
                // 6 Dec 2026 (worker 2): flat violet primary per the reference spec.
                com.example.ui.ds.AppButton(
                    text = startLabel,
                    onClick = onStart,
                    style = com.example.ui.ds.AppButtonStyle.Primary,
                    tag = "start_session_btn"
                )
            }
            // Mockup day timeline: connected rail, node circles, circular photo thumbs, mono
            // eyebrows, serif titles. Done = checked node, next = ringed node, open = quiet.
            val nextOpenId = shown.firstOrNull { it.id !in completedBeatIds }?.id
            val rows = if (leadInHero) shown else shown.drop(1)
            val rowOffset = if (leadInHero) 0 else 1
            Column(modifier = Modifier.fillMaxWidth()) {
                rows.forEachIndexed { i, beat ->
                    RouteRow(
                        index = rowOffset + i,
                        beat = beat,
                        state = when {
                            beat.id in completedBeatIds -> RouteRowState.DONE
                            beat.id == nextOpenId -> RouteRowState.NEXT
                            else -> RouteRowState.OPEN
                        },
                        last = rowOffset + i == shown.lastIndex
                    )
                }
            }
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

/** Photograph for beat types that map to exactly one skill; null keeps the text row. */
internal fun routeSkillPhoto(type: com.example.domain.engine.DailyBeatType): Int? = when (type) {
    com.example.domain.engine.DailyBeatType.BLIND_LISTENING_SCENE,
    com.example.domain.engine.DailyBeatType.NATIVE_MEDIA_IMMERSION -> com.example.R.drawable.photo_listen_speicherstadt
    com.example.domain.engine.DailyBeatType.SPONTANEOUS_SPEAKING,
    com.example.domain.engine.DailyBeatType.NATIVE_SPEED_ECHO -> com.example.R.drawable.photo_speak_munich
    com.example.domain.engine.DailyBeatType.ADAPTIVE_PRODUCTION -> com.example.R.drawable.photo_write_hall
    else -> null
}

/** One subordinate route item: number, sector · minutes, title. No
 * per-row explanation — the board row is an index entry, not a card; the
 * lead's standfirst already says why today. (Visual-first de-text,
 * 29 Nov 2026: the routeWhyToday line under each of rows 02/03 is gone.) */
private enum class RouteRowState { DONE, NEXT, OPEN }

@Composable
private fun RouteRow(index: Int, beat: DailySessionBeat, state: RouteRowState, last: Boolean) {
    val palette = LocalVibePalette.current
    // Nocturne timeline row (15 Dec 2026, owner mockup): rail node + circular photo thumb +
    // mono eyebrow + serif title. Numbers are the beat's own position and estimate - real data.
    val skillPhoto = routeSkillPhoto(beat.beatType)
    val nodeColor = when (state) {
        RouteRowState.DONE -> com.example.ui.ds.Nocturne.Iris
        RouteRowState.NEXT -> com.example.ui.ds.Nocturne.Iris
        RouteRowState.OPEN -> palette.textSecondary.copy(alpha = 0.45f)
    }
    Row(
        modifier = Modifier.fillMaxWidth().testTag("today_path_node_$index"),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        // Rail: a continuous 2dp line through the rows, the node circle on top.
        Box(
            modifier = Modifier.width(36.dp).heightIn(min = 72.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!last) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp)
                        .width(2.dp)
                        .height(60.dp)
                        .background(palette.textSecondary.copy(alpha = 0.22f))
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        when (state) {
                            RouteRowState.DONE -> com.example.ui.ds.Nocturne.Iris
                            else -> palette.canvasBg
                        }
                    )
                    .border(1.5.dp, nodeColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (state == RouteRowState.DONE) {
                    Icon(Icons.Rounded.Check, contentDescription = "Erledigt", tint = palette.canvasBg, modifier = Modifier.size(16.dp))
                } else {
                    Text(
                        text = "0${index + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = com.example.ui.theme.JetBrainsMonoFamily),
                        color = nodeColor
                    )
                }
            }
        }
        if (skillPhoto != null) {
            Image(
                painter = painterResource(skillPhoto),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(44.dp)
                    .clip(CircleShape)
            )
        }
        Column(
            modifier = Modifier.weight(1f).padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "0${index + 1} · ${beat.beatType.shortSectorLabel.uppercase()} · ${beat.estimatedMinutes} MIN.",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = com.example.ui.theme.JetBrainsMonoFamily,
                    letterSpacing = 1.2.sp
                ),
                color = com.example.ui.ds.Nocturne.LesenChampagne
            )
            Text(
                text = SessionStepTitles.display(beat.beatType, beat.title),
                style = com.example.ui.ds.daylightSerif(20.sp),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.padding(top = 18.dp).size(20.dp)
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
    modifier: Modifier = Modifier,
    suggested: Int? = null
) {
    val palette = LocalVibePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            // DsShape.pill (29 Nov 2026, visual pass): segmented track is a pill;
            // same rendering as CircleShape here, one token.
            // Lane J (3 Dec 2026 Berlin, Instinct): no track slab, just chips.
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { minutes ->
            val on = minutes == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    // (Bug scan A-04, 29 Nov 2026.) 44 dp was 4 dp under
                    // the 48 dp touch-target directive.
                    .heightIn(min = 48.dp)
                    // 6 Dec 2026 (worker 3, rc-2 critique): the selected segment was a white
                    // pill - off-spec. Same recipe as the Bibliothek/Entdecken chips: radius 12,
                    // selected = 16% violet fill + violet text, unselected = ElevatedSurface.
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) com.example.ui.ds.PaletteB.AccentViolet.copy(alpha = 0.16f) else com.example.ui.ds.PaletteB.ElevatedSurface)
                    .then(if (!on && minutes == suggested) Modifier.border(1.dp, com.example.ui.ds.PaletteB.AccentVioletLight, RoundedCornerShape(12.dp)) else Modifier)
                    .clickable { onSelect(minutes) }
                    .semantics { contentDescription = if (minutes == suggested) "$minutes Minuten, vorgeschlagen" else "$minutes Minuten" }
                    .testTag("duration_$minutes"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$minutes′",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (on) com.example.ui.ds.PaletteB.AccentVioletLight else com.example.ui.ds.PaletteB.TextPrimary
                )
            }
        }
    }
}
