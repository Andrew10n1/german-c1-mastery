package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.HybridC1AudioController
import com.example.audio.LiveFeed
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastRssClient
import com.example.audio.rememberHybridC1AudioController
import com.example.domain.model.C1Pillar
import com.example.domain.model.ContextTrack
import com.example.domain.model.MediaImmersionMission
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.StateBlock
import com.example.ui.ds.StateBlockVariant

/*
 * Live feeds (12 Dec 2026): the feeds of `assets/podcasts/feed_registry.json` ([com.example.audio.LiveFeedRegistryLoader])
 * on the Podcasts screen. A feed card opens the newest episodes, fetched at open time from the publisher's RSS through
 * [PodcastRssClient.fetchFeed] (same size limits and 6 h cache as every other feed). An episode plays in the existing
 * [PodcastPlayerCard]. When the item carries `<podcast:transcript>`, the player loads that publisher transcript and the
 * rule-made exercises, fast dictation (when timed) and word list run under it ([liveFeedLearningExtras]); no model is called.
 * Episodes without a published transcript play as audio only.
 */

internal const val LIVE_FEEDS_TITLE = "Neue Folgen aus den Feeds"
internal const val LIVE_TRANSCRIPT_CHIP = "Transkript vom Anbieter"
internal const val LIVE_NO_TRANSCRIPT_CHIP = "Ohne Transkript"
internal const val LIVE_SWABIAN_CHIP = "Schwäbisch"
/** Feed cards shown before "Alle … Sendungen zeigen". */
internal const val LIVE_FEEDS_COLLAPSED = 6

internal fun liveFeedsToggleLabel(total: Int, expanded: Boolean): String =
    if (expanded) "Weniger Sendungen zeigen" else "Alle $total Sendungen zeigen"

/**
 * Chips on a feed card: the register, "Schwäbisch" for real dialect, the region for other regional feeds, and the
 * transcript note only where a check of the feed found transcripts.
 */
internal fun liveFeedChips(feed: LiveFeed): List<String> = listOfNotNull(
    feed.registerDe,
    LIVE_SWABIAN_CHIP.takeIf { feed.isSwabian },
    feed.regionDe?.takeIf { !feed.isSwabian }?.let { "aus $it" },
    LIVE_TRANSCRIPT_CHIP.takeIf { feed.transcriptInFeed == true }
)

/** Per-episode transcript chip, from the fetched feed item itself (never from the registry flag). */
internal fun liveEpisodeTranscriptChip(episode: PodcastEpisodeItem): String =
    if (episode.transcriptUrl != null && episode.transcriptMimeType != null) LIVE_TRANSCRIPT_CHIP else LIVE_NO_TRANSCRIPT_CHIP

/** Stable test tag for an episode row (audio URL hash, like the video feed rows). */
internal fun liveEpisodeTag(episode: PodcastEpisodeItem): String = "live_episode_${episode.audioUrl.hashCode().toUInt()}"

@Composable
internal fun LiveFeedsHeader() {
    Column(Modifier.fillMaxWidth().padding(top = 20.dp).testTag("live_feeds_head")) {
        SbeKicker("Live")
        Spacer(Modifier.height(4.dp))
        SbeTitle(text = LIVE_FEEDS_TITLE, size = 28.sp, maxLines = 2)
        Spacer(Modifier.height(6.dp))
        PodBody(
            "Die neuesten Folgen kommen beim Öffnen direkt aus dem RSS-Feed des Anbieters. " +
                "Liefert der Anbieter ein Transkript mit, liest du mit und übst mit Lückensätzen daraus.",
            color = SbeColors.TextSecondary, size = 14.sp
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LiveFeedCard(feed: LiveFeed, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .sbePress(onClick = onClick, onClickLabel = "Folgen anzeigen")
            .testTag("live_feed_${feed.id}")
            .clip(shape)
            .background(SbeColors.Surface1)
            .border(1.dp, SbeColors.Hairline, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(feed.title, style = com.example.ui.ds.daylightSerif(22.sp), color = SbeColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        PodBody(feed.publisher, color = SbeColors.TextSecondary, size = 13.sp)
        if (feed.notesDe.isNotBlank()) PodBody(feed.notesDe, color = SbeColors.TextSecondary, size = 14.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            liveFeedChips(feed).forEachIndexed { i, chip -> PodChip(chip, strong = false, tag = "live_feed_chip_${feed.id}_$i") }
        }
        feed.warningDe?.let { WarningNote(it, tag = "live_feed_warning_${feed.id}") }
    }
}

private sealed interface LiveFeedLoad {
    data object Loading : LiveFeedLoad
    data object Failed : LiveFeedLoad
    data class Ready(val episodes: List<PodcastEpisodeItem>) : LiveFeedLoad
}

@Composable
internal fun LiveFeedDetail(
    feed: LiveFeed,
    online: Boolean,
    episodesSource: (suspend (LiveFeed) -> Result<List<PodcastEpisodeItem>>)?,
    player: (@Composable (LiveFeed, PodcastEpisodeItem) -> Unit)?,
    onWordTapped: (String, String, String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    var tick by rememberSaveable(feed.id) { mutableIntStateOf(0) }
    val load by produceState<LiveFeedLoad>(LiveFeedLoad.Loading, feed.id, tick) {
        value = LiveFeedLoad.Loading
        val result = episodesSource?.invoke(feed) ?: PodcastRssClient.fetchFeed(context, feed.toFeedSpec(), forceRefresh = tick > 0)
        value = result.fold(
            onSuccess = { list -> LiveFeedLoad.Ready(list.filter { it.audioUrl.isNotBlank() }) },
            onFailure = { LiveFeedLoad.Failed }
        )
    }
    var playing by rememberSaveable(feed.id) { mutableStateOf<String?>(null) }
    when (val l = load) {
        LiveFeedLoad.Loading -> StateBlock(StateBlockVariant.Loading, modifier, label = "Folgen werden geladen …", tag = "live_feed_loading")
        LiveFeedLoad.Failed -> StateBlock(
            StateBlockVariant.Error, modifier,
            title = "Die Folgen lassen sich gerade nicht laden",
            body = if (online) "Der Anbieter hat nicht geantwortet. Versuch es noch einmal." else "Du bist offline. Für die Folgen brauchst du eine Internetverbindung.",
            onRetry = { tick++ }, tag = "live_feed_error"
        )
        is LiveFeedLoad.Ready -> LiveFeedEpisodes(
            feed = feed, episodes = l.episodes, online = online, playing = playing,
            onPlaying = { playing = it }, onOpenWebsite = { uri.openSafely(feed.websiteUrl) },
            player = player, onWordTapped = onWordTapped, modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveFeedEpisodes(
    feed: LiveFeed,
    episodes: List<PodcastEpisodeItem>,
    online: Boolean,
    playing: String?,
    onPlaying: (String?) -> Unit,
    onOpenWebsite: () -> Unit,
    player: (@Composable (LiveFeed, PodcastEpisodeItem) -> Unit)?,
    onWordTapped: (String, String, String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 120.dp)
                .testTag("live_feed_detail_${feed.id}"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SbeKicker(feed.publisher)
            SbeTitle(text = feed.title, size = 32.sp, maxLines = 3)
            feed.warningDe?.let { WarningNote(it, tag = "live_feed_detail_warning") }
            if (!online) {
                OfflineNotice("Zum Abspielen und für Transkripte brauchst du eine Internetverbindung.", tag = "live_feed_offline")
            }
            if (episodes.isEmpty()) {
                PodBody("Im Feed ist gerade keine Folge, die die App abspielen kann.", color = SbeColors.TextSecondary, tag = "live_feed_empty")
            }
            episodes.forEach { ep ->
                val isPlaying = playing == ep.audioUrl
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.fillMaxWidth()
                        .sbePress(onClick = { onPlaying(if (isPlaying) null else ep.audioUrl) }, onClickLabel = if (isPlaying) "Player schließen" else "Folge abspielen")
                        .testTag(liveEpisodeTag(ep))
                        .clip(shape).background(SbeColors.Surface1).border(1.dp, SbeColors.Hairline, shape).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(ep.title, style = com.example.ui.ds.daylightSerif(20.sp), color = SbeColors.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    val meta = listOf(ep.pubDate, ep.durationLabel.takeIf { it != "—" }.orEmpty()).filter { it.isNotBlank() }.joinToString(" · ")
                    if (meta.isNotEmpty()) PodBody(meta, color = SbeColors.TextSecondary, size = 13.sp)
                    if (ep.summaryDe.isNotBlank()) PodBody(ep.summaryDe, color = SbeColors.TextSecondary, size = 14.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PodChip(liveEpisodeTranscriptChip(ep), strong = false, tag = liveEpisodeTag(ep) + "_transcript")
                    }
                }
                if (isPlaying) {
                    if (player != null) player(feed, ep) else LiveEpisodePlayer(feed, ep, onWordTapped)
                }
            }
            PodBody(
                "Audio und Transkripte kommen beim Abspielen direkt vom Anbieter; nichts davon ist in der App gespeichert. " +
                    "Ein Transkript vom Anbieter ist nicht unabhängig geprüft.",
                color = SbeColors.TextTertiary, size = 13.sp
            )
            AppButton(text = "Seite des Anbieters öffnen", onClick = onOpenWebsite, style = AppButtonStyle.Tertiary, tag = "live_feed_website")
        }
    }
}

@Composable
private fun LiveEpisodePlayer(feed: LiveFeed, episode: PodcastEpisodeItem, onWordTapped: (String, String, String, String?) -> Unit) {
    val audio: HybridC1AudioController = rememberHybridC1AudioController()
    DisposableEffect(episode.audioUrl) { onDispose { audio.stop() } }
    val page = episode.sourceUrl ?: feed.websiteUrl
    val mission = remember(episode.audioUrl) {
        MediaImmersionMission(
            id = "live_${feed.id}_${episode.audioUrl.hashCode().toUInt()}", title = episode.title, sourceName = feed.publisher,
            sourceType = "PODCAST", podcastFeedId = "", externalUrl = page,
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
        modifier = Modifier.fillMaxWidth().testTag("live_feed_player"),
        // Only a publisher transcript is loaded here; starting a local KI transcript stays in the curated catalogue.
        showTranscript = episode.transcriptUrl != null,
        episodeOverride = episode,
        showWorkflowControls = false,
        scrollableContent = false,
        transcriptExtras = liveFeedLearningExtras(episode.audioUrl) { word, sentence -> onWordTapped(word, sentence, episode.title, page) }
    )
}
