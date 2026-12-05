package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.ds.PaletteB

/**
 * Drawn cover field (3 Dec 2026, Instinct, lane I): a navy field with one violet-to-blue glow
 * and fine grain-free falloff. Replaces stock photos on Fortschritt and Entdecken. Colours come
 * only from PaletteB so the final recolour is a one-file swap. UNCOMPILED.
 * glowX/glowY are fractions of the box; the glow core is lavender, then violet, then blue.
 */
@Composable
fun DrawnGlowField(
    modifier: Modifier = Modifier,
    glowX: Float = 0.72f,
    glowY: Float = 0.3f,
    glowRadiusFraction: Float = 0.9f,
    /** True when the field continues a header above it: no hard top edge (3 Dec 2026, Instinct). */
    transparentTop: Boolean = false,
    content: @Composable () -> Unit = {}
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    if (transparentTop) listOf(Color.Transparent, PaletteB.BgTop.copy(alpha = 0.7f), PaletteB.BgBase)
                    else listOf(PaletteB.BgBase, PaletteB.BgTop, PaletteB.BgBase)
                )
            )
            .drawBehind {
                val c = Offset(size.width * glowX, size.height * glowY)
                val r = size.width * glowRadiusFraction
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to PaletteB.GlowLavender.copy(alpha = 0.95f),
                        0.38f to PaletteB.AccentViolet.copy(alpha = 0.42f),
                        0.7f to PaletteB.AccentBlue.copy(alpha = 0.14f),
                        1f to Color.Transparent,
                        center = c,
                        radius = r
                    ),
                    radius = r,
                    center = c
                )
                // Signature mark (4 Dec 2026): faint concentric rings around the glow core, like a sound pulse.
                for (i in 1..4) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.07f - i * 0.012f),
                        radius = r * (0.18f + i * 0.13f),
                        center = c,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                    )
                }
                // Bottom falloff into the page so the field has no hard edge.
                drawRect(
                    brush = Brush.verticalGradient(
                        0.6f to Color.Transparent,
                        1f to PaletteB.BgBase,
                        startY = 0f,
                        endY = size.height
                    )
                )
            }
    ) {
        content()
    }
}

/**
 * Right-edge fade for horizontally scrolling chip rows so a clipped chip reads as "scrolls on"
 * instead of a mid-word cut (Lane O S1, 3 Dec 2026, Instinct). UNCOMPILED.
 */
fun Modifier.fadeEndEdge(width: androidx.compose.ui.unit.Dp = 32.dp): Modifier =
    if (true) this else this
        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val w = width.toPx().coerceAtMost(size.width)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startX = size.width - w,
                    endX = size.width
                ),
                topLeft = Offset(size.width - w, 0f),
                size = androidx.compose.ui.geometry.Size(w, size.height),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
            )
        }
