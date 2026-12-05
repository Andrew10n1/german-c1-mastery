package com.example.ui.ds

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared empty / error / loading scenes (4 Dec 2026, worker 4; UNCOMPILED). New file, touches no
 * existing composable. One signature scene per state on the Immersive backdrop, one line of text,
 * one action. Colours come from SkillAccent and Immersive only: no gold, amber, orange, no mascot.
 */
private val StateBody = TextStyle(fontFamily = InterDaylightFamily, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 26.sp)

/** Empty or error screen: scene on top, serif title, one line, optional single action. */
@Composable
fun ImmersiveStateScreen(
    scene: SceneKind,
    accent: SkillAccent,
    title: String,
    body: String,
    tag: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    actionTag: String = "${tag}_action",
    decor: HeroDecor = HeroDecor.Dots
) {
    ImmersiveBackdrop(accent, modifier.testTag(tag), decor) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            SkillScene(scene, accent, Modifier.size(240.dp).testTag("${tag}_scene"))
            Spacer(Modifier.height(28.dp))
            Text(
                title,
                style = daylightSerif(36.sp).copy(fontWeight = FontWeight.Black, lineHeight = 40.sp),
                color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.testTag("${tag}_title")
            )
            Spacer(Modifier.height(12.dp))
            Text(body, style = StateBody, color = Color.White.copy(alpha = 0.86f), textAlign = TextAlign.Center, modifier = Modifier.testTag("${tag}_body"))
            if (actionText != null && onAction != null) {
                Spacer(Modifier.height(32.dp))
                ImmersiveButton(actionText, onAction, actionTag, accent = accent)
            }
        }
    }
}

/** Loading scene: breathing sound rings and a shimmer bar. [label] is optional (default no copy). */
@Composable
fun ImmersiveLoading(accent: SkillAccent, tag: String, modifier: Modifier = Modifier, label: String? = null) {
    val t = rememberInfiniteTransition(label = "immersive_loading")
    val breathe by t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "breathe")
    val sweep by t.animateFloat(-0.4f, 1.4f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "sweep")
    ImmersiveBackdrop(accent, modifier.testTag(tag), HeroDecor.Waves) {
        Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(200.dp).alpha(breathe)) {
                SoundRings(accent, Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.linearGradient(listOf(Color.White, accent.glow)), radius = size.minDimension * 0.12f, center = Offset(size.width / 2, size.height / 2))
                    drawCircle(Color.White.copy(alpha = 0.5f), radius = size.minDimension * 0.19f, center = Offset(size.width / 2, size.height / 2), style = Stroke(2.dp.toPx()))
                }
            }
            Spacer(Modifier.height(28.dp))
            Box(Modifier.fillMaxWidth(0.5f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Immersive.Glass).testTag("${tag}_bar")) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width * 0.4f
                    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, accent.glow, Color.Transparent), startX = size.width * sweep, endX = size.width * sweep + w))
                }
            }
            if (label != null) {
                Spacer(Modifier.height(16.dp))
                Text(label, style = StateBody.copy(fontSize = 15.sp), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.testTag("${tag}_label"))
            }
        }
    }
}
