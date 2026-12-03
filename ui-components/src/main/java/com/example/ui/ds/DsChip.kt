package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared selectable chip (3 Dec 2026, Instinct). Lane M owns this component; other
 * lanes consume it at call sites only. Replaces every ghost/outline chip app-wide:
 * unselected = elevated charcoal fill with ivory text, selected = ivory fill with
 * charcoal text. Never an outline box, never an accent fill other than ember icons.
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
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(20.dp)
    val fill = if (selected) DaylightColors.Ivory else Color(0xFF1B1E47)
    val label = if (selected) Color(0xFF07091C) else DaylightColors.Ivory
    Row(
        modifier.then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .clip(shape).background(fill)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 46.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(6.dp)) }
        Text(text, style = DsChipLabel, color = label)
    }
}
