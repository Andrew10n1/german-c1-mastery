package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.ui.ds.Immersive
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareMotion
import com.example.ui.ds.pressScale
import com.example.ui.theme.renderAnimationsStatic

/** Local tools are a close-up of the same city scene, with Back/sections outside the scroll. */
@Composable
internal fun EditorialCoachStudio(
    modifier: Modifier,
    chapter: Float,
    backTag: String,
    onBack: () -> Unit,
    fixedControls: (@Composable () -> Unit)? = null,
    depthOnScroll: Boolean = false,
    useSoundMark: Boolean = false,
    fixedSideControl: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val camera = LocalEditorialCityFrame.current
    val animate = LocalSonareReveal.current && !renderAnimationsStatic
    val reading = rememberScrollState()
    val hasMoved by remember(reading) { derivedStateOf { reading.value > 56 } }
    val compact = LocalDensity.current.fontScale > 1.25f
    val target = if (depthOnScroll && hasMoved) (chapter + if (useSoundMark) .13f else .33f).coerceAtMost(1f) else chapter
    val desiredGrade = when {
        depthOnScroll && hasMoved -> if (compact) .20f else .32f
        compact -> .43f
        else -> .56f
    }
    val artGrade by animateFloatAsState(desiredGrade, tween(if (animate) 250 else 0), label = "coach_ink_contrast")
    val focus = animateFloatAsState(target, tween(if (animate) 440 else 0, easing = SonareMotion.EaseEnter), label = "coach_workbench_focus")
    Box(modifier.fillMaxSize().background(Immersive.Base)) {
        if (useSoundMark) {
            SonareCinematicBay(focus, if (compact) 180.dp else 225.dp, theatreAlpha = artGrade,
                modifier = Modifier.align(Alignment.TopCenter).widthIn(max = 620.dp).statusBarsPadding()
                    .padding(top = 57.dp, start = 13.dp, end = 13.dp), textLegibilityFade = if (compact) .85f else .55f)
        } else if (camera != null) {
            EditorialCityWindow(camera, Modifier.fillMaxWidth().height(238.dp),
                ink = Immersive.Base, grade = .66f, exposeWitnessTag = false, chapterDepth = focus)
        }
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = 620.dp).fillMaxSize().statusBarsPadding()
                .imePadding().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                    .background(Immersive.Glass).pressScale(onBack).testTag(backTag), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White)
                }
                if (fixedSideControl != null) {
                    Spacer(Modifier.weight(1f))
                    fixedSideControl()
                }
            }
            fixedControls?.invoke()
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(reading).padding(bottom = 68.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
        }
    }
}
