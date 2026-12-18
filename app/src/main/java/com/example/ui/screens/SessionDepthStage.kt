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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.PaletteB
import com.example.ui.ds.SonareMotion
import com.example.ui.theme.renderAnimationsStatic

internal val LocalSessionDepthStage = staticCompositionLocalOf { false }

/** One continuously mounted aperture. Only this illustration changes camera; controls stay on their UI plane. */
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
            for (plane in 0..2) {
                val depth = plane.toFloat()
                val planeCenter = center + Offset(base * .032f * depth, -base * .019f * depth)
                val width = base * (.76f - .10f * depth)
                val height = base * (.39f - .047f * depth)
                drawRoundRect(violet.copy(alpha = .105f - .022f * depth),
                    topLeft = planeCenter - Offset(width / 2f, height / 2f), size = Size(width, height),
                    cornerRadius = CornerRadius(width * .36f, height * .45f), style = Stroke(width = 1.dp.toPx()))
            }
        }
    }
}
