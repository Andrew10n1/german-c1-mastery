package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif

/**
 * Settings and dialog kit (4 Dec 2026, Instinct, redesign worker 3; UNCOMPILED). One flat group
 * per topic: a gradient accent bar on the left, a serif title, a soft glass body with the
 * controls. Not a card inside a card: the body is the only surface. Colours are the four skill
 * accents (teal, violet, green, rose), never warm hues. Dialogs follow the Immersive sheet look.
 */
@Composable
internal fun SettingsGroup(
    title: String,
    accent: SkillAccent,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 72.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.width(5.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp))
                .background(Brush.verticalGradient(listOf(accent.glow, accent.deep)))
        )
        Column(
            modifier = Modifier.weight(1f)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.05f))))
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = daylightSerif(24.sp).copy(fontWeight = FontWeight.Bold), color = Color.White)
            content()
        }
    }
}

/** Text-field colours for settings: glass fill, skill-hued focus ring, white text (contrast over 4.5:1 on the glass). */
@Composable
internal fun settingsFieldColors(accent: SkillAccent = SkillAccent.Schreiben) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = accent.glow,
    unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
    focusedLabelColor = accent.glow,
    unfocusedLabelColor = Color.White.copy(alpha = 0.75f),
    cursorColor = accent.glow,
    focusedContainerColor = Color.White.copy(alpha = 0.06f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.06f)
)
