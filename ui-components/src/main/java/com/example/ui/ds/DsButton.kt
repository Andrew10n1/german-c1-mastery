package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared Sonare button (3 Dec 2026, Instinct). Lane M owns this component; other lanes
 * (e.g. Lane J session steps) consume it at call sites only.
 *
 * Primary: a compact ember pill with a subtle vertical gradient, dark label in normal
 * weight, optional small leading icon. Secondary: a filled elevated-charcoal pill with
 * an ivory label (kills outline/ghost buttons app-wide). Chip: a soft translucent
 * charcoal pill for quiet secondary actions. Text: a quiet label action. Every tone
 * keeps a >=46dp touch target without rendering as a full-width slab: width wraps its
 * content.
 */
enum class DsButtonTone { Primary, Secondary, Chip, Text }

private val DsButtonLabel = TextStyle(
    fontFamily = InterDaylightFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 18.sp
)

/** Subtle primary (PaletteB.PrimaryFill) gradient: lighter at the top, deeper at the bottom - not a flat fill. */
private val DsPrimaryGradient = Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(PaletteB.PrimaryFill, PaletteB.GlowLavender, 0.18f), PaletteB.PrimaryFill))

@Composable
fun DsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: DsButtonTone = DsButtonTone.Primary,
    tag: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val style = when (tone) {
        DsButtonTone.Primary -> AppButtonStyle.Primary
        DsButtonTone.Secondary, DsButtonTone.Chip -> AppButtonStyle.Secondary
        DsButtonTone.Text -> AppButtonStyle.Tertiary
    }
    AppButton(text, onClick, modifier, style, leading = leadingIcon, tag = tag, fullWidth = false)
}
