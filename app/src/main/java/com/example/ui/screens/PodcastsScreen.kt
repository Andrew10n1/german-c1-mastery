package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastCatalogue
import com.example.audio.PodcastCatalogueEntry
import com.example.audio.PodcastCatalogueLoader
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PodcastMediaKind
import com.example.audio.PodcastOfflineStore
import com.example.audio.PodcastShow
import com.example.work.PodcastEpisodeDownloadWorker
import kotlinx.coroutines.flow.flowOf
import com.example.audio.PodcastTranscriptStatus
import com.example.audio.PodcastVerification
import com.example.audio.PublishedTranscript
import com.example.audio.WhisperRecognizer
import com.example.audio.rememberHybridC1AudioController
import com.example.data.resource.ConnectivityMonitor
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediaImmersionMission
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.components.SentenceTranslationUiState
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.WordMeaningSheet
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.StateBlock
import com.example.ui.ds.StateBlockVariant
import com.example.ui.ds.screenHeading
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Podcasts (8 Dec 2026; UNCOMPILED against the Android SDK, JVM-checked logic only). Real-world German
 * listening beyond audiobooks: a curated, bundled catalogue ([PodcastCatalogue], asset
 * `podcasts/podcast_catalogue.json`) of recordings that are streamed from Wikimedia Commons / archive.org,
 * never copied. Every card shows licence and transcript status as chips; cards whose licence is not
 * verified say so and only open the publisher page in the browser.
 *
 * The player, the transcript view and the on-device "KI-generiertes Transkript" flow are the existing
 * [PodcastPlayerCard] and [PodcastLocalAsrRepository]; nothing is rewritten here. Generating a transcript
 * stays an explicit tap ("Transkript erzeugen (KI, lokal)") and the 190 MB Whisper model download keeps its
 * own confirmation dialog inside the player card.
 *
 * Test seams: [catalogue] (skip the asset load), [online] (skip the connectivity monitor), [asrAvailable]
 * (skip the native-library check), [previewTranscript] (render a fixture transcript; production passes null)
 * and [player] (replace the heavy player card in behaviour tests).
 */
@Composable
fun PodcastsScreen(
    onBack: () -> Unit,
    wordLookupState: WordLookupUiState = WordLookupUiState.Idle,
    sentenceTranslationState: SentenceTranslationUiState? = null,
    onWordTapped: (word: String, sentence: String, sourceTitle: String, sourceUrl: String?) -> Unit = { _, _, _, _ -> },
    onSaveTappedWord: () -> Unit = {},
    onDismissWordSheet: () -> Unit = {},
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    catalogue: PodcastCatalogue? = null,
    initialEntryId: String? = null,
    online: Boolean? = null,
    asrAvailable: Boolean? = null,
    /** Live video feeds (direct MP4 from the publisher); tests pass an empty list or fixtures. */
    videoFeeds: List<com.example.audio.PodcastFeedSpec> = emptyList(),
    /** YouTube channels (official feed + embed player + transcript when captions exist). */
    youTubeChannels: List<com.example.youtube.YouTubeChannelSource> = emptyList(),
    initialYouTubeChannelId: String? = null,
    onYouTubeChannelConsumed: () -> Unit = {},
    /** Test seam: videos of a channel instead of a network fetch. */
    youTubeVideos: (suspend (com.example.youtube.YouTubeChannelSource) -> com.example.data.resource.YouTubeFeedResult)? = null,
    /** Test seam: episodes for a video feed instead of a network fetch. */
    videoEpisodes: (suspend (com.example.audio.PodcastFeedSpec) -> Result<List<PodcastEpisodeItem>>)? = null,
    previewTranscript: PublishedTranscript? = null,
    player: (@Composable (PodcastCatalogueEntry, PodcastEpisodeItem, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
    videoOnly: Boolean = false,
    /**
     * Live feeds from `podcasts/feed_registry.json` (12 Dec 2026). Null = load the registry asset, but only in production
     * (when [catalogue] is null too), so screen tests that pass a fixture catalogue keep their list unchanged.
     */
    liveFeeds: List<com.example.audio.LiveFeed>? = null,
    /** Test seam: episodes for a live feed instead of a network fetch. */
    liveEpisodes: (suspend (com.example.audio.LiveFeed) -> Result<List<PodcastEpisodeItem>>)? = null,
    /** Test seam: replaces the heavy player card under a live episode. */
    livePlayer: (@Composable (com.example.audio.LiveFeed, PodcastEpisodeItem) -> Unit)? = null,
    continueExploreCover: Boolean = false,
    /** Optional host witness for a selected player, without contacting the publisher. */
    catalogueVideoPlayer: (@Composable (title: String, source: String, identity: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    var loadTick by rememberSaveable { mutableIntStateOf(0) }
    val state by produceState<PodcastsLoad>(
        initialValue = if (catalogue != null) PodcastsLoad.Ready(catalogue) else PodcastsLoad.Loading,
        catalogue, loadTick, videoOnly
    ) {
        if (videoOnly) return@produceState
        if (catalogue != null) {
            value = PodcastsLoad.Ready(catalogue)
            return@produceState
        }
        value = PodcastsLoad.Loading
        value = withContext(Dispatchers.IO) { PodcastCatalogueLoader.load(context) }
            .fold(onSuccess = { PodcastsLoad.Ready(it) }, onFailure = { PodcastsLoad.Failed })
    }
    val liveOnline by produceState(initialValue = online ?: ConnectivityMonitor.isOnline(context), online) {
        if (online != null) {
            value = online
        } else {
            ConnectivityMonitor.onlineFlow(context).collect { value = it }
        }
    }
    val registryFeeds by produceState(initialValue = liveFeeds.orEmpty(), liveFeeds, videoOnly) {
        value = when {
            videoOnly -> emptyList()
            liveFeeds != null -> liveFeeds
            catalogue != null -> emptyList()
            else -> withContext(Dispatchers.IO) { com.example.audio.LiveFeedRegistryLoader.load(context) }
                .getOrNull()?.feeds.orEmpty()
        }
    }
    var liveFeedId by rememberSaveable { mutableStateOf<String?>(null) }
    val liveFeed = registryFeeds.firstOrNull { it.id == liveFeedId }
    var selectedId by rememberSaveable { mutableStateOf(initialEntryId) }
    var videoFeedId by rememberSaveable { mutableStateOf<String?>(null) }
    var ytChannelId by rememberSaveable { mutableStateOf(initialYouTubeChannelId) }
    var directChannel by rememberSaveable { mutableStateOf(initialYouTubeChannelId != null) }
    LaunchedEffect(initialYouTubeChannelId) {
        if (initialYouTubeChannelId != null) {
            ytChannelId = initialYouTubeChannelId
            directChannel = true
            onYouTubeChannelConsumed()
        }
    }
    val ytChannel = youTubeChannels.firstOrNull { it.id == ytChannelId }
    val ready = state as? PodcastsLoad.Ready
    val selected = ready?.catalogue?.entry(selectedId.orEmpty())
    val videoFeed = videoFeeds.firstOrNull { it.id == videoFeedId }
    val videoListPosition = rememberLazyListState()
    val podcastListPosition = rememberLazyListState()
    val keepEditorialCover = continueExploreCover && !videoOnly && videoFeed == null && ytChannel == null && liveFeed == null

    var activeVideo by remember { mutableStateOf<CatalogueVideo?>(null) }
    var playerOpen by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val listener = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) playerOpen = false
        }
        lifecycle.addObserver(listener)
        onDispose { lifecycle.removeObserver(listener) }
    }
    LaunchedEffect(liveOnline) { if (!liveOnline) playerOpen = false }
    LaunchedEffect(ytChannelId, videoFeedId) {
        if (activeVideo?.sourceId != (ytChannelId ?: videoFeedId)) {
            playerOpen = false
            activeVideo = null
        }
    }
    val watch = activeVideo?.takeIf { it.sourceId == (ytChannel?.id ?: videoFeed?.id) }
    val watchContent: (@Composable () -> Unit)? = watch?.let { item ->
        {
            CatalogueWatchRoom(item, liveOnline, playerOpen, { playerOpen = true }, onWordTapped, catalogueVideoPlayer)
        }
    }
    fun openVideo(video: CatalogueVideo) {
        if (!liveOnline) return
        activeVideo = video
        playerOpen = true
    }
    // Back unwinds video, source and catalogue in that order, including a direct channel handoff.
    fun backFromDetail() {
        if (watch != null) {
            playerOpen = false
            activeVideo = null
        } else if (ytChannel != null && directChannel) {
            ytChannelId = null; directChannel = false; onBack()
        } else {
            selectedId = null; videoFeedId = null; ytChannelId = null; liveFeedId = null
        }
    }
    BackHandler(enabled = selected != null || videoFeed != null || ytChannel != null || liveFeed != null) { backFromDetail() }

    Box(modifier.fillMaxSize().background(SbeColors.Canvas).testTag("podcasts")) {
        // Hören colour world (owner decision 12 Dec 2026): deep harbour blue behind the shows and the player.
        if (!videoOnly) com.example.ui.ds.SonareRoomStage(com.example.ui.ds.SonareRooms.Hoeren, Modifier.matchParentSize())
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            PodcastsTopBar(
                kicker = if (videoOnly || videoFeed != null || ytChannel != null) "Video" else "Podcasts",
                onBack = {
                    if (ytChannel != null || videoFeed != null || selected != null || liveFeed != null) backFromDetail()
                    else onBack()
                },
                backLabel = when {
                    watch != null -> "Zurück zu den Videos"
                    selected != null || videoFeed != null || liveFeed != null || ytChannel != null && !directChannel -> "Zurück zur Liste"
                    else -> "Zurück"
                },
                keepAboveArtwork = keepEditorialCover
            )
            if (keepEditorialCover) PodcastRoomCover(isEpisode = selected != null)
            if (videoOnly) VideoCatalogueCover(
                title = ytChannel?.name ?: videoFeed?.name ?: "Video-Mediathek",
                label = when {
                    watch == null -> ytChannel?.categoryDe ?: videoFeed?.categoryDe ?: "Entdecken"
                    !liveOnline -> "Offline"
                    playerOpen -> "Player"
                    else -> "Video ausgewählt"
                },
                depth = when {
                    watch != null -> if (playerOpen && liveOnline) .94f else .84f
                    ytChannel != null -> .76f
                    videoFeed != null -> .57f
                    else -> .16f
                },
                watchMode = watch != null,
            )
            if (liveFeed != null) {
                LiveFeedDetail(
                    liveFeed, online = liveOnline, episodesSource = liveEpisodes, player = livePlayer,
                    onWordTapped = onWordTapped, modifier = Modifier.weight(1f)
                )
            } else if (ytChannel != null) {
                YouTubeChannelDetail(ytChannel, liveOnline, youTubeVideos, ::openVideo, watchContent,
                    modifier = Modifier.weight(1f), showHeading = !videoOnly)
            } else if (videoFeed != null) {
                VideoFeedDetail(videoFeed, liveOnline, videoEpisodes, ::openVideo, watchContent,
                    modifier = Modifier.weight(1f), showHeading = !videoOnly)
            } else if (videoOnly) {
                PodcastList(
                    catalogue = null, online = liveOnline, onOpen = {}, videoFeeds = videoFeeds,
                    onOpenVideoFeed = { videoFeedId = it.id }, youTubeChannels = youTubeChannels,
                    onOpenYouTubeChannel = { ytChannelId = it.id }, modifier = Modifier.weight(1f),
                    showHarbourCover = false, dedicatedVideo = true, listPosition = videoListPosition
                )
            } else when (val s = state) {
                PodcastsLoad.Loading -> StateBlock(
                    StateBlockVariant.Loading, Modifier.weight(1f), label = "Podcasts werden geladen …",
                    skeleton = true, tag = "podcasts_loading"
                )
                PodcastsLoad.Failed -> StateBlock(
                    StateBlockVariant.Error, Modifier.weight(1f),
                    title = "Die Podcast-Liste lässt sich nicht laden",
                    body = "Die Liste gehört zur App und liegt nicht im Netz. Versuch es noch einmal; bleibt es so, fehlt sie in diesem Build.",
                    onRetry = { loadTick++ }, tag = "podcasts_error"
                )
                is PodcastsLoad.Ready -> when {
                    s.catalogue.entries.isEmpty() -> StateBlock(
                        StateBlockVariant.Empty, Modifier.weight(1f),
                        icon = Icons.Rounded.GraphicEq, title = "Noch keine Podcasts",
                        body = "Der Katalog in diesem Build ist leer.", tag = "podcasts_empty"
                    )
                    selected != null -> PodcastDetail(
                        catalogue = s.catalogue, entry = selected, online = liveOnline,
                        asrAvailable = asrAvailable ?: WhisperRecognizer.isNativeAvailable,
                        previewTranscript = previewTranscript, player = player,
                        onWordTapped = onWordTapped, modifier = Modifier.weight(1f)
                    )
                    else -> PodcastList(
                        catalogue = s.catalogue, online = liveOnline,
                        onOpen = { selectedId = it.id },
                        videoFeeds = videoFeeds,
                        onOpenVideoFeed = { videoFeedId = it.id },
                        youTubeChannels = youTubeChannels,
                        onOpenYouTubeChannel = { ytChannelId = it.id },
                        liveFeeds = registryFeeds,
                        onOpenLiveFeed = { liveFeedId = it.id },
                        modifier = Modifier.weight(1f), showHarbourCover = !keepEditorialCover,
                        listPosition = podcastListPosition
                    )
                }
            }
        }
        WordMeaningSheet(
            state = wordLookupState,
            onSave = onSaveTappedWord,
            onDismiss = onDismissWordSheet,
            sentenceTranslationState = sentenceTranslationState,
            onTranslateSentence = onTranslateSentence,
            onSpeakWord = onSpeakWord
        )
    }
}

private sealed interface PodcastsLoad {
    data object Loading : PodcastsLoad
    data object Failed : PodcastsLoad
    data class Ready(val catalogue: PodcastCatalogue) : PodcastsLoad
}

// ---------------------------------------------------------------------------------------------
// Pure helpers (unit-tested)
// ---------------------------------------------------------------------------------------------

/** "1 Std. 23 Min.", "9 Min.", "81 Sek."; empty when the length is unknown. */
internal fun podcastDurationDe(durationSec: Int?): String {
    val sec = durationSec ?: return ""
    if (sec < 90) return "$sec Sek."
    val minutes = (sec + 30) / 60
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m Min."
        m == 0 -> "$h Std."
        else -> "$h Std. $m Min."
    }
}

/** "ca. 66 MB"; empty when unknown. */
internal fun podcastSizeDe(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return ""
    val mb = ((bytes + 500_000L) / 1_000_000L).coerceAtLeast(1L)
    return "ca. $mb MB"
}

/** The chips of a card: licence first (honest when unverified), transcript status, then how it opens. */
internal data class PodcastChips(val licence: String, val transcript: String, val access: String?)

internal fun podcastChips(entry: PodcastCatalogueEntry): PodcastChips = PodcastChips(
    licence = entry.licenseName ?: "Lizenz nicht geprüft",
    transcript = entry.transcript.chipDe,
    access = when (entry.mediaKind) {
        PodcastMediaKind.AUDIO -> null
        PodcastMediaKind.VIDEO_FILE -> if (entry.isPlayableVideo) "Video in der App" else "Video, nur Link"
        PodcastMediaKind.PAGE -> "Nur Link"
    }
)

/** "9 Min. · ca. 81 MB · Deutsch · 2020-10-07"; unknown parts are left out. */
internal fun podcastMetaLine(entry: PodcastCatalogueEntry): String = listOfNotNull(
    podcastDurationDe(entry.durationSec).takeIf { it.isNotEmpty() },
    podcastSizeDe(entry.audioBytes).takeIf { it.isNotEmpty() && entry.isStreamable },
    if (entry.language.startsWith("de")) "Deutsch" else entry.language,
    entry.publishedOn
).joinToString(" · ")

/** Catalogue eligibility; current device support and connectivity are checked at the action. */
internal fun podcastCanOfferAsr(entry: PodcastCatalogueEntry): Boolean =
    entry.isStreamable && entry.transcript == PodcastTranscriptStatus.ASR_POSSIBLE

internal fun UriHandler.openSafely(url: String) {
    runCatching { openUri(url) }
}

// ---------------------------------------------------------------------------------------------
// Top bar, list
// ---------------------------------------------------------------------------------------------

@Composable
private fun PodcastsTopBar(kicker: String, onBack: () -> Unit, backLabel: String, keepAboveArtwork: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(if (keepAboveArtwork) Modifier.editorialChromeAboveArt() else Modifier)
            .padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .sbePress(onClick = onBack, onClickLabel = backLabel)
                .testTag("podcasts_back")
                .clip(CircleShape)
                .background(SbeColors.Surface2)
                .border(1.dp, SbeColors.Hairline, CircleShape)
                .semantics { contentDescription = backLabel },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = SbeColors.AccentText,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.size(12.dp))
        SbeKicker(kicker, modifier = Modifier.weight(1f))
    }
}

private sealed interface PodcastRow {
    data class Header(val show: PodcastShow) : PodcastRow
    data class Episode(val entry: PodcastCatalogueEntry) : PodcastRow
}

@Composable
private fun PodcastList(
    catalogue: PodcastCatalogue?,
    online: Boolean,
    onOpen: (PodcastCatalogueEntry) -> Unit,
    videoFeeds: List<com.example.audio.PodcastFeedSpec> = emptyList(),
    onOpenVideoFeed: (com.example.audio.PodcastFeedSpec) -> Unit = {},
    youTubeChannels: List<com.example.youtube.YouTubeChannelSource> = emptyList(),
    onOpenYouTubeChannel: (com.example.youtube.YouTubeChannelSource) -> Unit = {},
    liveFeeds: List<com.example.audio.LiveFeed> = emptyList(),
    onOpenLiveFeed: (com.example.audio.LiveFeed) -> Unit = {},
    modifier: Modifier = Modifier,
    showHarbourCover: Boolean = true,
    dedicatedVideo: Boolean = false,
    listPosition: LazyListState = rememberLazyListState()
) {
    var liveFeedsExpanded by rememberSaveable { mutableStateOf(false) }
    val featured = remember(catalogue) { catalogue?.let { podcastFeaturedEntry(it) } }
    val rows = remember(catalogue, featured) {
        catalogue?.groupedByShow().orEmpty().flatMap { (show, entries) ->
            val rest = entries.filter { it.id != featured?.id }
            if (rest.isEmpty()) emptyList()
            else listOf<PodcastRow>(PodcastRow.Header(show)) + rest.map { PodcastRow.Episode(it) }
        }
    }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listPosition,
            modifier = Modifier.widthIn(max = 620.dp).fillMaxSize().testTag("podcasts_list"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "intro") {
                Column(Modifier.fillMaxWidth().testTag("podcasts_intro")) {
                    // Hören world masthead: glowing harbour line art over the deep blue (12 Dec 2026).
                    if (showHarbourCover) {
                        com.example.ui.ds.SonareHarbourLineArt(
                            world = com.example.ui.ds.SonareRooms.Hoeren,
                            modifier = Modifier.fillMaxWidth().height(170.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                    if (!dedicatedVideo) {
                        SbeTitle(text = if (catalogue == null) "Video-Mediathek" else "Echtes Deutsch im Gespräch", size = 40.sp, maxLines = 3)
                        Spacer(Modifier.height(10.dp))
                    }
                    PodBody(
                        if (catalogue == null) "Sendungen und Kanäle aus dem deutschsprachigen Raum."
                        else "Gespräche, Vorträge und Dokus. Zu jeder Folge siehst du die Quelle."
                    )
                    if (!online) {
                        Spacer(Modifier.height(14.dp))
                        OfflineNotice(
                            "Du bist offline. Die Liste kannst du lesen; Streams und Transkripte brauchen eine Verbindung.",
                            tag = "podcasts_offline"
                        )
                    }
                }
            }
            if (dedicatedVideo && videoFeeds.isEmpty() && youTubeChannels.isEmpty()) item(key = "empty-video-sources") {
                InsightEmpty("Keine Videosender verfügbar", "Die Mediathek enthält noch keine Quellen.", tag = "video_catalogue_empty")
            }
            featured?.let { f ->
                item(key = "featured_${f.id}") {
                    FeaturedEpisodeCard(f, showTitle = catalogue?.shows?.firstOrNull { it.id == f.showId }?.title, onPlay = { onOpen(f) })
                }
            }
            if (liveFeeds.isNotEmpty()) {
                item(key = "live_feeds_head") { LiveFeedsHeader() }
                // 12 Dec 2026: the registry holds dozens of feeds; the list shows the first few and a toggle for the rest.
                val shown = if (liveFeedsExpanded) liveFeeds else liveFeeds.take(LIVE_FEEDS_COLLAPSED)
                items(shown, key = { "lf_${it.id}" }) { f -> LiveFeedCard(f, onClick = { onOpenLiveFeed(f) }) }
                if (liveFeeds.size > LIVE_FEEDS_COLLAPSED) {
                    item(key = "live_feeds_toggle") {
                        AppButton(
                            text = liveFeedsToggleLabel(liveFeeds.size, liveFeedsExpanded),
                            onClick = { liveFeedsExpanded = !liveFeedsExpanded },
                            style = AppButtonStyle.Tertiary,
                            tag = "live_feeds_toggle"
                        )
                    }
                }
            }
            if (videoFeeds.isNotEmpty()) {
                item(key = "video_feeds_head") {
                    Column(Modifier.fillMaxWidth().padding(top = 20.dp).testTag("video_feeds_head")) {
                        SbeKicker("Video")
                        Spacer(Modifier.height(4.dp))
                        SbeTitle(text = "Sendungen im Bild", size = 28.sp, maxLines = 2)
                    }
                }
                items(videoFeeds, key = { "vf_${it.id}" }) { f -> VideoFeedCard(f, onClick = { onOpenVideoFeed(f) }) }
            }
            if (youTubeChannels.isNotEmpty()) {
                item(key = "yt_channels_head") {
                    Column(Modifier.fillMaxWidth().padding(top = 20.dp).testTag("yt_channels_head")) {
                        SbeKicker("YouTube")
                        Spacer(Modifier.height(4.dp))
                        SbeTitle(text = "Kanäle", size = 28.sp, maxLines = 2)
                    }
                }
                items(youTubeChannels, key = { "yt_${it.id}" }) { c -> YouTubeChannelCard(c, onClick = { onOpenYouTubeChannel(c) }) }
            }
            items(rows, key = { row ->
                when (row) {
                    is PodcastRow.Header -> "show_${row.show.id}"
                    is PodcastRow.Episode -> "ep_${row.entry.id}"
                }
            }) { row ->
                when (row) {
                    is PodcastRow.Header -> ShowHeader(row.show, catalogue?.entries?.count { it.showId == row.show.id } ?: 0)
                    is PodcastRow.Episode -> EpisodeCard(row.entry, onClick = { onOpen(row.entry) })
                }
            }
            catalogue?.footerDe?.let { footer ->
                item(key = "footer") {
                    Column(Modifier.fillMaxWidth().padding(top = 20.dp).testTag("podcasts_footer")) {
                        SbeKicker("Quellen", color = SbeColors.TextTertiary)
                        Spacer(Modifier.height(6.dp))
                        PodBody(footer, color = SbeColors.TextTertiary, size = 13.sp)
                    }
                }
            }
        }
    }
}

/** A violet-family tile colour per show (hue 255..285, stable per id): violet-only art direction, no theme colours. */
internal fun podcastShowTileColor(showId: String): androidx.compose.ui.graphics.Color {
    val hue = 255f + (Math.abs(showId.hashCode()) % 31)
    return androidx.compose.ui.graphics.Color.hsv(hue, 0.55f, 0.50f)
}

/** First letter of the show title for the tile; "?" never shows because a blank title falls back to a dot. */
internal fun podcastShowInitial(title: String): String =
    title.trim().firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "\u00B7"

/** One short meta line: publisher and episode count. */
internal fun podcastShowMeta(publisher: String, count: Int): String =
    listOfNotNull(publisher.takeIf { it.isNotBlank() }, if (count > 0) (if (count == 1) "1 Folge" else "$count Folgen") else null)
        .joinToString(" · ")

@Composable
private fun ShowHeader(show: PodcastShow, episodeCount: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 24.dp).testTag("podcast_show_${show.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(14.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(podcastShowTileColor(show.id), podcastShowTileColor(show.id).copy(alpha = 0.55f))
                )),
            contentAlignment = Alignment.Center
        ) {
            Text(podcastShowInitial(show.title), style = com.example.ui.ds.daylightSerif(26.sp), color = androidx.compose.ui.graphics.Color.White)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SbeTitle(text = show.title, size = 24.sp, maxLines = 2)
            val meta = podcastShowMeta(show.publisher, episodeCount)
            if (meta.isNotEmpty()) {
                Text(
                    meta, style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = SbeColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * The one episode the list leads with: the shortest streamable one (an unknown length counts as longest), the newest
 * among equals. The catalogue's episodes are 20 to 129 minutes, so "newest" would lead with a two-hour lecture.
 */
internal fun podcastFeaturedEntry(catalogue: PodcastCatalogue): PodcastCatalogueEntry? =
    catalogue.entries.filter { it.isStreamable }
        .sortedWith(
            compareBy<PodcastCatalogueEntry> { it.durationSec ?: Int.MAX_VALUE }
                .thenByDescending { it.publishedOn.orEmpty() }
        )
        .firstOrNull()

/** "1 Std. 23 Min. · 2019": the two facts that decide whether to press play. Everything else is in the detail. */
internal fun podcastShortMeta(entry: PodcastCatalogueEntry): String = listOfNotNull(
    podcastDurationDe(entry.durationSec).takeIf { it.isNotEmpty() },
    entry.publishedOn?.take(4)?.takeIf { it.length == 4 }
).joinToString(" · ")

@Composable
private fun FeaturedEpisodeCard(entry: PodcastCatalogueEntry, showTitle: String?, onPlay: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("podcast_featured_${entry.id}")
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SbeKicker("Hier anfangen")
        Text(
            text = entry.title,
            style = com.example.ui.ds.daylightSerif(28.sp),
            color = SbeColors.TextPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        val meta = listOfNotNull(showTitle, podcastShortMeta(entry).takeIf { it.isNotEmpty() }).joinToString(" · ")
        if (meta.isNotEmpty()) PodBody(meta, color = SbeColors.TextSecondary, size = 14.sp)
        entry.warningDe?.let { WarningNote(it, tag = "podcast_warning_${entry.id}") }
        AppButton(
            text = "Anhören",
            onClick = onPlay,
            icon = Icons.Rounded.PlayArrow,
            tag = "podcast_featured_play_${entry.id}"
        )
    }
}

/**
 * One compact row: play glyph, title, duration and year. The description, transcript status, level note and
 * licence live one tap deeper in the detail. Only what changes how the row opens (video, link only) and a
 * personality-rights / political warning stay visible here, so no honest label is lost.
 */
@Composable
private fun EpisodeCard(entry: PodcastCatalogueEntry, onClick: () -> Unit) {
    val chips = podcastChips(entry)
    val playable = entry.isStreamable || entry.isPlayableVideo
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .sbePress(onClick = onClick, onClickLabel = if (entry.isStreamable) "Folge öffnen" else "Details öffnen")
            .testTag("podcast_row_${entry.id}")
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(SbeColors.Surface1)
                .border(1.dp, SbeColors.Hairline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (playable) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = SbeColors.AccentText, modifier = Modifier.size(24.dp))
            } else {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = SbeColors.TextTertiary, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = entry.title,
                style = com.example.ui.ds.daylightSerif(19.sp),
                color = SbeColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOfNotNull(
                podcastShortMeta(entry).takeIf { it.isNotEmpty() },
                chips.access,
                "Hinweis".takeIf { entry.warningDe != null }
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = SbeColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("podcast_meta_${entry.id}")
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Detail
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PodcastDetail(
    catalogue: PodcastCatalogue,
    entry: PodcastCatalogueEntry,
    online: Boolean,
    asrAvailable: Boolean,
    previewTranscript: PublishedTranscript?,
    player: (@Composable (PodcastCatalogueEntry, PodcastEpisodeItem, Boolean) -> Unit)?,
    onWordTapped: (String, String, String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val show = catalogue.show(entry.showId)
    val uri = LocalUriHandler.current
    val chips = podcastChips(entry)
    val episode = remember(entry, show?.title) { entry.toEpisodeItem(show?.title ?: entry.publisher) }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 120.dp)
                .testTag("podcast_detail_${entry.id}"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (episode != null) PodcastEpisodeCover(entry, show?.title ?: entry.publisher) else Column {
                SbeKicker(show?.title ?: entry.publisher)
                Spacer(Modifier.height(6.dp))
                // Editorial standard (12 Dec 2026): the episode title at cover scale with the Hören ink rule under it.
                SbeTitle(text = entry.title, size = 40.sp, maxLines = 4)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.width(56.dp).height(2.dp).background(com.example.ui.ds.SonareRooms.Hoeren.ink))
                val meta = podcastMetaLine(entry)
                if (meta.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    PodBody(meta, color = SbeColors.TextSecondary, size = 14.sp)
                }
                entry.topicDe?.let {
                    Spacer(Modifier.height(4.dp))
                    PodBody(it, color = SbeColors.TextSecondary)
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PodChip(chips.transcript, strong = false, tag = "podcast_detail_transcript")
                    chips.access?.let { PodChip(it, strong = false, tag = "podcast_detail_access") }
                }
            }

            entry.warningDe?.let { WarningNote(it, tag = "podcast_detail_warning") }
            if (entry.levelNoteDe.isNotBlank()) {
                PodBody("Schwierigkeit (modellgeschätzt): ${entry.levelNoteDe}", color = SbeColors.TextSecondary)
            }

            if (episode != null) {
                val download = rememberPodcastDownload(episode)
                val offlineCopyState = download.copy
                if (!online && offlineCopyState.value == null) {
                    OfflineNotice(
                        "Zum Abspielen brauchst du eine Internetverbindung. Ein Transkript, das du früher erzeugt hast, bleibt lesbar.",
                        tag = "podcast_detail_offline"
                    )
                }
                if (!online && offlineCopyState.value != null) {
                    OfflineNotice(
                        "Diese Folge liegt auf dem Gerät und spielt auch offline.",
                        tag = "podcast_detail_offline_ready"
                    )
                }
                val eligiblePreview = previewTranscript?.takeIf { entry.transcript != PodcastTranscriptStatus.NONE }
                val showTranscript = rememberTranscriptVisibility(entry, episode, eligiblePreview != null)
                val episodeAudio = if (player == null) androidx.compose.runtime.key(episode.audioUrl) { rememberHybridC1AudioController() } else null
                if (player != null) {
                    player(entry, episode, showTranscript.value)
                } else if (episodeAudio != null) {
                    DefaultPlayer(entry, episode, showTranscript.value, eligiblePreview, episodeAudio, onWordTapped)
                }
                if (podcastCanOfferAsr(entry) && !showTranscript.value) {
                    TranscriptActionCard(entry, episode, asrAvailable, online, onStart = { showTranscript.request() })
                }
                AttributionCard(entry, onOpenPage = { uri.openSafely(entry.pageUrl) })
                OfflineDownloadCard(entry, episode, offlineCopyState, download.state, download.available)
                // 9 Dec 2026: practice clips cut from the on-device transcript (empty state says to create one first).
                if (podcastCanOfferAsr(entry)) androidx.compose.runtime.key(episode.audioUrl) {
                    PodcastClipsSection(episode, modifier = Modifier.testTag("podcast_clips_slot"),
                        episodePlaying = episodeAudio?.let { it.isPlaying || it.isLoading } == true,
                        onStartClip = { episodeAudio?.let { if (it.isLoading) it.stop() else it.pause() } },
                        transcriptRefresh = showTranscript.value)
                }
                // 10 Dec 2026: curated colloquial clips with exercises (renders nothing when the episode has none).
                HoerenUebungClipsSection(entry, episode)
            } else if (entry.isPlayableVideo) {
                if (!online) {
                    OfflineNotice("Zum Abspielen brauchst du eine Internetverbindung.", tag = "podcast_detail_offline")
                }
                com.example.ui.components.VideoLearningPlayer(
                    resourceUrl = entry.pageUrl,
                    title = entry.title,
                    directVideoUrl = entry.videoUrl,
                    showSourcePill = false,
                    showOpenLink = false,
                    modifier = Modifier.fillMaxWidth().testTag("podcast_video_player")
                )
                com.example.ui.components.SentenceCardsSection(modifier = Modifier.fillMaxWidth().testTag("podcast_sentence_cards"))
            } else {
                LinkOnlyCard(entry, onOpenPage = { uri.openSafely(entry.pageUrl) })
            }

            if (episode == null) AttributionCard(entry, onOpenPage = { uri.openSafely(entry.pageUrl) })
        }
    }
}

/** A stationary radio dial sits behind the episode identity; only the player conveys progress. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PodcastEpisodeCover(entry: PodcastCatalogueEntry, source: String) {
    val ink = com.example.ui.ds.SonareRooms.Hoeren.ink
    val shape = RoundedCornerShape(20.dp)
    val titleSize = if (LocalDensity.current.fontScale > 1.35f) 25.sp else 34.sp
    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.verticalGradient(listOf(SbeColors.Surface2, SbeColors.Surface1)))
            .border(1.dp, SbeColors.Hairline, shape)
            .testTag("podcast_episode_cover")
    ) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width * .90f, size.height * .16f)
            val radius = size.width * .31f
            drawCircle(Brush.radialGradient(listOf(ink.copy(alpha = .17f), Color.Transparent), center, radius), radius, center)
            repeat(3) { i ->
                val r = radius * (.55f + i * .19f)
                drawArc(ink.copy(alpha = .20f - i * .04f), 26f, 220f, false,
                    center - Offset(r, r), Size(r * 2, r * 2), style = Stroke(1.dp.toPx()))
            }
        }
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PodBody(source, color = SbeColors.TextSecondary, size = 14.sp, tag = "podcast_episode_source")
            Text(entry.title, style = com.example.ui.ds.daylightSerif(titleSize, lineHeightEm = 1.12f),
                color = SbeColors.TextPrimary, modifier = Modifier.semantics { heading() }.testTag("podcast_episode_title"))
            Box(Modifier.width(36.dp).height(2.dp).background(ink))
            podcastMetaLine(entry).takeIf { it.isNotEmpty() }?.let { PodBody(it, color = SbeColors.TextSecondary, size = 14.sp) }
            entry.topicDe?.let { PodBody(it, color = SbeColors.TextSecondary) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PodChip(entry.transcript.chipDe, strong = false, tag = "podcast_detail_transcript")
            }
        }
    }
}

/** Whether the transcript section of the player is visible, and the explicit request that turns it on. */
private class TranscriptVisibility(
    private val requested: MutableState<Boolean>, private val auto: Boolean, private val canRequest: Boolean
) {
    val value: Boolean get() = auto || canRequest && requested.value
    fun request() { if (canRequest) requested.value = true }
}

@Composable
private fun rememberTranscriptVisibility(
    entry: PodcastCatalogueEntry,
    episode: PodcastEpisodeItem,
    hasPreview: Boolean
): TranscriptVisibility {
    val context = LocalContext.current
    val requested = rememberSaveable(entry.id, entry.transcript.name) { mutableStateOf(false) }
    // A transcript made earlier on this device is shown right away; creating one is never automatic.
    val eligible = podcastCanOfferAsr(entry)
    val cached by androidx.compose.runtime.key(episode.audioUrl, eligible) {
        produceState(false) {
            if (eligible) value = withContext(Dispatchers.IO) { PodcastLocalAsrRepository(context).cached(episode) != null }
        }
    }
    val auto = when (entry.transcript) {
        PodcastTranscriptStatus.PUBLISHED -> true
        PodcastTranscriptStatus.ASR_POSSIBLE -> cached || hasPreview
        PodcastTranscriptStatus.NONE -> false
    }
    return remember(requested, auto, eligible) { TranscriptVisibility(requested, auto, eligible) }
}

@Composable
private fun DefaultPlayer(
    entry: PodcastCatalogueEntry,
    episode: PodcastEpisodeItem,
    showTranscript: Boolean,
    previewTranscript: PublishedTranscript?,
    audio: HybridC1AudioController,
    onWordTapped: (String, String, String, String?) -> Unit
) {
    val mission = remember(entry.id) {
        MediaImmersionMission(
            id = "podcast_${entry.id}", title = entry.title, sourceName = entry.publisher,
            sourceType = "PODCAST", podcastFeedId = "", externalUrl = entry.pageUrl,
            contextTrack = ContextTrack.GENERAL, mappedPillar = C1Pillar.KONJUNKTIV,
            difficulty = "", goetheExamPartTag = "", listeningMissionDe = "",
            keyCollocationsToCatch = emptyList(), spokenFeaturesNoteDe = "",
            checkQuestionDe = "", checkOptions = emptyList(), correctOptionIndex = -1,
            checkExplanationDe = "", activeReactionPromptDe = "", sampleSovereignReactionDe = ""
        )
    }
    PodcastPlayerCard(
        mission = mission,
        audioController = audio,
        onWordTapped = onWordTapped,
        modifier = Modifier.fillMaxWidth(),
        showTranscript = showTranscript,
        episodeOverride = episode,
        // Player and transcript only: the card's guided workflow modes carry prompts we did not source.
        showWorkflowControls = false,
        // This screen sits in its own scroller; the card must not nest another one.
        scrollableContent = false,
        transcriptOverride = previewTranscript,
        transcriptExtras = podcastTranscriptExtras { word, sentence -> onWordTapped(word, sentence, entry.title, entry.pageUrl) },
        livingTranscriptExtras = livingPodcastTranscriptExtras(entry.verification, episode.audioUrl)
    )
}

/**
 * The learner's offline copy of this episode ("Für unterwegs"). Re-read when the download
 * work's state changes so the badge appears the moment the worker finishes; the card writes
 * back null after a delete.
 */
private data class PodcastDownloadUi(
    val copy: MutableState<PodcastOfflineStore.OfflineEpisode?>,
    val state: WorkInfo.State?,
    val available: Boolean
)

@Composable
private fun rememberPodcastDownload(episode: PodcastEpisodeItem): PodcastDownloadUi {
    val context = LocalContext.current.applicationContext
    val manager = remember(context) {
        // The AndroidX Startup initializer does not run in all hosts (including previews).
        try { WorkManager.getInstance(context) } catch (_: IllegalStateException) { null }
    }
    val url = episode.audioUrl
    val workInfos by remember(manager, url) {
        manager?.getWorkInfosForUniqueWorkFlow(PodcastEpisodeDownloadWorker.uniqueName(url))
            ?: flowOf(emptyList<WorkInfo>())
    }.collectAsState(initial = emptyList())
    val active = workInfos.firstOrNull { !it.state.isFinished }
    val state = active?.state ?: when {
        workInfos.any { it.state == WorkInfo.State.SUCCEEDED } -> WorkInfo.State.SUCCEEDED
        workInfos.any { it.state == WorkInfo.State.FAILED } -> WorkInfo.State.FAILED
        else -> null
    }
    val copy = remember(url) { mutableStateOf<PodcastOfflineStore.OfflineEpisode?>(null) }
    LaunchedEffect(context, url, state) {
        copy.value = withContext(Dispatchers.IO) { PodcastOfflineStore(context).infoFor(url) }
    }
    return PodcastDownloadUi(copy, state, manager != null)
}

/**
 * "Für unterwegs" (10 Dec 2026, item 10): the explicit Wi-Fi download of one episode for offline
 * listening, with the same honest cost note style as the Whisper card. States: not downloaded
 * (size from the catalogue), queued/running (Wi-Fi note), downloaded (badge + delete), failed
 * (plain error; the tap retries by re-enqueueing).
 */
@Composable
internal fun OfflineDownloadCard(
    entry: PodcastCatalogueEntry,
    episode: PodcastEpisodeItem,
    offlineCopyState: MutableState<PodcastOfflineStore.OfflineEpisode?>,
    workState: WorkInfo.State?,
    canDownload: Boolean
) {
    val context = LocalContext.current
    val running = workState == WorkInfo.State.RUNNING || workState == WorkInfo.State.ENQUEUED
    val failed = workState == WorkInfo.State.FAILED
    val offlineCopy = offlineCopyState.value
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(16.dp)
            .testTag("podcast_offline_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SbeKicker("Für unterwegs")
        when {
            offlineCopy != null -> {
                PodBody(
                    "Auf dem Gerät (${podcastSizeDe(offlineCopy.bytes)}): spielt auch ohne Internet.",
                    color = SbeColors.TextPrimary,
                    size = 14.sp,
                    tag = "podcast_offline_ready"
                )
                AppButton(
                    text = "Vom Gerät löschen",
                    onClick = {
                        PodcastOfflineStore(context).delete(episode.audioUrl)
                        offlineCopyState.value = null
                    },
                    style = AppButtonStyle.Secondary,
                    tag = "podcast_offline_delete"
                )
            }
            running -> {
                PodBody(
                    "Lädt im WLAN aufs Gerät. Du kannst die App inzwischen normal nutzen.",
                    color = SbeColors.TextSecondary,
                    size = 14.sp,
                    tag = "podcast_offline_running"
                )
            }
            else -> {
                val size = podcastSizeDe(entry.audioBytes)
                PodBody(
                    "Lädt die Folge ${if (size.isNotEmpty()) "($size) " else ""}nur im WLAN aufs Gerät. Danach spielt sie auch offline, etwa im Zug.",
                    color = SbeColors.TextSecondary,
                    size = 14.sp,
                    tag = "podcast_offline_cost"
                )
                if (failed) {
                    PodBody(
                        "Das Laden hat nicht geklappt. Tippe nochmal, um es erneut zu versuchen.",
                        color = SbeColors.TextSecondary,
                        size = 14.sp,
                        tag = "podcast_offline_failed"
                    )
                }
                if (!canDownload) {
                    PodBody("Downloads sind momentan nicht verfügbar.", color = SbeColors.TextSecondary, size = 14.sp)
                }
                AppButton(
                    text = "Für unterwegs laden",
                    enabled = canDownload,
                    onClick = {
                        PodcastEpisodeDownloadWorker.enqueue(
                            context, episode.audioUrl, entry.title, entry.publisher
                        )
                    },
                    style = AppButtonStyle.Secondary,
                    tag = "podcast_offline_download"
                )
            }
        }
    }
}

/**
 * The explicit "create a transcript" step for episodes without published text. It tells the learner what
 * will happen and what it costs before anything is downloaded; the model download itself is confirmed in the
 * player card's own dialog (existing consent flow).
 */
@Composable
private fun TranscriptActionCard(
    entry: PodcastCatalogueEntry,
    episode: PodcastEpisodeItem,
    asrAvailable: Boolean,
    online: Boolean,
    onStart: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(16.dp)
            .testTag("podcast_transcript_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SbeKicker("Transkript")
        PodBody("Zu dieser Folge gibt es kein veröffentlichtes Transkript.", color = SbeColors.TextPrimary)
        PodBody(PodcastLocalAsrRepository.NOTICE_DE, color = SbeColors.TextSecondary, size = 14.sp)
        val audioSize = podcastSizeDe(entry.audioBytes)
        val length = podcastDurationDe(entry.durationSec)
        PodBody(
            "Das kostet: einmalig das Sprachmodell (Whisper Small, ca. ${PodcastLocalAsrRepository.MODEL_DOWNLOAD_BYTES / 1_000_000L} MB), " +
                "nur im WLAN empfohlen. Dazu wird die Folge ${if (audioSize.isNotEmpty()) "($audioSize) " else ""}geladen und danach " +
                "wieder gelöscht. ${if (length.isNotEmpty()) "Bei $length Länge dauert das lange; " else ""}lass das Gerät währenddessen laden.",
            color = SbeColors.TextSecondary, size = 14.sp, tag = "podcast_transcript_cost"
        )
        if (!asrAvailable) {
            PodBody("Lokale Transkription ist in diesem App-Build nicht enthalten.", color = SbeColors.TextSecondary, size = 14.sp, tag = "podcast_transcript_unavailable")
        } else if (!online) {
            PodBody("Offline: Zum Erzeugen brauchst du eine Verbindung.", color = SbeColors.TextSecondary, size = 14.sp, tag = "podcast_transcript_offline")
        }
        AppButton(
            text = "Transkript erzeugen (KI, lokal)",
            onClick = onStart,
            enabled = asrAvailable && online,
            style = AppButtonStyle.Secondary,
            tag = "podcast_transcript_create"
        )
        // 8 Dec 2026: the durable alternative: background run (Wi-Fi/charging options, progress, cancel, resumable).
        if (asrAvailable) TranscriptPrepareSection(episode, enabled = true, onFinished = onStart)
    }
}

@Composable
private fun LinkOnlyCard(entry: PodcastCatalogueEntry, onOpenPage: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(16.dp)
            .testTag("podcast_link_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SbeKicker(if (entry.mediaKind == PodcastMediaKind.VIDEO_FILE) "Videodatei" else "Seite des Anbieters")
        PodBody(
            if (entry.mediaKind == PodcastMediaKind.VIDEO_FILE) {
                "Diese Folge liegt als Videodatei vor. Die App spielt sie nicht ab, du öffnest die Seite im Browser."
            } else {
                "Diese Karte öffnet nur die Seite des Anbieters im Browser. Die App streamt und kopiert hier nichts."
            },
            color = SbeColors.TextPrimary
        )
        PodBody(entry.verificationNoteDe, color = SbeColors.TextSecondary, size = 14.sp, tag = "podcast_verification_note")
        AppButton(
            text = "Seite im Browser öffnen",
            onClick = onOpenPage,
            tag = "podcast_open_page"
        )
    }
}

@Composable
private fun AttributionCard(entry: PodcastCatalogueEntry, onOpenPage: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(16.dp)
            .testTag("podcast_attribution"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SbeKicker("Quelle", color = SbeColors.TextTertiary)
        PodBody(entry.attributionDe, color = SbeColors.TextSecondary, size = 14.sp, tag = "podcast_credit")
        if (entry.isStreamable) {
            PodBody(podcastChips(entry).licence, color = SbeColors.TextSecondary, size = 14.sp, tag = "podcast_credit_license")
        }
        if (entry.showsVerificationNote) {
            PodBody(entry.verificationNoteDe, color = SbeColors.TextTertiary, size = 13.sp, tag = "podcast_verification_note")
        }
        if (entry.isStreamable || entry.mediaKind == PodcastMediaKind.VIDEO_FILE) {
            AppButton(
                text = "Quelle ansehen",
                onClick = onOpenPage,
                style = AppButtonStyle.Tertiary,
                tag = "podcast_open_source"
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Small pieces
// ---------------------------------------------------------------------------------------------

@Composable
internal fun PodBody(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SbeColors.TextSecondary,
    size: androidx.compose.ui.unit.TextUnit = 15.sp,
    tag: String? = null
) {
    Text(
        text = text,
        style = DaylightLabel.copy(
            fontSize = size,
            lineHeight = (size.value * 1.45f).sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Normal
        ),
        color = color,
        modifier = if (tag != null) modifier.testTag(tag) else modifier
    )
}

/** Small read-only label. [strong] is for the verified licence (accent text on the accent wash). */
@Composable
internal fun PodChip(text: String, strong: Boolean, tag: String) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 28.dp)
            .clip(shape)
            .background(if (strong) SbeColors.AccentWash else SbeColors.Surface2)
            .border(BorderStroke(1.dp, if (strong) SbeColors.Accent.copy(alpha = 0.5f) else SbeColors.Hairline), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) {}
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = DaylightLabel.copy(fontSize = 12.sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold),
            color = if (strong) SbeColors.AccentText else SbeColors.TextSecondary,
            maxLines = 2
        )
    }
}

/** Personality-rights / political-content note: quiet outlined box, no alarm colour, gold stays for achievements. */
@Composable
internal fun WarningNote(text: String, tag: String) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, SbeColors.HairlineStrong, shape)
            .padding(12.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Rounded.Info, contentDescription = "Hinweis", tint = SbeColors.AccentText, modifier = Modifier.size(20.dp))
        PodBody(text, color = SbeColors.TextSecondary, size = 13.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun OfflineNotice(text: String, tag: String) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SbeColors.Surface2)
            .padding(12.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Rounded.Info, contentDescription = "Offline", tint = SbeColors.AccentText, modifier = Modifier.size(20.dp))
        PodBody(text, color = SbeColors.TextSecondary, size = 14.sp, modifier = Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------------------------------------
// Video feeds (8 Dec 2026): publisher RSS with direct MP4 files, played in the app's video player
// ---------------------------------------------------------------------------------------------

@Composable
private fun VideoCatalogueCover(title: String, label: String, depth: Float, watchMode: Boolean) {
    val compact = watchMode || LocalDensity.current.fontScale > 1.2f
    val chapter = rememberSonareCinematicChapter(depth)
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 620.dp).fillMaxWidth().testTag("video_catalogue_stage")) {
            SonareCinematicBay(chapter, if (compact) 106.dp else 172.dp, if (compact) .49f else .85f,
                photoRes = com.example.ui.ds.DaylightPlaces.hamburg, textLegibilityFade = if (compact) .87f else .63f)
            Column(Modifier.fillMaxWidth().heightIn(min = if (compact) 97.dp else 161.dp)
                .padding(start = 6.dp, end = 8.dp, top = if (compact) 20.dp else 54.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.Bottom) {
                Text(label.uppercase(java.util.Locale.GERMAN), style = DaylightLabel.copy(fontSize = 12.sp),
                    color = SbeColors.AccentText)
                Text(title, style = com.example.ui.ds.daylightSerif(if (compact) 27.sp else 44.sp, lineHeightEm = 1.02f),
                    color = Color.White, maxLines = if (watchMode) 2 else 3, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.screenHeading().testTag("video_catalogue_stage_title"))
            }
        }
    }
}

@Composable
private fun VideoFeedCard(feed: com.example.audio.PodcastFeedSpec, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .sbePress(onClick = onClick, onClickLabel = "Folgen anzeigen")
            .testTag("video_feed_${feed.id}")
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(feed.name, style = com.example.ui.ds.daylightSerif(22.sp), color = SbeColors.TextPrimary)
        PodBody(feed.categoryDe, color = SbeColors.TextSecondary, size = 13.sp)
        PodBody("Folgen anzeigen", color = SbeColors.AccentText, size = 13.sp)
    }
}

private sealed interface VideoFeedLoad {
    data object Loading : VideoFeedLoad
    data object Failed : VideoFeedLoad
    data class Ready(val episodes: List<PodcastEpisodeItem>) : VideoFeedLoad
}

@Composable
private fun VideoFeedDetail(
    feed: com.example.audio.PodcastFeedSpec,
    online: Boolean,
    episodesSource: (suspend (com.example.audio.PodcastFeedSpec) -> Result<List<PodcastEpisodeItem>>)?,
    onSelect: (CatalogueVideo) -> Unit,
    watchContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    showHeading: Boolean = true
) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    var tick by rememberSaveable(feed.id) { mutableIntStateOf(0) }
    val load by produceState<VideoFeedLoad>(VideoFeedLoad.Loading, feed.id, tick) {
        value = VideoFeedLoad.Loading
        val result = episodesSource?.invoke(feed) ?: com.example.audio.PodcastRssClient.fetchFeed(context, feed)
        value = result.fold(
            onSuccess = { list -> VideoFeedLoad.Ready(list.filter { it.videoUrl != null }) },
            onFailure = { VideoFeedLoad.Failed }
        )
    }
    val listPosition = rememberScrollState()
    if (watchContent != null) {
        Box(modifier.fillMaxWidth()) { watchContent() }
        return
    }
    // StateBlock scrolls on its own, so loading and error states sit outside the scrolling column.
    when (val l = load) {
        VideoFeedLoad.Loading -> {
            StateBlock(StateBlockVariant.Loading, modifier, label = "Folgen werden geladen …", tag = "video_feed_loading")
            return
        }
        VideoFeedLoad.Failed -> {
            StateBlock(
                StateBlockVariant.Error, modifier,
                title = "Die Folgen lassen sich gerade nicht laden",
                body = if (online) "Der Sender hat nicht geantwortet. Versuch es noch einmal." else "Du bist offline. Für die Folgen und das Video brauchst du eine Internetverbindung.",
                onRetry = { tick++ }, tag = "video_feed_error"
            )
            return
        }
        is VideoFeedLoad.Ready -> VideoFeedEpisodes(feed, l.episodes, online, listPosition, onSelect,
            { uri.openSafely(feed.websiteUrl) }, modifier, showHeading)
    }
}

@Composable
private fun VideoFeedEpisodes(
    feed: com.example.audio.PodcastFeedSpec,
    episodes: List<PodcastEpisodeItem>,
    online: Boolean,
    listPosition: androidx.compose.foundation.ScrollState,
    onSelect: (CatalogueVideo) -> Unit,
    onOpenWebsite: () -> Unit,
    modifier: Modifier = Modifier,
    showHeading: Boolean = true
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(listPosition)
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 120.dp)
                .testTag("video_feed_detail_${feed.id}"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (showHeading) {
                SbeKicker(feed.categoryDe)
                SbeTitle(text = feed.name, size = 32.sp, maxLines = 3)
            }
            if (!online) {
                OfflineNotice("Für das Video brauchst du eine Internetverbindung.", tag = "video_feed_offline")
            }
            if (episodes.isEmpty()) {
                InsightEmpty("Keine abspielbaren Folgen", "In diesem Feed ist gerade keine Videodatei, die die App abspielen darf.",
                    tag = "video_feed_empty")
            }
            episodes.forEach { ep ->
                val stream = ep.videoUrl ?: return@forEach
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.fillMaxWidth()
                        .sbePress(onClick = { onSelect(CatalogueVideo.Feed(feed, ep, stream)) }, onClickLabel = "Video öffnen", enabled = online)
                        .testTag("video_episode_${ep.videoUrl.hashCode().toUInt()}")
                        .clip(shape).background(SbeColors.Surface1).border(1.dp, SbeColors.Hairline, shape).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(ep.title, style = com.example.ui.ds.daylightSerif(20.sp), color = SbeColors.TextPrimary)
                    val meta = listOf(ep.pubDate, ep.durationLabel.takeIf { it != "—" }.orEmpty()).filter { it.isNotBlank() }.joinToString(" · ")
                    if (meta.isNotEmpty()) PodBody(meta, color = SbeColors.TextSecondary, size = 13.sp)
                    if (ep.summaryDe.isNotBlank()) PodBody(ep.summaryDe, color = SbeColors.TextSecondary, size = 14.sp)
                    VideoPlaybackCaption(online)
                }
            }
            PodBody("Die Videos kommen beim Abspielen direkt vom Sender; nichts davon ist in der App gespeichert.", color = SbeColors.TextTertiary, size = 13.sp)
            AppButton(text = "Seite des Senders öffnen", onClick = onOpenWebsite, style = AppButtonStyle.Tertiary, tag = "video_feed_website")
        }
    }
}

@Composable
private fun YouTubeChannelCard(channel: com.example.youtube.YouTubeChannelSource, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .sbePress(onClick = onClick, onClickLabel = "Videos anzeigen")
            .testTag("yt_channel_${channel.id}")
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(channel.name, style = com.example.ui.ds.daylightSerif(22.sp), color = SbeColors.TextPrimary)
        PodBody(channel.categoryDe, color = SbeColors.TextSecondary, size = 13.sp)
        PodBody("Videos anzeigen", color = SbeColors.AccentText, size = 13.sp)
    }
}

@Composable
private fun YouTubeChannelDetail(
    channel: com.example.youtube.YouTubeChannelSource,
    online: Boolean,
    videosSource: (suspend (com.example.youtube.YouTubeChannelSource) -> com.example.data.resource.YouTubeFeedResult)?,
    onSelect: (CatalogueVideo) -> Unit,
    watchContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    showHeading: Boolean = true
) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    var tick by rememberSaveable(channel.id) { mutableIntStateOf(0) }
    val load by produceState<com.example.data.resource.YouTubeFeedResult?>(null, channel.id, tick) {
        value = null
        value = withContext(Dispatchers.IO) {
            videosSource?.invoke(channel) ?: com.example.data.resource.YouTubeChannelRepository.load(context, channel, force = tick > 0)
        }
    }
    val listPosition = rememberScrollState()
    if (watchContent != null) {
        Box(modifier.fillMaxWidth()) { watchContent() }
        return
    }
    when (val l = load) {
        null -> StateBlock(StateBlockVariant.Loading, modifier, label = "Videos werden geladen …", tag = "yt_loading")
        is com.example.data.resource.YouTubeFeedResult.Failed -> StateBlock(
            StateBlockVariant.Error, modifier,
            title = "Die Videos lassen sich gerade nicht laden",
            body = if (online) l.reasonDe else "Du bist offline. Für diesen Kanal ist keine nutzbare Liste gespeichert.",
            onRetry = { tick++ }, tag = "yt_error"
        )
        is com.example.data.resource.YouTubeFeedResult.Loaded -> Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(listPosition)
                    .padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 120.dp).testTag("yt_detail_${channel.id}"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (showHeading) {
                    SbeKicker(channel.categoryDe)
                    SbeTitle(text = channel.name, size = 32.sp, maxLines = 3)
                }
                if (l.stale) OfflineNotice("Gespeicherte Liste; neue Videos erscheinen, sobald du online bist.", tag = "yt_stale")
                if (!online) OfflineNotice("Für das Video brauchst du eine Internetverbindung.", tag = "yt_offline")
                if (l.videos.isEmpty()) InsightEmpty("Keine Videos in der Liste", "Der Kanal hat gerade keine Videos für diese Ansicht.", tag = "yt_empty")
                l.videos.forEach { v ->
                    val shape = RoundedCornerShape(16.dp)
                    Column(
                        Modifier.fillMaxWidth()
                            .sbePress(onClick = { onSelect(CatalogueVideo.YouTube(channel, v)) }, onClickLabel = "Video öffnen", enabled = online)
                            .testTag("yt_video_${v.videoId}")
                            .clip(shape).background(SbeColors.Surface1).border(1.dp, SbeColors.Hairline, shape).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(v.title, style = com.example.ui.ds.daylightSerif(20.sp), color = SbeColors.TextPrimary)
                        if (v.published.isNotBlank()) PodBody(v.published.take(10), color = SbeColors.TextSecondary, size = 13.sp)
                        VideoPlaybackCaption(online)
                    }
                }
                PodBody("Die Videos kommen beim Abspielen direkt von YouTube; nichts davon ist in der App gespeichert.", color = SbeColors.TextTertiary, size = 13.sp)
                AppButton(text = "Kanal auf YouTube öffnen", onClick = { uri.openSafely(channel.channelUrl) }, style = AppButtonStyle.Tertiary, tag = "yt_channel_open")
            }
        }
    }
}

private sealed interface CatalogueVideo {
    val sourceId: String
    val sourceName: String
    val title: String
    val identity: String

    data class Feed(val feed: com.example.audio.PodcastFeedSpec, val episode: PodcastEpisodeItem, val stream: String) : CatalogueVideo {
        override val sourceId get() = feed.id
        override val sourceName get() = feed.name
        override val title get() = episode.title
        override val identity get() = stream
    }

    data class YouTube(val channel: com.example.youtube.YouTubeChannelSource, val video: com.example.youtube.YouTubeVideoItem) : CatalogueVideo {
        override val sourceId get() = channel.id
        override val sourceName get() = channel.name
        override val title get() = video.title
        override val identity get() = video.videoId
    }
}

@Composable
private fun CatalogueWatchRoom(
    video: CatalogueVideo,
    online: Boolean,
    open: Boolean,
    onReopen: () -> Unit,
    onWordTapped: (String, String, String, String?) -> Unit,
    player: (@Composable (String, String, String) -> Unit)?,
) {
    val uri = LocalUriHandler.current
    var sourceOpenFailed by remember(video.identity) { mutableStateOf(false) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 24.dp).testTag("catalogue_watch_room"),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(video.title, style = com.example.ui.ds.daylightSerif(27.sp, lineHeightEm = 1.12f),
                color = SbeColors.TextPrimary, modifier = Modifier.screenHeading().testTag("catalogue_watch_title"))
            if (!online) {
                OfflineNotice("Offline: Deine Auswahl bleibt. Öffne den Player wieder, wenn du online bist.", tag = "catalogue_watch_offline")
            } else if (!open) {
                PodBody("Der Player ist geschlossen.", color = SbeColors.TextSecondary, size = 14.sp)
                AppButton("Player öffnen", onReopen, tag = "catalogue_watch_reopen")
            } else {
                androidx.compose.runtime.key(video.identity) {
                    if (player != null) player(video.title, video.sourceName, video.identity)
                    else when (video) {
                        is CatalogueVideo.Feed -> com.example.ui.components.VideoLearningPlayer(
                            resourceUrl = video.episode.sourceUrl?.takeUnless { it == video.feed.websiteUrl } ?: video.stream,
                            title = video.title, directVideoUrl = video.stream,
                            showSourcePill = true, showOpenLink = false,
                            modifier = Modifier.fillMaxWidth().testTag("video_feed_player")
                        )
                        is CatalogueVideo.YouTube -> com.example.ui.components.YouTubeLearningPlayer(
                            videoId = video.video.videoId, title = video.title, sourceName = "${video.sourceName} (YouTube)",
                            onWordTapped = onWordTapped, modifier = Modifier.fillMaxWidth().testTag("yt_player")
                        )
                    }
                }
            }
            if (video is CatalogueVideo.Feed) {
                PodBody("Quelle: ${video.sourceName} · Kein Download", color = SbeColors.TextSecondary, size = 13.sp)
                if (online) {
                    AppButton("Beim Sender öffnen", {
                        sourceOpenFailed = runCatching { uri.openUri(video.episode.sourceUrl ?: video.feed.websiteUrl) }.isFailure
                    }, style = AppButtonStyle.Tertiary, tag = "catalogue_watch_source")
                    if (sourceOpenFailed) PodBody("Die Seite konnte nicht geöffnet werden.", color = SbeColors.TextSecondary,
                        size = 13.sp, modifier = Modifier.testTag("catalogue_watch_source_error"))
                }
            }
        }
    }
}

@Composable
private fun VideoPlaybackCaption(online: Boolean) {
    PodBody(if (online) "Video öffnen" else "Offline nicht abspielbar", color = if (online) SbeColors.AccentText else SbeColors.TextSecondary, size = 13.sp)
}
