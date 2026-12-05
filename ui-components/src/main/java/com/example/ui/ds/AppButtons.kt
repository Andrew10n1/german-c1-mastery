package com.example.ui.ds

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
 * The one shared button set (5 Dec 2026, redesign worker 1, UNCOMPILED).
 *
 * Primary: 56dp pill, filled vertical gradient (violet to deeper violet, or the given [accent]),
 * bright inner top highlight, soft coloured glow shadow, white label, icon in a small glass chip.
 * Secondary: 52dp pill, frosted glass fill (no outline), top sheen, white label, optional icon chip.
 * Tertiary: 48dp pill, quiet violet-tinted fill, light label.
 * All: springy press (scale 0.96 with a darkening veil), disabled = desaturated, no glow, not clickable.
<<<<<<< ours
 * Final API: text, onClick, modifier, style, icon, leading, trailingIcon, enabled, tag, fullWidth, accent.
=======
 * Final API: text, onClick, modifier, style, icon, leading, trailingIcon, enabled, tag, fullWidth, accent, onLight (dark ink and violet tints for the cool-paper surface), haptics (default on).
>>>>>>> theirs
 */
enum class AppButtonStyle { Primary, Secondary, Tertiary }

private val PrimaryLabel = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp)
private val SecondaryLabel = TextStyle(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp)
private val TertiaryLabel = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp)

private val ViolTop = Color(0xFF9B87FF)
private val ViolBottom = Color(0xFF5A3FE0)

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
<<<<<<< ours
=======
    onLight: Boolean = false,
    haptics: Boolean = true,
>>>>>>> theirs
) {
    val haptic = LocalHapticFeedback.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "app_button_press"
    )
    val shape = CircleShape
    val minHeight = when (style) { AppButtonStyle.Primary -> 56.dp; AppButtonStyle.Secondary -> 52.dp; AppButtonStyle.Tertiary -> 48.dp }
    val top = accent?.bright ?: ViolTop
    val bottom = accent?.deep ?: ViolBottom
    val glow = accent?.glow ?: Color(0xFF7C5CFF)
    val fill: Brush = when {
        style == AppButtonStyle.Primary && enabled -> Brush.verticalGradient(listOf(top, bottom))
        style == AppButtonStyle.Primary -> Brush.verticalGradient(listOf(Color(0xFF4A4670), Color(0xFF383559)))
<<<<<<< ours
        style == AppButtonStyle.Secondary -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.08f)))
=======
        style == AppButtonStyle.Secondary && onLight -> Brush.verticalGradient(listOf(Color(0xFF5A3FE0).copy(alpha = 0.14f), Color(0xFF5A3FE0).copy(alpha = 0.08f)))
        style == AppButtonStyle.Secondary -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.08f)))
        onLight -> Brush.verticalGradient(listOf(Color(0xFF5A3FE0).copy(alpha = 0.10f), Color(0xFF5A3FE0).copy(alpha = 0.06f)))
>>>>>>> theirs
        else -> Brush.verticalGradient(listOf(top.copy(alpha = 0.20f), bottom.copy(alpha = 0.16f)))
    }
    val labelColor = when (style) {
        AppButtonStyle.Primary -> if (enabled) Color.White else Color.White.copy(alpha = 0.55f)
<<<<<<< ours
        AppButtonStyle.Secondary -> Color.White
        AppButtonStyle.Tertiary -> Color.White.copy(alpha = 0.9f)
=======
        AppButtonStyle.Secondary -> if (onLight) Color(0xFF2A1F6B) else Color.White
        AppButtonStyle.Tertiary -> if (onLight) Color(0xFF4A32C8) else Color.White.copy(alpha = 0.9f)
>>>>>>> theirs
    }
    val label = when (style) { AppButtonStyle.Primary -> PrimaryLabel; AppButtonStyle.Secondary -> SecondaryLabel; AppButtonStyle.Tertiary -> TertiaryLabel }
    Row(
        modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled || style == AppButtonStyle.Primary) 1f else 0.45f }
            .then(
                if (style == AppButtonStyle.Primary && enabled) {
                    Modifier.shadow(if (pressed) 4.dp else 14.dp, shape, clip = false, ambientColor = glow, spotColor = glow)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(fill)
            .drawBehind {
                // Bright inner highlight over the top half, then a darkening veil while pressed.
<<<<<<< ours
                if (style != AppButtonStyle.Tertiary) {
=======
                if (style != AppButtonStyle.Tertiary && !onLight || style == AppButtonStyle.Primary) {
>>>>>>> theirs
                    drawRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = if (style == AppButtonStyle.Primary && enabled) 0.38f else 0.14f), Color.Transparent),
                            endY = size.height * 0.5f
                        )
                    )
                }
                if (pressed && enabled) drawRect(Color.Black.copy(alpha = 0.16f))
            }
            .semantics(mergeDescendants = true) { role = Role.Button; if (!enabled) disabled() }
            .clickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = {
                if (haptics) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            })
            .heightIn(min = minHeight)
            .padding(start = if (icon != null || leading != null) 10.dp else 24.dp, end = if (trailingIcon != null) 10.dp else 24.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            IconChip(icon, labelColor)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = label, color = labelColor)
        if (trailingIcon != null) {
            Spacer(Modifier.width(12.dp))
            IconChip(trailingIcon, labelColor)
        }
    }
}

@Composable
private fun IconChip(icon: ImageVector, tint: Color) {
<<<<<<< ours
    Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
=======
    Box(Modifier.size(32.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f).takeIf { tint != Color.White } ?: Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
>>>>>>> theirs
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}
