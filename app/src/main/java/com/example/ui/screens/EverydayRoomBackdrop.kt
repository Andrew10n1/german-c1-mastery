package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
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
internal fun EverydayRoomBackdrop(chapter: Float, modifier: Modifier = Modifier, photo: Int? = null, content: @Composable () -> Unit) {
    val city = LocalEditorialCityFrame.current
    val move = LocalSonareReveal.current && !renderAnimationsStatic
    val depth = animateFloatAsState(chapter, tween(if (move) 440 else 0, easing = SonareMotion.EaseEnter), label = "sonare_everyday_chapter")
    ImmersiveBackdrop(SkillAccent.Sprechen, modifier, decor = HeroDecor.Dots) {
        Box(Modifier.fillMaxSize()) {
            if (city != null) EditorialCityWindow(city, Modifier.fillMaxWidth().height(254.dp), ink = Immersive.Base,
                grade = .64f, exposeWitnessTag = false, chapterDepth = depth)
            if (photo != null) {
                val compact = LocalDensity.current.fontScale > 1.2f
                val h = if (compact) 150.dp else 212.dp
                Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 54.dp, start = 11.dp, end = 11.dp)) {
                    SonareCinematicBay(depth, h, if (compact) .55f else .80f, photoRes = photo,
                        surfaceTag = "lebenstag_editorial_window", textLegibilityFade = .92f)
                }
            }
            content()
        }
    }
}
