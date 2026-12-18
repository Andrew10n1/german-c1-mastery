@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.ui.screens

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.LocalNavAnimatedVisibilityScope
import com.example.ui.ds.LocalSharedTransitionScope
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.SonareMotion
import com.example.ui.theme.renderAnimationsStatic

internal const val LISTENING_EDITORIAL_COVER = "sonare:explore:podcast-room-cover-v1"
internal const val EDITORIAL_HANDOFF_MS = 380

/** Art alone is continued. Screen contents, state, controls and metadata are not matched. */
@Composable
internal fun Modifier.listeningCoverHandoff(): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val destinationScope = LocalNavAnimatedVisibilityScope.current ?: return this
    if (renderAnimationsStatic || !LocalSonareReveal.current) return this
    return with(shared) {
        this@listeningCoverHandoff.sharedElement(
            rememberSharedContentState(LISTENING_EDITORIAL_COVER), destinationScope,
            boundsTransform = BoundsTransform { _, _ -> tween(EDITORIAL_HANDOFF_MS, easing = SonareMotion.EaseEnter) },
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(11.dp))
        )
    }
}

/** Keep the destination Back control above the travelling artwork. No touch target or placement changes. */
@Composable
internal fun Modifier.editorialChromeAboveArt(): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    if (renderAnimationsStatic || !LocalSonareReveal.current) return this
    return with(shared) { this@editorialChromeAboveArt.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 2f) }
}

/** Remains one node above the catalogue/detail content until the learner leaves the room. */
@Composable
internal fun PodcastRoomCover(isEpisode: Boolean, modifier: Modifier = Modifier) {
    val allowMotion = LocalSonareReveal.current && !renderAnimationsStatic
    val zoom by animateFloatAsState(if (isEpisode) 1.19f else 1.06f,
        tween(if (allowMotion) 320 else 0, easing = SonareMotion.EaseEnter), label = "episode_cover_crop")
    val horizontal by animateFloatAsState(if (isEpisode) 0.034f else 0f,
        tween(if (allowMotion) 320 else 0, easing = SonareMotion.EaseEnter), label = "episode_cover_focus")
    val angle by animateFloatAsState(if (isEpisode) -3.8f else 0f,
        tween(if (allowMotion) 320 else 0, easing = SonareMotion.EaseEnter), label = "episode_cover_camera")
    val camera = with(LocalDensity.current) { 1800.dp.toPx() }
    val height = if (LocalConfiguration.current.screenWidthDp <= 360) 88.dp else 120.dp
    Box(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).height(height)
        .listeningCoverHandoff().clip(RoundedCornerShape(11.dp)).testTag("podcast_editorial_room_art")) {
        Image(painterResource(DaylightPlaces.rothenburgGasse), contentDescription = null,
            alignment = BiasAlignment(0f, -0.2f), contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize().graphicsLayer {
                translationX = size.width * horizontal
                scaleX = zoom
                scaleY = zoom
                rotationY = angle
                cameraDistance = camera
            })
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            listOf(SbeColors.Canvas.copy(alpha = .06f), SbeColors.Canvas.copy(alpha = .42f)))))
    }
}
