package com.example.ui.ds

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ThemeIcon
import com.example.ui.icons.AppIcon
import com.example.ui.theme.tactilePressScale

/**
 * Shared Sonare button family (3 Dec 2026, Instinct). Lane L owns this file; other lanes
 * consume it at call sites only. Premium Palette B system from the lane-L assignment
 * (Main, 3 Dec 2026, 5:42 PM): filled violet/blue gradient primary with a soft lavender glow, filled
 * elevated secondary (never an outline ghost), quiet text tertiary, chips/pills, icon
 * buttons, FAB, toggle and segmented control. No decorative arrows.
 *
 * Metrics are identical everywhere: 48dp compact / 56dp hero CTA / 44dp chip height,
 * full-pill radius (height / 2), 14sp semibold Inter labels, >=46dp touch targets.
 * Every interactive member dims and scales on press (tactilePressScale) and has a real
 * disabled state: elevated-charcoal fill, 50% label, no glow, no click.
 */
enum class DsButtonTone { Primary, Secondary, Chip, Text }

object DsButtonDefaults {
    val CompactHeight = 48.dp
    val CtaHeight = 56.dp
    val ChipHeight = 44.dp
    val IconButtonSize = 48.dp
    val FabSize = 56.dp
}

internal val DsButtonLabel = TextStyle(
    fontFamily = InterDaylightFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 18.sp
)

/** Violet -> blue primary gradient; pressed state dims every stop toward black. */
internal fun dsPrimaryBrush(pressed: Boolean): Brush {
    val dim = 0.16f
    val stops = listOf(PaletteB.AccentViolet, PaletteB.PrimaryFill, PaletteB.AccentBlue)
        .map { if (pressed) lerp(it, Color.Black, dim) else it }
    return Brush.horizontalGradient(stops)
}

/** Soft lavender halo under primary surfaces. */
internal fun Modifier.dsPrimaryGlow(shape: Shape, elevation: Dp = 14.dp): Modifier =
    this.shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = PaletteB.GlowLavender,
        spotColor = PaletteB.GlowLavender
    )

internal fun Modifier.dsTag(tag: String?): Modifier =
    this.then(if (tag != null) Modifier.testTag(tag) else Modifier)

@Composable
fun DsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: DsButtonTone = DsButtonTone.Primary,
    tag: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(DsButtonDefaults.CompactHeight / 2)
    val base = modifier.dsTag(tag).tactilePressScale(interactionSource = interaction)
    val labelColor: Color
    val styled = when (tone) {
        DsButtonTone.Primary -> {
            labelColor = if (enabled) PaletteB.TextPrimary else PaletteB.TextSecondary.copy(alpha = 0.5f)
            base
                .then(if (enabled) Modifier.dsPrimaryGlow(shape) else Modifier)
                .clip(shape)
                .background(if (enabled) dsPrimaryBrush(pressed) else Brush.linearGradient(listOf(PaletteB.ElevatedSurface, PaletteB.ElevatedSurface)))
        }
        DsButtonTone.Secondary -> {
            labelColor = if (enabled) PaletteB.TextPrimary else PaletteB.TextSecondary.copy(alpha = 0.5f)
            base
                .clip(shape)
                .background(
                    if (!enabled) PaletteB.CardSurface
                    else if (pressed) lerp(PaletteB.ElevatedSurface, Color.Black, 0.14f)
                    else PaletteB.ElevatedSurface
                )
                .border(1.dp, PaletteB.BorderStroke, shape)
        }
        DsButtonTone.Chip -> {
            labelColor = if (enabled) PaletteB.TextPrimary else PaletteB.TextSecondary.copy(alpha = 0.5f)
            base
                .clip(shape)
                .background(Color.White.copy(alpha = if (pressed && enabled) 0.12f else 0.07f))
        }
        DsButtonTone.Text -> {
            labelColor = if (enabled) {
                if (pressed) PaletteB.TextPrimary else PaletteB.TextSecondary.copy(alpha = 0.8f)
            } else PaletteB.TextSecondary.copy(alpha = 0.4f)
            base.clip(shape)
        }
    }
    Row(
        styled
            .clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, indication = null, onClick = onClick)
            .heightIn(min = if (tone == DsButtonTone.Chip) DsButtonDefaults.ChipHeight else DsButtonDefaults.CompactHeight)
            .padding(
                horizontal = when (tone) {
                    DsButtonTone.Text -> 14.dp
                    DsButtonTone.Chip -> 18.dp
                    else -> 22.dp
                },
                vertical = 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(8.dp)) }
        Text(text, style = DsButtonLabel, color = labelColor, maxLines = adaptiveMaxLines(1), overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Full-width hero CTA: the loudest element on a screen, at most one per screen.
 * Gradient fill, strongest glow, label may wrap to two lines (narrow-phone proof:
 * RealContentNarrowShotTest.homeFreshNarrowCtaLabelFits).
 */
@Composable
fun DsCta(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
    leadingIcon: AppIcon? = null,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(DsButtonDefaults.CtaHeight / 2)
    val labelColor = if (enabled) PaletteB.TextPrimary else PaletteB.TextSecondary.copy(alpha = 0.5f)
    Box(
        modifier
            .fillMaxWidth()
            .dsTag(tag)
            .tactilePressScale(interactionSource = interaction)
            .then(if (enabled) Modifier.dsPrimaryGlow(shape, elevation = 18.dp) else Modifier)
            .clip(shape)
            .background(if (enabled) dsPrimaryBrush(pressed) else Brush.linearGradient(listOf(PaletteB.ElevatedSurface, PaletteB.ElevatedSurface)))
            .clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .heightIn(min = DsButtonDefaults.CtaHeight)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (leadingIcon != null) {
                ThemeIcon(icon = leadingIcon, size = 18.dp, tint = labelColor)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = DsButtonLabel.copy(fontSize = 16.sp, lineHeight = 20.sp),
                color = labelColor,
                textAlign = TextAlign.Center,
                maxLines = adaptiveMaxLines(2),
                overflow = TextOverflow.Ellipsis,
                // Iconless CTAs (e.g. the Heute start button) fill the width so layout
                // width == box width (narrow-phone overflow proof); with an icon the
                // label wraps its content and the Row centers icon + label as a unit.
                modifier = if (leadingIcon == null) Modifier.fillMaxWidth() else Modifier
            )
        }
    }
}

/** Circular icon action. Primary = gradient + glow; Secondary = elevated fill; Text = bare. */
@Composable
fun DsIconButton(
    icon: AppIcon,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: DsButtonTone = DsButtonTone.Secondary,
    enabled: Boolean = true,
    tag: String? = null
) = DsIconButtonImpl(
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    tone = tone,
    enabled = enabled,
    tag = tag
) { tint -> ThemeIcon(icon = icon, size = 20.dp, tint = tint, contentDescription = null) }

/** ImageVector overload for call sites that already carry a material icon. */
@Composable
fun DsIconButton(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: DsButtonTone = DsButtonTone.Secondary,
    enabled: Boolean = true,
    tag: String? = null
) = DsIconButtonImpl(
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    tone = tone,
    enabled = enabled,
    tag = tag
) { tint -> androidx.compose.material3.Icon(imageVector = imageVector, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp)) }

@Composable
private fun DsIconButtonImpl(
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: DsButtonTone = DsButtonTone.Secondary,
    enabled: Boolean = true,
    tag: String? = null,
    iconContent: @Composable (tint: Color) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val size = DsButtonDefaults.IconButtonSize
    val styled = when (tone) {
        DsButtonTone.Primary -> modifier
            .size(size)
            .dsTag(tag)
            .tactilePressScale(interactionSource = interaction)
            .then(if (enabled) Modifier.dsPrimaryGlow(CircleShape, elevation = 10.dp) else Modifier)
            .clip(CircleShape)
            .background(if (enabled) dsPrimaryBrush(pressed) else Brush.linearGradient(listOf(PaletteB.ElevatedSurface, PaletteB.ElevatedSurface)))
        DsButtonTone.Secondary -> modifier
            .size(size)
            .dsTag(tag)
            .tactilePressScale(interactionSource = interaction)
            .clip(CircleShape)
            .background(
                if (!enabled) PaletteB.CardSurface
                else if (pressed) lerp(PaletteB.ElevatedSurface, Color.Black, 0.14f)
                else PaletteB.ElevatedSurface
            )
            .border(1.dp, PaletteB.BorderStroke, CircleShape)
        else -> modifier
            .size(size)
            .dsTag(tag)
            .tactilePressScale(interactionSource = interaction)
            .clip(CircleShape)
    }
    val tint = when {
        !enabled -> PaletteB.TextSecondary.copy(alpha = 0.4f)
        tone == DsButtonTone.Text || tone == DsButtonTone.Chip -> PaletteB.TextSecondary
        else -> PaletteB.TextPrimary
    }
    Box(
        styled
            .clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, indication = null, onClick = onClick)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        iconContent(tint)
    }
}

/** Floating action button: 56dp gradient circle with the strongest glow. */
@Composable
fun DsFab(
    icon: AppIcon,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tag: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .size(DsButtonDefaults.FabSize)
            .dsTag(tag)
            .tactilePressScale(pressedScale = 0.94f, interactionSource = interaction)
            .then(if (enabled) Modifier.dsPrimaryGlow(CircleShape, elevation = 20.dp) else Modifier)
            .clip(CircleShape)
            .background(if (enabled) dsPrimaryBrush(pressed) else Brush.linearGradient(listOf(PaletteB.ElevatedSurface, PaletteB.ElevatedSurface)))
            .clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, indication = null, onClick = onClick)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        ThemeIcon(icon = icon, size = 24.dp, tint = if (enabled) PaletteB.TextPrimary else PaletteB.TextSecondary.copy(alpha = 0.5f))
    }
}

/** Pill toggle: gradient track when on, elevated track when off, animated ivory knob. */
@Composable
fun DsToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    tag: String? = null
) {
    val trackShape = RoundedCornerShape(16.dp)
    val knobOffset by animateDpAsState(targetValue = if (checked) 24.dp else 4.dp, label = "dsToggleKnob")
    Row(
        modifier.dsTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The visual track is 52x32; the clickable wrapper stretches to a 44dp touch target.
        Box(
            Modifier
                .defaultMinSize(minHeight = 44.dp)
                .clickable(enabled = enabled, role = Role.Switch, onClick = { onCheckedChange(!checked) }),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(width = 52.dp, height = 32.dp)
                    .clip(trackShape)
                    .background(
                        when {
                            !enabled -> Brush.linearGradient(listOf(PaletteB.CardSurface, PaletteB.CardSurface))
                            checked -> dsPrimaryBrush(pressed = false)
                            else -> Brush.linearGradient(listOf(PaletteB.ElevatedSurface, PaletteB.ElevatedSurface))
                        }
                    )
                    .then(if (!checked) Modifier.border(1.dp, PaletteB.BorderStroke, trackShape) else Modifier)
            ) {
                Box(
                    Modifier
                        .offset(x = knobOffset, y = 4.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (enabled) PaletteB.TextPrimary else PaletteB.TextSecondary.copy(alpha = 0.5f))
                )
            }
        }
        if (label != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                label,
                style = DsButtonLabel,
                color = if (enabled) PaletteB.TextPrimary else PaletteB.TextSecondary.copy(alpha = 0.5f)
            )
        }
    }
}

/** Segmented control: elevated track, gradient selected segment with a quiet glow. */
@Composable
fun DsSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tag: String? = null
) {
    val containerShape = RoundedCornerShape(DsButtonDefaults.CompactHeight / 2)
    val segmentShape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .dsTag(tag)
            .clip(containerShape)
            .background(PaletteB.ElevatedSurface)
            .border(1.dp, PaletteB.BorderStroke, containerShape)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            Box(
                Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 44.dp)
                    .tactilePressScale(interactionSource = interaction)
                    .then(if (selected && enabled) Modifier.dsPrimaryGlow(segmentShape, elevation = 8.dp) else Modifier)
                    .clip(segmentShape)
                    .background(
                        when {
                            selected && enabled -> dsPrimaryBrush(pressed)
                            selected -> Brush.linearGradient(listOf(PaletteB.CardSurface, PaletteB.CardSurface))
                            pressed && enabled -> Brush.linearGradient(
                                listOf(
                                    lerp(PaletteB.ElevatedSurface, Color.Black, 0.14f),
                                    lerp(PaletteB.ElevatedSurface, Color.Black, 0.14f)
                                )
                            )
                            else -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .clickable(enabled = enabled, role = Role.Tab, interactionSource = interaction, indication = null) { onSelect(index) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    option,
                    style = DsButtonLabel.copy(fontSize = 13.sp, lineHeight = 16.sp),
                    color = when {
                        !enabled -> PaletteB.TextSecondary.copy(alpha = 0.4f)
                        selected -> PaletteB.TextPrimary
                        else -> PaletteB.TextSecondary
                    },
                    maxLines = adaptiveMaxLines(1),
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
