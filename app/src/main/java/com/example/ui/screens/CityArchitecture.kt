package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** One connected street with authored landmarks, rather than six full-bleed wallpapers. */
internal object CityArchitecture {
    private val skyStone = Color(0xFF28304C)
    private val edge = Color(0xFF505974)
    private val shadow = Color(0xFF11172D)
    private val gold = Color(0xFFB48358)
    private val violet = Color(0xFF6E628B)
    private val mid = listOf(-1.42f, -.60f, .22f, 1.04f, 1.86f, 2.68f)

    fun DrawScope.draw(view: CityProjection.View) {
        val z = 1.62f
        val groundZ = 4.8f
        fun path(vararg points: CityProjection.Point): Path? {
            val projected = points.map { CityProjection.point(it, view) ?: return null }
            return Path().apply {
                projected.forEachIndexed { i, p ->
                    val x = p.x * size.width
                    val y = p.y * size.height
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
        }
        fun p(x: Float, y: Float, depth: Float = z) = CityProjection.Point(x, y, depth)
        fun face(c: Color, vararg points: CityProjection.Point, outline: Boolean = false) {
            path(*points)?.let { shape ->
                drawPath(shape, c)
                if (outline) drawPath(shape, edge.copy(alpha = .46f), style = Stroke(width = 1.dp.toPx()))
            }
        }
        fun stroke(c: Color, a: CityProjection.Point, b: CityProjection.Point, width: Float = 1f) {
            val pa = CityProjection.point(a, view) ?: return
            val pb = CityProjection.point(b, view) ?: return
            drawLine(c, Offset(pa.x * size.width, pa.y * size.height), Offset(pb.x * size.width, pb.y * size.height), strokeWidth = width.dp.toPx())
        }
        fun pane(x0: Float, y0: Float, x1: Float, y1: Float, depth: Float, c: Color) {
            face(c, p(x0,y0,depth),p(x1,y0,depth),p(x1,y1,depth),p(x0,y1,depth))
        }
        fun arc(cx: Float, cy: Float, rx: Float, ry: Float, depth: Float, c: Color, start: Float, end: Float) {
            var prev = p(cx + cos(start) * rx, cy + sin(start) * ry, depth)
            repeat(18) { n ->
                val t = start + (end - start) * (n + 1) / 18
                val next = p(cx + cos(t) * rx, cy + sin(t) * ry, depth)
                stroke(c, prev, next)
                prev = next
            }
        }
        val pi = Math.PI.toFloat()
        // Far lane and pavement run back to the photograph, fixing the street's vanishing depth.
        face(Color(0xFF20263D), p(-3.5f,.54f,groundZ),p(4f,.54f,groundZ),p(4f,.95f,.80f),p(-3.5f,.95f,.80f))
        listOf(-1.85f,-.2f,1.5f,3.3f).forEach { x ->
            stroke(edge.copy(alpha = .32f),p(x,.96f,.80f),p(x*.54f+.25f,.55f,groundZ))
        }
        // Middle: opaque landmark faces and side returns, laid out along the same street.
        mid.indices.sortedByDescending { i -> CityProjection.point(p(mid[i], .25f, z), view)?.depth ?: 0f }.forEach { i ->
            val x = mid[i]
            val w = .30f
            val top = if (i == 0) -.32f else if (i == 2) -.11f else -.18f
            val bottom = .58f
            val returnDepth = z + .36f
            face(shadow, p(x+w,top,z),p(x+w+.05f,top+.02f,returnDepth),p(x+w+.05f,bottom,returnDepth),p(x+w,bottom,z), outline=true)
            pane(x-w,top,x+w,bottom,z,skyStone)
            face(violet, p(x-w-.06f,top+.02f,z),p(x+.01f,top-.16f,z),p(x+w+.06f,top+.02f,z), outline=true)
            val front = z - .012f
            when(i) {
                0 -> { // Heute: clock in the square's tower.
                    arc(x,.04f,.091f,.091f,front,gold,0f,2*pi)
                    stroke(gold,p(x,.04f,front),p(x,.009f,front),1.45f)
                    stroke(gold,p(x,.04f,front),p(x+.043f,.061f,front),1.45f)
                    pane(x-.07f,.31f,x+.07f,.58f,front,shadow)
                }
                1 -> { // Entdecken: the ringed alley arch.
                    pane(x-.15f,.21f,x+.15f,.58f,front,shadow)
                    arc(x,.21f,.15f,.15f,front,gold,pi,2*pi)
                    arc(x,.21f,.19f,.19f,front,edge,pi,2*pi)
                }
                2 -> { // Studio: a bank of three lit rehearsal windows.
                    (-1..1).forEach { n ->
                        val q=x+n*.16f
                        pane(q-.052f,.09f,q+.052f,.35f,front,violet)
                        stroke(gold,p(q,.10f,front),p(q,.34f,front))
                        stroke(gold,p(q-.045f,.24f,front),p(q+.045f,.24f,front))
                    }
                }
                3 -> { // Bibliothek: the shelves visible through one wide opening.
                    pane(x-.21f,.10f,x+.21f,.44f,front,shadow)
                    listOf(.20f,.30f,.40f).forEach { y -> stroke(gold,p(x-.205f,y,front),p(x+.205f,y,front)) }
                    (-3..3).forEach { n -> stroke(violet,p(x+n*.051f,.22f,front),p(x+n*.051f,.28f,front),3f) }
                }
                4 -> { // Profil: quiet balcony and an oval inset.
                    arc(x,.10f,.110f,.143f,front,gold,0f,2*pi)
                    stroke(edge,p(x-.23f,.37f,front),p(x+.23f,.37f,front),2f)
                    (-2..2).forEach { n -> stroke(edge,p(x+n*.079f,.37f,front),p(x+n*.079f,.51f,front)) }
                }
                else -> { // Lesesaal: the tall double doors lead to the reading room.
                    pane(x-.17f,.115f,x+.17f,.59f,front,shadow)
                    arc(x,.115f,.17f,.128f,front,gold,pi,2*pi)
                    stroke(gold,p(x,.10f,front),p(x,.59f,front))
                }
            }
        }
        // Nearest plane: opaque arcade piers have visible returns and occlude the doors during a pan.
        listOf(-1.95f,-1.05f,-.18f,.65f,1.50f,2.37f,3.20f).forEach { x ->
            val front=.77f; val back=1.01f; val w=.039f
            pane(x-w,-.52f,x+w,.82f,front,Color(0xFF171B31))
            face(Color(0xFF31384E),p(x+w,-.52f,front),p(x+w+.026f,-.46f,back),p(x+w+.026f,.82f,back),p(x+w,.82f,front))
            stroke(edge.copy(alpha=.55f),p(x+w,-.52f,front),p(x+w,.82f,front))
        }
    }
}
