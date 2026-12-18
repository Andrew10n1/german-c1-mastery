package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareHarbourLineArt
import com.example.ui.ds.SonareMotion
import com.example.ui.ds.SonareRooms
import com.example.ui.theme.renderAnimationsStatic

/** An existing harbor shape reappears in the mission; this is not a waveform or playback state. */
@Composable
internal fun EditorialListeningRoom(position: Float, onBack: () -> Unit, content: @Composable () -> Unit) {
    val animate = LocalSonareReveal.current && !renderAnimationsStatic
    val focus = animateFloatAsState(position.coerceIn(0f, 1f),
        tween(if (animate) 425 else 0, easing = SonareMotion.EaseEnter), label = "listening_harbour_camera")
    val cameraPx = with(LocalDensity.current) { 1900.dp.toPx() }
    EditorialPinnedPracticeRoom("listening_back_btn", onBack, artwork = {
        Box(Modifier.matchParentSize().statusBarsPadding().clipToBounds()) {
            EditorialDeskPlane(position, height = 200.dp, tint = SonareRooms.Hoeren.glow,
                witnessTag = "listening_harbour_desk")
            // Keep pitch and focus shifts on the original art, not the reader or audio controls.
            SonareHarbourLineArt(SonareRooms.Hoeren, modifier = Modifier.matchParentSize().testTag("listening_harbour_plane").graphicsLayer {
                val t = focus.value
                alpha = .40f - .24f * t
                translationX = size.width * (.02f - .13f * t)
                translationY = size.height * (-.44f - .10f * t)
                scaleX = 1f + .22f * t
                scaleY = .72f + .11f * t
                rotationY = -5f * t
                cameraDistance = cameraPx
            })
        }
    }, content = content)
}
