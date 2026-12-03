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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.ui.ds.DsGlowButton
// Lane N (3 Dec 2026, user 19:10 via Main): no amber/gold in Heute; the kickers
// and step numbers take the palette B violet token directly, not the legacy goldAccent name.
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.EditorialStoryCard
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
 * separate tasks). The focus line itself arrives as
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
                    color = com.example.ui.ds.PaletteB.AccentVioletLight
                )
            }
            // 3 Dec 2026 (owner decision): no mascot anywhere — the empty
            // queue stands on its own: headline + Entdecken are the one
            // honest next step.
            Text(
                text = emptyHeadline.ifBlank { HEUTE_HEADLINE },
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            // 3 Dec 2026 (owner decision): one calm line under the headline,
            // du-form, no character, no card — it replaces nothing and adds
            // no second action.
            Text(
                text = "Such dir aus, womit du heute beginnst.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            DsGhostAction(
                text = "Entdecken",
                onClick = onExplore,
                testTag = "empty_explore_btn"
            )
        } else if (lead != null) {
            val indexHeader = if (leadInHero) "DANACH" else "TODAY'S ROUTE · $routeMinutes MIN"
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
                    color = com.example.ui.ds.PaletteB.AccentVioletLight
                )
                Text(
                    text = lead.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = adaptiveMaxLines(3),
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = routeWhyToday(lead),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = adaptiveMaxLines(2),
                    overflow = TextOverflow.Ellipsis
                )
            }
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

/** Photograph for beat types that map to exactly one skill; null keeps the text row. */
internal fun routeSkillPhoto(type: com.example.domain.engine.DailyBeatType): Int? = when (type) {
    com.example.domain.engine.DailyBeatType.BLIND_LISTENING_SCENE,
    com.example.domain.engine.DailyBeatType.NATIVE_MEDIA_IMMERSION -> com.example.R.drawable.photo_listen_speicherstadt
    com.example.domain.engine.DailyBeatType.SPONTANEOUS_SPEAKING -> com.example.R.drawable.photo_speak_munich
    com.example.domain.engine.DailyBeatType.ADAPTIVE_PRODUCTION -> com.example.R.drawable.photo_write_hall
    else -> null
}

/** One subordinate route item: number, sector · minutes, title. No
 * per-row explanation — the board row is an index entry, not a card; the
 * lead's standfirst already says why today. (Visual-first de-text,
 * 29 Nov 2026: the routeWhyToday line under each of rows 02/03 is gone.) */
@Composable
private fun RouteRow(index: Int, beat: DailySessionBeat) {
    val palette = LocalVibePalette.current
    // 2 Dec 2026 (Instinct, UNVERIFIED until CI): a beat whose type is one skill gets that
    // skill's own photograph as an image-first card. Types without a matching photo keep
    // the ruled text row, so no generic hero is ever shown over an unrelated lesson.
    val skillPhoto = routeSkillPhoto(beat.beatType)
    if (skillPhoto != null) {
        EditorialStoryCard(
            imageRes = skillPhoto,
            kicker = "0${index + 1}  ·  " + beat.beatType.shortSectorLabel.uppercase() + "  ·  " + beat.estimatedMinutes + " MIN",
            title = beat.title,
            modifier = Modifier.testTag("today_path_node_$index")
        )
        return
    }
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
                color = com.example.ui.ds.PaletteB.AccentVioletLight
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
                    maxLines = adaptiveMaxLines(2),
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
                    .clip(DsShape.pill)
                    .background(if (on) com.example.ui.ds.DaylightColors.Ivory else com.example.ui.ds.PaletteB.ElevatedSurface)
                    .clickable { onSelect(minutes) }
                    .semantics { contentDescription = "$minutes Minuten" }
                    .testTag("duration_$minutes"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$minutes′",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (on) androidx.compose.ui.graphics.Color(0xFF0B0C0E) else com.example.ui.ds.DaylightColors.Ivory
                )
            }
        }
    }
}
