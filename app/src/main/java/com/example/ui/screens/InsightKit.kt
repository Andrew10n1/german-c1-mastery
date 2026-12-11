package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareHairlineRule
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.screenHeading

/**
 * Shared building blocks of the learner-insight screens (11 Dec 2026, premium redesign). The recipe: one headline
 * insight first ([InsightLead]), quiet supporting data as flat rows separated by hairlines ([InsightSection],
 * [InsightRow]), bars that carry their own labels ([InsightBarRow]), and real loading, empty and error states
 * ([InsightLoading], [InsightEmpty], [InsightError]). No card inside a card; violet only (gold is never used here).
 * Presentation only: every number a screen shows is passed in, nothing is computed or rounded differently here.
 */

/** Body copy: Inter 15/22 with automatic German hyphenation, so a long word never breaks mid-word without a hyphen. */
internal val InsightBodyStyle = SonareType.uiBody.copy(
    fontSize = 15.sp,
    lineHeight = 22.sp,
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph,
)

/** Caption: 13/18, tertiary ink (the legibility floor of the token set). */
internal val InsightCaptionStyle = SonareType.caption.copy(
    fontSize = 13.sp,
    lineHeight = 18.sp,
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph,
)

/** Lead of an insight screen: kicker, one big serif statement, one supporting line. */
@Composable
internal fun InsightLead(
    kicker: String,
    headline: String,
    modifier: Modifier = Modifier,
    support: String? = null,
    headlineTag: String? = null,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SonareSpace.sm)) {
        Text(kicker.uppercase(), style = SonareType.kicker, color = SonareColor.AccentText, maxLines = 1)
        Text(
            headline,
            // Long headlines (e.g. a unit title) drop to title size so no German compound is cut mid-word.
            style = if (headline.length > 16) daylightSerif(34.sp, lineHeightEm = 1.1f) else daylightSerif(52.sp, lineHeightEm = 1.02f),
            color = SonareColor.TextPrimary,
            modifier = Modifier.screenHeading().then(if (headlineTag != null) Modifier.testTag(headlineTag) else Modifier),
        )
        if (support != null) Text(support, style = InsightBodyStyle, color = SonareColor.TextSecondary)
    }
}

/** Section title over a hairline: small violet kicker, then the content ([content] is a flat column). */
@Composable
internal fun InsightSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        SonareHairlineRule()
        Text(
            title.uppercase(),
            style = SonareType.kicker,
            color = SonareColor.AccentText,
            maxLines = 1,
            modifier = Modifier.padding(top = SonareSpace.md, bottom = SonareSpace.xs).screenHeading(),
        )
        content()
    }
}

/** A flat row: padded content with a hairline underneath. No surface of its own. */
@Composable
internal fun InsightRow(
    modifier: Modifier = Modifier,
    divider: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = SonareSpace.md),
            verticalArrangement = Arrangement.spacedBy(SonareSpace.xs),
            content = content,
        )
        if (divider) SonareHairlineRule()
    }
}

/** Track plus fill, 6 dp high; [fraction] 0..1. A decorative element: the number next to it carries the meaning. */
@Composable
internal fun InsightBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    fill: Color = SonareColor.Accent,
) {
    val f = fraction.coerceIn(0f, 1f)
    Box(modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(SonareColor.Surface2)) {
        if (f > 0f) Box(Modifier.fillMaxWidth(f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(fill))
    }
}

/** Horizontal bar with its label on the left and its value on the right: the chart needs no legend. */
@Composable
internal fun InsightBarRow(
    label: String,
    value: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    emphasised: Boolean = false,
    labelWidth: androidx.compose.ui.unit.Dp = 76.dp,
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = SonareSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SonareSpace.md),
    ) {
        Text(
            label,
            style = InsightCaptionStyle.copy(fontWeight = if (emphasised) FontWeight.SemiBold else FontWeight.Normal),
            color = if (emphasised) SonareColor.TextPrimary else SonareColor.TextSecondary,
            maxLines = 1,
            modifier = Modifier.width(labelWidth),
        )
        InsightBar(
            fraction,
            Modifier.weight(1f),
            fill = if (emphasised) SonareColor.AccentText else SonareColor.Accent.copy(alpha = 0.55f),
        )
        Text(
            value,
            style = SonareType.uiLabel.copy(fontFeatureSettings = "tnum"),
            color = SonareColor.TextPrimary,
            maxLines = 1,
            modifier = Modifier.width(32.dp),
        )
    }
}


/** Quiet explanatory line under data. */
@Composable
internal fun InsightNote(text: String, modifier: Modifier = Modifier) {
    Text(text, style = InsightCaptionStyle, color = SonareColor.TextTertiary, modifier = modifier)
}

/** Segmented step progress, e.g. "Schritt 2 von 5": filled segments are the steps already reached. */
@Composable
internal fun InsightSteps(total: Int, reached: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().semantics { contentDescription = "Schritt $reached von $total" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(total.coerceAtLeast(1)) { i ->
            Box(
                Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                    .background(if (i < reached) SonareColor.Accent else SonareColor.Surface2)
            )
        }
    }
}

/** Loading: three quiet skeleton lines under a short label. Static (no shimmer), so renders stay deterministic. */
@Composable
internal fun InsightLoading(label: String, tag: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().testTag(tag), verticalArrangement = Arrangement.spacedBy(SonareSpace.md)) {
        Text(label, style = InsightBodyStyle, color = SonareColor.TextSecondary)
        listOf(0.9f, 0.7f, 0.8f).forEach {
            Box(Modifier.fillMaxWidth(it).height(14.dp).clip(RoundedCornerShape(7.dp)).background(SonareColor.Surface2))
        }
    }
}

/** Empty state: a violet rule on the left, a serif statement, one honest sentence, an optional action. */
@Composable
internal fun InsightEmpty(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    tag: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().then(if (tag != null) Modifier.testTag(tag) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(SonareSpace.lg),
    ) {
        Box(Modifier.width(2.dp).height(72.dp).clip(RoundedCornerShape(1.dp)).background(SonareColor.Accent.copy(alpha = 0.6f)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SonareSpace.sm)) {
            Text(title, style = SonareType.title3, color = SonareColor.TextPrimary)
            Text(body, style = InsightBodyStyle, color = SonareColor.TextSecondary)
            action?.invoke()
        }
    }
}

/** Error state: says what failed and offers one retry. */
@Composable
internal fun InsightError(
    title: String,
    body: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "insight_error",
) {
    InsightEmpty(
        title = title,
        body = body,
        modifier = modifier,
        tag = tag,
        action = {
            AppButton(text = "Erneut versuchen", onClick = onRetry, style = AppButtonStyle.Secondary, tag = "${tag}_retry")
        },
    )
}
