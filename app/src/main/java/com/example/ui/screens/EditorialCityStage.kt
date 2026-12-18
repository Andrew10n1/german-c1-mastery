package com.example.ui.screens

import android.graphics.BitmapFactory

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.LocalEditorialWorldBackdropSlot
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareMotion
import com.example.ui.theme.renderAnimationsStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class EditorialCityFrame(
    val x: State<Float>, val y: State<Float>, val scale: State<Float>, val angle: State<Float>,
    val walk: State<Float>, val gaze: State<Float>, val focal: State<Float>,
    val editionPlates: State<List<ImageBitmap?>>
)
internal val LocalEditorialCityFrame = staticCompositionLocalOf<EditorialCityFrame?> { null }

// Bundled Pexels photographs already listed in ASSET-LICENSES.md. Do not add remote image models.
private val cityPlateResources = listOf(
    DaylightPlaces.berlin, DaylightPlaces.rothenburg, DaylightPlaces.heidelberg,
    DaylightPlaces.hamburg, DaylightPlaces.heidelberg, DaylightPlaces.rothenburgGasse, DaylightPlaces.hamburg
)


/** One camera outside NavHost: interrupted route changes reframe from the current pose. */
@Composable
internal fun EditorialCityCameraHost(
    room: EditorialCityRoom,
    ordinaryWindow: Boolean = true,
    content: @Composable () -> Unit
) {
    val animate = LocalSonareReveal.current && !renderAnimationsStatic
    val camera = updateTransition(room, label = "sonare_city_camera")
    val duration = if (animate) 590 else 0
    val lens = tween<Float>(duration, easing = SonareMotion.EaseEnter)
    val axes = listOf(
        camera.animateFloat({ lens }, label = "city_camera_horizontal") { EditorialCityCamera.mark(it).x },
        camera.animateFloat({ lens }, label = "city_camera_vertical") { EditorialCityCamera.mark(it).y },
        camera.animateFloat({ lens }, label = "city_camera_depth") { EditorialCityCamera.mark(it).scale },
        camera.animateFloat({ lens }, label = "city_camera_angle") { EditorialCityCamera.mark(it).angle },
        camera.animateFloat({ lens }, label = "city_camera_walk") { EditorialCityCamera.mark(it).walk },
        camera.animateFloat({ lens }, label = "city_camera_gaze") { EditorialCityCamera.mark(it).gaze },
        camera.animateFloat({ lens }, label = "city_camera_focal") { EditorialCityCamera.mark(it).focal }
    )
    val resources = LocalContext.current.resources
    val plates = produceState<List<ImageBitmap?>>(emptyList(), resources) {
        value = withContext(Dispatchers.IO) {
            val decoded = cityPlateResources.distinct().associateWith { id ->
                BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply {
                    inSampleSize = 2
                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                })?.asImageBitmap()
            }
            cityPlateResources.map(decoded::get)
        }
    }
    val mark = remember(axes, plates) { EditorialCityFrame(axes[0], axes[1], axes[2], axes[3], axes[4], axes[5], axes[6], plates) }
    val backdrop: @Composable (Modifier, Color) -> Unit = { window, ink ->
        EditorialCityWindow(mark, window, ink = ink, grade = .78f, exposeWitnessTag = false)
    }
    CompositionLocalProvider(
        LocalEditorialCityFrame provides mark,
        LocalEditorialWorldBackdropSlot provides backdrop.takeIf { ordinaryWindow },
        content = content
    )
}

/** Three actual scene planes: original far photo, projected solid façades, and foreground arcade. */
@Composable
internal fun EditorialCityWindow(
    frame: EditorialCityFrame,
    modifier: Modifier,
    ink: Color = SbeColors.Canvas,
    grade: Float = .58f,
    exposeWitnessTag: Boolean = true,
    chapterDepth: State<Float>? = null
) {
    val cameraPx = with(LocalDensity.current) { 1850.dp.toPx() }
    val plateWarp = remember { CityArchitecture.PlateWarp() }
    val shadow = Brush.verticalGradient(0f to ink.copy(alpha = grade),
        .54f to ink.copy(alpha = grade.coerceAtLeast(.58f)), .86f to ink.copy(alpha = .93f), 1f to ink)
    val tag = if (exposeWitnessTag) Modifier.testTag("sonare_city_world_window") else Modifier
    Box(modifier.clipToBounds().then(tag)) {
        Image(
            painterResource(DaylightPlaces.rothenburgGasse), contentDescription = null,
            alignment = BiasAlignment(0f, -.20f), contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize().graphicsLayer {
                alpha = .54f
                translationX = size.width * (.55f * frame.x.value - .017f * frame.walk.value)
                translationY = size.height * frame.y.value
                val close = chapterDepth?.value ?: 0f
                scaleX = frame.scale.value + .04f * close
                scaleY = frame.scale.value + .04f * close
                rotationY = frame.angle.value
                cameraDistance = cameraPx
            }
        )
        Canvas(Modifier.matchParentSize()) {
            if (size.minDimension <= 0f) return@Canvas
            val close = chapterDepth?.value ?: 0f
            val view = CityProjection.View(frame.walk.value + .24f * close, -.025f + frame.y.value - .07f * close,
                frame.focal.value + .21f * close, frame.gaze.value - 6f * close)
            with(CityArchitecture) { draw(view, frame.editionPlates.value, plateWarp) }
            drawRect(shadow)
            val focus = Offset(size.width * (.74f - 1.5f * frame.x.value), size.height * (.17f + .46f * frame.y.value))
            drawRect(Brush.radialGradient(listOf(Color(0xFF9D8CFF).copy(alpha = .15f), Color.Transparent),
                center = focus, radius = size.width * .52f))
        }
    }
}
