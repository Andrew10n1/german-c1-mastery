package com.example.ui.ds

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Editorial primitives of Sonare tokens v1 (7 Dec 2026, foundation slice). Additive building blocks the
 * screens adopt one by one: a section header with a rule, a hero cover, a hairline card, a hairline rule.
 * All colours, radii and type come from SonareTokens.kt. Spec: docs/design/sonare-tokens.md.
 */

/** 1 dp hairline rule in [SonareColor.Hairline] (or [SonareColor.HairlineStrong] when [strong]). */
@Composable
fun SonareHairlineRule(modifier: Modifier = Modifier, strong: Boolean = false) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(if (strong) SonareColor.HairlineStrong else SonareColor.Hairline)
    )
}

/**
 * Section header in the editorial voice: a small violet kicker over a serif title, an optional action on
 * the right (see [EditorialHeaderAction]) and a hairline rule underneath. The title is a heading for
 * TalkBack. A blank [kicker] is simply left out.
 */
@Composable
fun EditorialSectionHeader(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    showRule: Boolean = true
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SonareSpace.xs)) {
                if (kicker.isNotBlank()) {
                    Text(
                        text = kicker.uppercase(),
                        style = SonareType.kicker,
                        color = SonareColor.AccentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = title,
                    style = SonareType.title2,
                    color = SonareColor.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.screenHeading()
                )
            }
            if (action != null) {
                Spacer(Modifier.width(SonareSpace.md))
                action()
            }
        }
        if (showRule) {
            Spacer(Modifier.height(SonareSpace.md))
            SonareHairlineRule()
        }
    }
}

/** Text action for [EditorialSectionHeader] ("Alle ansehen"): accent text, 48 dp target, unified press scale. */
@Composable
fun EditorialHeaderAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, onClickLabel: String? = null) {
    Box(
        modifier
            .sonarePressable(onClick = onClick, onClickLabel = onClickLabel)
            .heightIn(min = SonareSize.minTarget)
            .padding(horizontal = SonareSpace.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = SonareType.uiLabel, color = SonareColor.AccentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Scrim that keeps text legible over a photo: clear at the top, canvas at 35 % by 45 % of the height,
 * canvas at 94 % at the bottom. Text sits in the lower part of the hero.
 */
fun sonareHeroScrim(): Brush = Brush.verticalGradient(
    0f to Color.Transparent,
    0.45f to SonareColor.Canvas.copy(alpha = 0.35f),
    1f to SonareColor.Canvas.copy(alpha = 0.94f)
)

/** Violet wash used when a hero has no photo: the top colour fading into the canvas. */
fun sonareHeroWash(): Brush = Brush.verticalGradient(0f to SonareColor.Top, 1f to SonareColor.Canvas)

/**
 * Hero cover: a photo ([imageRes]) under [sonareHeroScrim], or the violet wash when there is none; a kicker,
 * a big serif title and a meta line sit at the bottom, then an optional [content] slot for a button row.
 * Pass [onClick] to make the whole cover one pressable target (the title is then announced with
 * [onClickLabel]). The photo is decorative (the title names it). Pass `shape = RectangleShape` for a
 * full-bleed cover. Text colours are fixed tokens, so legibility depends only on the scrim; check photos on
 * a device.
 */
@Composable
fun EditorialHeroCover(
    title: String,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    meta: String? = null,
    @DrawableRes imageRes: Int? = null,
    minHeight: Dp = 320.dp,
    shape: Shape = SonareRadius.HeroShape,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    Box(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.sonarePressable(onClick = onClick, onClickLabel = onClickLabel) else Modifier)
            .heightIn(min = minHeight)
            .clip(shape)
            .background(SonareColor.Canvas)
    ) {
        if (imageRes != null) {
            Image(
                painter = painterResource(imageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(Modifier.matchParentSize().background(sonareHeroScrim()))
        } else {
            Box(Modifier.matchParentSize().background(sonareHeroWash()))
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = SonareSpace.screenMargin, vertical = SonareSpace.xl),
            verticalArrangement = Arrangement.spacedBy(SonareSpace.sm)
        ) {
            if (!kicker.isNullOrBlank()) {
                Text(
                    text = kicker.uppercase(),
                    style = SonareType.kicker,
                    color = SonareColor.AccentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = title,
                style = SonareType.title1,
                color = SonareColor.TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.screenHeading()
            )
            if (!meta.isNullOrBlank()) {
                Text(
                    text = meta,
                    style = SonareType.uiLabel.copy(fontWeight = FontWeight.Normal),
                    color = SonareColor.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (content != null) content()
        }
    }
}

/**
 * Hairline surface card: tonal elevation ([level], default Surface 1), a 1 dp hairline, 16 dp radius, no
 * shadow. With [onClick] it is one pressable target (unified press scale, [onClickLabel] spoken as the
 * action, at least 48 dp tall). [isSelected] swaps in the accent wash and an accent border and sets
 * `selected` semantics.
 */
@Composable
fun SonareCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    level: SonareElevationLevel = SonareElevationLevel.Raised,
    contentPadding: Dp = SonareSpace.cardInner,
    isSelected: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = SonareRadius.CardShape
    val fill = if (isSelected) SonareColor.AccentWash.compositeOver(level.color) else level.color
    val rule = if (isSelected) SonareColor.Accent.copy(alpha = 0.6f) else SonareColor.Hairline
    Column(
        modifier
            .then(if (onClick != null) Modifier.sonarePressable(onClick = onClick, onClickLabel = onClickLabel) else Modifier)
            .then(if (isSelected) Modifier.semantics { this.selected = true } else Modifier)
            .then(if (onClick != null) Modifier.heightIn(min = SonareSize.minTarget) else Modifier)
            .clip(shape)
            // Premium redesign (11 Dec 2026): a faint light falls from the top edge (gradient fill) and the
            // rim is lit from above, so every card reads as a raised glass slab. Selected keeps its accent.
            .background(
                if (isSelected) androidx.compose.ui.graphics.Brush.verticalGradient(listOf(fill, fill))
                else androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(androidx.compose.ui.graphics.lerp(fill, Color.White, 0.045f), fill)
                )
            )
            .then(
                if (isSelected) Modifier.border(1.dp, rule, shape)
                else Modifier.border(1.dp, SonareCinema.rimBrush(), shape)
            )
            .padding(contentPadding),
        content = content
    )
}
