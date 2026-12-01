package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import androidx.compose.runtime.getValue

/**
 * Shown while the controller state is still being built (first build plus
 * debounce). Mirrors the home layout (header, hero card, three rows) so the
 * first real frame replaces it without a jump. Skeleton, no spinner, no copy.
 */
@Composable
fun AppStartupSkeleton(modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "startupSkeleton")
    val animatedPulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse"
    )
    // The first frame in the app is decorative motion; under reduced motion the
    // bars hold one readable alpha instead of breathing.
    val pulse = if (reducedMotion) 0.7f else animatedPulse

    @Composable
    // No token (28 Nov 2026): default 8.dp equals smallRadiusDp, but a Dp parameter default cannot read the palette.
    fun Bar(fraction: Float, height: Dp, radius: Dp = 8.dp) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(height)
                .alpha(pulse)
                .clip(RoundedCornerShape(radius))
                .background(palette.elevatedSurface)
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(DsSpace.md),
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg)
            .padding(DsSpace.md)
            .testTag("startup_skeleton")
    ) {
        Bar(0.4f, 14.dp)
        Bar(0.75f, 32.dp)
        // No radius token (28 Nov 2026): 20.dp / 16.dp are these bars' own radii (180.dp hero bar / 64.dp bars), not scale steps.
        Bar(1f, 180.dp, radius = 20.dp)
        repeat(3) {
            Bar(1f, 64.dp, radius = 16.dp)
        }
    }
}
