package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsSpace
import com.example.ui.ds.PaletteB
import com.example.ui.theme.LocalVibePalette

/**
 * Heute next step and Coach card (3 Dec 2026, Instinct; lane C; UNCOMPILED until CI).
 *
 * Pure text decisions, kept out of the composable so they can be unit tested.
 * Every line comes from a real learner number (streak, due reviews, open mistakes,
 * minutes today, the coach's own focus line). Nothing is shown when the number is
 * zero or unknown: no filler, no invented streak.
 */
internal data class HeuteNextStep(
    val headline: String,
    val detail: String?
)

internal data class HeuteCoachNote(
    val kicker: String,
    val line: String
)

/**
 * The lead beat's title already stands on the cover stage, so it is never repeated here
 * (ExamStageHeroTest: the lead lives on the stage only once). With nothing due, nothing open
 * and no session to resume the block says nothing.
 */
internal fun heuteNextStep(
    resumeAvailable: Boolean,
    dueReviewCount: Int,
    openMistakeCount: Int,
    leadMinutes: Int
): HeuteNextStep? = when {
    resumeAvailable -> HeuteNextStep(
        headline = "Mach dort weiter, wo du aufgehört hast.",
        detail = "Deine unterbrochene Sitzung wartet."
    )
    dueReviewCount > 0 -> HeuteNextStep(
        headline = if (dueReviewCount == 1) {
            "Ein Ausdruck ist heute fällig."
        } else {
            "$dueReviewCount Ausdrücke sind heute fällig."
        },
        detail = if (leadMinutes > 0) "Heute geplant: $leadMinutes Min" else null
    )
    openMistakeCount > 0 -> HeuteNextStep(
        headline = if (openMistakeCount == 1) {
            "Ein offener Stolperstein kommt heute dran."
        } else {
            "$openMistakeCount offene Stolpersteine kommen heute dran."
        },
        detail = null
    )
    else -> null
}

/** Streak wording: null below one day, so a zero streak never shows up on screen. */
internal fun heuteStreakLine(streakDays: Int): String? = when {
    streakDays <= 0 -> null
    streakDays == 1 -> "1 Tag in Folge"
    else -> "$streakDays Tage in Folge"
}

internal fun heuteMinutesLine(minutesToday: Int, dailyGoalMinutes: Int): String? = when {
    minutesToday <= 0 -> null
    dailyGoalMinutes > 0 -> "Heute $minutesToday von $dailyGoalMinutes Min"
    else -> "Heute $minutesToday Min"
}

/** The coach's one sentence for today: its own evidence-based focus, else nothing. */
internal fun heuteCoachNote(focusLine: String?, whyLine: String?): HeuteCoachNote? {
    val focus = focusLine?.trim().orEmpty()
    if (focus.isEmpty()) return null
    val why = whyLine?.trim().orEmpty()
    return HeuteCoachNote(
        kicker = "DEIN COACH",
        line = if (why.isNotEmpty()) "$focus. $why" else focus
    )
}

@Composable
internal fun HeuteNextStepBlock(
    step: HeuteNextStep?,
    streakLine: String?,
    minutesLine: String?,
    modifier: Modifier = Modifier
) {
    if (step == null && streakLine == null && minutesLine == null) return
    val palette = LocalVibePalette.current
    Column(
        modifier = modifier.fillMaxWidth().testTag("heute_next_step"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.textSecondary.copy(alpha = 0.22f)))
        Text("ALS NÄCHSTES", style = DsKickerStyle, color = palette.textSecondary,
            modifier = Modifier.padding(top = DsSpace.xs).semantics { heading() })
        if (step != null) {
            Text(step.headline, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            step.detail?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        }
        listOfNotNull(streakLine, minutesLine).takeIf { it.isNotEmpty() }?.let {
            Text(
                it.joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("heute_streak_line")
            )
        }
    }
}

@Composable
internal fun HeuteCoachCard(
    note: HeuteCoachNote,
    onOpenCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    // Quiet margin note. It remains one touch target and never competes with the stage action.
    Column(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp)
            .editorialPress(onClick = onOpenCoach, onClickLabel = "Mit dem Coach besprechen")
            .testTag("heute_coach_card").padding(vertical = DsSpace.sm),
        verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.textSecondary.copy(alpha = 0.22f)))
        Text(note.kicker, style = DsKickerStyle, color = palette.textSecondary, modifier = Modifier.padding(top = DsSpace.xs))
        Text(note.line, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        Text("Mit dem Coach besprechen", style = MaterialTheme.typography.labelMedium, color = PaletteB.AccentVioletLight)
    }
}
