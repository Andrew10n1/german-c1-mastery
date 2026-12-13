package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One action as a magazine index line (editorial standard 12 Dec 2026; replaces icon+text action tiles):
 * a large serif label, a short line on what it does, an arrow in the room [ink], a hairline under.
 * The whole line is one 64 dp+ button.
 */
@Composable
fun SonareIndexRow(
    label: String,
    purpose: String?,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ink: Color = SonareColor.AccentText
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().testTag(tag)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 64.dp).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = daylightSerif(26.sp), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!purpose.isNullOrBlank()) {
                    Text(
                        purpose, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp),
                        color = Color.White.copy(alpha = 0.66f), maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.12f)))
    }
}
