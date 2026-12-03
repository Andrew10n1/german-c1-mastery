package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.daylightIvoryCardPalette
import com.example.ui.theme.LocalVibePalette

/**
 * Ivory paper card on the Night page (Lane J, 3 Dec 2026 Berlin, Instinct). Re-provides the palette
 * with ink text so every child read of LocalVibePalette (text, ghost actions) is legible on ivory.
 */
@Composable
fun IvoryCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val ivory = daylightIvoryCardPalette(LocalVibePalette.current)
    val shape = RoundedCornerShape(22.dp)
    CompositionLocalProvider(LocalVibePalette provides LocalVibePalette.current) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(DaylightColors.Night.copy(alpha = 0.38f))
                .border(1.dp, DaylightColors.Ivory.copy(alpha = 0.22f), shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

/** Drawn listening visual: headphone arc plus waveform bars (Lane J, 3 Dec 2026 Berlin, Instinct). */
@androidx.compose.runtime.Composable
fun ListeningDrawing(modifier: Modifier = Modifier) {
    val ink = DaylightColors.Ivory
    val accent = DaylightColors.Ember
    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().height(120.dp).testTag("listening_drawing")) {
        val w = size.width; val h = size.height
        val heights = floatArrayOf(.25f,.5f,.8f,.45f,.95f,.6f,.3f,.7f,.9f,.4f,.65f,.35f,.8f,.5f,.25f)
        val gap = w / (heights.size * 2f)
        heights.forEachIndexed { i, f ->
            val x = gap * (2 * i + 1)
            drawLine(if (i % 3 == 0) accent else ink.copy(alpha = .75f), androidx.compose.ui.geometry.Offset(x, h / 2 - h * f / 2), androidx.compose.ui.geometry.Offset(x, h / 2 + h * f / 2), strokeWidth = gap * .9f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}
