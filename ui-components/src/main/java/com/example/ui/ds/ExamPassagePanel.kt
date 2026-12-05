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
import androidx.compose.ui.draw.drawBehind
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
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0F1426))
            // Accent bar drawn behind the content (suspected fix, unproven): IntrinsicSize.Min on a Row around a ~5000 character
            // passage may re-measure the text several times; one frame took 12 s on the
            // emulator (ANR, rc-smoke run 47540093876), so no intrinsic measurement here.
            .drawBehind { drawRect(accent.bright.copy(alpha = 0.75f), size = androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height)) }
    ) {
        Spacer(Modifier.width(2.dp))
        Column(Modifier.weight(1f).padding(horizontal = 20.dp, vertical = 20.dp)) {
            if (!title.isNullOrBlank()) {
                Text(title, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = accent.glow)
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text,
                style = daylightReading(17.sp, 1.55f),
                color = Color(0xFFF4F6FF),
                modifier = Modifier.testTag(textTag),
            )
        }
    }
}
