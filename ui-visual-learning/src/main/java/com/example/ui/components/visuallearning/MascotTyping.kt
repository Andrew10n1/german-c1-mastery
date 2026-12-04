package com.example.ui.components.visuallearning

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.delay

private const val TYPE_DELAY_MS = 90L
private const val TYPE_HOLD_MS = 1400L
private const val TYPE_RESET_MS = 300L

/**
 * Calm "working" indicator: three glass dots that rise in turn, and (when
 * [showTerminal] is true) a small monospace line that types itself.
 * Replaces the old mascot drawing (no mascot in Sonare). The name and
 * signature are kept so call sites and tests stay valid; test tags
 * `mascot_typing` and `mascot_typing_code` are unchanged.
 */
@Composable
fun MascotTyping(
    modifier: Modifier = Modifier,
    codeSnippet: String = "fun main() { }",
    showTerminal: Boolean = true,
    compact: Boolean = false
) {
    val palette = LocalVibePalette.current
    var typedCount by remember(codeSnippet) { mutableIntStateOf(0) }

    LaunchedEffect(codeSnippet) {
        while (true) {
            for (i in 1..codeSnippet.length) {
                typedCount = i
                delay(TYPE_DELAY_MS)
            }
            delay(TYPE_HOLD_MS)
            typedCount = 0
            delay(TYPE_RESET_MS)
        }
    }

    val shownCode = codeSnippet.take(typedCount)
    val lit = (typedCount / 3) % 3
    val dot = if (compact) 6.dp else 9.dp

    Row(
        modifier = modifier
            .then(if (compact) Modifier else Modifier.fillMaxWidth())
            .testTag("mascot_typing"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .background(palette.elevatedSurface, RoundedCornerShape(50))
                .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0..2) {
                Box(
                    modifier = Modifier
                        .size(dot)
                        .alpha(if (i == lit) 1f else 0.38f)
                        .background(palette.primaryAccent, CircleShape)
                )
            }
        }

        if (showTerminal) Box(
            modifier = Modifier
                .padding(start = 12.dp)
                .width((codeSnippet.length * 8 + 40).dp)
                .background(palette.elevatedSurface, RoundedCornerShape(DsSpace.sm))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = shownCode,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    color = palette.textSecondary,
                    maxLines = 1,
                    modifier = Modifier.testTag("mascot_typing_code")
                )
                Box(
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(width = 7.dp, height = 14.dp)
                        .background(palette.primaryAccent, RoundedCornerShape(2.dp))
                )
            }
        }
    }
}
