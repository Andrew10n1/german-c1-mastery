package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.ds.PaletteB

/**
 * Flat cover field (3 Dec 2026, Instinct, lane I; 6 Dec 2026, worker 3): a navy field with a
 * quiet vertical grade and a bottom falloff into the page. The radial glow orb and the concentric
 * pulse rings are removed (reference spec: no orbs, rings or glows). glowX/glowY/glowRadiusFraction
 * stay on the signature so call sites are untouched. UNCOMPILED.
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
 * Right-edge fade for horizontally scrolling chip rows. 6 Dec 2026 (worker 3): no-op - the fade
 * read as a smudge over flat cards (render critique, 5 Dec). Kept as a stub so call sites compile.
 */
fun Modifier.fadeEndEdge(width: androidx.compose.ui.unit.Dp = 32.dp): Modifier = this
