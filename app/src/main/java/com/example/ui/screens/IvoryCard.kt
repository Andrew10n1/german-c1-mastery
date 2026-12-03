package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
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
    CompositionLocalProvider(LocalVibePalette provides ivory) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(DaylightColors.Ivory)
                .border(1.dp, DaylightColors.Ink.copy(alpha = 0.12f), shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}
