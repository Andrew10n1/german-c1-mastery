package com.example.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.domain.weeklyletter.WeeklyLetter
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType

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
    /** Measured weekly recap (12 Dec 2026); null while it loads or when the caller has none. */
    recap: com.example.domain.weeklyletter.WeeklyRecapComposer.Recap? = null,
) {
    LaneHDaylightScreen(
        kicker = "Wochen-Brief",
        hero = LaneHHero.BRIEF,
        showScene = false,
        title = letter.subject.substringBefore(" (KW").trim(),
        subtitle = listOfNotNull(
            Regex("""\(KW (\d+)\)""").find(letter.subject)?.let { "KW ${it.groupValues[1]}" },
            if (letter.offlineFallback) "Lokal erstellt, ohne KI." else "Von deinem KI-Coach geschrieben.",
        ).joinToString(" · "),
        onBack = onBack,
        modifier = modifier,
    ) {
        if (recap != null) WeeklyRecapSection(recap)
        if (letter.body.isBlank()) {
            InsightEmpty(
                title = "Dieser Brief ist leer.",
                body = "Sobald du diese Woche gelernt hast, schreibt dein Coach dir hier einen Brief.",
            )
        } else {
            // A letter reads as a page, not a card: reading serif, hairline above, no surface.
            InsightSection("Dein Brief") {
                Text(
                    text = letter.body,
                    style = SonareType.readingLg,
                    color = SonareColor.TextPrimary,
                    modifier = Modifier.padding(top = SonareSpace.sm),
                )
            }
        }
    }
}
