package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.Immersive
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareMotion
import com.example.ui.theme.renderAnimationsStatic

/** Decoration only. The terrace and sound object share route state, and never own a tap target. */
@Composable
internal fun SonareCinematicBay(
    chapter: State<Float>,
    height: Dp,
    theatreAlpha: Float,
    modifier: Modifier = Modifier,
    photoRes: Int? = DaylightPlaces.rothenburgGasse,
    surfaceTag: String? = null,
    textLegibilityFade: Float = 0f,
    privatePhoto: androidx.compose.ui.graphics.painter.Painter? = null,
) {
    val camera = LocalEditorialCityFrame.current
    val routeAngle = remember(camera) { derivedStateOf { (camera?.angle?.value ?: 0f) * .0174533f } }
    val flatAngle = remember { mutableFloatStateOf(0f) }
    val live = LocalSonareReveal.current && !renderAnimationsStatic
    val stageTag = surfaceTag?.let { Modifier.testTag(it) } ?: Modifier
    Box(modifier.fillMaxWidth().height(height).then(stageTag).graphicsLayer { alpha = theatreAlpha }
        .clip(RoundedCornerShape(25.dp)).background(Immersive.Base)) {
        if (privatePhoto != null || photoRes != null) Box(Modifier.align(Alignment.TopEnd)
            .fillMaxWidth(if (privatePhoto != null) 1f else .57f).fillMaxHeight(if (privatePhoto != null) 1f else .94f)
            .then(if (privatePhoto != null) Modifier.testTag("heute_private_stage_photo") else Modifier.padding(top = 12.dp, end = 12.dp))
            .clip(RoundedCornerShape(23.dp))
            .drawWithContent {
                val mask = .12f * (1f - chapter.value.coerceIn(0f, 1f))
                clipRect(left = size.width * mask) { this@drawWithContent.drawContent() }
            }) {
            Image(painter = privatePhoto ?: painterResource(requireNotNull(photoRes)), contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer {
                    val p = chapter.value
                    scaleX = 1.14f + p*.07f
                    scaleY = scaleX
                    translationX = (-.055f + .09f*p) * size.width
                    alpha = if (privatePhoto != null) .88f else .48f
                })
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to Immersive.Base.copy(alpha = if (privatePhoto != null) .28f else .10f),
                .50f to Immersive.Base.copy(alpha = if (privatePhoto != null) .61f else .30f),
                1f to Immersive.Base)))
        }
        Canvas(Modifier.fillMaxSize()) {
            val progress = chapter.value
            val ink = Color(0xFFC1ACE8)
            val start = size.height*.22f
            val end = size.height*.68f
            val x = 10.dp.toPx()
            drawLine(ink.copy(alpha = .22f), Offset(x,start), Offset(x,end), strokeWidth = 1.dp.toPx())
            drawCircle(ink.copy(alpha = .72f), 2.dp.toPx(), Offset(x,start+(end-start)*progress))
            drawLine(ink.copy(alpha = .17f), Offset(x,size.height*.8f), Offset(size.width*.94f,size.height*.8f),
                strokeWidth = .7.dp.toPx())
        }
        SonareSoundStage(if (live) routeAngle else flatAngle, chapter,
            if (privatePhoto != null) Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(.69f)
            else Modifier.fillMaxSize())
        if (textLegibilityFade > 0f) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                .29f to Color.Transparent,
                .57f to Immersive.Base.copy(alpha = textLegibilityFade * .53f),
                .90f to Immersive.Base.copy(alpha = textLegibilityFade),
                1f to Immersive.Base
            )))
        }
    }
}

@Composable
internal fun rememberSonareCinematicChapter(target: Float): State<Float> {
    val motion = LocalSonareReveal.current && !renderAnimationsStatic
    return animateFloatAsState(targetValue = target, animationSpec = tween(if (motion) 510 else 0, easing = SonareMotion.EaseEnter),
        label = "sonare_cinematic_edit")
}
