package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** One connected street with authored landmarks, rather than six full-bleed wallpapers. */
internal object CityArchitecture {
    private val edge = Color(0xFF505974)
    private val shadow = Color(0xFF11172D)
    private val gold = Color(0xFFB48358)
    private val mid = listOf(-1.42f, -.60f, .22f, 1.04f, 1.86f, 2.68f, 3.50f)

    fun DrawScope.draw(view: CityProjection.View, plates: List<ImageBitmap?>) {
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
        // Far lane and pavement run back to the photograph, fixing the street's vanishing depth.
        face(Color(0xFF20263D), p(-3.5f,.54f,groundZ),p(5f,.54f,groundZ),p(5f,.95f,.80f),p(-3.5f,.95f,.80f))
        listOf(-1.85f,-.2f,1.5f,3.3f).forEach { x ->
            stroke(edge.copy(alpha = .32f),p(x,.96f,.80f),p(x*.54f+.25f,.55f,groundZ))
        }
        // Middle is a procession of framed editorial photographs. Their solid side returns and real
        // foreground piers preserve occlusion, but the scene reads as Sonare artwork, not drawn houses.
        mid.indices.sortedByDescending { i -> CityProjection.point(p(mid[i], .25f, z), view)?.depth ?: 0f }.forEach { i ->
            val x = mid[i]
            val w = .39f
            val top = -.31f + (i % 2) * .035f
            val bottom = .65f
            val wing = if (i % 2 == 0) .14f else -.14f
            val leftZ = z - wing
            val rightZ = z + wing
            val left = x - w
            val right = x + w
            val glass = listOf(p(left,top,leftZ),p(right,top,rightZ),p(right,bottom,rightZ),p(left,bottom,leftZ))
            face(shadow,p(right,top,rightZ),p(right+.035f,top+.015f,rightZ+.26f),
                p(right+.035f,bottom,rightZ+.26f),p(right,bottom,rightZ))
            face(Color(0xFF121A31), *glass.toTypedArray())
            val image = plates.getOrNull(i)
            val clip = path(*glass.toTypedArray())
            if (image != null && clip != null) {
                val corners = glass.mapNotNull { CityProjection.point(it, view) }
                val x0 = (corners.minOf { it.x } * size.width).roundToInt()
                val x1 = (corners.maxOf { it.x } * size.width).roundToInt()
                val y0 = (corners.minOf { it.y } * size.height).roundToInt()
                val y1 = (corners.maxOf { it.y } * size.height).roundToInt()
                val width = (x1 - x0).coerceAtLeast(1)
                val height = (y1 - y0).coerceAtLeast(1)
                if (x1 > 0 && x0 < size.width && y1 > 0 && y0 < size.height) {
                    val windowAspect = width.toFloat()/height
                    val sourceAspect = image.width.toFloat()/image.height
                    val cropW = if (sourceAspect > windowAspect) (image.height * windowAspect).roundToInt().coerceIn(1,image.width) else image.width
                    val cropH = if (sourceAspect < windowAspect) (image.width / windowAspect).roundToInt().coerceIn(1,image.height) else image.height
                    clipPath(clip) {
                        drawImage(image, srcOffset = IntOffset((image.width-cropW)/2,(image.height-cropH)/3),
                            srcSize = IntSize(cropW,cropH), dstOffset = IntOffset(x0,y0), dstSize = IntSize(width,height), alpha=.91f)
                    }
                }
                drawPath(clip, Color(0xFF07091C).copy(alpha = .22f))
                drawPath(clip, gold.copy(alpha = .63f), style = Stroke(width = 1.dp.toPx()))
            }
            // A narrow metal foot establishes the print as a mid-scene object rather than wallpaper.
            stroke(edge, p(left,bottom,leftZ),p(right,bottom,rightZ),1.35f)
            stroke(gold.copy(alpha=.44f), p(x-.10f,bottom+.037f,z),p(x+.10f,bottom+.037f,z))
        }
        // Nearest plane: opaque arcade piers have visible returns and occlude the doors during a pan.
        listOf(-1.95f,-1.05f,-.18f,.65f,1.50f,2.37f,3.20f,4.02f).forEach { x ->
            val front=.77f; val back=1.01f; val w=.039f
            pane(x-w,-.52f,x+w,.82f,front,Color(0xFF171B31))
            face(Color(0xFF31384E),p(x+w,-.52f,front),p(x+w+.026f,-.46f,back),p(x+w+.026f,.82f,back),p(x+w,.82f,front))
            stroke(edge.copy(alpha=.55f),p(x+w,-.52f,front),p(x+w,.82f,front))
        }
    }
}
