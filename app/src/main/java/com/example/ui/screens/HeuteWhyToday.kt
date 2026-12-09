package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import com.example.domain.engine.DailySessionBlueprint
import com.example.domain.engine.DailySessionPlanner
import com.example.domain.engine.HoerbuchStint
import com.example.domain.engine.PlanReason
import com.example.domain.engine.SessionPhase
import com.example.ui.ds.DsSpace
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
    val hoerbuch: HoerbuchStint?
) {
    val reasonCount: Int get() = lines.size
}

internal fun whyTodayModel(plan: DailySessionBlueprint?, hoerbuchDaysSince: Int?): WhyTodayModel? {
    if (plan == null) return null
    val listenMinutes = plan.phases.firstOrNull { it.phase == SessionPhase.LISTEN }?.minutes ?: 0
    val stint = DailySessionPlanner.hoerbuchStint(plan.profile, plan.primarySkill, listenMinutes, hoerbuchDaysSince)
    val reasons: List<PlanReason> = plan.reasons
    if (reasons.isEmpty() && stint == null) return null
    val ordered = reasons.sortedBy { r -> r.phase?.let { SessionPhase.LOOP.indexOf(it) } ?: -1 }
    val lines = ordered.map { it.phase?.labelDe to it.textDe } +
        (stint?.let { listOf(SessionPhase.LISTEN.labelDe to it.textDe) } ?: emptyList())
    val summary = (reasons.firstOrNull() ?: return WhyTodayModel(stint!!.textDe, lines, stint)).textDe
    return WhyTodayModel(summary, lines, stint)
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

@Composable
internal fun HeuteWhyTodayLine(model: WhyTodayModel, onOpenHoerbuch: () -> Unit) {
    val palette = LocalVibePalette.current
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        Text(
            text = model.summaryDe,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 2,
            modifier = androidx.compose.ui.Modifier.testTag("heute_whytoday_summary")
        )
        if (model.reasonCount > 1 || model.hoerbuch != null) {
            com.example.ui.ds.ImmersiveButton(
                text = if (expanded) "Gründe ausblenden" else "Warum heute? · ${model.reasonCount} Gründe",
                onClick = { expanded = !expanded },
                tag = "heute_whytoday_toggle",
                primary = false
            )
        }
        if (expanded) {
            model.lines.forEach { (phase, text) ->
                Text(
                    text = if (phase != null) "$phase: $text" else text,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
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
    }
}

fun hoerbuchDaysSinceOpened(context: Context): Int? = HoerbuchRecency.daysSince(context)

fun stampHoerbuchOpened(context: Context) = HoerbuchRecency.stampOpened(context)
