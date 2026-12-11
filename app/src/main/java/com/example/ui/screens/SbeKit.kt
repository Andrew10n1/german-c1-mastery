package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.daylightSerif

/**
 * Private kit for the Studio / Bibliothek / Entdecken slice (7 Dec 2026, editorial pass).
 * Deliberately self-contained: the foundation tokens and primitives are being built in
 * parallel, so this slice depends only on long-standing ds symbols (DaylightLabel,
 * daylightSerif). Values follow the "Sonare tokens v1" table of the UX audit (section 4):
 * flat navy surfaces, one violet accent, text on solid colours instead of alpha.
 */
internal object SbeColors {
    val Canvas = com.example.ui.ds.SonareColor.Canvas
    val Surface1 = com.example.ui.ds.SonareColor.Surface1
    val Surface2 = com.example.ui.ds.SonareColor.Surface2
    val Surface3 = com.example.ui.ds.SonareColor.Surface3
    val Hairline = com.example.ui.ds.SonareColor.Hairline
    val HairlineStrong = com.example.ui.ds.SonareColor.HairlineStrong
    val TextPrimary = com.example.ui.ds.SonareColor.TextPrimary
    val TextSecondary = com.example.ui.ds.SonareColor.TextSecondary
    val TextTertiary = com.example.ui.ds.SonareColor.TextTertiary
    val Accent = com.example.ui.ds.SonareColor.Accent
    val AccentText = com.example.ui.ds.SonareColor.AccentText
    val OnAccent = com.example.ui.ds.SonareColor.OnAccent
    val AccentWash = com.example.ui.ds.SonareColor.AccentWash
}

/**
 * Skill identity dots (owner decision 7 Dec 2026: ONE accent app-wide; skills differ by icon,
 * label and this 8dp dot only). Muted violet-family shades, never teal/green/rose. Private until
 * the foundation SkillDot lands.
 */
internal enum class SbeSkill(val dot: Color) {
    HOEREN(Color(0xFF7F8CF2)),
    SPRECHEN(Color(0xFFA48BF0)),
    LESEN(Color(0xFF7C74E0)),
    SCHREIBEN(Color(0xFFB59DF4)),
}

@Composable
internal fun SbeDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).clip(CircleShape).background(color))
}

/** 12sp caps kicker (Inter SemiBold, 0.8sp tracking) in the accent text colour. */
@Composable
internal fun SbeKicker(text: String, modifier: Modifier = Modifier, color: Color = SbeColors.AccentText) {
    Text(
        text = text.uppercase(),
        style = DaylightLabel,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** Serif headline (Instrument Serif, regular cut) with heading semantics for TalkBack navigation. */
@Composable
internal fun SbeTitle(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 34.sp,
    color: Color = SbeColors.TextPrimary,
    maxLines: Int = 3
) {
    Text(
        text = text,
        style = daylightSerif(size).copy(hyphens = Hyphens.Auto),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { heading() }
    )
}

private val SbeEnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * Entrance: fade plus 12dp rise, 260 ms decelerate, staggered by [index] (45 ms steps, capped
 * at 8 steps). Pass enabled = false for items that should appear instantly (e.g. lazy items
 * re-entering the viewport).
 */
internal fun Modifier.sbeEnter(index: Int, enabled: Boolean = true): Modifier = composed {
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (enabled) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 260,
                    delayMillis = index.coerceIn(0, 8) * 45,
                    easing = SbeEnterEasing
                )
            )
        }
    }
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 12.dp.toPx()
    }
}

/**
 * Press feedback (0.98 scale, 100 ms) plus a click with an optional spoken [onClickLabel].
 * Place it BEFORE clip/background in the chain so the whole surface scales.
 */
internal fun Modifier.sbePress(
    onClick: () -> Unit,
    onClickLabel: String? = null,
    role: Role = Role.Button,
    enabled: Boolean = true
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "sbe_press"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick
        )
}

/** Lets a child ignore its parent's horizontal padding (full-bleed header photo). */
internal fun Modifier.sbeBleed(pad: Dp): Modifier = this.layout { measurable, constraints ->
    val extra = pad.roundToPx() * 2
    val wide = constraints.copy(
        minWidth = constraints.maxWidth + extra,
        maxWidth = constraints.maxWidth + extra
    )
    val placeable = measurable.measure(wide)
    layout(constraints.maxWidth, placeable.height) { placeable.place(-pad.roundToPx(), 0) }
}
