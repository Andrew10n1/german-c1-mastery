package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** Noninteractive foreground. Controls are siblings; no test hit areas or labels are put on the sculpture. */
@Composable
internal fun SonareSoundStage(cameraAngle: State<Float>, progress: State<Float>, modifier: Modifier = Modifier) {
    val model = remember { SonareSoundGeometry.faces }
    val shader = remember { SoundStageShader(model.size) }
    Canvas(modifier) {
        if (size.minDimension <= 0f) return@Canvas
        val chapter = progress.value.coerceIn(0f, 1f)
        val motionAngle = cameraAngle.value
        val angle = (-.31f + 1.19f*chapter + motionAngle).coerceIn(-.79f,1.12f)
        val tilt = .13f - .24f*chapter
        val mid = Offset(size.width*(.53f+.15f*chapter), size.height*(.47f-.045f*chapter))
        val lens = SonareSoundGeometry.Camera(angle,tilt,.84f+.28f*chapter)
        val frame = size.minDimension * 1.38f
        val scale = size.minDimension
        drawCircle(brush = Brush.radialGradient(listOf(Color(0xFF8A68D1).copy(alpha=.16f), Color.Transparent), mid,
            radius = (scale*.56f).coerceAtLeast(1f)), center = mid, radius = scale*.56f)
        drawCircle(Color(0xFFBCA3EB).copy(alpha = .41f), center = mid, radius = scale*.31f,
            style = Stroke(width = .75.dp.toPx()))
        shader.prepare(model, lens)
        for (i in shader.order) {
            if (!shader.visible[i]) continue
            val p = shader.path
            val v = shader.quads[i]
            p.reset()
            p.moveTo(mid.x+v[0]*frame, mid.y+v[1]*frame)
            for (k in 1..3) p.lineTo(mid.x+v[k*2]*frame,mid.y+v[k*2+1]*frame)
            p.close()
            drawPath(p, shader.colors[i])
        }
    }
}

private class SoundStageShader(size: Int) {
    val path = Path()
    val quads = Array(size) { FloatArray(8) }
    val colors = Array(size) { Color.Transparent }
    val order = Array(size) { it }
    val visible = BooleanArray(size)
    private val depths = FloatArray(size)
    private val light = SonareSoundGeometry.Point(-.46f,-.56f,.69f).unit()
    private val reflect = SonareSoundGeometry.Point(-.59f,-.27f,.76f).unit()
    private val comparison = Comparator<Int> { a, b -> depths[a].compareTo(depths[b]) }

    fun prepare(shapes: List<SonareSoundGeometry.Face>, lens: SonareSoundGeometry.Camera) {
        val ca=cos(lens.angle);val sa=sin(lens.angle);val ct=cos(lens.tilt);val st=sin(lens.tilt)
        for (i in shapes.indices) {
            val face=shapes[i]
            val n=face.normal;val y=n.y*ct-n.z*st;val w=n.y*st+n.z*ct
            val nx=n.x*ca+w*sa;val nz=-n.x*sa+w*ca
            visible[i] = nz > -.04f
            if (!visible[i]) { depths[i] = Float.NEGATIVE_INFINITY; continue }
            val q=quads[i]
            fun project(p: SonareSoundGeometry.Point, j: Int): Float {
                val y=p.y*ct-p.z*st;val w=p.y*st+p.z*ct
                val x=p.x*ca+w*sa;val z=-p.x*sa+w*ca
                val k=lens.focal/(1.44f-z).coerceAtLeast(.40f)
                q[j]=x*k;q[j+1]=y*k
                return z
            }
            depths[i]=(project(face.a,0)+project(face.b,2)+project(face.c,4)+project(face.d,6))*.25f
            val beam=(nx*light.x+y*light.y+nz*light.z).coerceAtLeast(0f)
            val glint=(nx*reflect.x+y*reflect.y+nz*reflect.z).coerceAtLeast(0f)
            val spec=glint*glint*glint*glint*glint*glint
            colors[i]=Color((.075f+.31f*beam+.36f*spec).coerceAtMost(1f),
                (.082f+.29f*beam+.45f*spec).coerceAtMost(1f),(.19f+.43f*beam+.32f*spec).coerceAtMost(1f))
        }
        order.sortWith(comparison)
    }
}
