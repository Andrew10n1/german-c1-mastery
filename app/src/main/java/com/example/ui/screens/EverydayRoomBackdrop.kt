package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SonareMotion
import com.example.ui.theme.renderAnimationsStatic

/** Same street across listening, own sentences and day chapters. No text, mic or task semantics in the artwork. */
@Composable
internal fun EverydayRoomBackdrop(chapter: Float, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val city = LocalEditorialCityFrame.current
    val move = LocalSonareReveal.current && !renderAnimationsStatic
    val depth = animateFloatAsState(chapter, tween(if (move) 440 else 0, easing = SonareMotion.EaseEnter), label = "sonare_everyday_chapter")
    ImmersiveBackdrop(SkillAccent.Sprechen, modifier, decor = HeroDecor.Dots) {
        Box(Modifier.fillMaxSize()) {
            if (city != null) EditorialCityWindow(city, Modifier.fillMaxWidth().height(254.dp), ink = Immersive.Base,
                grade = .64f, exposeWitnessTag = false, chapterDepth = depth)
            content()
        }
    }
}
