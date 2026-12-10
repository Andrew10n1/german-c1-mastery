package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import com.example.ui.theme.runningUnderRobolectric
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.ds.SkillAccent

/**
 * Drawn scenes for the daylight headers (4 Dec 2026, Instinct, redesign worker 3; 6 Dec 2026
 * cleaned). UNCOMPILED. Pure Canvas, no images, no people, no mascot. Colours come from
 * SkillAccent (teal, violet, green, rose) on the night base; no gold, amber or orange. Every
 * scene is decoration only: callers put text on top and keep a dark scrim under it, so text
 * contrast does not depend on the scene. Only ShelfScene survives: the arc, orbit,
 * constellation, rings and halo scenes all violated the reference spec (no orbs, rings or
 * glows) and had no callers left.
 * [phase] 0..1 loops; pass the value from [rememberScenePhase], or a constant for stills.
 */
private val skillOrder = listOf(SkillAccent.Lesen, SkillAccent.Hoeren, SkillAccent.Sprechen, SkillAccent.Schreiben)

/** Slow looping 0..1 clock for scene motion. 24 s default, so motion stays calm. */
@Composable
fun rememberScenePhase(seconds: Int = 24): Float {
    // Static under Robolectric (10 Dec 2026): the loop never ends, so tests could never idle.
    if (runningUnderRobolectric) return 0f
    val t = rememberInfiniteTransition(label = "scene")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(seconds * 1000, easing = LinearEasing), RepeatMode.Restart), label = "phase")
    return p
}

/** Bibliothek: a shelf of book spines in the four skill hues, one leaning. 6 Dec 2026: the green
 *  radial glow behind the shelf is removed (reference spec: no glows). */
@Composable
fun ShelfScene(modifier: Modifier = Modifier, backdrop: Boolean = true) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        if (backdrop) drawRect(Brush.verticalGradient(listOf(Color(0xFF151A33), Color(0xFF080B18))))
        val shelfY = h * 0.86f
        val rnd = java.util.Random(3L)
        var x = w * 0.08f
        var i = 0
        while (x < w * 0.92f) {
            val bw = (8 + rnd.nextInt(8)) * density
            val bh = h * (0.35f + 0.35f * rnd.nextFloat())
            val acc = skillOrder[i % 4]
            val lean = 0f
            rotate(lean, Offset(x + bw, shelfY)) {
                drawRoundRect(Brush.verticalGradient(listOf(acc.bright.copy(alpha = 0.55f), acc.deep.copy(alpha = 0.55f)), startY = shelfY - bh, endY = shelfY), Offset(x, shelfY - bh), Size(bw, bh), CornerRadius(1.5f * density))
                drawRect(Color.White.copy(alpha = 0.14f), Offset(x + bw * 0.2f, shelfY - bh * 0.8f), Size(bw * 0.6f, 2f * density))
            }
            x += bw + 3f * density + (if (i == 5) 10f * density else 0f)
            i++
        }
        drawRect(Color.White.copy(alpha = 0.18f), Offset(w * 0.04f, shelfY), Size(w * 0.92f, 3f * density))
    }
}

