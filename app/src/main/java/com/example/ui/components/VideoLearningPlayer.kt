package com.example.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import android.util.Log
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.audio.PublishedTranscriptCue
import com.example.data.resource.ZdfVideoStreamResolver
import com.example.data.settings.VideoPlaybackPrefs
import com.example.data.settings.videoPlaybackDataStore
import com.example.domain.engine.VideoPlayerState
import com.example.domain.engine.VideoSourcePolicy
import com.example.domain.engine.VideoTranscriptIngestion
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import coil.compose.AsyncImage

private sealed interface StreamResolution {
    data object Idle : StreamResolution
    data object Loading : StreamResolution
    data object Ready : StreamResolution
    data class Failed(val reasonDe: String) : StreamResolution
}

/**
 * Cinematic, learning-aware video surface. Native playback is used only when a
 * real publisher stream can be resolved and re-validated against
 * [VideoSourcePolicy]; otherwise the provider embed or an honest external
 * fallback is shown. No media availability is fabricated and no WebView is
 * presented as an in-app player.
 */
@Composable
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun VideoLearningPlayer(
    resourceUrl: String,
    title: String,
    modifier: Modifier = Modifier,
    directVideoUrl: String? = null,
    transcriptOutcome: VideoTranscriptIngestion.StudyOutcome? = null,
    posterImageUrl: String? = null,
    posterImageCredit: String? = null,
    posterHero: DomainHero? = null,
    onWordTapped: (String, String) -> Unit = { _, _ -> },
    onOpenOriginal: () -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalVibePalette.current
    val dataStore = context.videoPlaybackDataStore
    val resourceKey = resourceUrl.ifBlank { title }.ifBlank { "video" }

    var resolution by remember(resourceUrl, directVideoUrl) { mutableStateOf<StreamResolution>(StreamResolution.Idle) }
    var resolvedUrl by remember(resourceUrl, directVideoUrl) { mutableStateOf(directVideoUrl) }
    var resolutionTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(resourceUrl, directVideoUrl, resolutionTick) {
        val permittedDirect = directVideoUrl?.takeIf { VideoSourcePolicy.isPermittedDirectMedia(it) }
        if (permittedDirect != null) {
            resolvedUrl = permittedDirect
            resolution = StreamResolution.Ready
        } else if (VideoSourcePolicy.isApprovedPublisherPage(resourceUrl)) {
            resolution = StreamResolution.Loading
            ZdfVideoStreamResolver.resolve(resourceUrl).fold(
                onSuccess = { stream ->
                    resolvedUrl = stream
                    resolution = StreamResolution.Ready
                },
                onFailure = { error ->
                    resolution = StreamResolution.Failed(
                        error.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Stream konnte nicht geladen werden."
                    )
                }
            )
        } else {
            resolution = StreamResolution.Idle
        }
    }

    val decision = remember(resourceUrl, resolvedUrl) {
        VideoSourcePolicy.decide(resourceUrl, resolvedUrl)
    }
    val captionLabel = transcriptOutcome?.let { VideoSourcePolicy.captionLabel(it) }

    var playerState by remember(decision.playbackUrl) {
        mutableStateOf(VideoPlayerState.forSource(decision.playbackUrl ?: "external"))
    }
    var showFullscreen by remember { mutableStateOf(false) }
    var resumeOnStart by remember { mutableStateOf(false) }
    var restoredPositionMs by remember(decision.playbackUrl) { mutableStateOf(0L) }

    LaunchedEffect(decision.playbackUrl, resourceKey) {
        restoredPositionMs = VideoPlaybackPrefs.read(dataStore, resourceKey)
    }

    val player = remember(decision.playbackUrl) {
        val streamUrl = decision.playbackUrl
        if (streamUrl == null || decision.mode != VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT) null
        else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(streamUrl))
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_BUFFERING -> playerState = VideoPlayerState.onBuffering(playerState)
                        Player.STATE_READY -> playerState = VideoPlayerState.withDuration(
                            playerState, duration.toInt().coerceAtLeast(0)
                        )
                        Player.STATE_ENDED -> playerState = VideoPlayerState.onPause(playerState).copy(positionMs = 0)
                        else -> Unit
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playerState = if (isPlaying) VideoPlayerState.onPlay(playerState)
                    else VideoPlayerState.onPause(playerState)
                }

                override fun onPlayerError(error: PlaybackException) {
                    playerState = VideoPlayerState.onError(
                        playerState,
                        "Wiedergabe fehlgeschlagen. Erneut versuchen oder beim Anbieter öffnen."
                    )
                }
            })
            playWhenReady = false
            prepare()
        }
    }

    LaunchedEffect(player, restoredPositionMs) {
        if (player != null && restoredPositionMs > 0L && player.currentPosition <= 0L) {
            player.seekTo(restoredPositionMs)
            playerState = VideoPlayerState.seek(playerState, restoredPositionMs.toInt())
        }
    }

    LaunchedEffect(player, playerState.isPlaying, resourceKey, dataStore) {
        var lastPersistedAt = SystemClock.elapsedRealtime()
        while (player != null && playerState.isPlaying) {
            val position = player.currentPosition.coerceAtLeast(0L)
            if (position.toInt() != playerState.positionMs) {
                playerState = playerState.copy(positionMs = position.toInt())
            }
            val now = SystemClock.elapsedRealtime()
            if (now - lastPersistedAt >= 2_000L) {
                VideoPlaybackPrefs.write(dataStore, resourceKey, position)
                lastPersistedAt = now
            }
            delay(200)
        }
    }

    DisposableEffect(player, resourceKey, dataStore) {
        onDispose {
            player?.let { active ->
                persistVideoPosition(dataStore, resourceKey, active.currentPosition)
                active.release()
            }
        }
    }

    val lifecycleOwner: LifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = object : LifecycleEventObserver {
            override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
                when (event) {
                    Lifecycle.Event.ON_STOP -> {
                        player?.let { active ->
                            resumeOnStart = active.isPlaying
                            persistVideoPosition(dataStore, resourceKey, active.currentPosition)
                            active.pause()
                        }
                    }
                    Lifecycle.Event.ON_START -> if (resumeOnStart) {
                        player?.play()
                        resumeOnStart = false
                    }
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = DsSpace.md),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DsPill(
                text = when (decision.mode) {
                    VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT -> "Native Wiedergabe"
                    VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED -> "Player beim Anbieter"
                    VideoSourcePolicy.PlaybackMode.EXTERNAL_FALLBACK -> "Externe Quelle"
                },
                mood = DsMood.SECONDARY
            )
            captionLabel?.let { DsPill(text = it, mood = DsMood.NEUTRAL) }
        }

        when {
            resolution is StreamResolution.Loading -> {
                DsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(DsSpace.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text("Freigegebenen Stream prüfen …", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    }
                }
            }
            resolution is StreamResolution.Failed -> {
                val offline = context.isOffline()
                DsStateView(
                    kind = if (offline) DsStateKind.OFFLINE else DsStateKind.ERROR,
                    title = if (offline) "Offline" else "Video nicht verfügbar",
                    body = (resolution as StreamResolution.Failed).reasonDe,
                    actionLabel = "Erneut versuchen",
                    onAction = { resolutionTick++ }
                )
                DsGhostAction(text = "Beim Anbieter öffnen", onClick = onOpenOriginal)
            }
            decision.mode == VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT && player != null -> {
                if (!showFullscreen) {
                    VideoStage(
                        player = player,
                        state = playerState,
                        modifier = Modifier.fillMaxWidth(),
                        posterHero = posterHero,
                        posterImageUrl = posterImageUrl,
                        posterCredit = posterImageCredit
                    )
                    CinematicControls(
                        state = playerState,
                        player = player,
                        streamUrl = decision.playbackUrl.orEmpty(),
                        onSeek = { ms ->
                            player.seekTo(ms.toLong())
                            playerState = VideoPlayerState.seek(playerState, ms)
                        },
                        onRecovered = { playerState = VideoPlayerState.onRecovered(playerState) },
                        onFullscreen = { showFullscreen = true },
                        modifier = Modifier.padding(horizontal = DsSpace.md)
                    )
                    ActiveCaption(
                        outcome = transcriptOutcome,
                        positionMs = playerState.positionMs,
                        onWordTapped = onWordTapped
                    )
                }
            }
            decision.mode == VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED -> {
                PublisherMediaPage(url = decision.playbackUrl ?: resourceUrl, title = title, height = 260)
                DsGhostAction(text = "Vollbild", onClick = { showFullscreen = true })
                Text(decision.reasonDe, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
            else -> {
                VideoFallbackCover(
                    title = title,
                    imageUrl = posterImageUrl,
                    imageCredit = posterImageCredit,
                    hero = posterHero,
                    modifier = Modifier.testTag("video_fallback_cover")
                )
                Text(decision.reasonDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                DsGhostAction(text = "Beim Anbieter öffnen", onClick = onOpenOriginal)
            }
        }

        val served = transcriptOutcome as? VideoTranscriptIngestion.StudyOutcome.Served
        if (served != null) {
            TranscriptStrip(
                cues = served.study.transcript.cues,
                positionMs = playerState.positionMs,
                canSeek = decision.mode == VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT && player != null,
                onSeek = { ms ->
                    player?.seekTo(ms.toLong())
                    playerState = VideoPlayerState.seek(playerState, ms)
                },
                onWordTapped = onWordTapped
            )
        } else if (transcriptOutcome is VideoTranscriptIngestion.StudyOutcome.NotServed) {
            Text(
                transcriptOutcome.reasonDe,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = DsSpace.md)
            )
        }
    }

    if (showFullscreen) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(8.dp)
                    .testTag("video_theatre")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    if (decision.mode == VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT && player != null) {
                        VideoStage(
                            player = player,
                            state = playerState.copy(isFullscreen = true),
                            modifier = Modifier.fillMaxWidth(),
                            posterHero = posterHero,
                            posterImageUrl = posterImageUrl,
                            posterCredit = posterImageCredit
                        )
                        CinematicControls(
                            state = playerState,
                            player = player,
                            streamUrl = decision.playbackUrl.orEmpty(),
                            onSeek = { ms ->
                                player.seekTo(ms.toLong())
                                playerState = VideoPlayerState.seek(playerState, ms)
                            },
                            onRecovered = { playerState = VideoPlayerState.onRecovered(playerState) },
                            onFullscreen = { showFullscreen = false },
                            fullscreenExit = true
                        )
                        ActiveCaption(
                            outcome = transcriptOutcome,
                            positionMs = playerState.positionMs,
                            onWordTapped = onWordTapped
                        )
                    } else {
                        PublisherMediaPage(url = decision.playbackUrl ?: resourceUrl, title = title, height = 520)
                    }
                }
            }
        }
    }
}

/** Keeps an unavailable/external source visually intentional without claiming
 *  that an image is part of the video. Only publisher-credited images or the
 *  resource's curated, credited topic hero are shown. */
@Composable
private fun VideoFallbackCover(
    title: String,
    imageUrl: String?,
    imageCredit: String?,
    hero: DomainHero?,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val hasCreditedSourceImage = !imageUrl.isNullOrBlank() && !imageCredit.isNullOrBlank()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(232.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF17191E), Color(0xFF29231B))))
    ) {
        when {
            hasCreditedSourceImage -> AsyncImage(
                model = imageUrl,
                contentDescription = "Vorschaubild zum Video: $title",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            hero != null -> Image(
                painter = painterResource(hero.resId),
                contentDescription = "Themenbild: $title",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> {
                Text(
                    text = "VIDEO",
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = palette.primaryAccent.copy(alpha = 0.28f),
                        letterSpacing = 8.sp
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
        Box(
            Modifier.fillMaxSize().drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.06f),
                        0.35f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.86f)
                    )
                )
            }
        )
        val credit = when {
            hasCreditedSourceImage -> "Bild: $imageCredit"
            hero != null -> hero.credit
            else -> null
        }
        credit?.let {
            ImageCredit(
                credit = it,
                compact = true,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
            )
        }
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "VIDEO · BEIM ANBIETER",
                style = MaterialTheme.typography.labelSmall,
                color = palette.primaryAccent
            )
            Text(
                title,
                style = DsArticleTitle.copy(color = Color.White),
                maxLines = 2
            )
        }
    }
}

@Composable
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
private fun VideoStage(
    player: ExoPlayer,
    state: VideoPlayerState,
    modifier: Modifier = Modifier,
    posterHero: DomainHero? = null,
    posterImageUrl: String? = null,
    posterCredit: String? = null
) {
    val viewRef = remember { mutableStateOf<PlayerView?>(null) }
    val reducedMotion = LocalReducedMotion.current
    DisposableEffect(player) {
        onDispose {
            viewRef.value?.player = null
            viewRef.value = null
        }
    }
    // The publisher stream carries no artwork metadata, so the topic photograph holds
    // the frame until real pixels arrive and hands over the moment playback starts.
    val playing = state.isPlaying || state.positionMs > 0
    val posterAlpha by animateFloatAsState(
        targetValue = if (playing) 0f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 280),
        label = "video_poster_alpha"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (state.isFullscreen) 520.dp else 240.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
    ) {
        VideoPosterFrame(
            hero = posterHero,
            imageUrl = posterImageUrl,
            credit = posterCredit,
            alpha = posterAlpha,
            modifier = Modifier.fillMaxSize()
        )
        AndroidView(
            modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = 1f - posterAlpha },
            factory = { ctx ->
                val view = PlayerView(ctx)
                view.useController = false
                view.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                view.player = player
                viewRef.value = view
                view
            },
            update = { view -> if (view.player != player) view.player = player }
        )
        if (state.isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = LocalVibePalette.current.primaryAccent
            )
        }
    }
}

@Composable
private fun VideoPosterFrame(
    hero: DomainHero?,
    imageUrl: String?,
    credit: String?,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .testTag("video_poster")
    ) {
        when {
            hero != null -> Image(
                painter = painterResource(hero.resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            !imageUrl.isNullOrBlank() -> AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(palette.canvasBg, Color.Black)))
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x33000000),
                        0.55f to Color(0x00000000),
                        1f to Color(0xCC000000)
                    )
                )
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                "THEMENBILD",
                style = MaterialTheme.typography.labelSmall,
                color = palette.primaryAccent
            )
            val creditLine = credit ?: hero?.credit
            if (!creditLine.isNullOrBlank()) {
                Text(
                    creditLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }
    }
}

@Composable
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
private fun CinematicControls(
    state: VideoPlayerState,
    player: ExoPlayer,
    streamUrl: String,
    onSeek: (Int) -> Unit,
    onRecovered: () -> Unit,
    onFullscreen: () -> Unit,
    fullscreenExit: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        Slider(
            value = state.positionMs.toFloat().coerceIn(0f, state.durationMs.coerceAtLeast(1).toFloat()),
            onValueChange = { target ->
                onSeek(target.toInt().coerceIn(0, state.durationMs))
            },
            valueRange = 0f..state.durationMs.coerceAtLeast(1).toFloat(),
            enabled = state.durationMs > 0 && state.errorMessage == null,
            modifier = Modifier.testTag("video_seek")
        )
        Text(
            text = "${formatVideoTime(state.positionMs)} / ${formatVideoTime(state.durationMs)}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.fillMaxWidth().testTag("video_elapsed")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DsGhostAction(
                text = if (state.isPlaying) "Pause" else "Abspielen",
                onClick = {
                    if (state.isPlaying) player.pause() else player.play()
                },
                modifier = Modifier.weight(1f).testTag("video_play_pause")
            )
            DsGhostAction(
                text = "Tempo ${VideoPlayerState.speedAt(state.speedIndex)}×",
                onClick = {
                    val next = VideoPlayerState.nextSpeedIndex(state.speedIndex)
                    player.playbackParameters = PlaybackParameters(VideoPlayerState.speedAt(next))
                },
                modifier = Modifier.weight(1f).testTag("video_speed")
            )
            DsGhostAction(
                text = if (fullscreenExit) "Vollbild schließen" else "Vollbild",
                onClick = onFullscreen,
                modifier = Modifier.weight(1f).testTag("video_fullscreen")
            )
            if (state.errorMessage != null) {
                DsGhostAction(
                    text = "Erneut",
                    onClick = {
                        if (streamUrl.isNotBlank()) {
                            player.clearMediaItems()
                            player.setMediaItem(MediaItem.fromUri(Uri.parse(streamUrl)))
                            player.prepare()
                        }
                        onRecovered()
                    },
                    modifier = Modifier.testTag("video_retry")
                )
            }
        }
        state.errorMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}

private fun formatVideoTime(ms: Int): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
private fun ActiveCaption(
    outcome: VideoTranscriptIngestion.StudyOutcome?,
    positionMs: Int,
    onWordTapped: (String, String) -> Unit
) {
    val served = outcome as? VideoTranscriptIngestion.StudyOutcome.Served ?: return
    val cue = served.study.transcript.cues.firstOrNull { activeCue(it.startMs, it.endMs, positionMs) } ?: return
    val palette = LocalVibePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xCC101214))
            .padding(DsSpace.md)
            .testTag("video_active_caption")
    ) {
        TappableGermanText(text = cue.text, onWordTapped = onWordTapped, color = palette.textPrimary)
    }
}

@Composable
private fun TranscriptStrip(
    cues: List<PublishedTranscriptCue>,
    positionMs: Int,
    canSeek: Boolean,
    onSeek: (Int) -> Unit,
    onWordTapped: (String, String) -> Unit
) {
    val palette = LocalVibePalette.current
    DsCard {
        Text(
            "Geprüftes Transkript · Tippe ein Wort für Übersetzung und Wortschatz",
            style = MaterialTheme.typography.labelSmall,
            color = palette.primaryAccent
        )
        cues.forEach { cue ->
            val active = activeCue(cue.startMs, cue.endMs, positionMs)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = canSeek && cue.startMs != null) {
                        cue.startMs?.let { onSeek(it.toInt()) }
                    }
                    .background(if (active) Color(0x22212A1F) else Color.Transparent)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cue.startMs?.let { ms ->
                    Text(
                        formatVideoTime(ms.toInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) palette.primaryAccent else palette.textSecondary
                    )
                }
                TappableGermanText(
                    text = cue.text,
                    onWordTapped = onWordTapped,
                    color = if (active) palette.textPrimary else palette.textSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun activeCue(startMs: Long?, endMs: Long?, positionMs: Int): Boolean =
    startMs != null && endMs != null && positionMs >= startMs && positionMs < endMs

private fun Context.isOffline(): Boolean {
    val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = manager.activeNetwork ?: return true
    return manager.getNetworkCapabilities(network)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true
}


/**
 * Final playback writes must outlive the composable scope: onDispose is exactly
 * when rememberCoroutineScope is cancelled. Periodic checkpoints while playing
 * reduce the amount of progress that can be lost if the process is killed.
 */
private fun persistVideoPosition(
    dataStore: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>,
    resourceKey: String,
    positionMs: Long
) {
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            VideoPlaybackPrefs.write(dataStore, resourceKey, positionMs)
        } catch (error: Exception) {
            Log.w("VideoLearningPlayer", "Unable to persist video playback position", error)
        }
    }
}
