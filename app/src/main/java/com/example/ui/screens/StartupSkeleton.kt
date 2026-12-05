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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.ds.Immersive
import com.example.ui.ds.SkillAccent

/**
 * Startup skeleton on the Immersive night stage (4 Dec 2026, worker 4; UNCOMPILED). Same layout as
 * before (header, hero, three rows) so the first real frame does not jump; glass bars breathe on
 * the deep gradient instead of flat grey. Tag unchanged: startup_skeleton. Drops the palette import.
 */
@Composable
fun AppStartupSkeleton(modifier: Modifier = Modifier) {
    val accent = SkillAccent.Lesen
    val transition = rememberInfiniteTransition(label = "startupSkeleton")
    val pulse by transition.animateFloat(0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse")

    @Composable
    fun Bar(fraction: Float, height: Dp, radius: Dp = 12.dp) {
        Box(Modifier.fillMaxWidth(fraction).height(height).alpha(pulse).clip(RoundedCornerShape(radius)).background(Immersive.Glass))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(accent.deep.copy(alpha = 0.9f), Immersive.Base), endY = 1400f))
            .padding(22.dp).testTag("startup_skeleton")
    ) {
        Bar(0.4f, 14.dp)
        Bar(0.75f, 32.dp)
        Bar(1f, 180.dp, radius = 28.dp)
        repeat(3) { Bar(1f, 64.dp, radius = 24.dp) }
    }
}
