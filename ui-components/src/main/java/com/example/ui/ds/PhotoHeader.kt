package com.example.ui.ds

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVibePalette

/**
 * Shared photo masthead (30 Nov 2026 overhaul): the one header every skill
 * screen (Hören, Lesen, Schreiben, Sprechen) uses, so the app reads as a
 * single publication. Photo, dark gradient, brass kicker, serif headline.
 */
@Composable
fun PhotoHeader(
    @DrawableRes photo: Int,
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 168.dp
) {
    val palette = LocalVibePalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
    ) {
        Image(
            painter = painterResource(photo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x66141210), Color(0xF2141210)))
            )
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(DsSpace.lg),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelMedium,
                color = palette.primaryAccent
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFF2EDE3),
                modifier = Modifier.screenHeading()
            )
        }
    }
}
