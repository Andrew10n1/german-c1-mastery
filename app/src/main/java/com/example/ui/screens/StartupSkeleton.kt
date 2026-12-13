package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import com.example.ui.theme.renderAnimationsStatic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Text
import androidx.compose.ui.unit.sp
import com.example.ui.ds.ImmersiveButton
import kotlinx.coroutines.delay
import com.example.ui.ds.Immersive
import com.example.ui.ds.sonareGlow
import com.example.ui.ds.SkillAccent

/**
 * Startup skeleton on the Immersive night stage (4 Dec 2026, worker 4; UNCOMPILED). Same layout as
 * before (masthead, cover, action, rows) so the first real frame does not jump; glass bars breathe on
 * the deep gradient instead of flat grey. Tag unchanged: startup_skeleton. Drops the palette import.
 */
@Composable
fun AppStartupSkeleton(modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    // 5 Dec 2026 audit: if the learner state never builds (first-run seeding failed),
    // the skeleton stayed up forever with no way out. After 10 s offer a retry.
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(onRetry != null) {
        if (onRetry != null) {
            delay(SLOW_START_MS)
            slow = true
        }
    }
    val accent = SkillAccent.Lesen
    // Static under Robolectric (10 Dec 2026): the pulse never ends, so tests could never idle.
    // Speed pass (12 Dec 2026): the pulse is applied in the layer at draw time. It used to be read here, which
    // recomposed the whole skeleton every frame during cold start, exactly when the main thread is busiest.
    val pulse: () -> Float = if (renderAnimationsStatic) {
        { 1f }
    } else {
        val transition = rememberInfiniteTransition(label = "startupSkeleton")
        val state = transition.animateFloat(0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse")
        ({ state.value })
    }

    @Composable
    fun Bar(fraction: Float, height: Dp, radius: Dp = 12.dp) {
        Box(Modifier.fillMaxWidth(fraction).height(height).graphicsLayer { alpha = pulse() }.clip(RoundedCornerShape(radius)).background(Immersive.Glass))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
            .background(Immersive.Base)
            .sonareGlow(color = com.example.ui.ds.PaletteB.AccentViolet, alpha = 0.22f, centerX = 0.2f, centerY = 0.0f)
            .padding(horizontal = 22.dp, vertical = 28.dp).testTag("startup_skeleton")
    ) {
        // Same silhouette as Heute: masthead, cover with headline, one primary action, then the day's rows.
        Bar(0.28f, 14.dp)
        Bar(1f, 300.dp, radius = 24.dp)
        Bar(0.7f, 28.dp)
        Bar(1f, 56.dp, radius = 28.dp)
        repeat(2) { Bar(1f, 64.dp, radius = 20.dp) }
        if (slow && onRetry != null) {
            Text(
                "Das Laden dauert länger als gewöhnlich.",
                color = Color.White,
                fontSize = 16.sp,
                modifier = Modifier.testTag("startup_slow")
            )
            ImmersiveButton("Neu versuchen", onRetry, "startup_retry", accent = accent)
        }
    }
}

internal const val SLOW_START_MS = 10_000L
