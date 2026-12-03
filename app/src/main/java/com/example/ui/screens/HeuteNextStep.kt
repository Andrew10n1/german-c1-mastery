package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsKickerStyle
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
        detail = "Deine unterbrochene Session wartet."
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
        Text("ALS NÄCHSTES", style = DsKickerStyle, color = palette.textSecondary)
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
                // 3 Dec 2026 (Instinct, lane N): palette B violet, no ember/gold in Heute.
                color = com.example.ui.ds.PaletteB.AccentVioletLight,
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
    // 3 Dec 2026 (Instinct, lane N): filled surface instead of the outlined
    // ghost card, violet kicker instead of gold, and the text-only action
    // becomes a filled secondary button.
    val b = com.example.ui.ds.PaletteB
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(b.CardSurface, shape)
            .padding(18.dp)
            .testTag("heute_coach_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(note.kicker, style = DsKickerStyle, color = b.AccentVioletLight)
        Text(note.line, style = MaterialTheme.typography.bodyMedium, color = b.TextPrimary)
        com.example.ui.ds.DsButton(
            text = "Mit dem Coach besprechen",
            tone = com.example.ui.ds.DsButtonTone.Secondary,
            onClick = onOpenCoach
        )
    }
}
