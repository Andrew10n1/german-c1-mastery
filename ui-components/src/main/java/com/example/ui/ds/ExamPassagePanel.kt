package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Reading passage panel (4 Dec 2026, Instinct, pattern from redesign worker 1): dark panel with a
 * 5dp accent bar on the left, serif text in near-white, optional title in the accent glow.
 */
@Composable
fun ExamPassagePanel(text: String, accent: SkillAccent, modifier: Modifier = Modifier, title: String? = null, textTag: String = "exam_passage") {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).height(IntrinsicSize.Min)
            .background(Color(0xFF0E1428).copy(alpha = 0.92f))
    ) {
        Spacer(Modifier.width(5.dp).fillMaxHeight().background(Brush.verticalGradient(listOf(accent.bright, accent.deep))))
        Column(Modifier.weight(1f).padding(horizontal = 20.dp, vertical = 18.dp)) {
            if (!title.isNullOrBlank()) {
                Text(title, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = accent.glow)
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text,
                style = daylightSerif(20.sp, lineHeightEm = 1.45f),
                color = Color(0xFFF4F6FF),
                modifier = Modifier.testTag(textTag),
            )
        }
    }
}
