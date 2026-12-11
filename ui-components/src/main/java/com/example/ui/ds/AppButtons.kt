package com.example.ui.ds

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The one shared button set, rebuilt to the reference spec section 4 (5 Dec 2026, redesign worker 1,
 * UNCOMPILED). Flat, 12dp radius, no gradient, glow, sheen or icon chip.
 * Primary: 52dp, flat violet #8B7CF6, dark label #0B0F1E 16sp SemiBold. Pressed: #7A6BE6, scale 0.98, 100ms.
 * Disabled: white 10% fill, white 35% label.
 * Secondary: 52dp, Surface 2 #161C33 with a strong hairline (white 14%), primary-text label. Pressed: white 12% over the fill.
 * Tertiary: no fill, violet label 15sp Medium, 48dp touch, pressed 70%.
 * Icons are 20dp with an 8dp gap. [onPhoto] gives Secondary the solid #0B1020 88% fill.
 * [onLight] is for the cool-paper reading surface (dark ink, violet tint).
 * [accent] is kept for source compatibility and ignored: the spec has one accent (violet).
 * API: text, onClick, modifier, style, icon, leading, trailingIcon, enabled, tag, fullWidth, accent, onLight, haptics, onPhoto.
 */
enum class AppButtonStyle { Primary, Secondary, Tertiary }

private val PrimaryLabel = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
private val SecondaryLabel = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
private val TertiaryLabel = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)

// Aliases of Sonare tokens v1 (7 Dec 2026): identical values, so no visual change.
private val Violet = SonareColor.Accent
private val VioletPressed = SonareColor.AccentPressed
private val OnViolet = SonareColor.OnAccent
private val Surface2 = SonareColor.Surface2
private val TextPrimary = SonareColor.TextPrimary
private val InkOnLight = Color(0xFF2A1F6B)
private val VioletOnLight = Color(0xFF4A32C8)

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppButtonStyle = AppButtonStyle.Primary,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    tag: String? = null,
    fullWidth: Boolean = true,
    accent: SkillAccent? = null,
    onLight: Boolean = false,
    haptics: Boolean = true,
    onPhoto: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) SonareMotion.PRESS_SCALE else 1f,
        animationSpec = tween(durationMillis = SonareMotion.PRESS_MS),
        label = "app_button_press"
    )
    val shape = RoundedCornerShape(12.dp)
    val minHeight = when (style) { AppButtonStyle.Primary -> 52.dp; AppButtonStyle.Secondary -> 52.dp; AppButtonStyle.Tertiary -> 48.dp }
    val fill: Color = when (style) {
        AppButtonStyle.Primary -> when {
            !enabled -> Color.White.copy(alpha = 0.10f)
            pressed -> VioletPressed
            else -> Violet
        }
        AppButtonStyle.Secondary -> {
            val base = when {
                onLight -> Violet.copy(alpha = 0.12f)
                onPhoto -> Color(0xFF0B1020).copy(alpha = 0.88f)
                else -> Surface2
            }
            if (pressed && enabled) base.compositeOverWhite(0.12f) else base
        }
        AppButtonStyle.Tertiary -> Color.Transparent
    }
    val labelColor: Color = when (style) {
        AppButtonStyle.Primary -> if (enabled) OnViolet else Color.White.copy(alpha = 0.35f)
        AppButtonStyle.Secondary -> when {
            !enabled -> Color.White.copy(alpha = 0.35f)
            onLight -> InkOnLight
            else -> TextPrimary
        }
        AppButtonStyle.Tertiary -> {
            val c = if (onLight) VioletOnLight else Violet
            when {
                !enabled -> c.copy(alpha = 0.35f)
                pressed -> c.copy(alpha = 0.7f)
                else -> c
            }
        }
    }
    val label = when (style) { AppButtonStyle.Primary -> PrimaryLabel; AppButtonStyle.Secondary -> SecondaryLabel; AppButtonStyle.Tertiary -> TertiaryLabel }
    Row(
        modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(fill)
            .then(
                // Premium redesign (11 Dec 2026): the enabled Primary gets a lit-from-above sheen and a
                // top-lit rim, so it reads as a glassy, tactile surface instead of a flat slab.
                if (style == AppButtonStyle.Primary && enabled && !onLight) {
                    Modifier
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.26f), Color.Transparent, Color.Black.copy(alpha = 0.10f))
                            )
                        )
                        .border(1.dp, SonareCinema.rimBrush(), shape)
                } else {
                    Modifier
                }
            )
            .then(
                if (style == AppButtonStyle.Secondary && !onLight) {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = true) { role = Role.Button; if (!enabled) disabled() }
            .clickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = {
                if (haptics) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            })
            .heightIn(min = minHeight)
            .padding(horizontal = if (style == AppButtonStyle.Tertiary) 12.dp else 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = labelColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = label, color = labelColor)
        if (trailingIcon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(trailingIcon, contentDescription = null, tint = labelColor, modifier = Modifier.size(20.dp))
        }
    }
}

/** Steps [this] toward white by [amount] (the Secondary pressed state, white 12%). */
private fun Color.compositeOverWhite(amount: Float): Color = androidx.compose.ui.graphics.lerp(this, Color.White, amount)
