package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * "Dein Stil" personalization: accent swap ONLY — no background, font or
 * gradient changes, not four full themes. Crests are small self-drawn
 * monochrome line art, deliberately abstract (no actual brand logos).
 */
enum class AccentStyle(val id: String, val labelDe: String, val accent: Color?) {
    DEFAULT("default", "Standard", null),                  // acid lime, no crest
    PORSCHE_911("porsche_911", "911", Color(0xFFD64B45)),  // muted guards red
    AMG_EQ("amg_eq", "AMG EQ", Color(0xFF00D2BE)),         // cyan (spec 28.1)
    BVB09("bvb09", "BVB 09", Color(0xFFEFC93D));           // restrained yellow

    companion object {
        fun fromId(id: String?): AccentStyle = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** Small monochrome crest for the Heute/Du mastheads; hidden on DEFAULT. */
@Composable
fun StyleCrest(
    style: AccentStyle,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = LocalVibePalette.current.textSecondary
) {
    if (style == AccentStyle.DEFAULT) return
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = Stroke(width = s * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (style) {
            AccentStyle.PORSCHE_911 -> {
                // Abstract shield with two lines
                val shield = Path().apply {
                    moveTo(s * 0.5f, s * 0.06f)
                    lineTo(s * 0.86f, s * 0.22f)
                    lineTo(s * 0.86f, s * 0.55f)
                    quadraticBezierTo(s * 0.86f, s * 0.84f, s * 0.5f, s * 0.96f)
                    quadraticBezierTo(s * 0.14f, s * 0.84f, s * 0.14f, s * 0.55f)
                    lineTo(s * 0.14f, s * 0.22f)
                    close()
                }
                drawPath(shield, tint, style = stroke)
                drawLine(
                    tint,
                    Offset(s * 0.3f, s * 0.42f),
                    Offset(s * 0.7f, s * 0.42f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawLine(
                    tint,
                    Offset(s * 0.3f, s * 0.56f),
                    Offset(s * 0.7f, s * 0.56f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
            }
            AccentStyle.AMG_EQ -> {
                // Ring with a lightning stroke
                drawCircle(tint, radius = s * 0.42f, center = center, style = stroke)
                val bolt = Path().apply {
                    moveTo(s * 0.58f, s * 0.2f)
                    lineTo(s * 0.4f, s * 0.54f)
                    lineTo(s * 0.53f, s * 0.54f)
                    lineTo(s * 0.42f, s * 0.82f)
                }
                drawPath(bolt, tint, style = stroke)
            }
            AccentStyle.BVB09 -> {
                // Diamond with an inner diamond
                val diamond = Path().apply {
                    moveTo(s * 0.5f, s * 0.08f)
                    lineTo(s * 0.9f, s * 0.5f)
                    lineTo(s * 0.5f, s * 0.92f)
                    lineTo(s * 0.1f, s * 0.5f)
                    close()
                }
                drawPath(diamond, tint, style = stroke)
                val inner = Path().apply {
                    moveTo(s * 0.5f, s * 0.3f)
                    lineTo(s * 0.7f, s * 0.5f)
                    lineTo(s * 0.5f, s * 0.7f)
                    lineTo(s * 0.3f, s * 0.5f)
                    close()
                }
                drawPath(inner, tint, style = stroke)
            }
            AccentStyle.DEFAULT -> Unit
        }
    }
}
