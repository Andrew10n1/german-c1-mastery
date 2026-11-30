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
    DEFAULT("default", "Standard", null),             // amber, no crest
    // 28 Nov 2026 (completion run, worker A): Zinnober was #D64B45 and failed
    // WCAG 2.1 AA — pill ink 4.24:1, accent-as-text 4.46:1 on canvas /
    // 3.99:1 on card, and no ink colour passes on #D64B45 (white 4.24:1,
    // dark #090B0F ~3.5:1). Revised to #F0705F, a lighter vermilion that keeps
    // the Zinnober character (same red-orange hue family) while passing with
    // the unchanged contentColorOnAccent() ink system: pill ink (dark
    // #090B0F) 6.74:1, accent-as-text 6.47:1 canvas / 5.79:1 card /
    // 4.95:1 elevated, tinted DsPill 4.76:1 — all >= 4.5:1 (recomputed in
    // Python with the ThemeContrastTest luminance math; see the worker-A
    // manifest). The old value also appears as a hard-coded comparison in
    // VisualSessionBeat.kt, now replaced by AccentStyle references.
    ZINNOBER("zinnober", "Zinnober", Color(0xFFF47D6D)), // vermilion red; recalibrated for Sonare graphite
    LAGUNE("lagune", "Lagune", Color(0xFF00D2BE)),    // lagoon cyan
    SAFRAN("safran", "Safran", Color(0xFFEFC93D));    // saffron yellow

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
            AccentStyle.ZINNOBER -> {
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
            AccentStyle.LAGUNE -> {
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
            AccentStyle.SAFRAN -> {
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
