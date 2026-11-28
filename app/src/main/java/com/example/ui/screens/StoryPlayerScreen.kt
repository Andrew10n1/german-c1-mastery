package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.WordLookupUiState
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.auroraWash
import com.example.ui.theme.particleDrift

/**
 * Hybrid player, story half (owner-approved Nov 22): narration, dialogue and
 * listening scenes play full-screen story-style - auto-starting scene + audio,
 * vertical swipe to advance, slim segmented bar on top, X to close. Exercise
 * beats keep the structured layout in SessionPlayerScreen.
 */
@Composable
fun StoryPlayerScreen(
    scenes: List<StoryScene>,
    isAudioPlaying: Boolean,
    wordLookupState: WordLookupUiState,
    playbackPositionMs: Int = 0,
    playbackDurationMs: Int = 0,
    activeLineIndex: Int = 0,
    audioError: String? = null,
    onAdvanceLine: (() -> Unit)? = null,
    onSceneActive: (StoryScene) -> Unit,
    onToggleAudio: (StoryScene) -> Unit,
    onWordTapped: (word: String, sentence: String) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val pagerState = rememberPagerState(pageCount = { scenes.size })

    LaunchedEffect(pagerState.currentPage) {
        scenes.getOrNull(pagerState.currentPage)?.let(onSceneActive)
    }

    BackHandler { onClose() }

    if (scenes.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().background(palette.canvasBg),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .auroraWash(base = palette.canvasBg, accent = palette.goldAccent, accentAlpha = 0.14f)
            )
            androidx.compose.material3.Text(
                text = "Diese Geschichte wird gerade vorbereitet.",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
        return
    }

    Box(modifier = modifier.fillMaxSize().background(palette.canvasBg).testTag("story_player")) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (val scene = scenes[page]) {
                is StoryScene.Narration -> FullBleedSceneView(
                    scene = scene,
                    isAudioPlaying = isAudioPlaying,
                    onToggleAudio = { onToggleAudio(scene) },
                    onWordTapped = onWordTapped,
                    playbackPositionMs = playbackPositionMs,
                    playbackDurationMs = playbackDurationMs,
                    activeLineIndex = activeLineIndex,
                    onAdvanceLine = onAdvanceLine
                )
                is StoryScene.SpeakPrompt -> Box(modifier = Modifier.fillMaxSize()) {
                    scene.imageUrl?.let {
                        coil.compose.AsyncImage(
                            model = it,
                            // Decorative scene art: the spoken sentence below
                            // carries the scene's meaning, and the StoryScene
                            // model carries no alt text for the image, so a
                            // description here would only add TalkBack noise.
                            // (28 Nov 2026, completion run, worker A — kept
                            // null deliberately, not a gap.)
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    0f to androidx.compose.ui.graphics.Color.Transparent,
                                    0.4f to androidx.compose.ui.graphics.Color.Transparent,
                                    1f to palette.canvasBg.copy(alpha = 0.94f)
                                )
                            )
                    )
                    SpeakSceneContent(
                        scene = scene,
                        isAudioPlaying = isAudioPlaying,
                        onListenAgain = { onToggleAudio(scene) },
                        onWordTapped = onWordTapped,
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                }
                is StoryScene.BranchPrompt -> Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .auroraWash(base = palette.canvasBg, accent = palette.primaryAccent, accentAlpha = 0.10f)
                    )
                    BranchSceneContent(
                        scene = scene,
                        onWordTapped = onWordTapped,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(top = 96.dp)
                    )
                }
            }
        }

        // Immersion layer: gold motes drift over narration scenes only.
        if (scenes.getOrNull(pagerState.currentPage) is StoryScene.Narration) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .particleDrift(color = palette.goldAccent, seed = 131 + pagerState.currentPage)
            )
        }

        if (audioError != null) {
            // 29 Nov 2026 (visual pass, worker E): the error sat bare over the
            // full-bleed scene photo — warningRed 2.98:1 worst-case (white
            // photo) vs 4.5:1. On the opaque cardSurface pill it is 5.69:1
            // (same opaque-pill precedent as VisualSessionBeat).
            Surface(
                color = palette.cardSurface,
                shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp, start = DsSpace.md, end = DsSpace.md)
            ) {
                androidx.compose.material3.Text(
                    text = audioError,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = palette.warningRed,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Top chrome: X + slim segmented scene bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.md)
                .padding(top = DsSpace.md)
                .align(Alignment.TopCenter)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.cardSurface.copy(alpha = 0.85f),
                onClick = onClose,
                // 28 Nov 2026 (completion run, worker A): 36dp -> 48dp, the
                // 48dp minimum touch target. The 18dp icon is unchanged; only
                // the hit area grows.
                modifier = Modifier.size(48.dp).testTag("story_close_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Schließen",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                modifier = Modifier.weight(1f)
            ) {
                scenes.forEachIndexed { index, _ ->
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp),
                        color = when {
                            index < pagerState.currentPage -> palette.primaryAccent
                            index == pagerState.currentPage -> palette.primaryAccent
                            else -> palette.textSecondary.copy(alpha = 0.3f)
                        },
                        modifier = Modifier.weight(1f).height(4.dp).testTag("story_segment_$index")
                    ) {}
                }
            }
        }

        WordMeaningSheet(
            state = wordLookupState,
            onSave = onSaveTappedWord,
            onDismiss = onDismissWordSheet
        )
    }
}
