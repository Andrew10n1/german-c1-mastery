package com.example.ui.ds

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Licensed city or source art framed as a scene, never as a substitute for source attribution. */
@Composable
fun EditorialScene(
    @DrawableRes imageRes: Int,
    modifier: Modifier = Modifier,
    focusY: Float = 0.5f,
    textOverArt: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val base = SonareColor.Canvas
    Box(modifier.fillMaxWidth().background(base)) {
        DaylightPhoto(
            imageRes = imageRes,
            focusY = focusY,
            wash = listOf(0f to base.copy(alpha = 0.20f), 1f to Color.Transparent),
            scrim = if (textOverArt) listOf(0f to base.copy(alpha = 0.35f), 0.40f to base.copy(alpha = 0.60f), 1f to base)
                else listOf(0f to base.copy(alpha = 0.20f), 0.55f to Color.Transparent, 1f to base),
            modifier = Modifier.matchParentSize()
        )
        content()
    }
}
