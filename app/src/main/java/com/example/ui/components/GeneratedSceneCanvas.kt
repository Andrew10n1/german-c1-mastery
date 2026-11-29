package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.example.domain.engine.GeneratedSceneEngine
import com.example.domain.engine.SceneComposition

/**
 * Draws a unit's generated scene (deterministic per content id) as a hero backdrop.
 * Dark graphite ground with an amber light source (the theme accent), in the
 * app's editorial style. (29 Nov 2026, lane E: was "lime" — corrected to the
 * shipped amber accent; no visual change, comment only.)
 */
@Composable
fun GeneratedSceneCanvas(
    contentId: String,
    accent: Color,
    ground: Color,
    modifier: Modifier = Modifier
) {
    val spec = GeneratedSceneEngine.sceneFor(contentId)
    val foreground = GeneratedSceneEngine.foregroundPath(spec)
    val accentAlpha = GeneratedSceneEngine.accentAlpha(spec)
    Canvas(modifier = modifier.fillMaxWidth().height(120.dp)) {
        val w = size.width
        val h = size.height
        drawRect(ground)
        // amber light source (the theme accent)
        drawCircle(
            color = accent.copy(alpha = accentAlpha * 0.55f),
            radius = w * 0.06f,
            center = Offset(w * (0.2f + (spec.seed % 60) / 100f), h * spec.horizonY * 0.6f)
        )
        when (spec.composition) {
            SceneComposition.ABSTRACT_RHYTHM -> {
                val path = Path()
                foreground.forEachIndexed { i, (x, y) ->
                    if (i == 0) path.moveTo(x * w, y * h) else path.lineTo(x * w, y * h)
                }
                drawPath(path, accent.copy(alpha = 0.7f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx()))
            }
            else -> {
                val path = Path()
                path.moveTo(0f, h)
                foreground.forEach { (x, y) -> path.lineTo(x * w, y * h) }
                path.lineTo(w, h)
                path.close()
                drawPath(path, ground.copy(alpha = 0.9f))
                foreground.forEach { (x, y) ->
                    drawCircle(accent.copy(alpha = accentAlpha * 0.35f), radius = 2.5.dp.toPx(), center = Offset(x * w, y * h))
                }
            }
        }
    }
}
