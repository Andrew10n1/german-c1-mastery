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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
 * Primary: 56dp, 18dp radius, white to lavender gradient, sheen, 1dp gradient border, trailing icon.
 * Secondary: 52dp, 16dp radius, translucent fill with a hairline edge, white label.
 * Tertiary: 48dp, no fill, quiet label that gets a faint wash while pressed.
 * All: pressed state (scale 0.98 plus a tone shift), optional leading icon, disabled at 40%.
 * ImmersiveButton, BeatPrimary, BeatGhost and DsButton delegate here, so the whole app follows.
 */
enum class AppButtonStyle { Primary, Secondary, Tertiary }

private val PrimaryLabel = TextStyle(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp)
private val SecondaryLabel = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp)
private val TertiaryLabel = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp)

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
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.98f else 1f, label = "app_button_press")
    val radius = when (style) { AppButtonStyle.Primary -> 18.dp; AppButtonStyle.Secondary -> 16.dp; AppButtonStyle.Tertiary -> 14.dp }
    val shape = RoundedCornerShape(radius)
    val minHeight = when (style) { AppButtonStyle.Primary -> 56.dp; AppButtonStyle.Secondary -> 52.dp; AppButtonStyle.Tertiary -> 48.dp }
    val labelColor = when (style) { AppButtonStyle.Primary -> Color(0xFF14183A); AppButtonStyle.Secondary -> Color.White; AppButtonStyle.Tertiary -> Color.White.copy(alpha = 0.78f) }
    val fill: Brush = when (style) {
        AppButtonStyle.Primary -> if (pressed) Brush.verticalGradient(listOf(Color(0xFFDCD8F7), Color(0xFFC9C4EE)))
            else Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE2DFF8)))
        AppButtonStyle.Secondary -> Brush.verticalGradient(
            if (pressed) listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.14f))
            else listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.06f))
        )
        AppButtonStyle.Tertiary -> SolidBrushOf(if (pressed) Color.White.copy(alpha = 0.08f) else Color.Transparent)
    }
    Row(
        modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.40f }
            .clip(shape)
            .background(fill)
            .drawBehind {
                // Inner highlight: a soft sheen over the top half, so the surface reads as lit from above.
                if (style != AppButtonStyle.Tertiary) {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = if (style == AppButtonStyle.Primary) 0.55f else 0.16f), Color.Transparent),
                            endY = size.height * 0.55f
                        )
                    )
                }
            }
            .then(
                when (style) {
                    // Visible 1dp edge: light on top, a deeper tone at the bottom.
                    AppButtonStyle.Primary -> Modifier.border(1.dp, Brush.verticalGradient(listOf(Color.White, Color(0xFF9C98D6))), shape)
                    AppButtonStyle.Secondary -> Modifier.border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.14f))), shape)
                    AppButtonStyle.Tertiary -> Modifier
                }
            )
            .semantics(mergeDescendants = true) { role = Role.Button; if (!enabled) disabled() }
            .clickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = minHeight)
            .padding(horizontal = if (style == AppButtonStyle.Tertiary) 14.dp else 22.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = labelColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text,
            style = when (style) { AppButtonStyle.Primary -> PrimaryLabel; AppButtonStyle.Secondary -> SecondaryLabel; AppButtonStyle.Tertiary -> TertiaryLabel },
            color = labelColor
        )
        if (trailingIcon != null) {
            Spacer(Modifier.width(10.dp))
            Icon(trailingIcon, contentDescription = null, tint = labelColor, modifier = Modifier.size(20.dp))
        }
    }
}

private fun SolidBrushOf(c: Color): Brush = Brush.verticalGradient(listOf(c, c))
