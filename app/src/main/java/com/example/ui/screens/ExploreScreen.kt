package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.InterestTopics
import com.example.data.resource.ResourceOrigin
import com.example.data.resource.VideoTranscriptRepository
import com.example.domain.engine.VideoTranscriptIngestion
import com.example.ui.ExploreUiState
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsIconAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.components.variedDomainHero
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordMeaningSheet
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.components.VideoLearningPlayer
import com.example.audio.rememberHybridC1AudioController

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
    wordLookupState: com.example.ui.components.WordLookupUiState = com.example.ui.components.WordLookupUiState.Idle,
    onOpenArticle: (GermanLearningResource) -> Unit = {},
    onDismissArticle: () -> Unit = {},
    onWordTapped: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    onSaveTappedWord: () -> Unit = {},
    onDismissWordSheet: () -> Unit = {},
    sentenceTranslationState: com.example.ui.components.SentenceTranslationUiState? = null,
    onTranslateSentence: () -> Unit = {},
    onSpeakWord: ((String) -> Unit)? = null,
    /** Resource selected in Bibliothek; opened once after Entdecken is composed. */
    resourceToOpen: GermanLearningResource? = null,
    onResourceOpenConsumed: () -> Unit = {},
    /** In-app YouTube channel (Easy German, ARTE, Terra X ...): opens the channel's video list with player and transcript. */
    onOpenYouTubeChannel: (channelId: String) -> Unit = {},
    modifier: Modifier = Modifier,
    onOpenCatalogue: ((String) -> Unit)? = null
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
    // Schwierigkeit and Dauer (3 Dec 2026, Instinct, lane C): real catalogue fields only.
    var selectedDifficulty by rememberSaveable { mutableStateOf<ExploreDifficulty?>(null) }
    var selectedDuration by rememberSaveable { mutableStateOf<ExploreDuration?>(null) }
    // SUCHE (2 Dec 2026): free-text filter over title, source and topic labels.
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // The Filter button opens one sheet (Thema, Quelle, Niveau, Dauer) instead of three chip rows.
    var filterSheetOpen by rememberSaveable { mutableStateOf(false) }
    // "Für mich passend" (8 Dec 2026): optional, off by default, reversible. Needs calibration and cached-text level estimates.
    var fitSort by rememberSaveable { mutableStateOf(false) }
    val calibration = LocalLevelCalibration.current
    val levelEstimates = LocalExploreLevels.current
    val comfortBand = remember(calibration) { com.example.domain.engine.LevelCalibration.comfortBand(calibration) }
    // Entrance stagger plays once per visit; cards that scroll in later appear instantly.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(900)
        entered = true
    }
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
    // Keyed on the live interests (3 Dec 2026, Instinct): the first run is the entry
    // load above; a later change of the interest set triggers a fresh fetch, so
    // toggling topics fetches matching items instead of only re-sorting.
    var interestsSeen by remember { mutableStateOf(false) }
    LaunchedEffect(interestTopics) {
        if (!interestsSeen) {
            interestsSeen = true
            val hasFeedItems = state.report?.resources?.any { it.origin != ResourceOrigin.CURATED } == true
            if (!hasFeedItems && !state.isLoading) onRefresh()
        } else if (!state.isLoading) {
            onRefresh()
        }
    }

    val allResources = state.report?.resources.orEmpty()

    val resources = filterForExploreTab(
        items = (allResources + state.savedResources).distinctBy { it.url },
        tab = selectedTab,
        format = { it.format },
        isCompleted = { it.url in completedUrls }
    ).filter { r -> selectedTopic == null || r.sourceTags.contains(selectedTopic) }
        .filter { r -> selectedSource == null || r.sourceName == selectedSource }
        .let { list -> filterByDifficultyAndDuration(list, selectedDifficulty, selectedDuration) }
        .filter { r ->
            val q = searchQuery.trim()
            q.isEmpty() || r.title.contains(q, ignoreCase = true) ||
                r.sourceName.contains(q, ignoreCase = true) ||
                r.sourceTags.any { sourceTagLabelDe(it).contains(q, ignoreCase = true) }
        }
        .let { list ->
        // Saved-only items outside the live report appear only under Abgeschlossen.
        if (selectedTab == ExploreTab.ABGESCHLOSSEN) list else list.filter { r -> allResources.any { it.url == r.url } }
    }
        .sortedByDescending { resource -> exploreInterestScore(resource, interestTopics) }
        .let { list ->
            if (fitSort && comfortBand != null) {
                com.example.domain.engine.LevelCalibration.orderByFit(list, comfortBand) { levelEstimates[it.url] }
            } else list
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
            ExploreOpenRoute.YOUTUBE_CHANNEL ->
                com.example.youtube.YouTubeChannelRegistry.forResourceUrl(resource.url)?.let { onOpenYouTubeChannel(it.id) }
                    ?: uriHandler.openUri(resource.url)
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
            // explore_feed tag: tests scroll lazy items (e.g. the featured
            // story below the fold) into composition via ScrollToIndex.
            modifier = Modifier.widthIn(max = 620.dp).fillMaxSize().testTag("explore_feed"),
            state = lazyListState,
            contentPadding = PaddingValues(horizontal = DsSpace.screenX, vertical = DsSpace.lg),
            verticalArrangement = Arrangement.spacedBy(DsSpace.cardGap)
        ) {
            // Header + filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.md)) {
                    ExploreEditionHeader(
                        searchOpen = searchOpen,
                        onToggleSearch = {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        }
                    )
                    if (searchOpen) {
                        ExploreSearchField(query = searchQuery, onQuery = { searchQuery = it })
                    }
                    // One primary control: the format tabs (a single scrolling row of text tabs).
                    ExploreTabRow(selected = selectedTab, onSelect = { selectedTab = it })
                    // Everything else (Thema, Quelle, Niveau, Dauer) sits behind one Filter button;
                    // active filters show as removable chips under it.
                    ExploreFilterBar(
                        activeCount = exploreActiveFilterCount(
                            selectedTopic, selectedSource, selectedDifficulty, selectedDuration
                        ),
                        resultCount = resources.size,
                        onOpenFilters = { filterSheetOpen = true },
                        onToggleFitSort = if (comfortBand != null && levelEstimates.isNotEmpty()) ({ fitSort = !fitSort }) else null,
                        fitSort = fitSort,
                        activeChips = buildList<Pair<String, () -> Unit>> {
                            selectedTopic?.let { add(sourceTagLabelDe(it) to { selectedTopic = null }) }
                            selectedSource?.let { add(it to { selectedSource = null }) }
                            selectedDifficulty?.let { add(it.label to { selectedDifficulty = null }) }
                            selectedDuration?.let { add(it.label to { selectedDuration = null }) }
                        }
                    )
                    onOpenCatalogue?.let { open ->
                        val shelves = when (selectedTab) {
                            ExploreTab.PODCASTS -> buildList {
                                add("Podcast-Mediathek" to com.example.ROUTE_PODCASTS)
                                add("Hörbuch" to com.example.ROUTE_HOERBUCH)
                                if (com.example.FeatureFlags.isEnabled(com.example.Feature.SCHNELL_HOEREN)) add("Schnell-Hören" to com.example.ROUTE_SCHNELL_HOEREN)
                            }
                            ExploreTab.VIDEOS -> listOf("Video-Mediathek" to com.example.ROUTE_VIDEO_CATALOGUE)
                            ExploreTab.ARTIKEL -> listOf("Lesesaal" to com.example.ROUTE_LESESAAL, "Originaltexte" to com.example.ROUTE_LESETEXTE, "Meine Quellen" to com.example.ROUTE_MEINE_QUELLEN)
                            ExploreTab.MAGAZIN -> emptyList()
                            ExploreTab.ABGESCHLOSSEN -> emptyList()
                        }
                        if (shelves.isNotEmpty()) {
                            SbeKicker("Mediatheken & Quellen", color = SbeColors.TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("explore_shelves")) {
                                shelves.forEach { (label, route) ->
                                    item(key = label) {
                                        com.example.ui.ds.AppButton(
                                            text = if (route == com.example.ROUTE_SCHNELL_HOEREN) "Übung: $label" else label,
                                            onClick = { open(route) }, fullWidth = false,
                                            style = com.example.ui.ds.AppButtonStyle.Tertiary,
                                            tag = "explore_shelf_$label"
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // 2 Dec 2026: feed failures are never shown on the main screen. Curated
                    // content simply stays; the global offline banner covers true offline.
                }
            }

            // One lead story per active medium. Completed items stay a plain index.
            if (featuredResource != null && selectedTab != ExploreTab.ABGESCHLOSSEN) {
                item {
                    ExploreFeedCard(
                        resource = featuredResource,
                        saved = isSaved(featuredResource),
                        onOpen = { openResource(featuredResource) },
                        onToggleSave = { onToggleSave(featuredResource) },
                        completed = featuredResource.url in completedUrls,
                        onToggleCompleted = { onToggleCompleted(featuredResource) },
                        enterIndex = if (entered) null else 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (featuredResource != null) {
                item {
                    ExploreStoryRow(
                        resource = featuredResource,
                        saved = isSaved(featuredResource),
                        onOpen = { openResource(featuredResource) },
                        onToggleSave = { onToggleSave(featuredResource) },
                        completed = true,
                        onToggleCompleted = { onToggleCompleted(featuredResource) }
                    )
                }
            }

            // The lead story is already visible; reserve the index for the remaining stories.
            val streamResources = resources.drop(1)
            val forYou = if (interestTopics.isEmpty() || selectedTab == ExploreTab.ABGESCHLOSSEN) emptyList() else
                streamResources.filter { InterestTopics.matches(it, interestTopics) }.take(10)
            val leadMatchesInterests = featuredResource?.let { InterestTopics.matches(it, interestTopics) } == true
            val forYouUrls = forYou.map { it.url }.toSet()
            val remainingStream = streamResources.filter { it.url !in forYouUrls }
            // 11 Dec 2026: the stream is editorial rows (photo, kicker, title, one line), not a stack of tall cards.
            val indexCard: @Composable (GermanLearningResource) -> Unit = { resource ->
                ExploreStoryRow(
                    resource = resource,
                    saved = isSaved(resource),
                    onOpen = { openResource(resource) },
                    onToggleSave = { onToggleSave(resource) },
                    completed = resource.url in completedUrls,
                    onToggleCompleted = { onToggleCompleted(resource) }
                )
            }
            if (interestTopics.isNotEmpty() && selectedTab != ExploreTab.ABGESCHLOSSEN &&
                (forYou.isNotEmpty() || !leadMatchesInterests)
            ) {
                item(key = "for_you_header") { DsSectionHeader(title = "Für dich") }
                item(key = "for_you_topics") {
                    Text(
                        interestTopics.sorted().joinToString("  ·  "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("explore_for_you_topics")
                    )
                }
                if (forYou.isEmpty() && !state.isLoading) {
                    item(key = "for_you_empty") {
                        Text(
                            "Zu deinen Themen gibt es gerade nichts Neues.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("explore_for_you_empty")
                        )
                    }
                }
                forYou.forEach { resource ->
                    item(key = "for_you_${resource.url}") { indexCard(resource) }
                }
            }
            if (remainingStream.isNotEmpty()) {
                item { DsSectionHeader(title = if (selectedTab == ExploreTab.ABGESCHLOSSEN) "Weitere abgeschlossene Beiträge" else "Weitere Beiträge") }
                remainingStream.forEach { resource ->
                    item(key = "index_${resource.url}") { indexCard(resource) }
                }
            }

            // Expressions from the content: real German sentences taken verbatim
            // from the visible resources' own authored text (session use, role,
            // summary), each shown in its sentence with its source — evidence
            // of the language, not a vocabulary list.
            // 12 Dec 2026: a sentence that several resources share is a template blurb, not language
            // from the content ("Hintergrund und Einordnung zum Thema des Tages." twice) — leave it out.
            val expressionEntries = resources.mapNotNull { resource ->
                expressionSentenceFor(resource)?.let { sentence -> resource to sentence }
            }.let { all ->
                val counts = all.groupingBy { it.second.trim() }.eachCount()
                all.filter { (counts[it.second.trim()] ?: 0) == 1 }
            }.take(3)
            if (expressionEntries.isNotEmpty() && selectedTab != ExploreTab.ABGESCHLOSSEN) {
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

            // Empty / error: distinguish network failure from a filter miss and a genuinely empty category.
            if (resources.isEmpty() && !state.isLoading) {
                val hasActiveFilters = selectedTopic != null || selectedSource != null ||
                    selectedDifficulty != null || selectedDuration != null
                val isError = state.error != null
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = DsSpace.xl).testTag("explore_empty_state"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 6 Dec 2026 (worker 2): words plus one action, no card around it.
                        Text(
                            text = when {
                                isError -> exploreOfflineTitle()
                                hasActiveFilters -> "Keine Treffer"
                                else -> "Noch keine Inhalte"
                            },
                            style = com.example.ui.ds.daylightSerif(22.sp),
                            color = palette.textPrimary
                        )
                        Text(
                            text = when {
                                isError -> exploreOfflineBody()
                                hasActiveFilters -> "Keine Beiträge für diese Auswahl."
                                else -> "In dieser Kategorie ist gerade nichts verfügbar."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        com.example.ui.ds.AppButton(
                            text = if (hasActiveFilters && !isError) "Filter zurücksetzen" else "Erneut laden",
                            onClick = {
                                if (hasActiveFilters && !isError) {
                                    selectedTopic = null
                                    selectedSource = null
                                    selectedDifficulty = null
                                    selectedDuration = null
                                    selectedTab = defaultExploreTab(allResources, completedUrls)
                                } else {
                                    onRefresh()
                                }
                            },
                            style = com.example.ui.ds.AppButtonStyle.Primary,
                            tag = "explore_empty_action"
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

    // Filter sheet: Thema, Quelle, Niveau and Dauer in one place, applied live.
    if (filterSheetOpen) {
        com.example.ui.ds.ImmersiveModalSheet(
            title = "Filter",
            onDismiss = { filterSheetOpen = false },
            tag = "explore_filter_sheet"
        ) {
            ExploreFilterSheetBody(
                topics = allResources.flatMap { it.sourceTags }.distinct().sorted()
                    .map { it to sourceTagLabelDe(it) },
                selectedTopic = selectedTopic,
                onPickTopic = { selectedTopic = it },
                sources = allResources.map { it.sourceName }.filter { it.isNotBlank() }.distinct().sorted(),
                selectedSource = selectedSource,
                onPickSource = { selectedSource = it },
                difficulty = selectedDifficulty,
                onPickDifficulty = { selectedDifficulty = it },
                duration = selectedDuration,
                onPickDuration = { selectedDuration = it },
                onReset = {
                    selectedTopic = null
                    selectedSource = null
                    selectedDifficulty = null
                    selectedDuration = null
                },
                onDone = { filterSheetOpen = false }
            )
        }
    }
}

/** Compact publication header: format navigation lives in the single tab row below. */
@Composable
private fun ExploreEditionHeader(searchOpen: Boolean, onToggleSearch: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SbeTitle("Entdecken", modifier = Modifier.weight(1f), size = 40.sp, maxLines = 2)
            DsIconAction(
                icon = if (searchOpen) AppIcon.CHEVRON_UP else AppIcon.SEARCH,
                contentDescription = if (searchOpen) "Suche schließen" else "Suche",
                onClick = onToggleSearch,
                modifier = Modifier.testTag("explore_search_toggle"),
                size = 48.dp
            )
        }
        Text(
            text = "Lesen, schauen und hören",
            style = MaterialTheme.typography.bodyMedium,
            color = SbeColors.TextSecondary
        )
    }
}

/** In-app study surface for a source whose media itself has no usable transcript. */
@Composable
private fun ResourceStudyCard(
    resource: GermanLearningResource,
    wordLookupState: com.example.ui.components.WordLookupUiState,
    onWordTapped: (String, String, String, String?) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    sentenceTranslationState: com.example.ui.components.SentenceTranslationUiState? = null,
    onTranslateSentence: (() -> Unit)? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    onOpenOriginal: () -> Unit,
    /** Host hook for "Weiter entdecken"; null hides the button in the player. */
    onExploreThis: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val palette = LocalVibePalette.current
    val allowTextPreview = resource.format in setOf(GermanResourceFormat.ARTICLE,
        GermanResourceFormat.VISUAL_MAGAZINE, GermanResourceFormat.LEARNING_REFERENCE)
    var previewOpen by rememberSaveable(resource.url) { mutableStateOf(false) }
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
            Text(resource.title, style = DsArticleTitle, color = palette.textPrimary,
                modifier = Modifier.testTag("explore_study_title"))
            Text("${resource.sourceName} · ${resource.format.displayLabel()}", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Spacer(Modifier.height(DsSpace.lg))
            if (allowTextPreview) {
                com.example.ui.ds.AppButton("Original öffnen (extern)", onOpenOriginal,
                    style = com.example.ui.ds.AppButtonStyle.Primary, tag = "explore_open_original")
                if (com.example.ui.components.LocalInAppWebArticleEnabled.current) {
                    com.example.ui.ds.AppButton(if (previewOpen) "Webvorschau schließen" else "Webvorschau öffnen",
                        { previewOpen = !previewOpen }, style = com.example.ui.ds.AppButtonStyle.Tertiary,
                        tag = "explore_study_web_preview")
                }
                Spacer(Modifier.height(DsSpace.md))
            }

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
            var videoOutcomeFailed by remember(resource.url) { mutableStateOf(false) }
            var videoOutcomeTick by remember(resource.url) { mutableStateOf(0) }
            LaunchedEffect(resource.url, videoOutcomeTick) {
                videoOutcomeFailed = false
                if (resource.format == GermanResourceFormat.VIDEO) {
                    // A failed lookup is its own state (error + retry), never shown as "not curated".
                    runCatching { withContext(Dispatchers.IO) { VideoTranscriptRepository.outcomeFor(context, resource) } }
                        .onSuccess { videoOutcome = it }
                        .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; videoOutcomeFailed = true }
                } else videoOutcome = null
            }
            if (resource.format == GermanResourceFormat.VIDEO) {
                DaylightNightScope {
                VideoLearningPlayer(
                    resourceUrl = resource.url,
                    title = resource.title,
                    transcriptOutcome = videoOutcome,
                    transcriptLoading = videoOutcome == null && !videoOutcomeFailed,
                    transcriptError = videoOutcomeFailed,
                    onRetryTranscript = { videoOutcomeTick++ },
                    posterImageUrl = resource.imageUrl,
                    posterImageCredit = resource.imageCreditDe,
                    posterHero = variedDomainHero(resource.heroDomain, resource.id),
                    onWordTapped = { word, sentence -> onWordTapped(word, sentence, resource.title, resource.url) },
                    onOpenOriginal = onOpenOriginal,
                    modifier = Modifier.fillMaxWidth()
                )
                }
                Spacer(Modifier.height(DsSpace.lg))
            }

            // Real RSS audio for news/science feeds: play the live episode here,
            // with the publisher transcript when available and tappable words.
            resource.podcastFeedId?.takeIf { it.isNotBlank() }?.let { feedId ->
                Text("ECHTES HÖRVERSTEHEN · LIVE-FEED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.PaletteB.AccentVioletLight)
                Spacer(Modifier.height(DsSpace.sm))
                PodcastPlayerCard(
                    scrollableContent = false,
                    transcriptExtras = podcastTranscriptExtras { word, sentence -> onWordTapped(word, sentence, resource.title, resource.url) },
                    mission = com.example.domain.model.MediaImmersionMission(
                        id = "study_${resource.id}",
                        title = resource.title,
                        sourceName = resource.sourceName,
                        sourceType = "PODCAST",
                        podcastFeedId = feedId,
                        externalUrl = resource.url,
                        contextTrack = LocalFieldContextTrack.current,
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
                    // The card scrolls its own content; inside this scrolling
                    // page it needs a bounded height or the nested
                    // verticalScroll crashes the measure pass.
                    modifier = Modifier.fillMaxWidth().height(560.dp)
                )
                Spacer(Modifier.height(DsSpace.lg))
            }

            if (videoOutcome !is VideoTranscriptIngestion.StudyOutcome.Served) {
            Text("LERNKARTE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.PaletteB.AccentVioletLight)
            Text(
                if (resource.format == GermanResourceFormat.VIDEO)
                    "Kein Transkript. Wörter der Beschreibung sind antippbar."
                else
                    "Kein Volltext. Wörter der Beschreibung sind antippbar.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            }
            Spacer(Modifier.height(DsSpace.sm))
            DsCard {
                TappableGermanText(text = resource.summaryDe, onWordTapped = tap)
                resource.roleDe?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(DsSpace.sm))
                    Text("ROLLE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.PaletteB.AccentVioletLight)
                    TappableGermanText(text = it, onWordTapped = tap)
                }
                resource.sessionUseDe?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(DsSpace.sm))
                    Text("IM SESSION EINSATZ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.PaletteB.AccentVioletLight)
                    TappableGermanText(text = it, onWordTapped = tap)
                }
                Spacer(Modifier.height(DsSpace.sm))
                Text("ZUGANG: ${resource.accessNoteDe}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Spacer(Modifier.height(DsSpace.lg))
            if (!allowTextPreview) com.example.ui.ds.AppButton(text = "Original öffnen (extern)", onClick = onOpenOriginal,
                style = com.example.ui.ds.AppButtonStyle.Primary, tag = "explore_open_original")
            if (allowTextPreview && previewOpen) {
                com.example.ui.components.InAppWebArticle(url = resource.url, height = 480.dp,
                    modifier = Modifier.testTag("explore_study_web_content"))
            }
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

/**
 * Quiet section navigation (experience direction §02, 29 Nov 2026) now lives in
 * ExploreFilterChip (ExploreDiscovery.kt), one chip system for both Entdecken rows.
 * 6 Dec 2026 (worker 3): ExploreSectionIndexItem deleted - it had no callers left; the
 * live tab row (explore_section_index) renders ExploreFilterChip.
 */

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
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(vertical = DsSpace.sm),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(com.example.ui.ds.PaletteB.AccentViolet)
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
    com.example.ui.ds.ImmersiveModalSheet(
        title = null,
        onDismiss = onDismiss,
        tag = "podcast_audio_sheet"
    ) {
        // No outer scroll here: PodcastPlayerCard scrolls its own content,
        // and nesting it in a verticalScroll measures it with infinite
        // height and crashes (saved-podcast launch, 2 Dec 2026).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // DsSpace tokens (29 Nov 2026, visual pass): 24/8/32dp literals.
                .padding(horizontal = DsSpace.xxl, vertical = DsSpace.sm)
                .padding(bottom = DsSpace.xxxl),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
            // No header here: the square cover carries the title once and
            // EpisodeMetaLine carries the publisher — the sheet used to repeat
            // both above the card.
            PodcastPlayerCard(
                transcriptExtras = podcastTranscriptExtras { word, sentence -> onWordTapped(word, sentence, resource.title, resource.url) },
                mission = com.example.domain.model.MediaImmersionMission(
                    id = "study_${resource.id}",
                    title = resource.title,
                    sourceName = resource.sourceName,
                    sourceType = "PODCAST",
                    podcastFeedId = resource.podcastFeedId ?: "",
                    externalUrl = resource.url,
                    contextTrack = LocalFieldContextTrack.current,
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
