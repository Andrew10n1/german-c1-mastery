package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.example.ui.ds.sonareGlass
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Keep the original roomy row, but reserve a full line for the long confirmation when space is tight. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SessionActionLayout(
    pause: @Composable () -> Unit,
    hint: @Composable () -> Unit,
    skip: (@Composable () -> Unit)?
) {
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("session_controls")) {
        if (SessionActionDensity.stackOptionalAction(maxWidth.value, LocalDensity.current.fontScale)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    pause()
                    hint()
                }
                skip?.invoke()
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                pause()
                Spacer(Modifier.width(8.dp))
                hint()
                Spacer(Modifier.weight(1f))
                skip?.invoke()
            }
        }
    }
}

/**
 * Premium wave 1 (12 Dec 2026): the session controls as quiet glass pills with a glyph, instead of
 * three loose text buttons spread across the row. 48 dp touch target, 36 dp visible pill; the active
 * state (paused, hint on, skip armed) fills violet. Tags and labels are unchanged (tests, rc_walk).
 */
@Composable
internal fun SessionControlChip(
    text: String,
    icon: ImageVector,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val pill = CircleShape
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(pill)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .then(
                    if (active) Modifier.background(
                        Brush.verticalGradient(
                            listOf(com.example.ui.ds.SonareColor.AccentText.copy(alpha = 0.95f), com.example.ui.ds.SonareColor.Accent)
                        ),
                        pill
                    ) else Modifier.sonareGlass(pill)
                )
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (active) com.example.ui.ds.SonareColor.Canvas else com.example.ui.ds.SonareColor.AccentText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                modifier = Modifier.weight(1f, fill = false),
                style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.2.sp, fontSize = 13.sp),
                color = if (active) com.example.ui.ds.SonareColor.Canvas else com.example.ui.ds.SonareColor.TextPrimary
            )
        }
    }
}
