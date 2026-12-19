package com.example.ui.screens

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.ds.LocalEditorialWorldBackdropSlot
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareMotion
import com.example.ui.ds.SonareRooms
import com.example.ui.ds.SonareVoiceOrb
import com.example.ui.theme.renderAnimationsStatic

internal enum class VoiceRoomChapter { HOME, PRESENTATION, PARTNER, CONVERSATION }
private fun VoiceRoomChapter.lateral(): Float = when (this) {
    VoiceRoomChapter.HOME -> 0f
    VoiceRoomChapter.PRESENTATION -> .22f
    VoiceRoomChapter.PARTNER -> -.22f
    VoiceRoomChapter.CONVERSATION -> .18f
}
private data class VoiceRoomPose(val chapter: VoiceRoomChapter, val focus: Float)
private val LocalVoiceArtworkFocus = staticCompositionLocalOf<((Float) -> Unit)?> { null }

/** The orb is recognition of the room, not an indication that the microphone is listening. */
@Composable
internal fun EditorialVoiceRoom(chapter: VoiceRoomChapter, homeScrollPx: () -> Int = { 0 }, content: @Composable () -> Unit) {
    val close = remember { mutableStateOf(0f) }
    val motion = LocalSonareReveal.current && !renderAnimationsStatic
    val scene = updateTransition(VoiceRoomPose(chapter, close.value), label = "speaking_room_camera")
    val timing = tween<Float>(if (motion) 460 else 0, easing = SonareMotion.EaseEnter)
    val x = scene.animateFloat({ timing }, label = "speaking_room_lateral") { it.chapter.lateral() - it.focus * .048f }
    val y = scene.animateFloat({ timing }, label = "speaking_room_vertical") {
        if (it.chapter == VoiceRoomChapter.HOME) .25f else .09f - .18f * it.focus
    }
    val scale = scene.animateFloat({ timing }, label = "speaking_room_depth") {
        if (it.chapter == VoiceRoomChapter.HOME) 1f else .74f - .36f * it.focus
    }
    val grade = scene.animateFloat({ timing }, label = "speaking_room_grade") {
        if (it.chapter == VoiceRoomChapter.HOME) .83f else .45f - .25f * it.focus
    }
    val homeWeight = scene.animateFloat({ timing }, label = "speaking_home_scroll_weight") {
        if (it.chapter == VoiceRoomChapter.HOME) 1f else 0f
    }
    val scrollRange = with(LocalDensity.current) { 245.dp.toPx() }
    val camera = with(LocalDensity.current) { 1900.dp.toPx() }
    val backdrop: @Composable (Modifier, Color) -> Unit = { window, _ ->
        Box(window.clipToBounds().testTag("sonare_speaking_room_art")) {
            SonareVoiceOrb(SonareRooms.Sprechen, active = false, modifier = Modifier.matchParentSize().graphicsLayer {
                val scrolled = (homeScrollPx() / scrollRange.coerceAtLeast(1f)).coerceIn(0f, 1f) * homeWeight.value
                alpha = grade.value * (1f - .69f * scrolled)
                translationX = size.width * (x.value + .23f * scrolled)
                translationY = size.height * (y.value - .29f * scrolled)
                scaleX = scale.value * (1f - .41f * scrolled)
                scaleY = scaleX
                rotationY = 15f * x.value
                cameraDistance = camera
            })
        }
    }
    val focus: (Float) -> Unit = remember { { amount -> close.value = amount } }
    CompositionLocalProvider(LocalEditorialWorldBackdropSlot provides backdrop, LocalVoiceArtworkFocus provides focus, content = content)
}

/** Mounting an actual preparation panel moves the artwork, not the input or any assessment. */
@Composable
internal fun FocusVoiceRoomArtwork() = FocusVoiceRoomArtwork(.78f)

/** Each visible part of a rehearsal has a different camera mark. It is not a level meter. */
@Composable
internal fun FocusVoiceRoomArtwork(position: Float) {
    val focus = LocalVoiceArtworkFocus.current
    androidx.compose.runtime.SideEffect { focus?.invoke(position.coerceIn(0f, 1f)) }
    DisposableEffect(focus) {
        onDispose { focus?.invoke(0f) }
    }
}
