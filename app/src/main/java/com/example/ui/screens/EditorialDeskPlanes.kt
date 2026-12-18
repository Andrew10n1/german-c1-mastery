package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareMotion
import com.example.ui.theme.renderAnimationsStatic

/** A local furniture chapter, not a route wallpaper, count, or synthetic learning state. */
@Composable
internal fun EditorialDeskPlane(
    position: Float,
    modifier: Modifier = Modifier,
    height: Dp = 130.dp,
    tint: Color = Color(0xFF9D8CFF),
    fadeTo: Color = SbeColors.Canvas,
    witnessTag: String = "editorial_desk_plane",
    settleOnEntry: Boolean = false
) {
    val motion = LocalSonareReveal.current && !renderAnimationsStatic
    var entered by remember { mutableStateOf(!settleOnEntry || !motion) }
    LaunchedEffect(Unit) { entered = true }
    val goal = if (entered || !motion) position.coerceIn(0f, 1f) else 0f
    val travel by animateFloatAsState(goal,
        tween(if (motion) 380 else 0, easing = SonareMotion.EaseEnter), label = "desk_plane_focus")
    Canvas(modifier.fillMaxWidth().height(height).testTag(witnessTag)) {
        drawDeskPlanes(travel, tint, fadeTo)
    }
}

/** Used by archive shelf, hinged settings row and report: real controls are never drawn here. */
internal fun DrawScope.drawDeskPlanes(travel: Float, tint: Color, fadeTo: Color) {
    if (size.minDimension <= 0f) return
    fun point(x: Float, y: Float) = Offset(size.width * x, size.height * y)
    fun fill(color: Color, a: Offset, b: Offset, c: Offset, d: Offset, edge: Float) {
        val pane = Path().apply { moveTo(a.x,a.y); lineTo(b.x,b.y); lineTo(c.x,c.y); lineTo(d.x,d.y); close() }
        drawPath(pane,color)
        drawPath(pane,tint.copy(alpha=edge),style=Stroke(width=1.dp.toPx()))
    }
    val centre = .68f - .25f * travel
    drawRect(Brush.radialGradient(listOf(tint.copy(alpha = .19f), Color.Transparent),
        center=point(.72f-.12f*travel,.28f), radius = size.width * .50f))
    // Rear index, raised active leaf, and nearer desk ledge. All use distinct travel distances.
    fill(Color(0xFF1C203D),point(centre-.23f,.28f),point(centre+.23f,.19f),
        point(centre+.27f,.67f),point(centre-.20f,.79f), .38f)
    val skew = .12f * (travel - .5f)
    val left = centre - .13f - skew
    val top = .11f + .13f * travel
    fill(Color(0xFF292442),point(left,top+.09f),point(left+.35f+skew,top),
        point(left+.41f+skew,top+.44f),point(left+.047f,top+.56f), .52f)
    listOf(.14f,.23f,.32f).forEach { y ->
        drawLine(tint.copy(alpha=.31f),point(left+.064f,top+.05f+y),point(left+.263f,top+y),strokeWidth=1.dp.toPx())
    }
    val lip = .70f + .16f * travel
    fill(Color(0xFF161831),point(.04f,lip+.20f),point(.95f,lip-.12f),point(1.02f,lip+.05f),point(.08f,lip+.38f), .26f)
    drawRect(Brush.verticalGradient(.32f to Color.Transparent,.77f to fadeTo.copy(alpha=.51f),1f to fadeTo))
}
