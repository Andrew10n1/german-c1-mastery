package com.example.ui.ds

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import kotlin.math.sin

/**
 * Living aurora (premium transformation, 12 Dec 2026): three large violet light fields that drift on
 * one slow, unsynchronised pass when a screen opens over the canvas, so a screen feels alive without any
 * element moving under the reader's eyes. Palette B only: Accent, AccentDeep and the Top violet.
 *
 * Cost: one Canvas. The phases are [State]s read inside the draw lambda only, so the drift redraws this
 * layer and never recomposes the screen. Robolectric and reduced motion ([LocalSonareReveal] false)
 * render one fixed, deterministic frame.
 *
 * [weightTop] keeps the light in the top part of the screen (0.38 = top ~40 %), so text and tasks below
 * sit on near-pure canvas (the G9 legibility contract of the session stage).
 * [intensity] scales every field's alpha (1 = default).
 */
@Composable
fun SonareAurora(
    modifier: Modifier = Modifier,
    weightTop: Float = 0.38f,
    intensity: Float = 1f,
) {
    // Finite drift (12 Dec 2026): the light fields glide for one slow pass when the screen opens, then
    // settle. An endless loop kept the UI from ever reaching idle, which made UiAutomator dumps in the RC
    // walk wait out their timeout on every aurora screen, and it burned GPU on a screen nobody touches.
    // Static renders and reduced motion show the settled frame at once.
    val live = LocalSonareReveal.current && !com.example.ui.theme.renderAnimationsStatic
    val drift = remember { androidx.compose.animation.core.Animatable(if (live) 0f else 1f) }
    if (live) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            drift.animateTo(1f, tween(14_000, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        }
    }
    val two = (2 * Math.PI).toFloat()
    val phases: List<State<Float>> = listOf(
        androidx.compose.runtime.derivedStateOf { 0.9f + two * 0.22f * drift.value },
        androidx.compose.runtime.derivedStateOf { 2.1f + two * 0.16f * drift.value },
        androidx.compose.runtime.derivedStateOf { 4.0f + two * 0.12f * drift.value }
    ).let { remember { it } }
    Canvas(modifier.fillMaxSize()) {
        drawAurora(phases[0].value, phases[1].value, phases[2].value, weightTop, intensity)
    }
}

private fun DrawScope.drawAurora(a: Float, b: Float, c: Float, weightTop: Float, intensity: Float) {
    val w = size.width
    val h = size.height
    val band = h * weightTop
    fun field(color: Color, alpha: Float, cx: Float, cy: Float, r: Float) {
        drawRect(
            Brush.radialGradient(
                colors = listOf(color.copy(alpha = (alpha * intensity).coerceIn(0f, 1f)), Color.Transparent),
                center = Offset(cx, cy),
                radius = r
            )
        )
    }
    // Deep base glow, upper left, slow figure-of-eight.
    field(
        SonareColor.AccentDeep, 0.55f,
        w * (0.22f + 0.10f * sin(a)), band * (0.25f + 0.18f * sin(2 * a)),
        w * 0.95f
    )
    // Bright violet, upper right, wider orbit.
    field(
        SonareColor.Accent, 0.30f,
        w * (0.80f + 0.12f * cos(b)), band * (0.30f + 0.22f * sin(b)),
        w * 0.70f
    )
    // Lilac highlight that crosses the top edge now and then.
    field(
        SonareColor.AccentText, 0.14f,
        w * (0.50f + 0.30f * sin(c)), band * (0.05f + 0.25f * (1f + cos(c)) / 2f),
        w * 0.55f
    )
    // Floor: the canvas returns below the band so the stage stays legible.
    drawRect(
        Brush.verticalGradient(
            0f to Color.Transparent,
            weightTop to SonareColor.Canvas.copy(alpha = 0.0f),
            (weightTop + 0.25f).coerceAtMost(1f) to SonareColor.Canvas.copy(alpha = 0.85f),
            1f to SonareColor.Canvas
        )
    )
}
