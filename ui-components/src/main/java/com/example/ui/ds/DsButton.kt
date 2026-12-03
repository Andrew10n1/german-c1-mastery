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

/** Subtle ember gradient: lighter at the top, deeper at the bottom - not a flat fill. */
private val DsEmberGradient = Brush.verticalGradient(listOf(Color(0xFF8A6CFF), Color(0xFF7A5CFF)))

@Composable
fun DsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: DsButtonTone = DsButtonTone.Primary,
    tag: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val base = modifier.then(if (tag != null) Modifier.testTag(tag) else Modifier)
    val shape = RoundedCornerShape(24.dp)
    when (tone) {
        DsButtonTone.Primary -> Row(
            base.clip(shape).background(DsEmberGradient)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 46.dp).padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(8.dp)) }
            Text(text, style = DsButtonLabel, color = Color(0xFFF2F3FF))
        }
        DsButtonTone.Secondary -> Row(
            base.clip(shape).background(Color(0xFF1B1E47))
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 46.dp).padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(8.dp)) }
            Text(text, style = DsButtonLabel, color = Color(0xFFF2F3FF))
        }
        DsButtonTone.Secondary -> Row(
            base.clip(shape).background(Color(0xFF26272C))
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 46.dp).padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(8.dp)) }
            Text(text, style = DsButtonLabel, color = DaylightColors.Ivory)
        }
        DsButtonTone.Secondary -> Row(
            base.clip(shape).background(Color(0xFF26272C))
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 46.dp).padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(8.dp)) }
            Text(text, style = DsButtonLabel, color = DaylightColors.Ivory)
        }
        DsButtonTone.Chip -> Row(
            base.clip(shape).background(Color.White.copy(alpha = 0.07f))
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 46.dp).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(8.dp)) }
            Text(text, style = DsButtonLabel, color = Color(0xFFF2F3FF))
        }
        DsButtonTone.Text -> Row(
            base.clip(shape)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 46.dp).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(6.dp)) }
            Text(text, style = DsButtonLabel, color = Color(0xFFE9EAFF).copy(alpha = 0.7f))
        }
    }
}
