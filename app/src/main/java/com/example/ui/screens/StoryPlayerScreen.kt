package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.renderAnimationsStatic
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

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

    if (scenes.isEmpty()) {
        StoryPendingFrame("Diese Geschichte wird gerade vorbereitet.", "story_empty", onClose, modifier)
        return
    }
    BackHandler { onClose() }
    val camera = LocalEditorialCityFrame.current
    val live = LocalSonareReveal.current && !renderAnimationsStatic
    val chapter = remember(pagerState, scenes.size, live) {
        derivedStateOf {
            val offset = if (live) pagerState.currentPageOffsetFraction else 0f
            ((pagerState.currentPage + offset) / (scenes.size - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
        }
    }
    Box(modifier = modifier.fillMaxSize().background(palette.canvasBg).testTag("story_player")) {
        if (camera != null) {
            EditorialCityWindow(camera, Modifier.fillMaxWidth().height(420.dp), ink = palette.canvasBg,
                grade = .37f, exposeWitnessTag = false, chapterDepth = chapter)
        } else StoryAurora()
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val parallax: () -> Float = { if (live) (pagerState.currentPage - page + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f) else 0f }
            when (val scene = scenes[page]) {
                is StoryScene.Narration -> FullBleedSceneView(
                    scene = scene,
                    isAudioPlaying = isAudioPlaying,
                    onToggleAudio = { onToggleAudio(scene) },
                    onWordTapped = onWordTapped,
                    playbackPositionMs = playbackPositionMs,
                    playbackDurationMs = playbackDurationMs,
                    activeLineIndex = activeLineIndex,
                    onAdvanceLine = onAdvanceLine,
                    hostProvidesBackdrop = true,
                    backgroundTravel = if (live) parallax else null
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
                            modifier = Modifier.fillMaxSize().storyPhotoTravel(if (live) parallax else null)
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

        // Immersion layer removed (29 Nov 2026, directive §1.6): the gold-mote
        // particle drift over narration scenes was decoration that competed
        // with the dialogue panel for attention. The story is the immersion.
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
                .statusBarsPadding()
                .padding(horizontal = DsSpace.md)
                .padding(top = DsSpace.md)
                .align(Alignment.TopCenter)
        ) {
            StoryClose(onClose)
            Row(
                horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                modifier = Modifier.weight(1f)
            ) {
                scenes.forEachIndexed { index, _ ->
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp),
                        color = when {
                            index < pagerState.currentPage -> palette.primaryAccent.copy(alpha = 0.55f)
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

/** Route loading/failed states keep exactly the same anchored close control as the pager. */
@Composable
internal fun StoryPendingFrame(title: String, tag: String, onClose: () -> Unit, modifier: Modifier = Modifier, note: String? = null) {
    val palette = LocalVibePalette.current
    BackHandler(onBack = onClose)
    Box(modifier.fillMaxSize().background(palette.canvasBg).testTag(tag)) {
        val camera = LocalEditorialCityFrame.current
        if (camera != null) EditorialCityWindow(camera, Modifier.fillMaxWidth().height(420.dp), ink = palette.canvasBg,
            grade = .46f, exposeWitnessTag = false)
        else StoryAurora()
        Column(Modifier.align(Alignment.Center).widthIn(max = 520.dp).padding(horizontal = 28.dp, vertical = 92.dp)
            .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = daylightSerif(33.sp), color = palette.textPrimary)
            if (note != null) Text(note, style = InsightBodyStyle, color = palette.textSecondary)
        }
        Box(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(top = DsSpace.md, start = DsSpace.md)) { StoryClose(onClose) }
    }
}

@Composable
private fun StoryClose(onClose: () -> Unit) {
    val palette = LocalVibePalette.current
    Surface(shape = CircleShape, color = palette.cardSurface.copy(alpha = .92f), onClick = onClose,
        modifier = Modifier.size(48.dp).testTag("story_close_btn")) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, contentDescription = "Schließen", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
        }
    }
}

/** Photo only: the hit targets and subtitles remain on their own plane. */
internal fun Modifier.storyPhotoTravel(travel: (() -> Float)?): Modifier = if (travel == null) this else graphicsLayer {
    scaleX = 1.13f
    scaleY = 1.13f
    translationY = .052f * size.height * travel()
}
