package com.example.ui.ds

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion

/**
 * Focus Stage loading skeletons (item 14): a quiet placeholder that mirrors the
 * layout it stands in for, instead of a raw spinner dropped on the editorial
 * surface. The shimmer pulse collapses to a static tint under reduced motion.
 */
@Composable
fun DsSkeletonBox(
    modifier: Modifier = Modifier,
    // No token (28 Nov 2026): default 8 equals smallRadiusDp, but an Int parameter default cannot read the palette; the shape use itself is already parameterised.
    radiusDp: Int = 8
) {
    val palette = LocalVibePalette.current
    val reducedMotion = LocalReducedMotion.current
    val base = palette.textSecondary.copy(alpha = 0.14f)
    // The transition is created unconditionally and only the animated value
    // is gated: a remember below the reduced-motion branch would shift
    // slots if the flag ever flipped at runtime (P2-5).
    val transition = rememberInfiniteTransition(label = "skeleton")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 900,
                easing = LinearEasing
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "skeletonPulse"
    )
    val pulse = if (reducedMotion) 1f else pulseAlpha
    Box(
        modifier
            .clip(RoundedCornerShape(radiusDp.dp))
            .background(base)
            .graphicsLayer { alpha = pulse }
    )
}

/**
 * A text-line skeleton block: a heading line plus [lineCount] - 1 body lines.
 * `lineCount <= 0` renders nothing (29 Nov 2026, bug-scan P0-1: the old
 * `repeat(lineCount - 1)` threw `IllegalArgumentException` for `lineCount = 0`).
 */
@Composable
fun DsSkeletonLines(
    modifier: Modifier = Modifier,
    lineCount: Int = 3
) {
    if (lineCount <= 0) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        DsSkeletonBox(Modifier.width(140.dp).height(16.dp))
        repeat((lineCount - 1).coerceAtLeast(0)) {
            DsSkeletonBox(Modifier.fillMaxWidth(0.92f).height(12.dp))
        }
    }
}

/** A card-shaped skeleton that matches DsCard proportions. */
@Composable
fun DsSkeletonCard(modifier: Modifier = Modifier) {
    DsCard(modifier = modifier) {
        DsSkeletonLines(lineCount = 4)
    }
}
