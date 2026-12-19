package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.renderAnimationsStatic
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

/** A single story stage with independently paged reading and practice content. */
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
    if (scenes.isEmpty()) {
        StoryPendingFrame("Diese Geschichte wird gerade vorbereitet.", "story_empty", onClose, modifier)
        return
    }
    val pagerState = rememberPagerState(pageCount = { scenes.size })
    val scope = rememberCoroutineScope()
    val activePage = pagerState.settledPage.coerceIn(scenes.indices)
    val activeScene = scenes[activePage]
    val paging = pagerState.isScrollInProgress
    var departureSent by remember { mutableStateOf(false) }
    fun beginDeparture() {
        if (!departureSent) {
            departureSent = true
            onPageLeaving?.invoke()
        }
    }
    LaunchedEffect(paging, activeScene) {
        if (paging) beginDeparture() else departureSent = false
    }
    LaunchedEffect(activeScene) { onSceneActive(activeScene) }
    BackHandler(onBack = onClose)
    val live = LocalSonareReveal.current && !renderAnimationsStatic
    val chapter = remember(pagerState, scenes.size) {
        derivedStateOf {
            val page = pagerState.currentPage + pagerState.currentPageOffsetFraction
            (page / (scenes.size - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
        }
    }
    // Adapter routes reuse the same image across prompts. Keep that image mounted as part
    // of the stage. Custom callers with distinct page images keep their specific artwork.
    val roomPhoto = remember(scenes) { scenes.map { it.imageUrl }.distinct().singleOrNull() }
    fun moveTo(page: Int) {
        if (departureSent) return
        beginDeparture()
        scope.launch {
            if (live) pagerState.animateScrollToPage(page) else pagerState.scrollToPage(page)
        }
    }
    Box(modifier = modifier.fillMaxSize().background(palette.canvasBg).testTag("story_player")) {
        StoryStage(roomPhoto, if (live) chapter else null)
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
                            color = if (index == activePage) palette.primaryAccent else palette.textSecondary.copy(alpha = .3f),
                            modifier = Modifier.weight(1f).height(4.dp).testTag("story_segment_$index")) {}
                    }
                }
                if (scenes.size > 1) {
                    StoryPageArrow(previous = true, enabled = activePage > 0 && !paging) {
                        moveTo(activePage - 1)
                    }
                    StoryPageArrow(previous = false, enabled = activePage < scenes.lastIndex && !paging) {
                        moveTo(activePage + 1)
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize(), key = { scenes[it].id }) { page ->
                    val current = page == activePage && !paging
                    val scene = scenes[page]
                    val photo = scene.imageUrl.takeIf { roomPhoto == null && scene !is StoryScene.BranchPrompt }
                    val travel: (() -> Float)? = if (live) ({
                        (pagerState.currentPage - page + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                    }) else null
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val panelHeight = maxHeight * if (LocalDensity.current.fontScale > 1.2f) .92f else .78f
                        if (photo != null) StoryBackdropPhoto(photo, Modifier.fillMaxSize().storyPhotoTravel(travel))
                        when (scene) {
                            is StoryScene.Narration -> StoryNarrationPane(
                                scene = scene,
                                isAudioPlaying = current && isAudioPlaying,
                                isAudioLoading = current && isAudioLoading,
                                onToggleAudio = { onToggleAudio(scene) },
                                onWordTapped = onWordTapped,
                                playbackPositionMs = if (current) playbackPositionMs else 0,
                                playbackDurationMs = if (current) playbackDurationMs else 0,
                                activeLineIndex = if (page == activePage) activeLineIndex else 0,
                                hostProvidesBackdrop = true,
                                showArtwork = false,
                                inlineTransport = false
                            )
                            is StoryScene.SpeakPrompt -> StorySpeakingPane(
                                scene = scene,
                                isAudioPlaying = current && isAudioPlaying,
                                isAudioLoading = current && isAudioLoading,
                                onListenAgain = { onToggleAudio(scene) },
                                onWordTapped = onWordTapped,
                                modifier = Modifier.align(Alignment.BottomStart).heightIn(max = panelHeight),
                                inlineTransport = false
                            )
                            is StoryScene.BranchPrompt -> BranchSceneContent(
                                scene = scene,
                                onWordTapped = onWordTapped,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                    }
                }
            }
            // Outside the pager: neither the reading panel nor camera can move the controls.
            StoryTransport(
                scene = activeScene,
                paging = paging,
                playing = isAudioPlaying,
                loading = isAudioLoading,
                error = audioError.takeUnless { paging },
                onToggle = { onToggleAudio(activeScene) },
                onAdvanceLine = onAdvanceLine
            )
        }

        WordMeaningSheet(
            state = wordLookupState,
            onSave = onSaveTappedWord,
            onDismiss = onDismissWordSheet
        )
    }
}

/** Stage is composed once per story. Only its decorative layers receive camera motion. */
@Composable
private fun StoryStage(photo: String?, depth: androidx.compose.runtime.State<Float>?) {
    val palette = LocalVibePalette.current
    val camera = LocalEditorialCityFrame.current
    Box(Modifier.fillMaxSize().testTag("story_stage")) {
        if (camera != null) {
            EditorialCityWindow(camera, Modifier.fillMaxWidth().height(420.dp), ink = palette.canvasBg,
                grade = .37f, exposeWitnessTag = false, chapterDepth = depth)
        } else StoryRoom(depth = depth)
        if (photo != null) {
            val travel: (() -> Float)? = depth?.let { progress -> ({ progress.value * 2f - 1f }) }
            StoryBackdropPhoto(photo, Modifier.fillMaxSize().storyPhotoTravel(travel))
        }
    }
}

@Composable
private fun StoryTransport(
    scene: StoryScene,
    paging: Boolean,
    playing: Boolean,
    loading: Boolean,
    error: String?,
    onToggle: () -> Unit,
    onAdvanceLine: (() -> Unit)?
) {
    val palette = LocalVibePalette.current
    val branch = scene is StoryScene.BranchPrompt
    val active = !paging && !branch && (loading || playing)
    Surface(color = palette.cardSurface, modifier = Modifier.fillMaxWidth().testTag("story_transport")) {
        Column(Modifier.fillMaxWidth()) {
            if (error != null && !branch) {
                Text(error, style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = palette.warningRed,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 72.dp).verticalScroll(rememberScrollState())
                        .padding(horizontal = DsSpace.md, vertical = DsSpace.xs).testTag("story_audio_error")
                        .semantics { liveRegion = LiveRegionMode.Polite })
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = DsSpace.md, vertical = DsSpace.xs).height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = if (branch) palette.elevatedSurface else palette.primaryAccent,
                    enabled = !branch && !paging, onClick = onToggle,
                    modifier = Modifier.size(48.dp).testTag("story_audio_toggle")) {
                    val label = when {
                        branch -> "Keine Sprachausgabe"
                        !paging && loading -> "Vorbereitung abbrechen"
                        active -> "Vorlesen stoppen"
                        error != null -> "Erneut vorlesen"
                        scene is StoryScene.SpeakPrompt -> "Satz anhören"
                        else -> "Vorlesen"
                    }
                    val ink = if (branch) palette.textSecondary else palette.cardSurface
                    Box(Modifier.fillMaxSize().semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
                        if (active) Box(Modifier.size(14.dp).background(ink, RoundedCornerShape(2.dp)))
                        else Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                    }
                }
                // Keep both controls on a fixed lower edge even when this label wraps.
                Text(when {
                        branch -> "Antwort"
                        !paging && loading -> "Lädt …"
                        error != null -> "Stimmfehler"
                        else -> "KI-Stimme"
                    }, style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    modifier = Modifier.weight(1f).testTag("story_voice_label")
                        .semantics { liveRegion = LiveRegionMode.Polite })
                Surface(shape = CircleShape, color = palette.elevatedSurface,
                    enabled = !paging && scene is StoryScene.Narration && onAdvanceLine != null,
                    onClick = { onAdvanceLine?.invoke() }, modifier = Modifier.size(48.dp).testTag("story_next_line")) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Nächste Zeile",
                            tint = palette.textPrimary.copy(alpha = if (!paging && scene is StoryScene.Narration &&
                                onAdvanceLine != null) 1f else .4f), modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
    }
}

/** Route loading/failed states keep exactly the same anchored close control as the pager. */
@Composable
internal fun StoryPendingFrame(title: String, tag: String, onClose: () -> Unit, modifier: Modifier = Modifier,
    note: String? = null, onRetry: (() -> Unit)? = null) {
    val palette = LocalVibePalette.current
    BackHandler(onBack = onClose)
    Box(modifier.fillMaxSize().background(palette.canvasBg).testTag(tag)) {
        StoryStage(photo = null, depth = null)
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
