package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.components.DomainHero
import com.example.ui.components.DomainHeroBand
import com.example.ui.components.ImageCredit
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.data.resource.VideoTranscriptRepository
import com.example.domain.engine.VideoTranscriptIngestion
import com.example.ui.ExploreUiState
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsIconAction
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsStateKind
import com.example.ui.ds.DsStateView
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsShape
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.DsReadingBodyCompact
import com.example.ui.theme.DsReadingBodySmall
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.components.TopicImageWithCredit
import com.example.ui.components.variedDomainHero
import com.example.ui.components.secondaryHero
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordMeaningSheet
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.components.VideoLearningPlayer
import com.example.audio.rememberHybridC1AudioController
import kotlin.math.abs
import kotlin.math.sin

/** Entdecken tabs: four content categories plus the learner's completed items. */
internal enum class ExploreTab(val label: String) {
    MAGAZIN("Magazin"),
    ARTIKEL("Artikel"),
    VIDEOS("Videos"),
    PODCASTS("Podcasts"),
    ABGESCHLOSSEN("Abgeschlossen")
}

/** Every resource format maps to exactly one category tab (text-based formats read as Artikel). */
internal fun exploreCategoryFor(format: GermanResourceFormat): ExploreTab = when (format) {
    GermanResourceFormat.VISUAL_MAGAZINE -> ExploreTab.MAGAZIN
    GermanResourceFormat.VIDEO -> ExploreTab.VIDEOS
    GermanResourceFormat.PODCAST -> ExploreTab.PODCASTS
    else -> ExploreTab.ARTIKEL
}

/** Completed items live only under Abgeschlossen; category tabs show the rest. */
internal fun <T> filterForExploreTab(
    items: List<T>,
    tab: ExploreTab,
    format: (T) -> GermanResourceFormat,
    isCompleted: (T) -> Boolean
): List<T> =
    if (tab == ExploreTab.ABGESCHLOSSEN) items.filter(isCompleted)
    else items.filter { !isCompleted(it) && exploreCategoryFor(format(it)) == tab }

/**
 * Default tab: the first category tab (Magazin, Artikel, Videos, Podcasts)
 * that actually has content — never an empty tab. Falls back to Artikel.
 * (Entdecken resources, 29 Nov 2026 — device feedback: with the feeds down
 * the curated catalog holds only 2 Artikel, so the hardcoded ARTIKEL
 * default opened on a near-empty tab while Magazin held 11 items.)
 */
internal fun defaultExploreTab(
    items: List<GermanLearningResource>,
    completedUrls: Set<String>
): ExploreTab {
    val candidates = listOf(ExploreTab.MAGAZIN, ExploreTab.ARTIKEL, ExploreTab.VIDEOS, ExploreTab.PODCASTS)
    return candidates.firstOrNull { tab ->
        filterForExploreTab(items, tab, { it.format }, { it.url in completedUrls }).isNotEmpty()
    } ?: ExploreTab.ARTIKEL
}

/**
 * Thema chips show real German labels, never the raw source-tag enum names
 * (29 Nov 2026 — device feedback: BEFORE_AFTER / CULTURE_IMMERSION leaked
 * into the UI as visible chips). Filtering still matches the raw tag; only
 * the display label is translated. Unknown tags fall back to the raw value
 * so a new tag never vanishes from the filter row.
 */
internal fun sourceTagLabelDe(tag: String): String = when (tag) {
    "ACADEMIC" -> "Wissenschaft"
    "BEFORE_AFTER" -> "Vorher / Nachher"
    "CULTURE_IMMERSION" -> "Kultur & Eintauchen"
    "DATA_LITERACY" -> "Daten & Fakten"
    "GENERAL_COLLOQUIAL" -> "Alltagssprache"
    "ILLUSTRATED_LEARNING" -> "Lernen mit Bildern"
    "ILLUSTRATED_READING" -> "Lesen mit Bildern"
    "INFOGRAPHIC" -> "Infografik"
    "LEARNER_ADAPTED" -> "Für Lernende"
    "NATIVE_GERMAN" -> "Muttersprachlich"
    "NEWS" -> "Nachrichten"
    "PHOTO_DOCUMENTS" -> "Fotodokumente"
    "PROVIDER_ORIGINAL" -> "Original beim Anbieter"
    "PUBLISHER_MANUSCRIPTS" -> "Manuskripte"
    "REGIONAL_SWABIAN" -> "Schwäbisch"
    "SWISS_GERMAN_VARIANTS" -> "Schweizerdeutsch"
    "VISUAL_EXPLAINER" -> "Visuelle Erklärung"
    "VISUAL_PROCESS" -> "Prozesse im Bild"
    "WORKPLACE_TECHNICAL" -> "Beruf & Technik"
    "WRITING_REFERENCE" -> "Schreibwerkstatt"
    else -> tag
}

/**
 * Entdecken — curated authentic German media, rebuilt on the shared design
 * system (com.example.ui.ds). Filtering/sorting logic unchanged.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    state: ExploreUiState,
    interestTopics: Set<String>,
    onRefresh: () -> Unit,
    onToggleSave: (GermanLearningResource) -> Unit,
    isSaved: (GermanLearningResource) -> Boolean,
    onToggleCompleted: (GermanLearningResource) -> Unit = {},
    articleReaderState: com.example.ui.ArticleReaderUiState = com.example.ui.ArticleReaderUiState.Idle,
    wordLookupState: com.example.ui.WordLookupUiState = com.example.ui.WordLookupUiState.Idle,
    onOpenArticle: (GermanLearningResource) -> Unit = {},
    onDismissArticle: () -> Unit = {},
    onWordTapped: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    onSaveTappedWord: () -> Unit = {},
    onDismissWordSheet: () -> Unit = {},
    sentenceTranslationState: com.example.ui.SentenceTranslationUiState? = null,
    onTranslateSentence: () -> Unit = {},
    onSpeakWord: ((String) -> Unit)? = null,
    /** Resource selected in Bibliothek; opened once after Entdecken is composed. */
    resourceToOpen: GermanLearningResource? = null,
    onResourceOpenConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    var selectedTab by rememberSaveable {
        mutableStateOf(defaultExploreTab(state.report?.resources.orEmpty(), state.completedUrls))
    }
    // §47.5 editorial filters backed by real source data: Thema (sourceTags)
    // and Quelle (sourceName). Single-select; null = filter off.
    var selectedTopic by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSource by rememberSaveable { mutableStateOf<String?>(null) }
    // In-app study card for video/podcast/reference sources: the curated German
    // description is tappable (translate + save word) without inventing a transcript.
    var studyResource by remember { mutableStateOf<GermanLearningResource?>(null) }
    var audioSheetResource by remember { mutableStateOf<GermanLearningResource?>(null) }
    val completedUrls = state.completedUrls
    val lazyListState = rememberLazyListState()

    // (Bug scan A-06, 29 Nov 2026, corrected 29 Nov 2026 — Entdecken
    // resources.) A-06 made the entry refresh conditional on
    // `state.report == null` — but the initial state always carries the
    // curated report, so the condition was never true and the feeds were
    // never fetched on entry: Entdecken showed curated items only until
    // the user tapped the refresh icon. The condition is now "no live
    // feed items yet": a rotation with a loaded live report is still a
    // no-op (A-06's intent, kept), and a failed/empty load still retries
    // once on re-entry.
    LaunchedEffect(Unit) {
        val hasFeedItems = state.report?.resources?.any { it.origin != ResourceOrigin.CURATED } == true
        if (!hasFeedItems && !state.isLoading) onRefresh()
    }

    val allResources = state.report?.resources.orEmpty()
    val savedResourceUrls = state.savedResources.map { it.url }.toSet()

    val resources = filterForExploreTab(
        items = (allResources + state.savedResources).distinctBy { it.url },
        tab = selectedTab,
        format = { it.format },
        isCompleted = { it.url in completedUrls }
    ).filter { r -> selectedTopic == null || r.sourceTags.contains(selectedTopic) }
        .filter { r -> selectedSource == null || r.sourceName == selectedSource }
        .let { list ->
        // Saved-only items outside the live report appear only under Abgeschlossen.
        if (selectedTab == ExploreTab.ABGESCHLOSSEN) list else list.filter { r -> allResources.any { it.url == r.url } }
    }
        .sortedByDescending { resource ->
            val contentTerms = "${resource.title} ${resource.summaryDe} ${resource.sourceName}"
                .lowercase()
                .split(Regex("[^\\p{L}\\p{M}]+"))
                .filter(String::isNotBlank)
            interestTopics.sumOf { topic ->
                val topicTerms = topic.lowercase().split(Regex("[^\\p{L}\\p{M}]+"))
                topicTerms.count { target ->
                    contentTerms.any { content -> content.startsWith(target) || target.startsWith(content) }
                }
            }
        }

    val featuredResource = resources.firstOrNull()

    // §47.19: every catalogued format keeps an in-app route. Article-like
    // sources whose text may be reproduced open the native reader; a paywalled
    // or fetch-failed read lands on the reader's own failure state with
    // "Original im Browser öffnen", never a silent browser switch.
    // preferOriginal cards (graphics, interactions, rights notes) get no
    // text-reduced copy at all — NativeArticleRepository.load refuses them —
    // so they open the study card with the curated German description,
    // tappable words and the provider one tap away. Video/podcast/reference
    // sources use the same in-app surfaces; no transcript is invented.
    val openResource: (GermanLearningResource) -> Unit = { resource ->
        when (exploreOpenRoute(resource)) {
            ExploreOpenRoute.AUDIO_SHEET -> audioSheetResource = resource
            ExploreOpenRoute.STUDY_CARD -> studyResource = resource
            ExploreOpenRoute.READER -> onOpenArticle(resource)
            ExploreOpenRoute.EXTERNAL -> uriHandler.openUri(resource.url)
        }
    }

    // A saved source should open itself, not merely send the learner to the
    // catalogue. Clear stale filters and select its category before opening
    // the same in-app surface used by a tap on the Entdecken feed.
    LaunchedEffect(resourceToOpen?.url) {
        val pending = resourceToOpen ?: return@LaunchedEffect
        selectedTab = exploreCategoryFor(pending.format)
        selectedTopic = null
        selectedSource = null
        openResource(pending)
        onResourceOpenConsumed()
    }

    AmbientVibeBackdrop(modifier = modifier) {
        // Capped measure (29 Nov 2026, visual pass): the feed centres at the
        // DsScreen 620dp cap instead of stretching full-width on wide screens —
        // the same measure Heute uses. The LazyColumn keeps its own scroll state.
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 620.dp).fillMaxSize(),
            state = lazyListState,
            contentPadding = PaddingValues(horizontal = DsSpace.screenX, vertical = DsSpace.lg),
            verticalArrangement = Arrangement.spacedBy(DsSpace.cardGap)
        ) {
            // Header + filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                    // Redesign 26 Nov 2026 (Instinct): decorative atelier scene removed so
                    // the first viewport shows content, not an empty hero.
                    // (Experience direction §02, 29 Nov 2026.) No subtitle:
                    // the section index below already names the categories,
                    // so the masthead is kicker + title only.
                    ExploreHero(isLoading = state.isLoading, onRefresh = onRefresh)
                    ExploreTopicStrip(
                        topics = allResources.flatMap { it.sourceTags }.distinct().sorted()
                            .map { it to sourceTagLabelDe(it) },
                        selected = selectedTopic,
                        onPick = { tag -> selectedTopic = if (selectedTopic == tag) null else tag }
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.xl),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(
                            count = ExploreTab.entries.size,
                            key = { index -> "tab:${ExploreTab.entries[index].name}" }
                        ) { index ->
                            val tab = ExploreTab.entries[index]
                            ExploreSectionIndexItem(
                                label = tab.label,
                                selected = selectedTab == tab,
                                palette = palette,
                                onClick = { selectedTab = tab }
                            )
                        }
                    }
                    // Hairline under the section index: navigation ends here,
                    // content begins below.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.textPrimary.copy(alpha = 0.08f))
                    )
                    // §47.5 second filter row: Thema and Quelle, from real
                    // source metadata. Shown only when there is something to
                    // filter by, so curated minimums never show empty chips.
                    // (Experience direction §02, 29 Nov 2026.) The filter
                    // row uses the same quiet index treatment as the tabs —
                    // plain text labels, no pill wall. Filtering itself is
                    // unchanged.
                    val topicOptions = remember(allResources) {
                        allResources.flatMap { it.sourceTags }.distinct().sorted()
                    }
                    val sourceOptions = remember(allResources) {
                        allResources.map { it.sourceName }.distinct().sorted()
                    }
                    // 30 Nov 2026: second chip row removed (one level of navigation only).
                    if (false && (topicOptions.isNotEmpty() || sourceOptions.isNotEmpty())) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (topicOptions.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "THEMA",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textSecondary
                                    )
                                }
                                items(
                                    count = topicOptions.size,
                                    key = { index -> "topic:${topicOptions[index]}" }
                                ) { index ->
                                    val topic = topicOptions[index]
                                    ExploreSectionIndexItem(
                                        label = sourceTagLabelDe(topic),
                                        selected = selectedTopic == topic,
                                        palette = palette,
                                        onClick = { selectedTopic = if (selectedTopic == topic) null else topic }
                                    )
                                }
                            }
                            if (sourceOptions.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "QUELLE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textSecondary
                                    )
                                }
                                items(
                                    count = sourceOptions.size,
                                    key = { index -> "source:${sourceOptions[index]}" }
                                ) { index ->
                                    val source = sourceOptions[index]
                                    ExploreSectionIndexItem(
                                        label = source,
                                        selected = selectedSource == source,
                                        palette = palette,
                                        onClick = { selectedSource = if (selectedSource == source) null else source }
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        DsPill(
                            text = if (resources.size == 1) "1 Ressource" else "${resources.size} Ressourcen",
                            mood = DsMood.PRIMARY,
                            icon = AppIcon.SEARCH
                        )
                        // (Entdecken resources, 29 Nov 2026.) The feed
                        // failures used to render here as a 120-char slice
                        // of the joined per-feed error list — a truncated
                        // wall of feed names next to the count. Show one
                        // honest line instead; the full per-feed errors
                        // still surface in the empty state below when
                        // nothing loads at all.
                        if (state.report?.feedFailures?.isNotEmpty() == true) {
                            Text(
                                text = "Live-Feeds nicht erreichbar — kuratierte Inhalte",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentFor(DsMood.DANGER),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Front page (29 Nov 2026, redesign directive §3.2): Entdecken is a
            // publication, not a catalogue. One dominant element — the featured
            // story, composed as a Dweller-style cover in open space (large
            // photograph, date line, serif headline, standfirst), never inside
            // a card — followed by one story per medium, each in the form its
            // medium demands, then the topic-based stream.
            if (featuredResource != null) {
                item {
                    FeaturedStory(
                        resource = featuredResource,
                        palette = palette,
                        saved = isSaved(featuredResource),
                        onOpen = { openResource(featuredResource) },
                        onToggleSave = { onToggleSave(featuredResource) },
                        completed = featuredResource.url in completedUrls,
                        onToggleCompleted = { onToggleCompleted(featuredResource) }
                    )
                }
                // (Experience direction §02, 29 Nov 2026.) Quiet space
                // around the cover: it is the dominant element, and the
                // front page breathes before the next story begins.
                item { Spacer(Modifier.height(DsSpace.xxl)) }
            }

            // Podcast story: the first podcast that is not the featured story,
            // with its own editorial identity — square artwork, title, voice,
            // waveform hint, "Anhören" + "Quelle entdecken" — never a
            // thumbnail + title row.
            val podcastStory = resources.firstOrNull {
                it.format == GermanResourceFormat.PODCAST && it.url != featuredResource?.url
            }
            if (podcastStory != null) {
                item {
                    PodcastStory(
                        resource = podcastStory,
                        palette = palette,
                        onOpen = { openResource(podcastStory) },
                        onExploreSource = {
                            selectedTab = ExploreTab.PODCASTS
                            selectedSource = podcastStory.sourceName
                            selectedTopic = null
                        }
                    )
                }
            }

            // Video story: the first video that is not the featured story, as a
            // video experience — full-bleed still, on-frame play, headline.
            val videoStory = resources.firstOrNull {
                it.format == GermanResourceFormat.VIDEO && it.url != featuredResource?.url
            }
            if (videoStory != null) {
                item {
                    VideoStory(
                        resource = videoStory,
                        palette = palette,
                        saved = isSaved(videoStory),
                        onOpen = { openResource(videoStory) },
                        onToggleSave = { onToggleSave(videoStory) }
                    )
                }
            }

            // Expressions from the content: real German sentences taken verbatim
            // from the visible resources' own authored text (session use, role,
            // summary), each shown in its sentence with its source — evidence
            // of the language, not a vocabulary list.
            val expressionEntries = resources.mapNotNull { resource ->
                expressionSentenceFor(resource)?.let { sentence -> resource to sentence }
            }.take(3)
            if (expressionEntries.isNotEmpty()) {
                // (Experience direction §02, 29 Nov 2026.) No intro line:
                // each entry names its source, and the row opens it — the
                // explanation was prose the magazine does not need.
                item {
                    DsSectionHeader(title = "Aus dem Inhalt")
                }
                expressionEntries.forEach { (resource, sentence) ->
                    item {
                        ExpressionEntry(
                            resource = resource,
                            sentence = sentence,
                            palette = palette,
                            onOpen = { openResource(resource) }
                        )
                    }
                }
            }

            // Topic-based stream (29 Nov 2026, redesign directive §3.2): one
            // editorial story list (National Geographic dated-list treatment),
            // not four identical card sections. The featured story, the podcast
            // story and the video story above never repeat here. Interest
            // matches lead; the rest follows. Provenance (Live /
            // Zwischenspeicher) and the quiet difficulty marker live in the
            // metadata line, never as a badge louder than the headline.
            val streamResources = resources.drop(1).filter { resource ->
                resource.url != podcastStory?.url && resource.url != videoStory?.url
            }
            val interestResources = streamResources.filter { resource ->
                interestTopics.any { topic ->
                    val contentTerms = "${resource.title} ${resource.summaryDe}".lowercase().split(Regex("[^\\p{L}\\p{M}]+"))
                    topic.lowercase().split(Regex("[^\\p{L}\\p{M}]+")).any { t -> contentTerms.contains(t) }
                }
            }.take(4)
            val remainingStream = streamResources.filter { it !in interestResources }.take(8)
            // One editorial index (experience direction §02, 29 Nov 2026):
            // interest matches lead, the rest follows, under a single
            // heading — the direction's "Dein nächster Lesestoff" list.
            // That heading is mockup copy, not a repo string, so the
            // existing "Alle Inhalte" heads the index. Order and caps
            // (4 interest + 8 rest) are unchanged.
            val editorialIndex = interestResources + remainingStream
            if (editorialIndex.isNotEmpty()) {
                // Quiet space before the index: the stream is its own movement.
                item { Spacer(Modifier.height(DsSpace.xxl)) }
                item { DsSectionHeader(title = "Alle Inhalte") }
                editorialIndex.forEach { resource ->
                    item {
                        ExploreStreamEntry(
                            resource = resource,
                            palette = palette,
                            saved = isSaved(resource),
                            onOpen = { openResource(resource) },
                            onToggleSave = { onToggleSave(resource) },
                            completed = resource.url in completedUrls,
                            onToggleCompleted = { onToggleCompleted(resource) }
                        )
                    }
                }
            }

            // Empty / error: distinguish network failure from a filter miss and a genuinely empty category.
            if (resources.isEmpty() && !state.isLoading) {
                val hasActiveFilters = selectedTopic != null || selectedSource != null
                val isError = state.error != null
                item {
                    DsCard {
                        DsStateView(
                            kind = if (isError) DsStateKind.ERROR else DsStateKind.EMPTY,
                            title = when {
                                isError -> "Inhalte konnten nicht geladen werden"
                                hasActiveFilters -> "Keine Treffer"
                                else -> "Noch keine Inhalte"
                            },
                            body = when {
                                isError -> state.error ?: "Verbindung prüfen und erneut versuchen."
                                hasActiveFilters -> "Für diese Auswahl gibt es keine passenden Beiträge. Entferne die Filter, um mehr zu entdecken."
                                else -> "In dieser Kategorie ist gerade nichts verfügbar. Lade die Inhalte erneut."
                            },
                            actionLabel = if (hasActiveFilters && !isError) "Filter zurücksetzen" else "Erneut laden",
                            onAction = {
                                if (hasActiveFilters && !isError) {
                                    selectedTopic = null
                                    selectedSource = null
                                    selectedTab = defaultExploreTab(allResources, completedUrls)
                                } else onRefresh()
                            }
                        )
                    }
                }
            }

            // Visual-first loading: skeleton cards, not a bare spinner
            if (state.isLoading && resources.isEmpty()) {
                items(3) { ExploreSkeletonCard() }
            }

            // (Entdecken resources, 29 Nov 2026 — user order.) The
            // "Quellen & Lizenzen" card that listed every source attribution
            // (12 feeds + 40 curated + external listening entries) at the
            // bottom of every tab is deleted: it duplicated providers
            // already shown as content cards, and Entdecken is an editorial
            // front page, not a list. Each story still names its source and
            // opens the provider; the full attribution list belongs on the
            // Profil/legal surface (`sourceAttributions()` is kept as the
            // data API for that move).
        }
        }
    }

    // Native article reader overlay (magazine mode, tap-a-word gloss)
    ArticleReaderOverlay(
        state = articleReaderState,
        wordLookupState = wordLookupState,
        onWordTapped = onWordTapped,
        onSaveTappedWord = onSaveTappedWord,
        onDismissWordSheet = onDismissWordSheet,
        sentenceTranslationState = sentenceTranslationState,
        onTranslateSentence = onTranslateSentence,
        onSpeakWord = onSpeakWord,
        onClose = onDismissArticle,
        onOpenOriginal = { url -> uriHandler.openUri(url) }
    )

    // In-app study card for video/podcast/reference sources: curated German
    // description is rendered tappable (translate + save word to vocab). No
    // fake transcript — the provider's own page stays one tap away.
    studyResource?.let { resource ->
        ResourceStudyCard(
            resource = resource,
            wordLookupState = wordLookupState,
            onWordTapped = onWordTapped,
            onSaveTappedWord = onSaveTappedWord,
            onDismissWordSheet = onDismissWordSheet,
            sentenceTranslationState = sentenceTranslationState,
            onTranslateSentence = onTranslateSentence,
            onSpeakWord = onSpeakWord,
            onOpenOriginal = { uriHandler.openUri(resource.url) },
            onExploreThis = {
                studyResource = null
                selectedTab = ExploreTab.PODCASTS
                selectedSource = resource.sourceName
                selectedTopic = null
            },
            onClose = { studyResource = null }
        )
    }

    // Native audio sheet: podcasts play in a bottom sheet instead of on their
    // own full-screen page. Dismissing the sheet releases the controller, the
    // same lifecycle the study card has on close today.
    audioSheetResource?.let { resource ->
        PodcastAudioSheet(
            resource = resource,
            onWordTapped = onWordTapped,
            onExploreThis = {
                audioSheetResource = null
                selectedTab = ExploreTab.PODCASTS
                selectedSource = resource.sourceName
                // A topic filter from the list would hide this source's items;
                // the explore action shows the source, so it lifts the topic.
                selectedTopic = null
            },
            onDismiss = { audioSheetResource = null }
        )
    }
}

/** In-app study surface for a source whose media itself has no usable transcript. */
@Composable
private fun ResourceStudyCard(
    resource: GermanLearningResource,
    wordLookupState: com.example.ui.WordLookupUiState,
    onWordTapped: (String, String, String, String?) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    sentenceTranslationState: com.example.ui.SentenceTranslationUiState? = null,
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    onOpenOriginal: () -> Unit,
    /** Host hook for "Weiter entdecken"; null hides the button in the player. */
    onExploreThis: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val palette = LocalVibePalette.current
    val audio = rememberHybridC1AudioController()
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { audio.release() }
    }
    val tap: (String, String) -> Unit = { word, sentence ->
        onWordTapped(word, sentence, resource.title, resource.url)
    }
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxSize(),
        color = palette.canvasBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(DsSpace.screenX)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // (Bug scan A-05, 29 Nov 2026.) The study-card back button was 44 dp,
                // 4 dp under the 48 dp touch-target directive.
                DsIconAction(icon = AppIcon.CHEVRON_LEFT, contentDescription = "Zurück", onClick = onClose, size = 48.dp)
                // (Experience direction §02, 29 Nov 2026.) German format
                // label, not the raw enum name — same class as the Thema
                // chips the Entdecken lane fixed.
                DsPill(text = resource.format.displayLabel(), mood = DsMood.SECONDARY)
            }
            Spacer(Modifier.height(DsSpace.md))
            Text(resource.title, style = DsArticleTitle, color = palette.textPrimary)
            Text("${resource.sourceName} · ${resource.format.displayLabel()}", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Spacer(Modifier.height(DsSpace.lg))

            // Tier-1 video transcripts are curated and reviewed at curation time,
            // never scraped at runtime. The immersive player reports caption
            // availability truthfully and offers tap-to-vocabulary only for a
            // reviewed track.
            // (Bug scan A-07, 29 Nov 2026.) The outcome lookup used to
            // live in a remember() inside the video-only branch, and ran
            // repository work during composition. The state is owned
            // unconditionally and loaded off the main thread; a non-video
            // resource simply stays null. The first frame shows no
            // outcome until the load lands — the player renders its
            // no-transcript state meanwhile.
            val context = LocalContext.current
            var videoOutcome by remember(resource.url) { mutableStateOf<VideoTranscriptIngestion.StudyOutcome?>(null) }
            LaunchedEffect(resource.url) {
                videoOutcome = if (resource.format == GermanResourceFormat.VIDEO) {
                    withContext(Dispatchers.IO) { VideoTranscriptRepository.outcomeFor(context, resource) }
                } else null
            }
            if (resource.format == GermanResourceFormat.VIDEO) {
                VideoLearningPlayer(
                    resourceUrl = resource.url,
                    title = resource.title,
                    transcriptOutcome = videoOutcome,
                    posterImageUrl = resource.imageUrl,
                    posterImageCredit = resource.imageCreditDe,
                    posterHero = variedDomainHero(resource.heroDomain, resource.id),
                    onWordTapped = { word, sentence -> onWordTapped(word, sentence, resource.title, resource.url) },
                    onOpenOriginal = onOpenOriginal,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(DsSpace.lg))
            }

            // Real RSS audio for news/science feeds: play the live episode here,
            // with the publisher transcript when available and tappable words.
            resource.podcastFeedId?.takeIf { it.isNotBlank() }?.let { feedId ->
                Text("ECHTES HÖRVERSTEHEN · LIVE-FEED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                Spacer(Modifier.height(DsSpace.sm))
                PodcastPlayerCard(
                    mission = com.example.domain.model.MediaImmersionMission(
                        id = "study_${resource.id}",
                        title = resource.title,
                        sourceName = resource.sourceName,
                        sourceType = "PODCAST",
                        podcastFeedId = feedId,
                        externalUrl = resource.url,
                        contextTrack = com.example.domain.model.ContextTrack.GENERAL,
                        mappedPillar = com.example.domain.model.C1Pillar.KONJUNKTIV,
                        difficulty = "C1.1",
                        goetheExamPartTag = "",
                        listeningMissionDe = resource.sessionUseDe ?: resource.summaryDe,
                        keyCollocationsToCatch = emptyList(),
                        spokenFeaturesNoteDe = "Aktuelle Folge vom Anbieter",
                        checkQuestionDe = "",
                        checkOptions = emptyList(),
                        correctOptionIndex = 0,
                        checkExplanationDe = "",
                        activeReactionPromptDe = "",
                        sampleSovereignReactionDe = "",
                    ),
                    audioController = audio,
                    onWordTapped = onWordTapped,
                    onExploreThis = onExploreThis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(DsSpace.lg))
            }

            // 30 Nov 2026: text-type sources open inside the app as well.
            if (resource.format in setOf(
                    GermanResourceFormat.ARTICLE,
                    GermanResourceFormat.VISUAL_MAGAZINE,
                    GermanResourceFormat.LEARNING_REFERENCE
                )
            ) {
                com.example.ui.components.InAppWebArticle(url = resource.url, height = 520.dp)
                Spacer(Modifier.height(DsSpace.lg))
            }

            if (videoOutcome !is VideoTranscriptIngestion.StudyOutcome.Served) {
            Text("LERNKARTE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(
                if (resource.format == GermanResourceFormat.VIDEO)
                    "Die folgende kuratierte Beschreibung ist kein Video-Transkript – tippe ein Wort an für Übersetzung und speichere es bei Bedarf in deinem Wortschatz."
                else
                    "Die folgende kuratierte Beschreibung ist kein Volltext der Quelle – tippe ein Wort an für Übersetzung und speichere es bei Bedarf in deinem Wortschatz.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            }
            Spacer(Modifier.height(DsSpace.sm))
            DsCard {
                TappableGermanText(text = resource.summaryDe, onWordTapped = tap)
                resource.roleDe?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(DsSpace.sm))
                    Text("ROLLE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    TappableGermanText(text = it, onWordTapped = tap)
                }
                resource.sessionUseDe?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(DsSpace.sm))
                    Text("IM SESSION EINSATZ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    TappableGermanText(text = it, onWordTapped = tap)
                }
                Spacer(Modifier.height(DsSpace.sm))
                Text("ZUGANG: ${resource.accessNoteDe}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Spacer(Modifier.height(DsSpace.lg))
            DsGlowButton(text = "Original öffnen (extern)", onClick = onOpenOriginal, mood = DsMood.PRIMARY)
            Spacer(Modifier.height(DsSpace.lg))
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

/** Designed cover for sources without a photograph: the format as a typographic
 *  headline over a flat tonal field with one accent rule. No stock filler, no
 *  icon block — and no decorative gradient (directive §4.2): the old
 *  linear-gradient wash is gone; the field is flat elevated surface. */
@Composable
private fun TypographicCover(
    resource: GermanLearningResource,
    palette: VibePalette,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .background(palette.elevatedSurface)
            .padding(DsSpace.lg),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            DsIconChip(
                icon = iconForFormat(resource.format),
                mood = moodForFormat(resource.format),
                size = 44.dp
            )
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(2.dp)
                    .background(accent)
            )
        }
        Text(
            text = resource.format.displayLabel().uppercase(),
            // No type token (28 Nov 2026): 30.sp/32.sp article title is a single use; no scale step.
            style = DsArticleTitle.copy(fontSize = 30.sp, lineHeight = 32.sp),
            color = palette.textPrimary.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
/**
 * Quiet section navigation (experience direction §02, 29 Nov 2026): a
 * category tab / filter is a plain text label with a short accent rule
 * under the selected one — never a pill. Replaces ExploreFilterPill,
 * which rendered every tab and filter as a bordered pill (a wall of
 * filter pills). Labels, order and selection behaviour are unchanged.
 */
@Composable
private fun ExploreSectionIndexItem(
    label: String,
    selected: Boolean,
    palette: VibePalette,
    onClick: () -> Unit
) {
    val accent = palette.accentFor(DsMood.PRIMARY)
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (selected) accent else palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(2.dp)
                .background(if (selected) accent else Color.Transparent)
        )
    }
}

/**
 * Per-medium treatment on a card's image band (29 Nov 2026, lane C,
 * directive §3.2): video gets an on-frame play affordance over the still,
 * audio gets an audio strip naming the source — articles stay headline-led
 * with no overlay. One reusable card for every medium was the failure;
 * the band is where the medium shows itself first.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.ExploreBandAffordance(
    resource: GermanLearningResource
) {
    when (resource.format) {
        GermanResourceFormat.VIDEO -> {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                DsIconChip(
                    icon = AppIcon.PLAY,
                    mood = DsMood.PRIMARY,
                    size = 56.dp,
                    contentDescription = "Video ansehen"
                )
            }
        }
        GermanResourceFormat.PODCAST -> {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
                    .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                DsIconChip(
                    icon = AppIcon.LISTENING,
                    mood = DsMood.GOLD,
                    size = 32.dp
                )
                Text(
                    text = "Anhören · ${resource.sourceName}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        else -> Unit
    }
}

@Composable
private fun FeaturedStory(
    resource: GermanLearningResource,
    palette: VibePalette,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    completed: Boolean = false,
    onToggleCompleted: () -> Unit = {}
) {
    val featuredHero = variedDomainHero(resource.heroDomain, resource.url)
    val featuredHasSourcePhoto =
        !resource.imageUrl.isNullOrBlank() && !resource.imageCreditDe.isNullOrBlank()
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        // Section marker for the cover. The date is not repeated here: it
        // already lives in the cover kicker below (exploreMetaLine).
        Text(
            text = "TITELGESCHICHTE",
            style = DsKickerStyle,
            color = palette.accentFor(DsMood.PRIMARY)
        )
        // Large photograph (340.dp band): the source's own credited photo when
        // it exists, else the domain hero as a Dweller-style cover with the
        // headline set over its legibility scrim, else the type-led cover.
        // The per-medium band affordance (lane C) rides on the band: video
        // gets its on-frame play, audio its source strip.
        // (Experience direction §02, 29 Nov 2026.) The cover opens on tap,
        // like the podcast and video stories below — the button underneath
        // is the explicit action, not the only way in.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
        ) {
            if (featuredHasSourcePhoto) {
                TopicImageWithCredit(
                    imageUrl = resource.imageUrl,
                    creditDe = resource.imageCreditDe,
                    creditUrl = resource.url,
                    contentDescription = resource.title,
                    imageModifier = Modifier.height(340.dp),
                    fallback = {
                        if (featuredHero != null) {
                            DomainHeroBand(hero = featuredHero, title = resource.title, height = 340.dp)
                        } else {
                            TypographicCover(resource, palette, palette.accentFor(DsMood.PRIMARY))
                        }
                    }
                )
            } else if (featuredHero != null) {
                DomainHeroBand(
                    hero = featuredHero,
                    title = resource.title,
                    height = 340.dp
                )
            } else {
                // G20 (29 Nov 2026, lane C): the last grey icon-block fallback
                // is gone — content without artwork gets the type-led
                // TypographicCover, never an icon block (directive §3.2/§4.2).
                TypographicCover(resource, palette, palette.accentFor(DsMood.PRIMARY))
            }
            ExploreBandAffordance(resource)
        }
        // Cover kicker (experience direction §02, 29 Nov 2026): source ·
        // format · reading time · date · provenance, in one quiet line
        // above the headline — the magazine kicker (e.g. KULTUR · 8 MIN
        // LESEZEIT). The separate metadata line below the deck is gone:
        // every part of it lives here now, exactly once. When the
        // domain-hero band carries the headline on the photo, the kicker
        // sits below the image, above the deck.
        Text(
            text = exploreMetaLine(resource, includeReadingTime = true),
            style = DsKickerStyle,
            color = palette.accentFor(DsMood.PRIMARY),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        // The domain-hero cover already carries the headline on the photo;
        // the source-photo path sets it below, in the same large serif.
        if (featuredHero == null || featuredHasSourcePhoto) {
            Text(
                text = resource.title,
                style = DsArticleTitle,
                color = palette.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onOpen)
            )
        }
        if (resource.summaryDe.isNotBlank()) {
            Text(
                text = resource.summaryDe,
                style = DsReadingBodyCompact,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        DsGlowButton(
            // Per-medium action (29 Nov 2026, lane C, directive §3.2): video
            // is watched, audio is listened to — only text is read.
            text = actionLabelFor(resource),
            onClick = onOpen,
            icon = actionIconFor(resource)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            DsGhostAction(
                text = if (saved) "Gemerkt ✓" else "Merken",
                onClick = onToggleSave,
                modifier = Modifier.weight(1f)
            )
            DsGhostAction(
                text = if (completed) "Erledigt ✓" else "Erledigt",
                onClick = onToggleCompleted,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** A podcast story with its own editorial identity (directive §3.2,
 *  reference audio panel §2.1): square artwork, title, the show's voice,
 *  a waveform hint, "Anhören" and "Quelle entdecken". Never a thumbnail +
 *  title row. The square cover is the episode's identity before playback
 *  starts; the real player — with the real waveform — opens on "Anhören". */
@Composable
private fun PodcastStory(
    resource: GermanLearningResource,
    palette: VibePalette,
    onOpen: () -> Unit,
    onExploreSource: () -> Unit
) {
    val hero = variedDomainHero(resource.heroDomain, resource.id)
    val hasSourcePhoto = !resource.imageUrl.isNullOrBlank() && !resource.imageCreditDe.isNullOrBlank()
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        // Square artwork: the source's own credited photograph when it
        // exists, else the domain hero as a square cover with its credit on
        // the photo, else the type-led cover.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
        ) {
            if (hasSourcePhoto) {
                TopicImageWithCredit(
                    imageUrl = resource.imageUrl,
                    creditDe = resource.imageCreditDe,
                    creditUrl = resource.url,
                    contentDescription = resource.title,
                    imageModifier = Modifier.aspectRatio(1f),
                    fallback = {
                        if (hero != null) {
                            SquareDomainArtwork(hero = hero)
                        } else {
                            TypographicCover(resource, palette, palette.accentFor(DsMood.GOLD))
                        }
                    }
                )
            } else if (hero != null) {
                SquareDomainArtwork(hero = hero)
            } else {
                TypographicCover(resource, palette, palette.accentFor(DsMood.GOLD))
            }
        }
        Text(
            text = "PODCAST · ${resource.sourceName.uppercase()}",
            style = DsKickerStyle,
            color = palette.accentFor(DsMood.GOLD),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = resource.title,
            style = DsArticleTitle,
            color = palette.textPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (resource.summaryDe.isNotBlank()) {
            Text(
                text = resource.summaryDe,
                style = DsReadingBodyCompact,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        WaveformHint(resource = resource, palette = palette)
        val podcastMeta = exploreMetaParts(resource, includeReadingTime = false)
        if (podcastMeta.isNotEmpty()) {
            Text(
                text = podcastMeta.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            DsGlowButton(
                text = "Anhören",
                onClick = onOpen,
                icon = AppIcon.LISTENING,
                modifier = Modifier.weight(1f)
            )
            DsGhostAction(
                text = "Quelle entdecken",
                onClick = onExploreSource,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Square domain-hero cover for the podcast story: the photograph cropped
 *  square with its mandatory credit on the photo (DomainHeroBand's
 *  treatment, at square proportions — the band itself fixes its height
 *  and cannot be square). */
@Composable
private fun SquareDomainArtwork(hero: DomainHero) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
    ) {
        Image(
            painter = painterResource(hero.resId),
            // The episode title below names the cover to TalkBack; the
            // artwork itself carries no information beyond it (same
            // reasoning as the design system's decorative art band).
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        ImageCredit(
            credit = hero.credit,
            compact = true,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
        )
    }
}

/** Static waveform hint for the podcast story (directive §3.2): bar heights
 *  derive deterministically from the resource id, so one episode always
 *  shows the same shape. This is a hint, NOT the episode's real waveform —
 *  the real waveform lives in the player (PodcastPlayerCard). No animation:
 *  a hint does not advance. */
@Composable
private fun WaveformHint(resource: GermanLearningResource, palette: VibePalette) {
    val seed = resource.id.hashCode()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until 28) {
            val fraction = 0.25f + 0.75f * abs(sin(index * 1.7f + seed * 0.013f))
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((28f * fraction).dp)
                    .clip(DsShape.pill)
                    .background(palette.primaryAccent.copy(alpha = 0.35f + 0.4f * fraction))
            )
        }
    }
}

/** A video story as a video experience (directive §3.2): full-bleed still
 *  with the on-frame play affordance (lane C), then headline and a quiet
 *  metadata line. No card, no thumbnail row. */
@Composable
private fun VideoStory(
    resource: GermanLearningResource,
    palette: VibePalette,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit
) {
    // 29 Nov 2026 (second hero set — first call site): the video cover is
    // already a stand-in (a rotated stock photo, never the video's real
    // frame), so the second-set illustration loses no meaning here; the
    // source's own credited photo still wins above, and DomainHeroBand
    // renders the "Illustration: KI-generiert" credit through the same
    // ImageCredit path. FeaturedStory (lead, 340dp) and PodcastStory
    // (square episode identity) keep photos.
    val hero = secondaryHero(resource.id)
    val hasSourcePhoto = !resource.imageUrl.isNullOrBlank() && !resource.imageCreditDe.isNullOrBlank()
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
        ) {
            if (hasSourcePhoto) {
                TopicImageWithCredit(
                    imageUrl = resource.imageUrl,
                    creditDe = resource.imageCreditDe,
                    creditUrl = resource.url,
                    contentDescription = resource.title,
                    imageModifier = Modifier.height(220.dp),
                    fallback = {
                        if (hero != null) {
                            DomainHeroBand(hero = hero, title = resource.title, height = 220.dp)
                        } else {
                            TypographicCover(resource, palette, palette.accentFor(DsMood.SUCCESS))
                        }
                    }
                )
            } else if (hero != null) {
                DomainHeroBand(
                    hero = hero,
                    title = resource.title,
                    height = 220.dp
                )
            } else {
                TypographicCover(resource, palette, palette.accentFor(DsMood.SUCCESS))
            }
            ExploreBandAffordance(resource)
        }
        // The domain-hero still already carries the headline on the photo;
        // the source-photo path sets it below, in the same serif.
        if (hero == null || hasSourcePhoto) {
            Text(
                text = resource.title,
                style = DsArticleTitle.copy(fontSize = 16.sp, lineHeight = 21.sp),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            val videoMeta = exploreMetaParts(resource, includeReadingTime = false)
            Text(
                text = if (videoMeta.isNotEmpty()) {
                    "${resource.sourceName} · ${resource.format.displayLabel()} · " + videoMeta.joinToString(" · ")
                } else {
                    "${resource.sourceName} · ${resource.format.displayLabel()}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            DsIconAction(
                icon = AppIcon.PIN,
                contentDescription = if (saved) "Gespeichert – nicht mehr merken" else "Für später merken",
                onClick = onToggleSave,
                mood = if (saved) DsMood.GOLD else DsMood.NEUTRAL,
                size = 32.dp
            )
        }
    }
}

/** One expression from the content (directive §3.2): a real German sentence
 *  from the resource's own authored text, shown with its source — evidence
 *  of the language, not a vocabulary list. Tapping opens the source. */
@Composable
private fun ExpressionEntry(
    resource: GermanLearningResource,
    sentence: String,
    palette: VibePalette,
    onOpen: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = DsSpace.sm),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(palette.primaryAccent, RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp))
        )
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            Text(
                text = "„$sentence“",
                style = DsReadingBody,
                color = palette.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "— ${resource.sourceName} · ${resource.format.displayLabel()}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** One entry in the topic-based stream (directive §3.2, National Geographic
 *  dated-list treatment §2.3): source + format kicker, serif title, one
 *  quiet metadata line, per-medium action + save + complete as text — no
 *  card, no thumbnail, no repeated card chrome. The medium shows in the
 *  kicker and the action verb; the front-page features above carry the
 *  per-medium layouts. */
@Composable
private fun ExploreStreamEntry(
    resource: GermanLearningResource,
    palette: VibePalette,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    completed: Boolean = false,
    onToggleCompleted: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = DsSpace.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                Text(
                    text = "${resource.sourceName.uppercase()} · ${resource.format.displayLabel()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentFor(moodForFormat(resource.format)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = resource.title,
                    style = DsArticleTitle.copy(fontSize = 16.sp, lineHeight = 21.sp),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val streamMeta = exploreMetaParts(resource, includeReadingTime = true)
                if (streamMeta.isNotEmpty()) {
                    Text(
                        text = streamMeta.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            DsIconAction(
                icon = AppIcon.PIN,
                contentDescription = if (saved) "Gespeichert – nicht mehr merken" else "Für später merken",
                onClick = onToggleSave,
                mood = if (saved) DsMood.GOLD else DsMood.NEUTRAL,
                size = 32.dp
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${actionLabelFor(resource)} →",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primaryAccent,
                modifier = Modifier.clickable(onClick = onOpen)
            )
            Text(
                text = "·",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
            Text(
                text = if (completed) "Erledigt ✓" else "Als abgeschlossen markieren",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (completed) palette.primaryAccent else palette.textSecondary,
                modifier = Modifier.clickable(onClick = onToggleCompleted)
            )
        }
        Spacer(Modifier.height(DsSpace.md))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.textPrimary.copy(alpha = 0.08f))
        )
    }
}

/** Loading state: an editorial skeleton — photo-band skeleton, then
 *  headline and metadata lines — not a bare spinner (directive §5.3). */
@Composable
private fun ExploreSkeletonCard() {
    val palette = LocalVibePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp))
                .background(palette.elevatedSurface)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(16.dp)
                .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                .background(palette.elevatedSurface)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(12.dp)
                .clip(RoundedCornerShape(palette.visualStyle.miniRadiusDp.dp))
                .background(palette.elevatedSurface)
        )
    }
}

/** Full metadata line for the featured story: source, format, then the
 *  quiet parts (reading time for text, date, provenance, difficulty). */
private fun exploreMetaLine(resource: GermanLearningResource, includeReadingTime: Boolean): String =
    (listOf(resource.sourceName, resource.format.displayLabel()) +
        exploreMetaParts(resource, includeReadingTime)).joinToString(" · ")

/** Quiet metadata parts after the source/format kicker (directive §3.2):
 *  reading time for text (never for audio/video — the summary's word count
 *  is not an episode length), date, provenance, and the difficulty marker.
 *  Difficulty is one quiet word, never louder than the headline — and it
 *  only exists where the data has it: GermanLearningResource carries no
 *  CEFR field. practiceTier is a practice tier, not a difficulty level;
 *  only HARD_MODE is surfaced, as "Anspruchsvoll". No difficulty is
 *  invented for any other resource. */
private fun exploreMetaParts(resource: GermanLearningResource, includeReadingTime: Boolean): List<String> {
    val parts = mutableListOf<String>()
    if (includeReadingTime && resource.format != GermanResourceFormat.VIDEO &&
        resource.format != GermanResourceFormat.PODCAST
    ) {
        parts += "${estimateReadingTime(resource.summaryDe)} Min Lesezeit"
    }
    resource.publishedAt?.takeIf { it.isNotBlank() }?.let { parts += it }
    when (resource.origin) {
        ResourceOrigin.LIVE_FEED -> parts += "Live"
        ResourceOrigin.CACHED_FEED, ResourceOrigin.STALE_FEED -> parts += "Zwischenspeicher"
        else -> Unit
    }
    if (resource.practiceTier == "HARD_MODE") parts += "Anspruchsvoll"
    return parts
}

/** Where an Entdecken card opens its source. In-app surfaces come first; the
 *  browser is the last resort (§47.19). */
internal enum class ExploreOpenRoute { AUDIO_SHEET, STUDY_CARD, READER, EXTERNAL }

/**
 * Routing contract for every catalogued format (see
 * [com.example.data.resource.NativeArticleRepository.load] for the rights rule
 * behind it). `preferOriginal` article-like sources carry graphics,
 * interactions or rights notes; the repository refuses a text-reduced copy of
 * them, so they open the in-app study card instead. Routing them to the reader
 * could only ever produce its failure state.
 */
internal fun exploreOpenRoute(resource: GermanLearningResource): ExploreOpenRoute =
    when (resource.format) {
        GermanResourceFormat.PODCAST ->
            if (resource.podcastFeedId.isNullOrBlank()) {
                ExploreOpenRoute.STUDY_CARD
            } else {
                ExploreOpenRoute.AUDIO_SHEET
            }
        GermanResourceFormat.VIDEO,
        GermanResourceFormat.NEWS_BRIEF,
        GermanResourceFormat.NEWS_ANALYSIS,
        GermanResourceFormat.SCIENCE_TALK,
        GermanResourceFormat.LEARNING_REFERENCE -> ExploreOpenRoute.STUDY_CARD
        GermanResourceFormat.ARTICLE,
        GermanResourceFormat.VISUAL_MAGAZINE ->
            if (resource.preferOriginal) ExploreOpenRoute.STUDY_CARD else ExploreOpenRoute.READER
        else -> ExploreOpenRoute.EXTERNAL
    }

/** Per-medium action (lane C, directive §3.2): video is watched, audio is
 *  listened to — only text is read. Shared by the featured story and the
 *  stream entries so the wording cannot drift between them. A rights-protected
 *  article-like source is not read in-app but studied as a card, so its label
 *  says so. */
private fun actionLabelFor(resource: GermanLearningResource): String = when (resource.format) {
    GermanResourceFormat.VIDEO -> "Ansehen"
    GermanResourceFormat.PODCAST ->
        if (resource.podcastFeedId.isNullOrBlank()) "Quelle öffnen" else "Anhören"
    GermanResourceFormat.ARTICLE,
    GermanResourceFormat.VISUAL_MAGAZINE ->
        if (resource.preferOriginal) "Lernkarte" else "Lesen"
    else -> "Lesen"
}

private fun actionIconFor(resource: GermanLearningResource): AppIcon = when (resource.format) {
    GermanResourceFormat.VIDEO -> AppIcon.PLAY
    GermanResourceFormat.PODCAST -> AppIcon.LISTENING
    GermanResourceFormat.ARTICLE,
    GermanResourceFormat.VISUAL_MAGAZINE ->
        if (resource.preferOriginal) AppIcon.LEARN else AppIcon.READING
    else -> AppIcon.READING
}

/** First real German sentence from the resource's own authored text, in
 *  priority order: how a session should use it, its curriculum role, its
 *  summary. Nothing is invented: the sentence is taken verbatim from the
 *  content-bank entry (or the live feed item) and shown with its source.
 *  The collocation bank (CollocationRegistry) cannot supply this section:
 *  it needs vocab cards + listening missions, which ExploreScreen never
 *  receives — wiring a new data flow is outside this screen's files. */
private fun expressionSentenceFor(resource: GermanLearningResource): String? {
    for (text in listOf(resource.sessionUseDe, resource.roleDe, resource.summaryDe)) {
        val clean = text?.trim().orEmpty()
        if (clean.isBlank()) continue
        val sentences = Regex(".*?[.!?…](?=\\s|$)", RegexOption.DOT_MATCHES_ALL)
            .findAll(clean).map { it.value.trim() }.toList()
        val sentence = sentences.firstOrNull { it.length >= 12 } ?: sentences.firstOrNull() ?: clean
        val shown = if (sentence.length > 220) sentence.take(220).trimEnd() + "…" else sentence
        if (shown.isNotBlank()) return shown
    }
    return null
}
private fun iconForFormat(format: GermanResourceFormat): AppIcon = when (format) {
    GermanResourceFormat.ARTICLE -> AppIcon.READING
    GermanResourceFormat.VISUAL_MAGAZINE -> AppIcon.EXPLORE
    GermanResourceFormat.VIDEO -> AppIcon.PLAY
    GermanResourceFormat.PODCAST -> AppIcon.LISTENING
    else -> AppIcon.READING
}

private fun moodForFormat(format: GermanResourceFormat): DsMood = when (format) {
    GermanResourceFormat.ARTICLE -> DsMood.PRIMARY
    GermanResourceFormat.VISUAL_MAGAZINE -> DsMood.SECONDARY
    GermanResourceFormat.VIDEO -> DsMood.SUCCESS
    GermanResourceFormat.PODCAST -> DsMood.GOLD
    else -> DsMood.NEUTRAL
}

private fun estimateReadingTime(text: String): Int {
    val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
    return maxOf(1, kotlin.math.ceil(words / 200.0).toInt()) // ~200 words/min for C1 German
}

private fun GermanResourceFormat.displayLabel(): String = when (this) {
    GermanResourceFormat.ARTICLE -> "ARTIKEL"
    GermanResourceFormat.VISUAL_MAGAZINE -> "MAGAZIN"
    GermanResourceFormat.VIDEO -> "VIDEO"
    GermanResourceFormat.PODCAST -> "PODCAST"
    GermanResourceFormat.NEWS_BRIEF -> "NEWS"
    GermanResourceFormat.NEWS_ANALYSIS -> "ANALYSE"
    GermanResourceFormat.SCIENCE_TALK -> "WISSEN"
    GermanResourceFormat.LEARNING_REFERENCE -> "LERNWISSEN"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PodcastAudioSheet(
    resource: GermanLearningResource,
    onWordTapped: (String, String, String, String?) -> Unit,
    onExploreThis: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalVibePalette.current
    val audio = rememberHybridC1AudioController()
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { audio.release() }
    }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // DsSpace tokens (29 Nov 2026, visual pass): 24/8/32dp literals.
                .padding(horizontal = DsSpace.xxl, vertical = DsSpace.sm)
                .padding(bottom = DsSpace.xxxl),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            // No header here: the square cover carries the title once and
            // EpisodeMetaLine carries the publisher — the sheet used to repeat
            // both above the card.
            PodcastPlayerCard(
                mission = com.example.domain.model.MediaImmersionMission(
                    id = "study_${resource.id}",
                    title = resource.title,
                    sourceName = resource.sourceName,
                    sourceType = "PODCAST",
                    podcastFeedId = resource.podcastFeedId ?: "",
                    externalUrl = resource.url,
                    contextTrack = com.example.domain.model.ContextTrack.GENERAL,
                    mappedPillar = com.example.domain.model.C1Pillar.KONJUNKTIV,
                    difficulty = "C1.1",
                    goetheExamPartTag = "",
                    listeningMissionDe = resource.sessionUseDe ?: resource.summaryDe,
                    keyCollocationsToCatch = emptyList(),
                    spokenFeaturesNoteDe = "Aktuelle Folge vom Anbieter",
                    checkQuestionDe = "",
                    checkOptions = emptyList(),
                    correctOptionIndex = 0,
                    checkExplanationDe = "",
                    activeReactionPromptDe = "",
                    sampleSovereignReactionDe = "",
                ),
                audioController = audio,
                onWordTapped = onWordTapped,
                onExploreThis = onExploreThis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
