package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.tactilePressScale

/**
 * Shared selectable chip (3 Dec 2026, Instinct). Lane L owns this component as part of the
 * DsButton family; other lanes consume it at call sites only. Never an outline ghost:
 * unselected = elevated fill with a quiet border, selected = the violet/blue primary
 * gradient with a soft glow. Same press dim + scale as the buttons, >=44dp touch target.
 */
private val DsChipLabel = TextStyle(
    fontFamily = InterDaylightFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 16.sp
)

@Composable
fun DsChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(DsButtonDefaults.ChipHeight / 2)
    val label = when {
        !enabled -> PaletteB.TextSecondary.copy(alpha = 0.5f)
        else -> PaletteB.TextPrimary
    }
    Row(
        modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .tactilePressScale(interactionSource = interaction)
                        .clip(shape)
            .background(
                when {
                    selected && enabled -> androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(
                            lerp(PaletteB.ElevatedSurface, PaletteB.AccentViolet, if (pressed) 0.38f else 0.30f),
                            lerp(PaletteB.ElevatedSurface, PaletteB.AccentBlue, if (pressed) 0.38f else 0.30f)
                        )
                    )
                    !enabled -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(PaletteB.CardSurface, PaletteB.CardSurface))
                    pressed -> androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(
                            lerp(PaletteB.ElevatedSurface, Color.Black, 0.14f),
                            lerp(PaletteB.ElevatedSurface, Color.Black, 0.14f)
                        )
                    )
                    else -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(PaletteB.ElevatedSurface, PaletteB.ElevatedSurface))
                }
            )
            .border(1.dp, if (selected && enabled) PaletteB.AccentVioletLight else PaletteB.BorderStroke, shape)
            .clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, indication = null, onClick = onClick)
            .heightIn(min = DsButtonDefaults.ChipHeight)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(6.dp)) }
        Text(text, style = DsChipLabel, color = label)
    }
}
