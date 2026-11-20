package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppVibeTheme
import com.example.ui.theme.VibeVisualStyle
import com.example.ui.theme.paletteForVibe
import kotlin.math.min

@Composable
fun VibeSignatureMark(
    theme: AppVibeTheme,
    modifier: Modifier = Modifier,
    opacity: Float = 1f
) {
    val palette = paletteForVibe(theme)
    Canvas(modifier = modifier) {
        val shortSide = min(size.width, size.height)
        val primary = palette.primaryAccent.copy(alpha = opacity)
        val secondary = palette.secondaryAccent.copy(alpha = opacity)
        val gold = palette.goldAccent.copy(alpha = opacity)
        val lineWidth = (shortSide * 0.035f).coerceAtLeast(1.dp.toPx())

        when (palette.visualStyle) {
            VibeVisualStyle.WEISSACH_GALLERY -> {
                repeat(3) { index ->
                    val diameter = shortSide * 0.45f
                    val left = size.width * (0.08f + index * 0.3f)
                    drawArc(
                        color = if (index == 1) gold else primary,
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = Offset(left, size.height * 0.22f),
                        size = Size(diameter, diameter),
                        style = Stroke(width = lineWidth, cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = secondary.copy(alpha = opacity * 0.8f),
                        start = Offset(left + diameter * 0.5f, size.height * 0.7f),
                        end = Offset(left + diameter * 0.72f, size.height * 0.38f),
                        strokeWidth = lineWidth * 0.8f,
                        cap = StrokeCap.Round
                    )
                }
            }
            VibeVisualStyle.AFFALTERBACH_PERFORMANCE -> {
                repeat(4) { index ->
                    val x = size.width * (0.35f + index * 0.14f)
                    drawLine(
                        color = if (index == 0) secondary else primary,
                        start = Offset(x, size.height * 0.94f),
                        end = Offset(x + size.width * 0.28f, size.height * 0.06f),
                        strokeWidth = lineWidth * if (index == 0) 1.5f else 0.85f,
                        cap = StrokeCap.Square
                    )
                }
            }
            VibeVisualStyle.EQ_AURORA -> {
                val center = Offset(size.width * 0.62f, size.height * 0.48f)
                val radius = shortSide * 0.43f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = opacity * 0.52f), secondary.copy(alpha = opacity * 0.12f), secondary.copy(alpha = 0f)),
                        center = center,
                        radius = radius * 1.4f
                    ),
                    radius = radius * 1.4f,
                    center = center
                )
                repeat(3) { index ->
                    drawCircle(
                        color = if (index == 0) primary else secondary.copy(alpha = opacity * (0.7f - index * 0.12f)),
                        radius = radius * (0.35f + index * 0.22f),
                        center = center,
                        style = Stroke(width = lineWidth * 0.8f)
                    )
                }
            }
            VibeVisualStyle.SIGNAL_IDUNA -> {
                val inset = shortSide * 0.12f
                drawRect(
                    color = primary,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    style = Stroke(width = lineWidth)
                )
                drawLine(
                    color = secondary,
                    start = Offset(size.width * 0.5f, inset),
                    end = Offset(size.width * 0.5f, size.height - inset),
                    strokeWidth = lineWidth * 0.7f
                )
                drawCircle(
                    color = primary,
                    radius = shortSide * 0.18f,
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    style = Stroke(width = lineWidth * 0.7f)
                )
                drawRect(
                    color = secondary.copy(alpha = opacity * 0.8f),
                    topLeft = Offset(size.width * 0.12f, size.height * 0.32f),
                    size = Size(size.width * 0.18f, size.height * 0.36f),
                    style = Stroke(width = lineWidth * 0.7f)
                )
                drawRect(
                    color = secondary.copy(alpha = opacity * 0.8f),
                    topLeft = Offset(size.width * 0.70f, size.height * 0.32f),
                    size = Size(size.width * 0.18f, size.height * 0.36f),
                    style = Stroke(width = lineWidth * 0.7f)
                )
            }
        }
    }
}
