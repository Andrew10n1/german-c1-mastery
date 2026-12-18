package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.LocalEditorialWorldBackdropSlot
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SonareMotion
import com.example.ui.theme.renderAnimationsStatic

/** Keep the room mounted. Only lean the lens forward when a real catalogue item is opened. */
@Composable
internal fun EditorialCatalogueInterior(
    accent: SkillAccent,
    position: Float,
    content: @Composable () -> Unit
) {
    val frame = LocalEditorialCityFrame.current
    val canMove = LocalSonareReveal.current && !renderAnimationsStatic
    val shot = animateFloatAsState(position.coerceIn(0f, 1f),
        tween(if (canMove) 420 else 0, easing = SonareMotion.EaseEnter), label = "catalogue_chapter_depth")
    val scene: (@Composable (Modifier, Color) -> Unit)? = if (frame == null) null else { modifier, ink ->
        EditorialCityWindow(frame, modifier, ink = ink, grade = .72f, exposeWitnessTag = false, chapterDepth = shot)
    }
    CompositionLocalProvider(LocalEditorialWorldBackdropSlot provides scene) {
        ImmersiveBackdrop(accent, decor = HeroDecor.Dots, content = content)
    }
}
