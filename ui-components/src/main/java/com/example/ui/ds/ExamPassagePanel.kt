package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
    // ANR fix (5 Dec 2026, UNCOMPILED): no IntrinsicSize (the accent bar is drawn behind the box, so no extra
    // intrinsic measure pass over a 4,700 character paragraph), and the passage is laid out one paragraph
    // at a time (about 340 characters each) instead of as a single huge text layout.
    val paragraphs = remember(text) { text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf(text) } }
    val bodyStyle = remember { daylightReading(17.sp, 1.55f) }
    val barColor = accent.bright.copy(alpha = 0.75f)
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0F1426))
            .drawBehind { drawRect(barColor, Offset.Zero, Size(2.dp.toPx(), size.height)) }
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 20.dp, top = 20.dp, bottom = 20.dp)) {
            if (!title.isNullOrBlank()) {
                Text(title, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = accent.glow)
                Spacer(Modifier.height(8.dp))
            }
            Column(Modifier.testTag(textTag), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                paragraphs.forEach { p ->
                    Text(p, style = bodyStyle, color = Color(0xFFF4F6FF))
                }
            }
        }
    }
}
