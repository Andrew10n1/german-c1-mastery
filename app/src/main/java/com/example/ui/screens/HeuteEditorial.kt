package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.SessionLengthSuggestion
import com.example.ui.ds.AppButton
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightSkill
import com.example.ui.ds.ImmersiveModalSheet
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif

/*
 * Heute / Fortschritt / Welcome editorial kit (7 Dec 2026, UX slice B2/B8; UNCOMPILED, not emulator-verified).
 *
 * Two halves:
 *  1. Pure logic (no Compose, no java.time: the app has no desugaring, so day maths is epoch-day based, the
 *     same local-epoch-day convention DiagnosticController uses): goal-ring fraction, week-strip mapping,
 *     mastery labels. Unit-tested in HeuteEditorialLogicTest.
 *  2. Small composables shared by Heute, Fortschritt and Welcome: goal ring, week strip, duration chip and
 *     sheet, resume row, private-to-this-slice entrance and press helpers.
 *
 * Colour rule (owner, 7 Dec 2026): one accent, violet. Gold (PaletteB.AchievementGold) is a semantic
 * highlight only: streak days and a reached goal. No per-skill hues here.
 */

internal const val DAY_MILLIS = 86_400_000L

// ---------------------------------------------------------------------------------------------
// Pure logic
// ---------------------------------------------------------------------------------------------

/** Local epoch day for a timestamp and the zone's UTC offset at that instant (ms). */
internal fun localEpochDay(nowMs: Long, offsetMs: Int): Long =
    Math.floorDiv(nowMs + offsetMs.toLong(), DAY_MILLIS)

internal fun currentLocalEpochDay(nowMs: Long = System.currentTimeMillis()): Long =
    localEpochDay(nowMs, java.util.TimeZone.getDefault().getOffset(nowMs))

/** 0 = Montag ... 6 = Sonntag. Epoch day 0 (1 Jan 1970) was a Thursday, index 3. */
internal fun mondayIndex(epochDay: Long): Int = Math.floorMod(epochDay + 3L, 7L).toInt()

internal val WEEKDAY_SHORT = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

internal fun weekdayShort(epochDay: Long): String = WEEKDAY_SHORT[mondayIndex(epochDay)]

/** Monday to Sunday of the calendar week that contains [today]. */
internal fun calendarWeekEpochDays(today: Long): List<Long> {
    val monday = today - mondayIndex(today)
    return (0..6).map { monday + it }
}

/** The seven days ending today, oldest first. */
internal fun rollingWeekEpochDays(today: Long): List<Long> = (6 downTo 0).map { today - it }

/** Fraction of today's goal, 0..1. No goal or no minutes = 0. */
internal fun heuteGoalFraction(minutesToday: Int, goalMinutes: Int): Float =
    if (goalMinutes <= 0 || minutesToday <= 0) 0f
    else (minutesToday.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)

internal fun heuteGoalReached(minutesToday: Int, goalMinutes: Int): Boolean =
    goalMinutes > 0 && minutesToday >= goalMinutes

/**
 * Goal-moment gate (11 Dec 2026, item 10, lane S): the long-press haptic fires the first time the
 * learner sees today's reached goal, never again that day - not on recomposition, navigation back
 * or app restart. [firedEpochDay] is the persisted day it last fired, null = never.
 */
internal fun heuteGoalHapticDue(firedEpochDay: Long?, todayEpochDay: Long): Boolean =
    firedEpochDay == null || firedEpochDay != todayEpochDay

/** "1 Minute" / "20 Minuten". */
internal fun heuteMinuten(n: Int): String = if (n == 1) "1 Minute" else "$n Minuten"

/** Spoken description of the goal ring (the ring itself carries no readable text). */
internal fun heuteGoalRingDescription(minutesToday: Int, goalMinutes: Int): String = when {
    goalMinutes <= 0 -> if (minutesToday > 0) "Heute ${heuteMinuten(minutesToday)} gelernt" else "Noch kein Tagesziel"
    heuteGoalReached(minutesToday, goalMinutes) -> "Tagesziel: ${heuteMinuten(goalMinutes)}, voll"
    else -> "Tagesziel: $minutesToday von ${heuteMinuten(goalMinutes)}"
}

/** Caption beside the ring. Never claims progress that is not there. */
internal fun heuteGoalCaption(minutesToday: Int, goalMinutes: Int): String? = when {
    minutesToday > 0 -> heuteMinutesLine(minutesToday, goalMinutes)
    goalMinutes > 0 -> "Tagesziel: $goalMinutes Min"
    else -> null
}

/** Fortschritt streak numeral: gold from three days in a row (a real streak), ivory below. */
internal fun fortschrittStreakIsGold(streakDays: Int): Boolean = streakDays >= 3

internal enum class WeekDayState { FUTURE, PENDING_TODAY, MISSED, ACTIVE, STREAK }

/**
 * State of one day. The controller's streak count is authoritative for gold: the streak is the last
 * [streakDays] days ending today if today was practised, else ending yesterday (the streak survives until the
 * day is over). Other practised days are ACTIVE (violet), unpractised past days MISSED, today without
 * practice PENDING_TODAY, later days FUTURE.
 */
internal fun weekDayState(
    epochDay: Long,
    today: Long,
    activeEpochDays: Set<Long>,
    streakDays: Int,
    practisedToday: Boolean
): WeekDayState {
    if (epochDay > today) return WeekDayState.FUTURE
    val anchor = if (practisedToday) today else today - 1
    val inStreak = streakDays > 0 && epochDay <= anchor && epochDay >= anchor - streakDays + 1
    return when {
        inStreak -> WeekDayState.STREAK
        epochDay == today && !practisedToday -> WeekDayState.PENDING_TODAY
        epochDay == today || epochDay in activeEpochDays -> WeekDayState.ACTIVE
        else -> WeekDayState.MISSED
    }
}

internal data class HeuteWeekDay(
    val label: String,
    val epochDay: Long,
    val state: WeekDayState,
    val isToday: Boolean
)

internal fun heuteWeek(
    epochDays: List<Long>,
    today: Long,
    activeEpochDays: Set<Long>,
    streakDays: Int,
    practisedToday: Boolean
): List<HeuteWeekDay> = epochDays.map { d ->
    HeuteWeekDay(
        label = weekdayShort(d),
        epochDay = d,
        state = weekDayState(d, today, activeEpochDays, streakDays, practisedToday),
        isToday = d == today
    )
}

internal fun heuteWeekDescription(days: List<HeuteWeekDay>): String =
    "Diese Woche: " + days.joinToString(", ") { d ->
        d.label + " " + when (d.state) {
            WeekDayState.STREAK, WeekDayState.ACTIVE -> "gelernt"
            WeekDayState.PENDING_TODAY -> "heute noch offen"
            WeekDayState.MISSED -> "offen"
            WeekDayState.FUTURE -> "folgt"
        }
    }

/** Days (local epoch days) with recorded activity: the daily-activity table plus valid observations. */
internal fun heuteActiveEpochDays(
    dailyActivity: List<DailyActivityEntity>,
    observations: List<LearningObservationEntity>
): Set<Long> {
    val out = HashSet<Long>()
    for (a in dailyActivity) if (a.activityCount > 0) out.add(a.epochDay)
    for (o in observations) if (o.isValid) out.add(observationEpochDay(o.createdAt))
    return out
}

private fun observationEpochDay(createdAt: Long): Long =
    localEpochDay(createdAt, java.util.TimeZone.getDefault().getOffset(createdAt))

/** java.time-free twin of DaylightProgress.doneToday. */
internal fun heuteSkillsDoneToday(
    observations: List<LearningObservationEntity>,
    todayEpochDay: Long
): Set<DaylightSkill> = observations.asSequence()
    .filter { it.isValid && observationEpochDay(it.createdAt) == todayEpochDay }
    .mapNotNull { DaylightProgress.skillOf(it.taskType) }
    .toSet()

/** java.time-free twin of DaylightProgress.coverage30: share of the last 30 days a skill was practised. */
internal fun heuteCoverage30(
    observations: List<LearningObservationEntity>,
    todayEpochDay: Long
): Map<DaylightSkill, Float> {
    val first = todayEpochDay - 29
    val days = HashMap<DaylightSkill, MutableSet<Long>>()
    for (o in observations) {
        if (!o.isValid) continue
        val skill = DaylightProgress.skillOf(o.taskType) ?: continue
        val d = observationEpochDay(o.createdAt)
        if (d < first || d > todayEpochDay) continue
        days.getOrPut(skill) { HashSet() }.add(d)
    }
    return DaylightSkill.entries.associateWith { (days[it]?.size ?: 0) / 30f }
}

/**
 * Mastery wording from real evidence only. No percentage is shown; the word and the evidence count are.
 * Thresholds are a presentation choice (documented here, not an engine cut-off): fewer than 3 evaluated
 * answers is "Erste Belege" (too thin to judge), then by the measured average.
 */
internal enum class MasteryLevel(val labelDe: String, val pips: Int) {
    FIRST("Erste Belege", 0),
    BUILDING("Im Aufbau", 1),
    STABLE("Stabil", 2),
    SECURE("Gefestigt", 3)
}

internal fun masteryLevel(assessmentCount: Int, averageScorePercent: Int): MasteryLevel = when {
    assessmentCount < 3 -> MasteryLevel.FIRST
    averageScorePercent >= 85 && assessmentCount >= 5 -> MasteryLevel.SECURE
    averageScorePercent >= 70 -> MasteryLevel.STABLE
    else -> MasteryLevel.BUILDING
}

/** One bar of the weekly rhythm chart: height relative to the busiest day, a stub for an empty day. */
internal fun rhythmBarFraction(count: Int, maxCount: Int): Float =
    if (count <= 0 || maxCount <= 0) 0f else (count.toFloat() / maxCount.toFloat()).coerceIn(0.12f, 1f)

// ---------------------------------------------------------------------------------------------
// Private-to-the-slice motion helpers (the shared foundation modifiers are not available yet)
// ---------------------------------------------------------------------------------------------

/** Fade + 12dp rise, staggered by [index] (capped so the whole entrance ends within ~650 ms). */
@Composable
internal fun Modifier.editorialEnter(index: Int, stepMs: Int = 70): Modifier {
    if (com.example.ui.theme.renderAnimationsStatic || !com.example.ui.ds.LocalSonareReveal.current) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            1f,
            tween(durationMillis = 300, delayMillis = index.coerceIn(0, 5) * stepMs, easing = FastOutSlowInEasing)
        )
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 12.dp.toPx()
    }
}

/** Press feedback (scale 0.97, 100 ms) plus a button click. No ripple: the scale is the feedback. */
@Composable
internal fun Modifier.editorialPress(
    onClick: () -> Unit,
    onClickLabel: String? = null,
    role: Role = Role.Button
): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "editorial_press"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(
            interactionSource = src,
            indication = null,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick
        )
}

// ---------------------------------------------------------------------------------------------
// Composables
// ---------------------------------------------------------------------------------------------

/** Goal ring: violet while the goal is open, gold once it is reached. Minutes in the middle. */
@Composable
internal fun HeuteGoalRing(
    minutesToday: Int,
    goalMinutes: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 76.dp,
    // 16 Dec 2026 (lane D): callers can restyle the pending arc; default keeps the
    // existing violet accent for other screens.
    pendingColor: Color = PaletteB.AccentVioletLight
) {
    val reached = heuteGoalReached(minutesToday, goalMinutes)
    val target = heuteGoalFraction(minutesToday, goalMinutes)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(target) {
        progress.animateTo(target, tween(durationMillis = 520, delayMillis = 100, easing = FastOutSlowInEasing))
    }
    val color = if (reached) PaletteB.AchievementGold else pendingColor
    val ivory = PaletteB.TextPrimary
    Box(
        modifier = modifier
            .size(ringSize)
            .testTag("heute_goal_ring")
            .clearAndSetSemantics { contentDescription = heuteGoalRingDescription(minutesToday, goalMinutes) },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val s = 7.dp.toPx()
            val topLeft = Offset(s / 2f, s / 2f)
            val arc = Size(size.width - s, size.height - s)
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arc,
                style = Stroke(width = s)
            )
            if (progress.value > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.value,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arc,
                    style = Stroke(width = s, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$minutesToday",
                style = daylightSerif(26.sp),
                color = if (reached) PaletteB.AchievementGold else ivory,
                maxLines = 1
            )
            if (goalMinutes > 0) {
                Text(
                    text = "von $goalMinutes",
                    style = DaylightLabel.copy(letterSpacing = 0.sp),
                    color = ivory.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

/** Seven day dots with a two-letter weekday over each. Gold = streak day, violet = practised, outline = today open. */
@Composable
internal fun HeuteWeekStrip(
    days: List<HeuteWeekDay>,
    modifier: Modifier = Modifier,
    dot: Dp = 10.dp
) {
    if (days.isEmpty()) return
    val ivory = PaletteB.TextPrimary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("heute_week_strip")
            .clearAndSetSemantics { contentDescription = heuteWeekDescription(days) }
    ) {
        days.forEach { d ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = d.label.uppercase(),
                    style = DaylightLabel.copy(letterSpacing = 0.sp),
                    color = ivory.copy(alpha = if (d.isToday) 1f else 0.6f),
                    maxLines = 1
                )
                HeuteWeekDot(state = d.state, isToday = d.isToday, size = dot)
            }
        }
    }
}

@Composable
internal fun HeuteWeekDot(state: WeekDayState, isToday: Boolean, size: Dp = 10.dp) {
    val fill = when (state) {
        WeekDayState.STREAK -> PaletteB.AchievementGold
        WeekDayState.ACTIVE -> PaletteB.AccentVioletLight
        WeekDayState.PENDING_TODAY -> Color.Transparent
        WeekDayState.MISSED -> Color.White.copy(alpha = 0.16f)
        WeekDayState.FUTURE -> Color.White.copy(alpha = 0.07f)
    }
    val ring = if (state == WeekDayState.PENDING_TODAY) {
        Modifier.border(1.5.dp, PaletteB.AccentVioletLight, CircleShape)
    } else if (isToday) {
        Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .then(ring)
    )
}

/** Duration trigger under the start button. Opens [HeuteDurationSheet]. 48dp touch target, pill look. */
@Composable
internal fun HeuteDurationChip(minutes: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .editorialPress(onClick = onClick, onClickLabel = "Dauer wählen")
            .semantics { contentDescription = "Dauer wählen, aktuell ${heuteMinuten(minutes)}" }
            .testTag("heute_duration_chip"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dauer: $minutes Min",
                style = DaylightLabel.copy(letterSpacing = 0.2.sp, fontSize = 13.sp),
                color = PaletteB.TextPrimary.copy(alpha = 0.7f),
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = PaletteB.TextPrimary.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Bottom sheet for the session length ("Wie lange heute?"). Tags kept from the inline chooser:
 * duration_15 ... duration_60 and duration_plan_note. Closes with "Fertig", the drag handle, the scrim or Back.
 */
@Composable
internal fun HeuteDurationSheet(
    options: List<Int>,
    selected: Int,
    planMinutes: Int,
    minutesToday: Int,
    goalMinutes: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    // Self-report is only for this picker visit; it is not inferred or persisted.
    var tired by remember { mutableStateOf(false) }
    val suggestion = SessionLengthSuggestion.suggest(options, minutesToday, goalMinutes, tired, selected)
    ImmersiveModalSheet(title = "Wie lange heute?", onDismiss = onDismiss, tag = "heute_duration_sheet") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DurationSegments(
                options = options, selected = selected, onSelect = onSelect,
                suggested = suggestion.minutes.takeIf { suggestion.reasonDe != null && it != selected }
            )
            FilterChip(
                selected = tired, onClick = { tired = !tired },
                label = { Text("Ich bin müde") }, modifier = Modifier.testTag("heute_duration_tired")
            )
            suggestion.reasonDe?.let { reason ->
                Text(
                    "Vorschlag: ${suggestion.minutes} Min. $reason",
                    color = PaletteB.TextPrimary,
                    modifier = Modifier.testTag("heute_duration_suggestion")
                )
            }
            if (selected != planMinutes) {
                Text(
                    text = "Pfad ≈ $planMinutes Min, gewählt: $selected Min.",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp, lineHeight = 20.sp),
                    color = PaletteB.TextPrimary.copy(alpha = 0.75f),
                    modifier = Modifier.testTag("duration_plan_note")
                )
            }
            AppButton(text = "Fertig", onClick = onDismiss, tag = "heute_duration_done")
        }
    }
}

/**
 * Resume row: THE primary action when a session was interrupted (spec 6.2; 12 Dec 2026). Filled violet like the
 * primary button, with what is being resumed ([subtitle]); starting over is a quiet text action beside it.
 */
@Composable
internal fun HeuteResumeRow(
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    // 16 Dec 2026 (lane D): the resume action takes the day's skill colour (full dark
    // UI, skill accents) instead of the violet accent fill.
    color: Color = com.example.ui.ds.SonareColor.Accent
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .editorialPress(onClick = onResume, onClickLabel = "Sitzung fortsetzen")
            .clip(shape)
            .background(color)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("resume_session_btn"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = DaylightColors.Ink,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Sitzung fortsetzen",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
                color = DaylightColors.Ink,
                maxLines = 1
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
                    color = DaylightColors.Ink.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Header of the below-the-fold "Heute im Detail" section. */
@Composable
internal fun HeuteDetailHeader(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().testTag("heute_detail_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
        Text(
            text = "Heute im Detail",
            style = daylightSerif(28.sp),
            color = PaletteB.TextPrimary,
            modifier = Modifier.semantics { heading() }
        )
    }
}
