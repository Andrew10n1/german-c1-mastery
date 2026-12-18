package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.PaletteB
import com.example.ui.ds.SonareMotion
import com.example.ui.theme.renderAnimationsStatic

internal val LocalSessionDepthStage = staticCompositionLocalOf { false }

/** One continuously mounted open folio. Only this illustration changes camera; controls stay on their UI plane. */
@Composable
internal fun SessionDepthStage(pose: SessionDepthCamera.Pose, modifier: Modifier = Modifier) {
    val motion = LocalSonareReveal.current && !renderAnimationsStatic
    val cameraTiming = tween<Float>(if (motion) 360 else 0, easing = SonareMotion.EaseEnter)
    val x by animateFloatAsState(pose.centerX, cameraTiming, label = "session_scene_x")
    val y by animateFloatAsState(pose.centerY, cameraTiming, label = "session_scene_y")
    val zoom by animateFloatAsState(pose.zoom, cameraTiming, label = "session_scene_depth")
    val tilt by animateFloatAsState(pose.tilt, cameraTiming, label = "session_scene_angle")
    Canvas(modifier.fillMaxSize().background(DaylightColors.Charcoal).testTag("session_depth_stage")) {
        if (size.minDimension <= 0f) return@Canvas
        val violet = PaletteB.AccentVioletLight
        val center = Offset(size.width * x, size.height * y)
        val base = size.minDimension * zoom
        val illumination = Offset(size.width * (.60f + (x - .60f) * .43f), center.y * .7f)
        drawRect(Brush.radialGradient(listOf(violet.copy(alpha = .12f), Color.Transparent),
            center = illumination, radius = base * .88f))
        rotate(tilt, pivot = center) {
            // A recognizable open folio, not artwork purporting to illustrate the lesson.
            // The cover gets a stronger silhouette; as the camera pulls back its intensity falls.
            val emphasis = ((zoom - .66f) / .48f).coerceIn(0f, 1f)
            val fold = center + Offset(0f, base * .09f)
            drawFolioLeaf(fold, base, -1f, violet, emphasis)
            drawFolioLeaf(fold, base, 1f, violet, emphasis)
            drawLine(violet.copy(alpha = .17f + .10f * emphasis), fold - Offset(0f, base * .092f),
                fold + Offset(0f, base * .147f), strokeWidth = 1.dp.toPx())
        }
    }
}

private fun DrawScope.drawFolioLeaf(fold: Offset, unit: Float, direction: Float, ink: Color, emphasis: Float) {
    fun x(f: Float) = fold.x + f * unit * direction
    fun y(f: Float) = fold.y + f * unit
    val leaf = Path().apply {
        moveTo(x(0f), y(-.095f))
        cubicTo(x(.12f), y(-.183f), x(.27f), y(-.190f), x(.39f), y(-.163f))
        lineTo(x(.37f), y(.071f))
        cubicTo(x(.235f), y(.053f), x(.105f), y(.081f), x(0f), y(.146f))
        close()
    }
    drawPath(leaf, Brush.verticalGradient(listOf(ink.copy(alpha = .065f + .045f * emphasis),
        ink.copy(alpha = .022f)), startY = y(-.19f), endY = y(.15f)))
    drawPath(leaf, ink.copy(alpha = .115f + .15f * emphasis), style = Stroke(width = 1.dp.toPx()))
    val edge = Path().apply {
        moveTo(x(.366f), y(.092f))
        quadraticTo(x(.16f), y(.087f), x(.013f), y(.164f))
    }
    drawPath(edge, ink.copy(alpha = .095f + .095f * emphasis), style = Stroke(width = 1.dp.toPx()))
    val lines = if (direction < 0) 3 else 2
    for (i in 0 until lines) {
        val lift = i * .038f
        val stroke = Path().apply {
            moveTo(x(.088f), y(-.075f + lift))
            quadraticTo(x(.187f), y(-.127f + lift), x(.303f - .029f * i), y(-.121f + lift))
        }
        drawPath(stroke, ink.copy(alpha = .084f + .105f * emphasis), style = Stroke(width = 1.dp.toPx()))
    }
}
