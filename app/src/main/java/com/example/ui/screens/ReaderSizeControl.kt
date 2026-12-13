package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.Immersive
import com.example.ui.ds.daylightSerif
import kotlin.math.roundToInt

/**
 * Text-size slider for the readers (editorial standard, owner mockup "Lesen": a small serif A, a stepped
 * slider in the room ink, a large serif A). The two letters stay 48 dp tap targets that step one size,
 * so the control works without dragging; the slider snaps to [ReadingState.SIZES_SP]. Tags:
 * `${tagPrefix}_size_down`, `${tagPrefix}_size_slider`, `${tagPrefix}_size_up`.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSizeControl(
    sizeIndex: Int,
    onSizeIndex: (Int) -> Unit,
    tagPrefix: String,
    ink: Color,
    modifier: Modifier = Modifier
) {
    val last = ReadingState.SIZES_SP.lastIndex
    val current = sizeIndex.coerceIn(0, last)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = "Schrift verkleinern") { onSizeIndex((current - 1).coerceAtLeast(0)) }
                .semantics { contentDescription = "Schrift verkleinern" }.testTag("${tagPrefix}_size_down"),
            contentAlignment = Alignment.Center
        ) { Text("A", style = daylightSerif(16.sp), color = Color.White.copy(alpha = 0.8f)) }
        Slider(
            value = current.toFloat(),
            onValueChange = { v -> val i = v.roundToInt().coerceIn(0, last); if (i != current) onSizeIndex(i) },
            valueRange = 0f..last.toFloat(),
            steps = (last - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = ink, activeTrackColor = ink, inactiveTrackColor = Immersive.Hairline,
                activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent
            ),
            // Thin editorial track (owner mockup "Lesen"): a 2 dp hairline, the chosen part in the ink, a small ink dot.
            thumb = {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(18.dp).background(ink, androidx.compose.foundation.shape.CircleShape)
                )
            },
            track = { state ->
                val range = state.valueRange.endInclusive - state.valueRange.start
                val frac = if (range > 0f) ((state.value - state.valueRange.start) / range).coerceIn(0f, 1f) else 0f
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                    val y = size.height / 2f
                    drawLine(Color.White.copy(alpha = 0.22f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), size.height)
                    drawLine(ink, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width * frac, y), size.height)
                }
            },
            modifier = Modifier.weight(1f)
                .semantics {
                    contentDescription = "Schriftgröße"
                    stateDescription = "${ReadingState.SIZES_SP[current]} Punkt"
                }
                .testTag("${tagPrefix}_size_slider")
        )
        Box(
            Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = "Schrift vergrößern") { onSizeIndex((current + 1).coerceAtMost(last)) }
                .semantics { contentDescription = "Schrift vergrößern" }.testTag("${tagPrefix}_size_up"),
            contentAlignment = Alignment.Center
        ) { Text("A", style = daylightSerif(28.sp), color = Color.White) }
    }
}

/**
 * Raised serif initial for a reader's opening paragraph (owner mockup "Lesen": drop cap in the room ink).
 * [bodySp] is the paragraph's size; the initial is [com.example.ui.ds.DROP_CAP_SCALE] times that, Instrument Serif.
 */
internal fun readerInitialStyle(bodySp: Int, ink: Color): androidx.compose.ui.text.SpanStyle =
    androidx.compose.ui.text.SpanStyle(
        fontFamily = com.example.ui.ds.InstrumentSerifFamily,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
        fontStyle = androidx.compose.ui.text.font.FontStyle.Normal,
        fontSize = (bodySp * com.example.ui.ds.DROP_CAP_SCALE).sp,
        color = ink
    )
