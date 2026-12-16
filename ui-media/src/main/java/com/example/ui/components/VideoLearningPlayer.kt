package com.example.ui.components

import com.example.domain.model.userFacingGerman
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import android.util.Log
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.guardedAnimateFloat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import com.example.domain.engine.PlaybackRecoveryPolicy
import androidx.media3.ui.PlayerView
import com.example.audio.PublishedTranscriptCue
import com.example.data.resource.ZdfVideoStreamResolver
import com.example.data.settings.VideoPlaybackPrefs
import com.example.data.settings.videoPlaybackDataStore
import com.example.domain.engine.VideoPlayerState
import com.example.domain.engine.VideoSourcePolicy
import com.example.domain.engine.VideoTranscriptIngestion
import com.example.ui.components.ThemeIcon
import com.example.ui.icons.AppIcon
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.daylightHero
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsShape
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import coil.compose.AsyncImage

/** How long the on-frame controls stay visible after the last interaction while playing. */
private const val VIDEO_CONTROLS_AUTO_HIDE_MS = 3_000L

private sealed interface StreamResolution {
    data object Idle : StreamResolution
    data object Loading : StreamResolution
    data object Ready : StreamResolution
    data class Failed(val reasonDe: String) : StreamResolution
}

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
private fun httpResponseCode(error: Throwable): Int? = generateSequence(error) { it.cause }
    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
    .firstOrNull()?.responseCode

/** A publisher's 429 is terminal for this automatic playback attempt, including inside Media3. */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
private class VideoLoadErrorPolicy : DefaultLoadErrorHandlingPolicy() {
    override fun getRetryDelayMsFor(info: LoadErrorHandlingPolicy.LoadErrorInfo): Long =
        if (PlaybackRecoveryPolicy.isRateLimited(httpResponseCode(info.exception))) C.TIME_UNSET
        else super.getRetryDelayMsFor(info)

    override fun isEligibleForFallback(exception: java.io.IOException): Boolean =
        !PlaybackRecoveryPolicy.isRateLimited(httpResponseCode(exception)) && super.isEligibleForFallback(exception)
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
    onOpenOriginal: () -> Unit = {},
    showSourcePill: Boolean = true,
    showOpenLink: Boolean = true,
    watchMode: Boolean = true,
    /** True while the curated-transcript lookup is still running (outcome not known yet). */
    transcriptLoading: Boolean = false,
    /** True when the transcript lookup itself failed (not the same as "no transcript curated"). */
    transcriptError: Boolean = false,
    onRetryTranscript: (() -> Unit)? = null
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
                        error.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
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
    var showFullscreen by rememberSaveable { mutableStateOf(false) }
    var resumeOnStart by remember { mutableStateOf(false) }
    var restoredPositionMs by remember(decision.playbackUrl) { mutableStateOf(0L) }

    // 16 Dec 2026: one bounded automatic rebuild per clip for a refused stream (e.g. the
    // recurring Wikimedia HTTP 416 in the RC walk) and one for a silently frozen one
    // (position stuck without any error). After that the honest unavailable state stands.
    // Decisions live in PlaybackRecoveryPolicy (domain-engine, unit-tested).
    var httpRetries by remember(decision.playbackUrl) { mutableIntStateOf(0) }
    var stallRetries by remember(decision.playbackUrl) { mutableIntStateOf(0) }
    var recoveryNonce by remember(decision.playbackUrl) { mutableIntStateOf(0) }
    var recoverySeekMs by remember(decision.playbackUrl) { mutableLongStateOf(0L) }
    var recoveryAutoplay by remember(decision.playbackUrl) { mutableStateOf(false) }

    // P2-11 (29 Nov 2026): the playhead ticks 5x/second while playing. It used
    // to live on playerState, so every tick recomposed the whole player
    // subtree (stage, caption, transcript strip, pills). It now lives here
    // and is passed down as a State<Int> read only where the position is
    // displayed; playerState.positionMs is updated only on seek / pause /
    // restore / end (event-driven), so the outer composition stays quiet.
    val playheadMs = remember { mutableIntStateOf(0) }

    LaunchedEffect(decision.playbackUrl, resourceKey) {
        restoredPositionMs = VideoPlaybackPrefs.read(dataStore, resourceKey)
    }

    val player = remember(decision.playbackUrl, recoveryNonce) {
        val streamUrl = decision.playbackUrl
        if (streamUrl == null || decision.mode != VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT) null
        // Platform diagnostics only register a MediaMetricsListener; skipping
        // them changes nothing about playback and keeps the player constructible
        // where the media_metrics service does not exist (2 Dec 2026).
        else ExoPlayer.Builder(context)
            .setUsePlatformDiagnostics(false)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context).setLoadErrorHandlingPolicy(VideoLoadErrorPolicy()))
            .build().apply {
            runCatching { com.example.domain.engine.ListeningTime.attach(context.applicationContext.filesDir) }
            setMediaItem(MediaItem.fromUri(streamUrl))
            if (recoverySeekMs > 0L) seekTo(recoverySeekMs)
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_BUFFERING -> playerState = VideoPlayerState.onBuffering(playerState)
                        Player.STATE_READY -> {
                            // D-44 (29 Nov 2026): an unset duration (C.TIME_UNSET)
                            // truncates to 1 ms via toInt() and would clamp the
                            // carried seek position to 1 ms. Keep the previous
                            // duration until the player knows the real one.
                            if (duration != C.TIME_UNSET) {
                                playerState = VideoPlayerState.withDuration(
                                    playerState, duration.toInt().coerceAtLeast(0)
                                )
                            }
                        }
                        Player.STATE_ENDED -> {
                            playerState = VideoPlayerState.onPause(playerState).copy(positionMs = 0)
                            playheadMs.intValue = 0
                        }
                        else -> Unit
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    // 8 Dec 2026 (Verlauf): real playback time feeds the weekly listening minutes.
                    com.example.domain.engine.ListeningTime.setPlaying("video:$streamUrl", isPlaying)
                    playerState = if (isPlaying) VideoPlayerState.onPlay(playerState)
                    else VideoPlayerState.onPause(playerState).copy(
                        positionMs = currentPosition.toInt().coerceAtLeast(0)
                    )
                }

                override fun onPlayerError(error: PlaybackException) {
                    // Diagnostics only (8 Dec 2026): the learner sees one friendly line; the code and host go to logcat so an
                    // emulator or phone run can tell a rate limit (HTTP 429) from a codec or network error.
                    android.util.Log.w("SonareVideo", "playback error ${error.errorCodeName} (${error.errorCode}) host=${android.net.Uri.parse(decision.playbackUrl ?: "").host} cause=${error.cause?.javaClass?.simpleName}: ${error.cause?.message?.take(120)}")
                    val status = httpResponseCode(error)
                    if (PlaybackRecoveryPolicy.shouldRetryHttpError(error.errorCode, httpRetries, status)) {
                        // One automatic rebuild with resume (16 Dec 2026): a refused range probe
                        // often succeeds on a fresh player. No loop; the second failure shows
                        // the honest unavailable line below.
                        httpRetries++
                        recoverySeekMs = currentPosition.coerceAtLeast(0L)
                        recoveryAutoplay = playWhenReady
                        recoveryNonce++
                        return
                    }
                    playerState = VideoPlayerState.onError(
                        playerState,
                        if (PlaybackRecoveryPolicy.isRateLimited(status)) "Der Anbieter begrenzt gerade den Zugriff. Versuch es später erneut."
                        else "Das hat gerade nicht geklappt. Versuch es nochmal oder öffne es beim Anbieter."
                    )
                }
            })
            playWhenReady = recoveryAutoplay
            prepare()
        }
    }


    // Stall watchdog (16 Dec 2026): a healthy-looking decoder can freeze without an error
    // (RC run 49716286876 attempt 1: position stuck at 0:01). One bounded rebuild+resume,
    // then the loop stops; a learner pause never counts as a stall.
    LaunchedEffect(player) {
        if (player == null) return@LaunchedEffect
        var previous = -1L
        var stalls = 0
        while (true) {
            delay(com.example.domain.engine.PlaybackRecoveryPolicy.STALL_SAMPLE_MS)
            val position = player.currentPosition
            stalls = if (com.example.domain.engine.PlaybackRecoveryPolicy.countsAsStall(
                    player.playWhenReady, player.playbackState, position, previous,
                    hasPlayerError = player.playerError != null || playerState.errorMessage != null
                )
            ) stalls + 1 else 0
            previous = position
            if (com.example.domain.engine.PlaybackRecoveryPolicy.shouldRetryStall(stalls, stallRetries)) {
                stallRetries++
                recoverySeekMs = position.coerceAtLeast(0L)
                recoveryAutoplay = true
                android.util.Log.w("SonareVideo", "playback stall without error; one automatic rebuild (position=$position)")
                recoveryNonce++
                break
            }
        }
    }

    LaunchedEffect(player, restoredPositionMs) {
        if (player != null && restoredPositionMs > 0L && player.currentPosition <= 0L) {
            player.seekTo(restoredPositionMs)
            playerState = VideoPlayerState.seek(playerState, restoredPositionMs.toInt())
            playheadMs.intValue = restoredPositionMs.toInt()
        }
    }

    LaunchedEffect(player, playerState.isPlaying, resourceKey, dataStore) {
        var lastPersistedAt = SystemClock.elapsedRealtime()
        while (player != null && playerState.isPlaying) {
            val position = player.currentPosition.coerceAtLeast(0L)
            if (position.toInt() != playheadMs.intValue) {
                playheadMs.intValue = position.toInt()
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
                persistVideoPosition(dataStore, resourceKey, resumePositionToPersist(active))
                com.example.domain.engine.ListeningTime.setPlaying("video:${decision.playbackUrl}", false)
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
                            persistVideoPosition(dataStore, resourceKey, resumePositionToPersist(active))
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
        // 11 Dec 2026: source and transcript status are one quiet line under the title, not two pills
        // competing with the picture. Each status stays its own text node; same words, same flags.
        val statusItems = listOfNotNull(
            if (showSourcePill) when (decision.mode) {
                VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT -> "Native Wiedergabe"
                VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED -> "Player beim Anbieter"
                VideoSourcePolicy.PlaybackMode.EXTERNAL_FALLBACK -> "Externe Quelle"
            } else null,
            captionLabel
        )
        if (statusItems.isNotEmpty()) FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = DsSpace.md)
                .testTag("video_status_line"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Premium redesign (12 Dec 2026): each status is a quiet violet hairline chip; the first
            // (source mode) carries a small violet dot. Same words, same text nodes.
            statusItems.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .clip(DsShape.pill)
                        .background(com.example.ui.ds.PaletteB.AccentViolet.copy(alpha = 0.10f))
                        .border(BorderStroke(1.dp, com.example.ui.ds.PaletteB.AccentVioletLight.copy(alpha = 0.28f)), DsShape.pill)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (index == 0 && showSourcePill) Box(
                        Modifier.size(6.dp).clip(CircleShape).background(com.example.ui.ds.PaletteB.AccentVioletLight)
                    )
                    Text(text = item, style = DaylightLabel, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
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
                        Text("Freigegebenen Stream prüfen …", style = daylightSerif(16.sp), color = palette.textPrimary)
                    }
                }
            }
            resolution is StreamResolution.Failed -> {
                if (decision.mode == VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED) {
                    // Gated owner decision (design-prep 02, diff N1), taken 2026-11-28
                    // under the user's blanket authorization to complete the work:
                    // the stream could not be resolved natively, but the page is an
                    // approved publisher page, so fall back to the provider embed
                    // instead of a dead end. The embed URL is the already-validated
                    // approved page URL; PublisherMediaPage.mediaUri re-validates it.
                    // This WebView path is the provider embed; native controls stay unavailable.
                    PublisherMediaPage(url = decision.playbackUrl ?: resourceUrl, title = title, height = 260)
                    DsGhostAction(text = "Vollbild", onClick = { showFullscreen = true })
                    Text(decision.reasonDe, style = DaylightLabel, color = palette.textSecondary)
                } else {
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
            }
            decision.mode == VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT && player != null -> {
                if (!showFullscreen) {
                    VideoStage(
                        player = player,
                        state = playerState,
                        playheadMs = playheadMs,
                        title = title,
                        modifier = Modifier.fillMaxWidth(),
                        posterHero = posterHero,
                        posterImageUrl = posterImageUrl,
                        posterCredit = posterImageCredit,
                        onSeek = { ms ->
                            player.seekTo(ms.toLong())
                            playerState = VideoPlayerState.seek(playerState, ms)
                            playheadMs.intValue = ms
                        },
                        onTogglePlay = { if (playerState.isPlaying) player.pause() else player.play() },
                        onCycleSpeed = {
                            val next = VideoPlayerState.nextSpeedIndex(playerState.speedIndex)
                            player.playbackParameters = PlaybackParameters(VideoPlayerState.speedAt(next))
                            // B-P1-1 (29 Nov 2026): the label reads state.speedIndex,
                            // so the state must advance with the player or the
                            // button shows the old speed forever.
                            playerState = playerState.copy(speedIndex = next)
                        },
                        onRetry = {
                            decision.playbackUrl.orEmpty().takeIf { it.isNotBlank() }?.let { stream ->
                                player.clearMediaItems()
                                player.setMediaItem(MediaItem.fromUri(Uri.parse(stream)))
                                player.prepare()
                                // P2-23 (29 Nov 2026): prepare() alone leaves the
                                // player paused, so a retry read as "still broken".
                                player.play()
                            }
                            playerState = VideoPlayerState.onRecovered(playerState)
                        },
                        onFullscreen = { showFullscreen = true }
                    )
                    playerState.errorMessage?.let {
                        Text(
                            it,
                            style = daylightSerif(16.sp),
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = DsSpace.md)
                        )
                    }
                    ActiveCaption(
                        outcome = transcriptOutcome,
                        positionMs = playerState.positionMs,
                        playheadMs = playheadMs,
                        onWordTapped = onWordTapped
                    )
                    // 10 Dec 2026 (item 6): watch mode = translation line, sentence loop, save-with-audio.
                    (transcriptOutcome as? VideoTranscriptIngestion.StudyOutcome.Served)?.let { served ->
                        if (watchMode) WatchModePanel(
                            cues = served.study.transcript.cues,
                            playheadMs = playheadMs,
                            isPlaying = playerState.isPlaying,
                            canSeek = true,
                            onSeek = { ms ->
                                player.seekTo(ms.toLong())
                                playerState = VideoPlayerState.seek(playerState, ms)
                                playheadMs.intValue = ms
                            },
                            mediaUrl = resourceUrl,
                            clipSourceUrl = decision.playbackUrl,
                            title = title
                        )
                    }
                }
            }
            else -> {
                VideoFallbackCover(
                    title = title,
                    imageUrl = posterImageUrl,
                    imageCredit = posterImageCredit,
                    hero = posterHero,
                    modifier = Modifier.testTag("video_fallback_cover")
                )
                Text(decision.reasonDe, style = daylightSerif(16.sp), color = palette.textPrimary)
                if (showOpenLink) DsGhostAction(text = "Beim Anbieter öffnen", onClick = onOpenOriginal)
            }
        }

        val served = transcriptOutcome as? VideoTranscriptIngestion.StudyOutcome.Served
        if (served != null) {
            TranscriptStrip(
                cues = served.study.transcript.cues,
                positionMs = playerState.positionMs,
                playheadMs = playheadMs,
                canSeek = decision.mode == VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT && player != null,
                onSeek = { ms ->
                    player?.seekTo(ms.toLong())
                    playerState = VideoPlayerState.seek(playerState, ms)
                    playheadMs.intValue = ms
                },
                onWordTapped = onWordTapped
            )
        } else if (transcriptOutcome is VideoTranscriptIngestion.StudyOutcome.NotServed) {
            TranscriptStatePanel(
                kind = TranscriptPanelKind.NOT_CURATED,
                bodyDe = transcriptOutcome.reasonDe
            )
        } else if (transcriptError) {
            TranscriptStatePanel(
                kind = TranscriptPanelKind.ERROR,
                bodyDe = "Das Transkript konnte gerade nicht geladen werden.",
                onRetry = onRetryTranscript
            )
        } else if (transcriptLoading) {
            TranscriptStatePanel(
                kind = TranscriptPanelKind.LOADING,
                bodyDe = "Transkript wird geladen …"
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
                    .background(DaylightColors.Night)
                    .padding(8.dp)
                    .testTag("video_theatre")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    if (decision.mode == VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT && player != null) {
                        VideoStage(
                            player = player,
                            state = playerState.copy(isFullscreen = true),
                            playheadMs = playheadMs,
                            title = title,
                            modifier = Modifier.fillMaxWidth(),
                            posterHero = posterHero,
                            posterImageUrl = posterImageUrl,
                            posterCredit = posterImageCredit,
                            onSeek = { ms ->
                                player.seekTo(ms.toLong())
                                playerState = VideoPlayerState.seek(playerState, ms)
                                playheadMs.intValue = ms
                            },
                            onTogglePlay = { if (playerState.isPlaying) player.pause() else player.play() },
                            onCycleSpeed = {
                                val next = VideoPlayerState.nextSpeedIndex(playerState.speedIndex)
                                player.playbackParameters = PlaybackParameters(VideoPlayerState.speedAt(next))
                                // B-P1-1 (29 Nov 2026): the label reads state.speedIndex,
                                // so the state must advance with the player or the
                                // button shows the old speed forever.
                                playerState = playerState.copy(speedIndex = next)
                            },
                            onRetry = {
                                decision.playbackUrl.orEmpty().takeIf { it.isNotBlank() }?.let { stream ->
                                    player.clearMediaItems()
                                    player.setMediaItem(MediaItem.fromUri(Uri.parse(stream)))
                                    player.prepare()
                                    // P2-23 (29 Nov 2026): prepare() alone leaves the
                                    // player paused, so a retry read as "still broken".
                                    player.play()
                                }
                                playerState = VideoPlayerState.onRecovered(playerState)
                            },
                            onFullscreen = { showFullscreen = false },
                            fullscreenExit = true
                        )
                        playerState.errorMessage?.let {
                            Text(
                                it,
                                style = daylightSerif(16.sp),
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = DsSpace.md)
                            )
                        }
                        ActiveCaption(
                            outcome = transcriptOutcome,
                            positionMs = playerState.positionMs,
                            playheadMs = playheadMs,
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
            .clip(RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
            // No token exists for this warm no-photo gradient (28 Nov 2026,
            // worker A — reviewed, deliberately unchanged).
            .background(Brush.linearGradient(listOf(com.example.ui.ds.PaletteB.BgBase, com.example.ui.ds.PaletteB.BgMid)))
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
                // Lane J (3 Dec 2026 Berlin, Instinct): drawn play mark replaces the ghost "VIDEO" word.
                androidx.compose.foundation.Canvas(Modifier.align(Alignment.TopCenter).padding(top = 36.dp).size(80.dp).testTag("video_fallback_play")) {
                    val c = center
                    val r = size.minDimension / 2f
                    drawCircle(
                        color = DaylightColors.Cream.copy(alpha = 0.92f),
                        radius = r
                    )
                    val tri = androidx.compose.ui.graphics.Path().apply {
                        moveTo(c.x - r * 0.22f, c.y - r * 0.38f)
                        lineTo(c.x + r * 0.42f, c.y)
                        lineTo(c.x - r * 0.22f, c.y + r * 0.38f)
                        close()
                    }
                    drawPath(tri, DaylightColors.Ink)
                }
            }
        }
        Box(
            Modifier.fillMaxSize().drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.06f),
                        0.25f to Color.Black.copy(alpha = 0.30f),
                        0.50f to Color.Black.copy(alpha = 0.55f),
                        1f to Color.Black.copy(alpha = 0.90f)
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
            // Kicker on an opaque pill, as in ArticleOpeningStage: amber text on
            // the photo needs scrim >= 0.73 where it sits; the pill is 8.77:1.
            Text(
                "VIDEO · BEIM ANBIETER",
                style = DaylightLabel,
                color = DaylightColors.Ink,
                modifier = Modifier
                    .background(
                        color = DaylightColors.Cream,
                        shape = DsShape.pill
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
            Text(
                title,
                style = daylightSerif(28.sp, italic = true).copy(color = DaylightColors.Ivory),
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
    playheadMs: State<Int>? = null,
    title: String,
    modifier: Modifier = Modifier,
    posterHero: DomainHero? = null,
    posterImageUrl: String? = null,
    posterCredit: String? = null,
    onSeek: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onRetry: () -> Unit,
    onFullscreen: () -> Unit,
    fullscreenExit: Boolean = false
) {
    val viewRef = remember { mutableStateOf<PlayerView?>(null) }
    DisposableEffect(player) {
        onDispose {
            viewRef.value?.player = null
            viewRef.value = null
        }
    }
    // The publisher stream carries no artwork metadata, so the topic photograph holds
    // the frame until real pixels arrive and hands over the moment playback starts.
    val playing = state.isPlaying || (playheadMs?.value ?: state.positionMs) > 0
    val posterAlpha by animateFloatAsState(
        targetValue = if (playing) 0f else 1f,
        animationSpec = if (rememberReduceMotion()) snap() else tween(durationMillis = 280),
        label = "video_poster_alpha"
    )
    // On-frame controls: visible on entry, hidden ~3 s after the last interaction
    // while playing. Any interaction (tap, seek, speed, fullscreen, focus) shows
    // them again and restarts the timer. Paused / buffering / error keeps them
    // visible. Under reduced motion there is no auto-hide: the user hides them
    // by tapping the frame. Same LaunchedEffect + delay primitive as the
    // position-persistence loop above; no new animation framework.
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsInteractionTick by remember { mutableIntStateOf(0) }
    val onControlsInteracted: () -> Unit = {
        controlsVisible = true
        controlsInteractionTick++
    }
    LaunchedEffect(controlsVisible, state.isPlaying, controlsInteractionTick, state.errorMessage) {
        if (!controlsVisible || !state.isPlaying || state.errorMessage != null) return@LaunchedEffect
        delay(VIDEO_CONTROLS_AUTO_HIDE_MS)
        controlsVisible = false
    }
    // Premium redesign (12 Dec 2026): in portrait the stage is a taller 4:3 frame so the poster reads as a
    // cinematic cover rather than a thin band; landscape and the fullscreen theatre keep their geometry.
    val portrait = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
    val stageShape = RoundedCornerShape(if (state.isFullscreen) 16.dp else 24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                when {
                    state.isFullscreen -> Modifier.height(520.dp)
                    portrait -> Modifier.aspectRatio(4f / 3f)
                    else -> Modifier.aspectRatio(16f / 9f)
                }
            )
            .clip(stageShape)
            .background(DaylightColors.Night)
            .border(BorderStroke(1.dp, com.example.ui.ds.PaletteB.AccentVioletLight.copy(alpha = 0.22f)), stageShape)
            .testTag("video_stage")
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    controlsVisible = !controlsVisible
                    if (controlsVisible) controlsInteractionTick++
                })
            }
            .semantics {
                contentDescription = "Videoplayer: $title"
                onClick(
                    label = if (controlsVisible) "Steuerungen ausblenden" else "Steuerungen anzeigen"
                ) {
                    controlsVisible = !controlsVisible
                    if (controlsVisible) controlsInteractionTick++
                    true
                }
            }
    ) {
        VideoPosterFrame(
            hero = posterHero,
            title = title,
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
        // G2b (29 Nov 2026, lane C): while the overlay is visible the
        // buffering ring lives on the play/pause button itself
        // (VideoOverlayControls), so the standalone spinner only covers
        // rebuffering with hidden controls — never two spinners at once.
        if (state.isBuffering && !controlsVisible) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = LocalVibePalette.current.primaryAccent
            )
        }
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(
                animationSpec = if (rememberReduceMotion()) snap() else tween(durationMillis = Motion.FEEDBACK_MS)
            ),
            exit = fadeOut(
                animationSpec = if (rememberReduceMotion()) snap() else tween(durationMillis = Motion.FEEDBACK_MS)
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            VideoOverlayControls(
                state = state,
                playheadMs = playheadMs,
                playing = playing,
                // 11 Dec 2026: while the poster is the frame it carries the title as its cover line.
                title = if (playing) title else "",
                // 11 Dec 2026: the poster carries its own credit while it is the frame, so the
                // overlay credit shows only once playback has taken over (no doubled "Foto:" line).
                sourceLine = if (playing) posterCredit ?: posterHero?.credit else null,
                onSeek = onSeek,
                onTogglePlay = onTogglePlay,
                onCycleSpeed = onCycleSpeed,
                onRetry = onRetry,
                onFullscreen = onFullscreen,
                onControlsInteracted = onControlsInteracted,
                fullscreenExit = fullscreenExit
            )
        }
    }
}

@Composable
private fun VideoPosterFrame(
    hero: DomainHero?,
    title: String,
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
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            !imageUrl.isNullOrBlank() -> AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(com.example.ui.ds.PaletteB.BgMid, DaylightColors.Night)))
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.34f),
                        0.30f to Color.Black.copy(alpha = 0.18f),
                        0.55f to Color.Black.copy(alpha = 0.40f),
                        0.78f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.86f),
                        1f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.96f)
                    )
                )
        )
        // Quiet kicker, top-left: marks the frame as a video before any pixel plays.
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 14.dp)
                .clip(DsShape.pill)
                .background(com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.62f))
                .border(BorderStroke(1.dp, com.example.ui.ds.PaletteB.AccentVioletLight.copy(alpha = 0.40f)), DsShape.pill)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(com.example.ui.ds.PaletteB.AccentVioletLight))
            Text("VIDEO", style = DaylightLabel, color = DaylightColors.Ivory)
        }
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Premium redesign (12 Dec 2026): on a 16:9 frame the old 30sp / 3-line title and two label lines rose into
            // the centred play button. Two lines at 22sp and one label line keep the bottom block under the control.
            Text(
                text = title,
                style = daylightSerif(26.sp),
                color = DaylightColors.Ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("video_poster_title")
            )
            val creditLine = credit ?: hero?.credit
            Text(
                if (creditLine.isNullOrBlank()) "THEMENBILD" else "THEMENBILD · $creditLine",
                style = DaylightLabel,
                color = DaylightColors.Ivory.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VideoOverlayControls(
    state: VideoPlayerState,
    playheadMs: State<Int>? = null,
    playing: Boolean,
    /** Quiet on-frame title; blank hides the title row (source-compatible default). */
    title: String = "",
    /** Quiet on-frame source (poster credit); null hides the source line. */
    sourceLine: String? = null,
    onSeek: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onRetry: () -> Unit,
    onFullscreen: () -> Unit,
    onControlsInteracted: () -> Unit,
    fullscreenExit: Boolean = false,
    modifier: Modifier = Modifier
) {
    val speedLabel = formatSpeedLabel(VideoPlayerState.speedAt(state.speedIndex))
    // P2-11: the ticking playhead is read here (seek bar / time label) and
    // nowhere else in the overlay, so only this subtree recomposes per tick.
    val positionMs = playheadMs?.value ?: state.positionMs
    Box(modifier = modifier.fillMaxSize()) {
        // Quiet title + source, on the frame and auto-hiding with the rest
        // of the overlay (§3.4): present, never competing with the picture.
        // The top scrim is legibility only — it lets the title sit on the
        // picture and fades to nothing, like the bottom control scrim.
        if (title.isNotBlank()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.55f),
                            1f to Color.Transparent
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = daylightSerif(22.sp),
                    color = DaylightColors.Ivory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("video_title")
                )
                if (!sourceLine.isNullOrBlank()) {
                    Text(
                        text = sourceLine,
                        style = DaylightLabel,
                        color = DaylightColors.Ivory.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("video_source")
                    )
                }
            }
        }
        // G2b (29 Nov 2026, lane C): the play/pause button is always
        // composed — including while buffering. The old `if (!isBuffering)`
        // gate removed the only way to start playback exactly while the
        // stream was still loading: the device tests wait for
        // "Native Wiedergabe" (shown the moment the stream resolves) and
        // click immediately, landing in the buffering window where no
        // `video_play_pause` node existed. Tapping while buffering calls
        // player.play() (playWhenReady), so playback starts the moment the
        // stream is ready; while buffering the button carries a progress
        // ring instead of being replaced by a spinner.
        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            if (state.isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(84.dp),
                    strokeWidth = 3.dp,
                    color = com.example.ui.ds.PaletteB.AccentVioletLight
                )
            } else if (!state.isPlaying) {
                // Slow breathing halo while the frame waits for a tap. Reduce-motion (or Robolectric)
                // gets a still ring; the halo never competes with the title block below.
                val reduce = rememberReduceMotion()
                val pulse by rememberInfiniteTransition(label = "video_halo").guardedAnimateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
                    label = "video_halo_pulse"
                )
                val t = if (reduce) 0.4f else pulse
                androidx.compose.foundation.Canvas(Modifier.size(92.dp)) {
                    drawCircle(
                        color = com.example.ui.ds.PaletteB.GlowLavender.copy(alpha = 0.14f + 0.22f * (1f - t)),
                        radius = size.minDimension / 2f - 6.dp.toPx() * t,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
            VideoOverlayButton(
                icon = if (state.isPlaying) AppIcon.PAUSE else AppIcon.PLAY,
                contentDescription = if (state.isPlaying) "Pause" else "Abspielen",
                onClick = { onControlsInteracted(); onTogglePlay() },
                onFocusGained = onControlsInteracted,
                size = 72.dp,
                container = if (state.isPlaying) Color.Black.copy(alpha = 0.45f)
                else com.example.ui.ds.PaletteB.PrimaryFill.copy(alpha = 0.92f),
                modifier = Modifier.testTag("video_play_pause")
            )
        }
        // Before the first play the transport is two quiet glass controls, top-right (tempo + fullscreen),
        // so the bottom of the poster belongs to the title. Once playing, the full bar below takes over,
        // so each test tag exists exactly once.
        if (!playing && state.errorMessage == null) {
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                VideoOverlayTextButton(
                    text = speedLabel,
                    contentDescription = "Tempo $speedLabel, tippen für nächstes Tempo",
                    onClick = { onControlsInteracted(); onCycleSpeed() },
                    onFocusGained = onControlsInteracted,
                    modifier = Modifier.testTag("video_speed")
                )
                VideoOverlayButton(
                    icon = if (fullscreenExit) AppIcon.FULLSCREEN_EXIT else AppIcon.FULLSCREEN,
                    contentDescription = if (fullscreenExit) "Vollbild schließen" else "Vollbild",
                    onClick = { onControlsInteracted(); onFullscreen() },
                    onFocusGained = onControlsInteracted,
                    size = 48.dp,
                    container = Color.Transparent,
                    modifier = Modifier.testTag("video_fullscreen")
                )
            }
        }
        // Bottom zone only once the poster has handed over (playing): before
        // the first play it would sit on top of the poster's THEMENBILD /
        // credit lines. After playback ends the poster returns and the zone
        // hides again; replay is one tap on the centre button. An error
        // keeps the zone visible so retry stays reachable.
        if (playing || state.errorMessage != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.88f)
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, state.durationMs.coerceAtLeast(1).toFloat()),
                    onValueChange = { target ->
                        onControlsInteracted()
                        onSeek(target.toInt().coerceIn(0, state.durationMs))
                    },
                    valueRange = 0f..state.durationMs.coerceAtLeast(1).toFloat(),
                    enabled = state.durationMs > 0 && state.errorMessage == null,
                    colors = SliderDefaults.colors(
                        thumbColor = DaylightColors.Ivory,
                        activeTrackColor = com.example.ui.ds.PaletteB.AccentVioletLight,
                        inactiveTrackColor = DaylightColors.Ivory.copy(alpha = 0.26f),
                        disabledThumbColor = DaylightColors.Ivory.copy(alpha = 0.5f),
                        disabledActiveTrackColor = com.example.ui.ds.PaletteB.AccentVioletLight.copy(alpha = 0.4f),
                        disabledInactiveTrackColor = DaylightColors.Ivory.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.hasFocus) onControlsInteracted() }
                        .testTag("video_seek")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${formatPlaybackTimeMs(positionMs)} / ${formatPlaybackTimeMs(state.durationMs)}",
                        style = DaylightLabel,
                        color = DaylightColors.Ivory,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("video_elapsed")
                    )
                    Spacer(Modifier.weight(1f))
                    if (state.errorMessage != null) {
                        VideoOverlayTextButton(
                            text = "Erneut",
                            contentDescription = "Erneut versuchen",
                            onClick = { onControlsInteracted(); onRetry() },
                            onFocusGained = onControlsInteracted,
                            modifier = Modifier.testTag("video_retry")
                        )
                    }
                    VideoOverlayTextButton(
                        text = speedLabel,
                        contentDescription = "Tempo $speedLabel, tippen für nächstes Tempo",
                        onClick = { onControlsInteracted(); onCycleSpeed() },
                        onFocusGained = onControlsInteracted,
                        modifier = Modifier.testTag("video_speed")
                    )
                    VideoOverlayButton(
                        icon = if (fullscreenExit) AppIcon.FULLSCREEN_EXIT else AppIcon.FULLSCREEN,
                        contentDescription = if (fullscreenExit) "Vollbild schließen" else "Vollbild",
                        onClick = { onControlsInteracted(); onFullscreen() },
                        onFocusGained = onControlsInteracted,
                        size = 48.dp,
                        modifier = Modifier.testTag("video_fullscreen")
                    )
                }
            }
        }
    }
}

/** Round on-frame icon button: ivory glyph on a glass or violet disc, 48 dp minimum. */
@Composable
private fun VideoOverlayButton(
    icon: AppIcon,
    contentDescription: String,
    onClick: () -> Unit,
    onFocusGained: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier,
    container: Color = Color.Black.copy(alpha = 0.45f)
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .onFocusChanged { if (it.hasFocus) onFocusGained() },
        contentAlignment = Alignment.Center
    ) {
        ThemeIcon(icon = icon, size = size * 0.5f, tint = DaylightColors.Ivory)
    }
}

/** Small on-frame text button (speed, retry): same 48 dp target, no chrome. */
@Composable
private fun VideoOverlayTextButton(
    text: String,
    contentDescription: String,
    onClick: () -> Unit,
    onFocusGained: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .onFocusChanged { if (it.hasFocus) onFocusGained() }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Visible chip is smaller than the 48 dp touch target.
        Text(
            text = text,
            style = DaylightLabel,
            color = DaylightColors.Ivory,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(DsShape.pill)
                .background(Color.Black.copy(alpha = 0.40f))
                .border(BorderStroke(1.dp, DaylightColors.Ivory.copy(alpha = 0.28f)), DsShape.pill)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

/**
 * True when the learner has switched system animations off (animator duration scale 0). Read once per
 * composition; the video chrome then snaps instead of fading and the ambient halo stays still.
 */
@Composable
private fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Speed label for the German UI, shared with the podcast player (P2-25,
 * 29 Nov 2026): one formatter, one locale, no drift between players.
 * German decimal comma ("0,75×", "1,25×"); whole speeds stay short ("1×").
 */
fun formatSpeedLabel(speed: Float): String {
    val text = "%.2f".format(java.util.Locale.GERMANY, speed).trimEnd('0').trimEnd(',')
    return "${text}×"
}

@Composable
private fun ActiveCaption(
    outcome: VideoTranscriptIngestion.StudyOutcome?,
    positionMs: Int,
    playheadMs: State<Int>? = null,
    onWordTapped: (String, String) -> Unit
) {
    val served = outcome as? VideoTranscriptIngestion.StudyOutcome.Served ?: return
    val position = playheadMs?.value ?: positionMs
    val cue = served.study.transcript.cues.firstOrNull { activeCue(it.startMs, it.endMs, position) } ?: return
    val palette = LocalVibePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // 28 Nov 2026 (worker A): the old `#101214` was a stale spec-era
            // canvas hex; the caption background is the canvasBg token at
            // 0.8 alpha (near-black either way; the text is textPrimary).
            .padding(horizontal = DsSpace.md)
            .clip(RoundedCornerShape(16.dp))
            .background(com.example.ui.ds.PaletteB.AccentViolet.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, com.example.ui.ds.PaletteB.AccentVioletLight.copy(alpha = 0.26f)), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("video_active_caption")
    ) {
        TappableGermanText(text = cue.text, onWordTapped = onWordTapped, color = palette.textPrimary)
    }
}

private enum class TranscriptPanelKind { NOT_CURATED, LOADING, ERROR }

/** Shared surface for every transcript state: violet hairline, card tone, 20 dp radius. */
@Composable
private fun TranscriptPanelSurface(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(com.example.ui.ds.PaletteB.CardSurface.copy(alpha = 0.72f))
            .border(BorderStroke(1.dp, com.example.ui.ds.PaletteB.BorderStroke), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun TranscriptKickerRow(statusChip: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("TRANSKRIPT", style = DaylightLabel, color = com.example.ui.ds.PaletteB.AccentVioletLight)
        if (statusChip != null) Text(
            statusChip,
            style = DaylightLabel,
            color = DaylightColors.Ivory,
            maxLines = 1,
            modifier = Modifier
                .clip(DsShape.pill)
                .background(com.example.ui.ds.PaletteB.AccentViolet.copy(alpha = 0.22f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Transcript panel for every state that is not "transcript available": not curated (honest, no
 * invented text), still loading (calm skeleton lines), or the lookup failed (retry when offered).
 */
@Composable
private fun TranscriptStatePanel(
    kind: TranscriptPanelKind,
    bodyDe: String,
    onRetry: (() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    TranscriptPanelSurface(modifier = Modifier.padding(horizontal = DsSpace.md).testTag("video_transcript_state")) {
        TranscriptKickerRow(
            statusChip = when (kind) {
                TranscriptPanelKind.NOT_CURATED -> "Nicht kuratiert"
                TranscriptPanelKind.LOADING -> "Lädt"
                TranscriptPanelKind.ERROR -> "Fehler"
            }
        )
        when (kind) {
            TranscriptPanelKind.LOADING -> {
                val reduce = rememberReduceMotion()
                val pulse by rememberInfiniteTransition(label = "video_transcript_skeleton").guardedAnimateFloat(
                    initialValue = 0.10f,
                    targetValue = 0.22f,
                    animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
                    label = "video_transcript_skeleton_pulse"
                )
                val a = if (reduce) 0.16f else pulse
                listOf(1f, 0.86f, 0.62f).forEach { w ->
                    Box(
                        Modifier
                            .fillMaxWidth(w)
                            .height(12.dp)
                            .clip(DsShape.pill)
                            .background(DaylightColors.Ivory.copy(alpha = a))
                    )
                }
                Text(bodyDe, style = DaylightLabel, color = palette.textSecondary)
            }
            else -> {
                Text(bodyDe, style = daylightSerif(17.sp), color = palette.textPrimary)
                if (kind == TranscriptPanelKind.NOT_CURATED) Text(
                    "Es wird kein Transkript erfunden: Wörter sind hier erst antippbar, wenn ein geprüfter Untertiteltrack vorliegt.",
                    style = DaylightLabel,
                    color = palette.textSecondary
                )
                if (kind == TranscriptPanelKind.ERROR && onRetry != null) DsGhostAction(text = "Erneut versuchen", onClick = onRetry)
            }
        }
    }
}

@Composable
private fun TranscriptStrip(
    cues: List<PublishedTranscriptCue>,
    positionMs: Int,
    playheadMs: State<Int>? = null,
    canSeek: Boolean,
    onSeek: (Int) -> Unit,
    onWordTapped: (String, String) -> Unit
) {
    val palette = LocalVibePalette.current
    val listState = rememberLazyListState()
    val now = playheadMs?.value ?: positionMs
    val activeIndex = cues.indexOfFirst { activeCue(it.startMs, it.endMs, now) }
    var follow by remember { mutableStateOf(true) }
    val dragging by listState.interactionSource.collectIsDraggedAsState()
    var userExpanded by remember { mutableStateOf<Boolean?>(null) }
    val expanded = userExpanded ?: true
    LaunchedEffect(dragging) { if (dragging) follow = false }
    LaunchedEffect(activeIndex, follow, expanded) {
        if (follow && expanded && activeIndex >= 0) listState.animateScrollToItem(activeIndex)
    }
    // 3 Dec 2026 (Instinct, Lane J): follow resumes 6 s after the reader lets go.
    LaunchedEffect(follow, dragging, listState.isScrollInProgress) {
        if (!follow && !dragging && !listState.isScrollInProgress) {
            kotlinx.coroutines.delay(6_000)
            follow = true
        }
    }
    TranscriptPanelSurface(modifier = Modifier.padding(horizontal = DsSpace.md).testTag("video_transcript_panel")) {
        TranscriptKickerRow(statusChip = "Geprüft")
        Text(
            "Tippe ein Wort für Übersetzung und Wortschatz",
            style = DaylightLabel,
            color = palette.textSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!follow && activeIndex >= 0) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { follow = true }
                        .testTag("video_jump_current"),
                    contentAlignment = Alignment.Center
                ) { DsPill(text = "Zur aktuellen Zeile", mood = DsMood.PRIMARY) }
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { userExpanded = !expanded }
                    .testTag("video_transcript_expand"),
                contentAlignment = Alignment.Center
            ) { DsPill(text = if (expanded) "Kompakt" else "Alle Zeilen", mood = DsMood.NEUTRAL) }
        }
        if (!expanded) {
            cues.getOrNull(activeIndex)?.let { c ->
                TappableGermanText(
                    text = c.text,
                    onWordTapped = onWordTapped,
                    color = palette.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (expanded) LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)
        ) { itemsIndexed(cues) { _, cue ->
            // B-P1-2 (29 Nov 2026): the cue Row used to be clickable for seek
            // while the word text inside it also fired onWordTapped — one tap
            // sought the video AND opened the word sheet. Seek now lives only
            // on the timestamp (explicit affordance, as in the podcast
            // transcript); tapping a word only looks the word up.
            // P2-11: the active cue reads the ticking playhead here.
            val active = activeCue(cue.startMs, cue.endMs, playheadMs?.value ?: positionMs)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // No token exists for the active-cue tint (28 Nov 2026,
                    // worker A — reviewed, deliberately unchanged).
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) com.example.ui.ds.PaletteB.AccentViolet.copy(alpha = 0.18f) else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                cue.startMs?.let { ms ->
                    Box(
                        modifier = Modifier
                            .clickable(enabled = canSeek) { onSeek(ms.toInt()) }
                            .semantics {
                                contentDescription = "Zu ${formatPlaybackTimeMs(ms.toInt())} springen"
                                role = Role.Button
                            }
                    ) {
                        Text(
                            formatPlaybackTimeMs(ms.toInt()),
                            style = DaylightLabel,
                            color = if (active) com.example.ui.ds.PaletteB.AccentVioletLight else palette.textSecondary
                        )
                    }
                }
                TappableGermanText(
                    text = cue.text,
                    onWordTapped = onWordTapped,
                    color = if (active) palette.textPrimary else palette.textSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        } }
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
 *
 * P2-10 (29 Nov 2026): the writes run on one shared scope (SupervisorJob +
 * IO) instead of a fresh `CoroutineScope(Dispatchers.IO)` per call — the old
 * pattern leaked an uncancelled scope per persist.
 */
private val videoPersistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * D-12 (29 Nov 2026): the resume position to persist for a player. A finished
 * video must not resume at its end: when playback ended, or the position is
 * within one second of the (known) duration, persist 0 so the next open
 * starts from the beginning.
 */
private fun resumePositionToPersist(player: Player): Long {
    val position = player.currentPosition.coerceAtLeast(0L)
    if (player.playbackState == Player.STATE_ENDED) return 0L
    val duration = player.duration
    if (duration != C.TIME_UNSET && duration > 0 && position >= duration - 1_000L) return 0L
    return position
}

private fun persistVideoPosition(
    dataStore: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>,
    resourceKey: String,
    positionMs: Long
) {
    videoPersistScope.launch {
        try {
            VideoPlaybackPrefs.write(dataStore, resourceKey, positionMs)
        } catch (error: Exception) {
            Log.w("VideoLearningPlayer", "Unable to persist video playback position", error)
        }
    }
}

@androidx.compose.runtime.Composable
private fun dpSp(v: Int): androidx.compose.ui.unit.TextUnit =
    with(androidx.compose.ui.platform.LocalDensity.current) { v.dp.toSp() }
