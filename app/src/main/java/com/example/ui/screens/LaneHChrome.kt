package com.example.ui.screens

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsBackAction
import com.example.ui.ds.DsSpace
import com.example.ui.ds.daylightSerif

/**
 * Shared chrome for the Lane H feature screens (2 Dec 2026, Instinct):
 * Tageslicht night page, caps kicker, serif title, back row (48dp target).
 * UNCOMPILED locally; CI-verified.
 */
@Composable
internal fun LaneHDaylightScreen(
    kicker: String,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    hero: LaneHHero? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    DaylightProfilePage(modifier = modifier, topPadding = 56.dp) {
        DsBackAction(text = "Zurück", onClick = onBack, testTag = "laneh-back")
        Spacer(Modifier.height(DsSpace.xs))
        if (hero != null) LaneHHeroArt(hero)
        Text(
            text = kicker.uppercase(),
            style = DaylightLabel,
            color = DaylightColors.Cream.copy(alpha = 0.85f),
        )
        Text(
            text = title,
            style = daylightSerif(46.sp),
            color = DaylightColors.Ivory,
            maxLines = adaptiveMaxLines(4),
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = DaylightColors.Ivory.copy(alpha = 0.72f),
                maxLines = adaptiveMaxLines(3),
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(DsSpace.xs))
        content()
    }
}
