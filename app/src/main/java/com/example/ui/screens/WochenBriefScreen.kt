package com.example.ui.screens

import com.example.ui.ds.GlassPanel
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.example.domain.weeklyletter.WeeklyLetter
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.daylightSerif

/**
 * Wochen-Brief screen — Lane H, 2 Dec 2026 (Instinct). UNCOMPILED locally.
 *
 * Renders the weekly coach letter. The caller decides whether the letter is
 * the offline template or AI-written; an offline letter is labeled honestly.
 */
@Composable
fun WochenBriefScreen(
    letter: WeeklyLetter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaneHDaylightScreen(
        kicker = "Wochen-Brief",
        hero = LaneHHero.BRIEF,
        title = letter.subject.substringBefore(" (KW").trim(),
        subtitle = listOfNotNull(
            Regex("""\(KW (\d+)\)""").find(letter.subject)?.let { "KW ${it.groupValues[1]}" },
            if (letter.offlineFallback) "Lokal erstellt, ohne KI." else "Von deinem KI-Coach geschrieben.",
        ).joinToString(" · "),
        onBack = onBack,
        modifier = modifier,
    ) {
        GlassPanel {
            Text(
                text = letter.body,
                style = daylightSerif(19.sp, lineHeightEm = 1.35f),
                color = DaylightColors.Ivory,
            )
        }
    }
}
