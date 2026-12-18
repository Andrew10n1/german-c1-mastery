package com.example.ui.screens

import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** One connected street with authored landmarks, rather than six full-bleed wallpapers. */
internal object CityArchitecture {
    private val edge = Color(0xFF505974)
    private val shadow = Color(0xFF11172D)
    private val gold = Color(0xFFB48358)
    private val mid = listOf(-1.42f, -.60f, .22f, 1.04f, 1.86f, 2.68f, 3.50f)

    /** One scratch buffer per viewport, reused for all visible prints on the UI draw thread. */
    internal class PlateWarp {
        val transform = Matrix()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val source = FloatArray(8)
        val target = FloatArray(8)
    }

    fun DrawScope.draw(view: CityProjection.View, plates: List<ImageBitmap?>, scratch: PlateWarp) {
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
            fun onRail(t: Float, y: Float, inset: Float = 0f) =
                p(left + (right - left) * t, y, leftZ + (rightZ - leftZ) * t + inset)
            val plate = arrayOf(onRail(0f, top), onRail(1f, top), onRail(1f, bottom), onRail(0f, bottom))
            // The print is mounted in a small physical frame. Two feet and a sill reach the floor grid.
            val sill = .73f
            face(shadow, onRail(.04f,bottom,.035f),onRail(.96f,bottom,.035f),onRail(.96f,sill,.15f),onRail(.04f,sill,.15f))
            for (foot in listOf(.19f, .81f)) {
                face(Color(0xFF303347), onRail(foot-.022f,bottom,.07f),onRail(foot+.022f,bottom,.07f),
                    onRail(foot+.022f,sill+.045f,.1f),onRail(foot-.022f,sill+.045f,.1f))
            }
            face(shadow,plate[1],onRail(1f,top+.014f,.15f),onRail(1f,bottom,.15f),plate[2])
            face(Color(0xFF262B43), *plate, outline = true)
            val insetL = .027f
            val insetR = .973f
            val insetTop = top + .026f
            val insetBottom = bottom - .044f
            val glass = arrayOf(onRail(insetL,insetTop),onRail(insetR,insetTop),onRail(insetR,insetBottom),onRail(insetL,insetBottom))
            val image = plates.getOrNull(i)
            val clip = path(*glass)
            if (image != null && clip != null) {
                val corners = glass.mapNotNull { CityProjection.point(it, view) }
                val outerLeft = corners.minOf { it.x } * size.width
                val outerRight = corners.maxOf { it.x } * size.width
                val outerTop = corners.minOf { it.y } * size.height
                val outerBottom = corners.maxOf { it.y } * size.height
                if (outerRight > 0 && outerLeft < size.width && outerBottom > 0 && outerTop < size.height) {
                    // A projective transform maps the crop to all four projected corners at once.
                    // Photos now share the actual perspective of the mounts without band seams.
                    val aspect = ((right - left) * size.width / ((insetBottom - insetTop) * size.height).coerceAtLeast(1f)).coerceAtLeast(.1f)
                    val cropW = minOf(image.width, (image.height * aspect).roundToInt().coerceAtLeast(1))
                    val cropH = minOf(image.height, (image.width / aspect).roundToInt().coerceAtLeast(1))
                    val x0 = (image.width - cropW) * .5f
                    val x1 = x0 + cropW
                    val y0 = (image.height - cropH) / 3f
                    val y1 = y0 + cropH
                    scratch.source[0]=x0; scratch.source[1]=y0; scratch.source[2]=x1; scratch.source[3]=y0
                    scratch.source[4]=x1; scratch.source[5]=y1; scratch.source[6]=x0; scratch.source[7]=y1
                    corners.forEachIndexed { index, corner ->
                        scratch.target[2*index] = corner.x * size.width
                        scratch.target[2*index+1] = corner.y * size.height
                    }
                    if (scratch.transform.setPolyToPoly(scratch.source, 0, scratch.target, 0, 4)) {
                        clipPath(clip) {
                            drawIntoCanvas { canvas -> canvas.nativeCanvas.drawBitmap(image.asAndroidBitmap(), scratch.transform, scratch.paint) }
                        }
                    }
                }
                drawPath(clip, Color(0xFF080B21).copy(alpha = .13f))
            }
            stroke(edge.copy(alpha=.68f), onRail(0f,top),onRail(1f,top),1.20f)
            stroke(gold.copy(alpha=.42f),onRail(.035f,bottom-.020f),onRail(.965f,bottom-.020f),1.1f)
            stroke(edge.copy(alpha=.40f),onRail(.15f,sill+.044f,.1f),onRail(.85f,sill+.044f,.1f))
        }
        // Nearest plane: opaque arcade piers have visible returns and occlude the doors during a pan.
        listOf(-1.95f,-1.05f,-.18f,.65f,1.50f,2.37f,3.20f,4.02f).forEach { x ->
            val front=.77f; val back=1.01f; val w=.036f
            pane(x-w,-.52f,x+w,.82f,front,Color(0xFF20263B))
            face(Color(0xFF31384E),p(x+w,-.52f,front),p(x+w+.026f,-.46f,back),p(x+w+.026f,.82f,back),p(x+w,.82f,front))
            stroke(edge.copy(alpha=.44f),p(x+w,-.52f,front),p(x+w,.82f,front))
        }
    }
}
