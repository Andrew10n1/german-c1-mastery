package com.example.ui.ds

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Primary is a violet action; secondary is outlined; tertiary is text with a press surface. */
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
        animationSpec = SonareMotion.press(),
        label = "app_button_press"
    )
    val shape = RoundedCornerShape(SonareRadius.control)
    val minHeight = when (style) { AppButtonStyle.Primary -> 52.dp; AppButtonStyle.Secondary -> 52.dp; AppButtonStyle.Tertiary -> 48.dp }
    val fill: Color = when (style) {
        AppButtonStyle.Primary -> when {
            !enabled -> if (onLight) Violet.copy(alpha = 0.08f) else SonareColor.Surface1
            pressed -> VioletPressed
            else -> Violet
        }
        AppButtonStyle.Secondary -> {
            val base = when {
                onLight -> Violet.copy(alpha = 0.12f)
                onPhoto -> Color(0xFF0B1020).copy(alpha = 0.88f)
                else -> Surface2
            }
            when {
                !enabled -> if (onLight) Violet.copy(alpha = 0.08f) else SonareColor.Surface1
                pressed && onLight -> Violet.copy(alpha = 0.20f)
                pressed -> base.compositeOverWhite(0.12f)
                else -> base
            }
        }
        AppButtonStyle.Tertiary -> if (pressed && enabled) SonareColor.AccentWash else Color.Transparent
    }
    val labelColor = when {
        !enabled -> if (onLight) InkOnLight.copy(alpha = 0.66f) else SonareColor.TextTertiary
        style == AppButtonStyle.Primary -> OnViolet
        style == AppButtonStyle.Secondary -> if (onLight) InkOnLight else TextPrimary
        else -> if (onLight) VioletOnLight else SonareColor.AccentText
    }
    val outline = when {
        style == AppButtonStyle.Tertiary -> null
        !enabled -> if (onLight) InkOnLight.copy(alpha = 0.20f) else SonareColor.Hairline
        style == AppButtonStyle.Secondary && onLight -> InkOnLight.copy(alpha = 0.35f)
        style == AppButtonStyle.Secondary && pressed -> SonareColor.AccentText
        style == AppButtonStyle.Secondary -> SonareColor.HairlineStrong
        else -> null
    }
    val label = when (style) { AppButtonStyle.Primary -> PrimaryLabel; AppButtonStyle.Secondary -> SecondaryLabel; AppButtonStyle.Tertiary -> TertiaryLabel }
    Row(
        modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(fill)
            .then(if (outline != null) Modifier.border(1.dp, outline, shape) else Modifier)
            .semantics(mergeDescendants = true) { role = Role.Button; if (!enabled) disabled() }
            .clickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = {
                if (haptics) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            })
            .heightIn(min = minHeight)
            .padding(horizontal = if (style == AppButtonStyle.Tertiary) SonareSpace.md else SonareSpace.xl, vertical = SonareSpace.sm),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(SonareSpace.sm))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = labelColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(SonareSpace.sm))
        }
        Text(text, style = label, color = labelColor, textAlign = TextAlign.Center,
            modifier = if (fullWidth) Modifier.weight(1f, fill = false) else Modifier)
        if (trailingIcon != null) {
            Spacer(Modifier.width(SonareSpace.sm))
            Icon(trailingIcon, contentDescription = null, tint = labelColor, modifier = Modifier.size(20.dp))
        }
    }
}

/** Steps [this] toward white by [amount] (the Secondary pressed state, white 12%). */
private fun Color.compositeOverWhite(amount: Float): Color = androidx.compose.ui.graphics.lerp(this, Color.White, amount)
