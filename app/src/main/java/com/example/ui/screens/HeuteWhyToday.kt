package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBlueprint
import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.HoerbuchStint
import com.example.domain.engine.PlanReasonKind
import com.example.domain.engine.SessionPhase
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsCard
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.LocalVibePalette

/**
 * "Warum heute" (9 Dec 2026): the planner's own evidence as templated German sentences. Nothing here is
 * written freely: every number comes from [DailySessionBlueprint.reasons] / [HoerbuchStint].
 */
internal data class WhyTodayModel(
    /** One-line summary shown while collapsed. */
    val summaryDe: String,
    /** Expanded lines, grouped by phase in loop order (whole-session reasons first). */
    val lines: List<Pair<String?, String>>,
    val hoerbuch: HoerbuchStint?,
    /** Real-voice shadowing on a speaking day (12 Dec 2026). */
    val shadowing: com.example.domain.engine.ShadowingStint? = null,
    /** Everyday-speech drill on a speaking day (12 Dec 2026); only when the drill's route is wired. */
    val alltag: com.example.domain.engine.AlltagStint? = null
) {
    val reasonCount: Int get() = lines.size
}

internal fun whyTodayModel(
    plan: DailySessionBlueprint?,
    hoerbuchDaysSince: Int?,
    scheduledCardCount: Int? = null,
    alltagAvailable: Boolean = false,
    alltagDue: Int? = null
): WhyTodayModel? {
    if (plan == null) return null
    val listenMinutes = plan.phases.firstOrNull { it.phase == SessionPhase.LISTEN }?.minutes ?: 0
    val stint = DailySessionPlanner.hoerbuchStint(plan.profile, plan.primarySkill, listenMinutes, hoerbuchDaysSince)
    val produceMinutes = plan.phases.firstOrNull { it.phase == SessionPhase.PRODUCE }?.minutes ?: 0
    val shadow = DailySessionPlanner.shadowingStint(plan.profile, plan.primarySkill, produceMinutes)
    val alltag = DailySessionPlanner.alltagStint(
        plan.profile, plan.primarySkill, produceMinutes, shadow?.minutes ?: 0, alltagDue, alltagAvailable
    )
    if (plan.reasons.isEmpty() && stint == null && shadow == null && alltag == null) return null
    fun reasonText(reason: com.example.domain.engine.PlanReason): String {
        if (reason.kind != PlanReasonKind.DUE_REVIEWS) return reason.textDe
        val backlog = reason.numbers.firstOrNull() ?: return reason.textDe
        val today = scheduledCardCount ?: plan.reviewItemIds.distinct().size
        val total = java.text.NumberFormat.getIntegerInstance(java.util.Locale.GERMANY).format(backlog)
        return "$total im Vorrat (fällig oder neu). " + when (today) {
            0 -> "Keine Karte im heutigen Plan."
            1 -> "1 Karte im heutigen Plan."
            else -> "$today Karten im heutigen Plan."
        }
    }
    val lines = plan.reasons.sortedBy { r -> r.phase?.let { SessionPhase.LOOP.indexOf(it) } ?: -1 }
        .map { (if (it.phase == SessionPhase.RETAIN) "Wortschatz wiederholen" else it.phase?.labelDe) to reasonText(it) } +
        (stint?.let { listOf(SessionPhase.LISTEN.labelDe to it.textDe) } ?: emptyList()) +
        (shadow?.let { listOf(SessionPhase.PRODUCE.labelDe to it.textDe) } ?: emptyList()) +
        (alltag?.let { listOf(SessionPhase.PRODUCE.labelDe to it.textDe) } ?: emptyList())
    val summary = plan.reasons.firstOrNull()?.let(::reasonText) ?: stint?.textDe ?: shadow?.textDe ?: requireNotNull(alltag).textDe
    return WhyTodayModel(summary, lines.distinctBy { it.second }, stint, shadow, alltag)
}

/** When the Hörbuch route was last opened (local epoch day), for the Hörbuch-day rule. */
internal object HoerbuchRecency {
    private const val PREFS = "hoerbuch_recency"
    private const val KEY = "last_open_epoch_day"

    fun stampOpened(context: Context, epochDay: Long = currentLocalEpochDay()) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY, epochDay).apply()
    }

    fun daysSince(context: Context, today: Long = currentLocalEpochDay()): Int? {
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY, Long.MIN_VALUE)
        return if (last == Long.MIN_VALUE) null else (today - last).coerceAtLeast(0).toInt()
    }
}

internal fun additionalReasonLabel(count: Int): String =
    if (count == 1) "1 weiterer Grund" else "$count weitere Gründe"

@Composable
internal fun HeuteWhyTodayLine(
    model: WhyTodayModel,
    onOpenHoerbuch: () -> Unit,
    onOpenShadowing: () -> Unit = {},
    onOpenAlltag: (() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val more = model.lines.filterNot { it.second == model.summaryDe }
    DsCard(modifier = Modifier.testTag("heute_why_card"), contentPadding = DsSpace.md) {
        SbeKicker("Dein Plan")
        SbeTitle("Warum heute?", size = 28.sp)
        Text(
            text = model.summaryDe,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
            modifier = Modifier.testTag("heute_whytoday_summary")
        )
        if (more.isNotEmpty()) {
            com.example.ui.ds.ImmersiveButton(
                text = if (expanded) "Gründe ausblenden" else additionalReasonLabel(more.size),
                onClick = { expanded = !expanded },
                tag = "heute_whytoday_toggle",
                primary = false
            )
        }
        if (expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                more.groupBy({ it.first }, { it.second }).forEach { (phase, reasons) ->
                    HorizontalDivider(color = palette.textSecondary.copy(alpha = 0.18f))
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                        phase?.let { Text(it, style = daylightSerif(21.sp), color = palette.textPrimary) }
                        reasons.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary) }
                    }
                }
            }
        }
        model.hoerbuch?.let { stint ->
            com.example.ui.ds.ImmersiveButton(
                text = "Hörbuch-Clip · ${stint.minutes} Min",
                onClick = onOpenHoerbuch,
                tag = "heute_hoerbuch_stint",
                primary = false
            )
        }
        model.shadowing?.let { stint ->
            com.example.ui.ds.ImmersiveButton(
                text = "Nachsprechen · ${stint.minutes} Min",
                onClick = onOpenShadowing,
                tag = "heute_shadowing_stint",
                primary = false
            )
        }
        if (onOpenAlltag != null) model.alltag?.let { stint ->
            com.example.ui.ds.ImmersiveButton(
                text = "Alltagsdeutsch · ${stint.minutes} Min",
                onClick = onOpenAlltag,
                tag = "heute_alltag_stint",
                primary = false
            )
        }
    }
}

fun hoerbuchDaysSinceOpened(context: Context): Int? = HoerbuchRecency.daysSince(context)

fun stampHoerbuchOpened(context: Context) = HoerbuchRecency.stampOpened(context)
