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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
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
    modifier: Modifier = Modifier,
    isAudioLoading: Boolean = false,
    onPageLeaving: (() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    val pagerState = rememberPagerState(pageCount = { scenes.size })

    val scope = rememberCoroutineScope()
    val activePage = pagerState.settledPage
    LaunchedEffect(activePage, scenes) { scenes.getOrNull(activePage)?.let(onSceneActive) }
    LaunchedEffect(pagerState.isScrollInProgress) { if (pagerState.isScrollInProgress) onPageLeaving?.invoke() }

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
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.md, vertical = DsSpace.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                StoryClose(onClose)
                Row(Modifier.weight(1f).semantics { contentDescription = "Szene ${activePage + 1} von ${scenes.size}" },
                    horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    scenes.forEachIndexed { index, _ ->
                        Surface(shape = RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp),
                            color = when {
                                index < activePage -> palette.primaryAccent.copy(alpha = .55f)
                                index == activePage -> palette.primaryAccent
                                else -> palette.textSecondary.copy(alpha = .3f)
                            }, modifier = Modifier.weight(1f).height(4.dp).testTag("story_segment_$index")) {}
                    }
                }
                if (scenes.size > 1) {
                    StoryPageArrow(previous = true, enabled = activePage > 0 && !pagerState.isScrollInProgress) {
                        scope.launch { pagerState.animateScrollToPage(activePage - 1) }
                    }
                    StoryPageArrow(previous = false, enabled = activePage < scenes.lastIndex && !pagerState.isScrollInProgress) {
                        scope.launch { pagerState.animateScrollToPage(activePage + 1) }
                    }
                }
            }
            if (audioError != null) {
                Surface(color = palette.cardSurface, shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.md).testTag("story_audio_error")) {
                    Text(audioError, style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = palette.warningRed, maxLines = 4, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp).semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
            VerticalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth(), key = { scenes[it].id }) { page ->
                val current = page == activePage
                val parallax: () -> Float = { if (live) (pagerState.currentPage - page + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f) else 0f }
                when (val scene = scenes[page]) {
                    is StoryScene.Narration -> FullBleedSceneView(
                        scene = scene,
                        isAudioPlaying = current && isAudioPlaying,
                        isAudioLoading = current && isAudioLoading,
                        onToggleAudio = { onToggleAudio(scene) },
                        onWordTapped = onWordTapped,
                        playbackPositionMs = if (current) playbackPositionMs else 0,
                        playbackDurationMs = if (current) playbackDurationMs else 0,
                        activeLineIndex = if (current) activeLineIndex else 0,
                        onAdvanceLine = onAdvanceLine.takeIf { current },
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
                            isAudioPlaying = current && isAudioPlaying,
                            isAudioLoading = current && isAudioLoading,
                            onListenAgain = { onToggleAudio(scene) },
                            onWordTapped = onWordTapped,
                            modifier = Modifier.align(Alignment.BottomStart)
                        )
                    }
                    is StoryScene.BranchPrompt -> Box(modifier = Modifier.fillMaxSize()) {
                        BranchSceneContent(
                            scene = scene,
                            onWordTapped = onWordTapped,
                            modifier = Modifier.align(Alignment.BottomStart)
                        )
                    }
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
internal fun StoryPendingFrame(title: String, tag: String, onClose: () -> Unit, modifier: Modifier = Modifier,
    note: String? = null, onRetry: (() -> Unit)? = null) {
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
            if (onRetry != null) com.example.ui.ds.AppButton("Erneut laden", onRetry,
                style = com.example.ui.ds.AppButtonStyle.Secondary, tag = "story_retry")
        }
        Box(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(top = DsSpace.md, start = DsSpace.md)) { StoryClose(onClose) }
    }
}

@Composable
private fun StoryPageArrow(previous: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalVibePalette.current
    Surface(shape = CircleShape, color = palette.cardSurface.copy(alpha = .92f), onClick = onClick,
        enabled = enabled, modifier = Modifier.size(48.dp).testTag(if (previous) "story_prev_page" else "story_next_page")) {
        Box(contentAlignment = Alignment.Center) {
            Icon(if (previous) Icons.AutoMirrored.Rounded.ArrowBack else Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = if (previous) "Vorherige Szene" else "Nächste Szene",
                tint = palette.textPrimary.copy(alpha = if (enabled) 1f else .4f), modifier = Modifier.size(19.dp))
        }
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
