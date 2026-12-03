package com.example.ui.components.visuallearning

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Flat editorial fox, render-only concept B (3 Dec 2026, Instinct). Few flat shapes: head with
 * ears, muzzle, tail. No outlines, gradients, texture, laptop or headset. Colours are passed in
 * (palette tokens at the call site); nothing is hard-coded here. Not used by the app yet.
 */
@Composable
fun FoxFlat(
    fur: Color,
    muzzle: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        fun p(x: Float, y: Float) = Offset(x * s / 100f, y * s / 100f)
        // Tail: one curled teardrop behind and right of the head, tip in muzzle colour.
        val tail = Path().apply {
            moveTo(p(70f, 84f).x, p(70f, 84f).y)
            cubicTo(p(96f, 84f).x, p(96f, 84f).y, p(100f, 52f).x, p(100f, 52f).y, p(88f, 40f).x, p(88f, 40f).y)
            cubicTo(p(86f, 58f).x, p(86f, 58f).y, p(78f, 68f).x, p(78f, 68f).y, p(64f, 70f).x, p(64f, 70f).y)
            close()
        }
        drawPath(tail, fur)
        val tip = Path().apply {
            moveTo(p(88f, 40f).x, p(88f, 40f).y)
            cubicTo(p(92f, 46f).x, p(92f, 46f).y, p(94f, 52f).x, p(94f, 52f).y, p(94f, 58f).x, p(94f, 58f).y)
            cubicTo(p(88f, 54f).x, p(88f, 54f).y, p(86f, 48f).x, p(86f, 48f).y, p(88f, 40f).x, p(88f, 40f).y)
            close()
        }
        drawPath(tip, muzzle)
        // Head with both ears as one shape.
        val head = Path().apply {
            moveTo(p(12f, 8f).x, p(12f, 8f).y)
            lineTo(p(38f, 30f).x, p(38f, 30f).y)
            lineTo(p(62f, 30f).x, p(62f, 30f).y)
            lineTo(p(88f, 8f).x, p(88f, 8f).y)
            lineTo(p(92f, 50f).x, p(92f, 50f).y)
            lineTo(p(50f, 94f).x, p(50f, 94f).y)
            lineTo(p(8f, 50f).x, p(8f, 50f).y)
            close()
        }
        drawPath(head, fur)
        // Muzzle: one light triangle from the cheeks to the chin.
        val m = Path().apply {
            moveTo(p(24f, 56f).x, p(24f, 56f).y)
            lineTo(p(50f, 64f).x, p(50f, 64f).y)
            lineTo(p(76f, 56f).x, p(76f, 56f).y)
            lineTo(p(50f, 94f).x, p(50f, 94f).y)
            close()
        }
        drawPath(m, muzzle)
        // Eyes and nose: three small dots.
        drawCircle(ink, radius = s * 0.035f, center = p(34f, 48f))
        drawCircle(ink, radius = s * 0.035f, center = p(66f, 48f))
        drawCircle(ink, radius = s * 0.045f, center = p(50f, 80f))
    }
}
