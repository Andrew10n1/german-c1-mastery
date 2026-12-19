package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.theme.renderAnimationsStatic
import kotlinx.coroutines.flow.first
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceVerificationState
import com.example.ui.ds.DaylightLabel

/**
 * Entdecken discovery helpers (3 Dec 2026, Instinct; lane C; UNCOMPILED until CI).
 * Pure functions over real catalogue fields. Nothing is invented: a length exists only
 * when durationSeconds or wordCount is known, difficulty only where practiceTier says so,
 * a credibility label only for publisher types the source name actually identifies.
 */

/** Real length in whole minutes: media length for audio/video, word count / 200 for text. */
internal fun exploreMinutes(resource: GermanLearningResource): Int? {
    val seconds = resource.durationSeconds?.takeIf { it > 0 }
    val words = resource.wordCount?.takeIf { it > 0 }
    return when (resource.format) {
        GermanResourceFormat.VIDEO, GermanResourceFormat.PODCAST ->
            seconds?.let { maxOf(1, (it + 30) / 60) }
        else -> words?.let { maxOf(1, (it + 199) / 200) }
    }
}

internal enum class ExploreDuration(val label: String) {
    KURZ("≤ 10 Min"),
    MITTEL("10–20 Min"),
    LANG("> 20 Min");

    fun accepts(minutes: Int): Boolean = when (this) {
        KURZ -> minutes <= 10
        MITTEL -> minutes in 11..20
        LANG -> minutes > 20
    }
}

internal enum class ExploreDifficulty(val label: String) {
    STANDARD("Standard"),
    ANSPRUCHSVOLL("Anspruchsvoll");

    fun accepts(resource: GermanLearningResource): Boolean =
        (resource.practiceTier == "HARD_MODE") == (this == ANSPRUCHSVOLL)
}

/** Resources that pass the Schwierigkeit and Dauer filters. A resource of unknown length fails an active Dauer filter. */
internal fun filterByDifficultyAndDuration(
    items: List<GermanLearningResource>,
    difficulty: ExploreDifficulty?,
    duration: ExploreDuration?
): List<GermanLearningResource> = items.filter { r ->
    (difficulty == null || difficulty.accepts(r)) &&
        (duration == null || exploreMinutes(r)?.let { duration.accepts(it) } == true)
}

private val publicBroadcasterTokens = setOf(
    "tagesschau", "zdf", "ard", "dw", "deutschlandfunk", "dlf", "br", "br24", "swr", "wdr",
    "ndr", "mdr", "hr", "rbb", "srf", "orf", "3sat", "arte"
)
private val publicInstitutionTokens = setOf(
    "umweltbundesamt", "uba", "bundesbank", "dlr", "bpb", "lemo", "goethe", "destatis"
)
private val sourceTokenSplit = Regex("[^\\p{L}\\p{N}]+")

/** Publisher type, only when a whole word of the source name identifies it. Null otherwise: no guess. */
internal fun sourceCredibilityLabel(sourceName: String): String? {
    val lower = sourceName.lowercase()
    val tokens = lower.split(sourceTokenSplit).filter { it.isNotBlank() }.toSet()
    return when {
        tokens.any { it in publicBroadcasterTokens } || lower.contains("deutsche welle") ->
            "Öffentlich-rechtlich"
        tokens.any { it in publicInstitutionTokens } || lower.contains("bundeszentrale") ||
            lower.contains("statistisches bundesamt") -> "Öffentliche Institution"
        else -> null
    }
}

/** Honest status per resource, from its verification lifecycle state. */
internal fun verificationLabel(resource: GermanLearningResource): String = verificationLabel(resource.verificationState)

internal fun verificationLabel(state: ResourceVerificationState): String = when (state) {
    ResourceVerificationState.AVAILABLE -> "Geprüft"
    ResourceVerificationState.VERIFIED -> "Geprüft"
    ResourceVerificationState.DISCOVERED -> "Neu entdeckt"
    ResourceVerificationState.EXPIRED -> "Gespeicherte Fassung"
    ResourceVerificationState.UNAVAILABLE -> "Gerade nicht erreichbar"
}

/**
 * Render-time class of a resource (6 Dec 2026, worker 2; owner directive: interaction-first).
 * Derived only from fields the catalogue already carries: verification state, format and
 * media availability (podcastFeedId), via the same routing the open action uses — no new
 * persisted field, nothing invented. The article reader's own extraction outcome can still
 * drop a READER-route article to PREVIEW_ONLY at read time (its Failed state), so the card
 * class is the honest promise and the reader keeps it.
 */
internal enum class ExploreResourceClass { FULL_IN_APP, EXTERNAL_WITH_SUPPORT, PREVIEW_ONLY }

internal fun exploreResourceClass(resource: GermanLearningResource): ExploreResourceClass =
    exploreResourceClass(resource.verificationState) { exploreOpenRoute(resource) }

internal fun exploreResourceClass(state: ResourceVerificationState, route: () -> ExploreOpenRoute): ExploreResourceClass =
    if (state == ResourceVerificationState.UNAVAILABLE) {
        ExploreResourceClass.PREVIEW_ONLY
    } else when (route()) {
        ExploreOpenRoute.READER, ExploreOpenRoute.AUDIO_SHEET, ExploreOpenRoute.YOUTUBE_CHANNEL -> ExploreResourceClass.FULL_IN_APP
        ExploreOpenRoute.STUDY_CARD -> ExploreResourceClass.EXTERNAL_WITH_SUPPORT
        ExploreOpenRoute.EXTERNAL -> ExploreResourceClass.PREVIEW_ONLY
    }

/** Short class label for the card meta line. */
internal fun exploreClassLabelDe(klass: ExploreResourceClass): String = when (klass) {
    ExploreResourceClass.FULL_IN_APP -> "In der App"
    ExploreResourceClass.EXTERNAL_WITH_SUPPORT -> "Mit Lernkarte"
    ExploreResourceClass.PREVIEW_ONLY -> "Nur Vorschau"
}

/** One quiet line for cards: credibility and verification, e.g. "Öffentlich-rechtlich · Geprüft". */
internal fun exploreTrustLine(resource: GermanLearningResource): String =
    listOfNotNull(sourceCredibilityLabel(resource.sourceName), verificationLabel(resource)).joinToString(" · ")

/** Offline-safe wording for the empty state: calm, no error words. */
internal fun exploreOfflineTitle(): String = "Gerade keine Verbindung"
internal fun exploreOfflineBody(): String =
    "Offline: Gespeichertes bleibt verfügbar."


/**
 * One filter chip. Radius 12, 16% violet wash with violet text when selected. Selection is real
 * semantics (selectable, RadioButton) so TalkBack announces it; [asButton] turns it into a plain
 * button for "remove this filter" chips.
 */
@Composable
internal fun ExploreFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Quieter 36dp chip inside the same 48dp touch target. */
    compact: Boolean = false,
    asButton: Boolean = false
) {
    val shape = RoundedCornerShape(12.dp)
    val fill = if (selected) SbeColors.AccentWash else SbeColors.Surface2
    val ink = if (selected) SbeColors.AccentText else SbeColors.TextPrimary
    val press = if (asButton) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    }
    Box(
        modifier = modifier.heightIn(min = 48.dp).then(press),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(fill)
                .then(if (selected) Modifier.border(1.dp, SbeColors.Accent.copy(alpha = 0.6f), shape) else Modifier)
                .heightIn(min = if (compact) 36.dp else 44.dp)
                .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = if (compact) 6.dp else 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = if (compact) 13.sp else 14.sp, fontWeight = FontWeight.Medium),
                color = ink,
                maxLines = 1
            )
        }
    }
}

/**
 * Text tab (primary navigation of Entdecken). Premium pass (12 Dec 2026): the selected tab grows a lit
 * violet bar from its centre on a spring and the label eases up to full white, so switching reads as one
 * motion rather than a hard swap.
 */
@Composable
private fun ExploreTabItem(tab: ExploreTab, selected: Boolean, onClick: () -> Unit) {
    val motion = LocalSonareReveal.current && !renderAnimationsStatic
    val grow by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (motion) androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 420f)
            else androidx.compose.animation.core.snap(),
        label = "explore_tab_bar"
    )
    val ink by androidx.compose.animation.animateColorAsState(
        if (selected) SbeColors.TextPrimary else SbeColors.TextTertiary,
        animationSpec = if (motion) androidx.compose.animation.core.tween(180) else androidx.compose.animation.core.snap(),
        label = "explore_tab_ink"
    )
    Box(
        modifier = Modifier
            .testTag("explore_tab_${tab.name}")
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = tab.label,
                style = DaylightLabel.copy(
                    letterSpacing = 0.sp,
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = ink,
                maxLines = 1,
                modifier = Modifier.padding(top = 13.dp, bottom = 10.dp)
            )
            Box(
                Modifier
                    .height(3.dp)
                    .fillMaxWidth()
                    .graphicsLayer { scaleX = grow; alpha = grow }
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp))
                    .background(
                        Brush.horizontalGradient(listOf(SbeColors.Accent, SbeColors.AccentText, SbeColors.Accent))
                    )
            )
        }
    }
}

/**
 * The one primary control of Entdecken: five text tabs in a single scrolling row (Magazin,
 * Artikel, Videos, Podcasts, Abgeschlossen) over a hairline. Tag explore_section_index.
 */
@Composable
internal fun ExploreTabRow(
    selected: ExploreTab,
    onSelect: (ExploreTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    // Keep the selected tab fully visible, so "Abgeschlossen" never sits half cut off. Scroll only when
    // it is not already fully in view, so an early tab never pushes the first tab off the edge.
    val motion = LocalSonareReveal.current && !renderAnimationsStatic
    LaunchedEffect(selected, motion) {
        val info = snapshotFlow { listState.layoutInfo }.first { it.visibleItemsInfo.isNotEmpty() }
        val item = info.visibleItemsInfo.firstOrNull { it.index == selected.ordinal }
        val fullyVisible = item != null && item.offset >= 0 && item.offset + item.size <= info.viewportEndOffset
        if (!fullyVisible) {
            if (motion) listState.animateScrollToItem(selected.ordinal) else listState.scrollToItem(selected.ordinal)
        }
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth().selectableGroup().testTag("explore_section_index"),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(
                    count = ExploreTab.entries.size,
                    key = { index -> "tab:${ExploreTab.entries[index].name}" }
                ) { index ->
                    val tab = ExploreTab.entries[index]
                    ExploreTabItem(tab = tab, selected = tab == selected, onClick = { onSelect(tab) })
                }
            }
            // Left edge fade: the row has scrolled to keep the selected tab in view, so earlier tabs wait to the left.
            if (listState.canScrollBackward) {
                Box(
                    Modifier.align(Alignment.CenterStart).width(36.dp).height(48.dp).background(
                        Brush.horizontalGradient(listOf(SbeColors.Canvas, SbeColors.Canvas.copy(alpha = 0f)))
                    )
                )
            }
            // Edge fade: tells the reader that more tabs wait to the right.
            if (listState.canScrollForward) {
                Box(
                    Modifier.align(Alignment.CenterEnd).width(36.dp).height(48.dp).background(
                        Brush.horizontalGradient(listOf(SbeColors.Canvas.copy(alpha = 0f), SbeColors.Canvas))
                    )
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(SbeColors.Hairline))
    }
}

/** How many of Thema, Quelle, Niveau, Dauer are set. */
internal fun exploreActiveFilterCount(
    topic: String?,
    source: String?,
    difficulty: ExploreDifficulty?,
    duration: ExploreDuration?
): Int = listOf(topic != null, source != null, difficulty != null, duration != null).count { it }

/** "1 Ressource" / "12 Ressourcen". */
internal fun exploreResultCountLabel(count: Int): String = if (count == 1) "1 Ressource" else "$count Ressourcen"

/**
 * Filter entry line: a "Filter" button (with the number of active filters) and the result count,
 * then the active filters as removable chips. Everything else lives in the filter sheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExploreFilterBar(
    activeCount: Int,
    resultCount: Int,
    onOpenFilters: () -> Unit,
    activeChips: List<Pair<String, () -> Unit>>,
    modifier: Modifier = Modifier,
    /** Null hides the "Für mich passend" sort chip. */
    onToggleFitSort: (() -> Unit)? = null,
    fitSort: Boolean = false
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val shape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .sbePress(onClick = onOpenFilters, onClickLabel = "Filter öffnen")
                    .testTag("explore_filter_open")
                    .clip(shape)
                    .background(SbeColors.Surface2)
                    .border(1.dp, SbeColors.Hairline, shape)
                    .padding(horizontal = 14.dp)
                    .semantics {
                        contentDescription = if (activeCount > 0) "Filter, $activeCount aktiv" else "Filter"
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.FilterAlt,
                    contentDescription = null,
                    tint = SbeColors.AccentText,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Filter",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    color = SbeColors.TextPrimary,
                    maxLines = 1
                )
                if (activeCount > 0) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 22.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SbeColors.Accent)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeCount.toString(),
                            style = DaylightLabel.copy(letterSpacing = 0.sp),
                            color = SbeColors.OnAccent,
                            maxLines = 1
                        )
                    }
                }
            }
            // Optional sort (8 Dec 2026): only offered once the learner's own exercises calibrated a comfortable band.
            if (onToggleFitSort != null) {
                ExploreFilterChip(
                    label = "Für mich passend",
                    selected = fitSort,
                    onClick = onToggleFitSort,
                    compact = true,
                    modifier = Modifier.testTag("explore_sort_fit")
                )
            }
            Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                Text(
                    text = exploreResultCountLabel(resultCount),
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    color = SbeColors.TextTertiary,
                    modifier = Modifier.testTag("explore_result_count")
                )
            }
        }
        if (activeChips.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("explore_filters")
            ) {
                items(activeChips) { chip ->
                    ExploreFilterChip(
                        label = chip.first + "  ✕",
                        selected = true,
                        onClick = chip.second,
                        compact = true,
                        asButton = true,
                        modifier = Modifier
                            .testTag("explore_filter_active")
                            .semantics { contentDescription = "Filter ${chip.first} entfernen" }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreSheetSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SbeKicker(title, color = SbeColors.TextTertiary)
        content()
    }
}

/**
 * Body of the filter sheet (wrap it in ImmersiveModalSheet): Thema, Quelle, Niveau and Dauer as
 * wrapping chip groups, applied live, with Zurücksetzen (only while a filter is set) and Fertig.
 * [topics] are (raw tag, German label) pairs; filtering still matches the raw tag.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun ExploreFilterSheetBody(
    topics: List<Pair<String, String>>,
    selectedTopic: String?,
    onPickTopic: (String?) -> Unit,
    sources: List<String>,
    selectedSource: String?,
    onPickSource: (String?) -> Unit,
    difficulty: ExploreDifficulty?,
    onPickDifficulty: (ExploreDifficulty?) -> Unit,
    duration: ExploreDuration?,
    onPickDuration: (ExploreDuration?) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val anyActive = exploreActiveFilterCount(selectedTopic, selectedSource, difficulty, duration) > 0
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(
            modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (topics.isNotEmpty()) {
                ExploreSheetSection("Thema") {
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        topics.forEach { (tag, label) ->
                            ExploreFilterChip(
                                label = label,
                                selected = selectedTopic == tag,
                                onClick = { onPickTopic(if (selectedTopic == tag) null else tag) },
                                compact = true,
                                modifier = Modifier.testTag("explore_topic_$tag")
                            )
                        }
                    }
                }
            }
            if (sources.size > 1) {
                ExploreSheetSection("Quelle") {
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        sources.forEach { name ->
                            ExploreFilterChip(
                                label = name,
                                selected = selectedSource == name,
                                onClick = { onPickSource(if (selectedSource == name) null else name) },
                                compact = true,
                                modifier = Modifier.testTag("explore_filter_source")
                            )
                        }
                    }
                }
            }
            ExploreSheetSection("Niveau") {
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExploreDifficulty.entries.forEach { d ->
                        ExploreFilterChip(
                            label = d.label,
                            selected = difficulty == d,
                            onClick = { onPickDifficulty(if (difficulty == d) null else d) },
                            compact = true,
                            modifier = Modifier.testTag("explore_filter_difficulty_${d.name}")
                        )
                    }
                }
            }
            ExploreSheetSection("Dauer") {
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExploreDuration.entries.forEach { d ->
                        ExploreFilterChip(
                            label = d.label,
                            selected = duration == d,
                            onClick = { onPickDuration(if (duration == d) null else d) },
                            compact = true,
                            modifier = Modifier.testTag("explore_filter_duration_${d.name}")
                        )
                    }
                }
            }
        }
        com.example.ui.ds.AppButton(text = "Fertig", onClick = onDone, tag = "explore_filter_done")
        if (anyActive) {
            com.example.ui.ds.AppButton(
                text = "Zurücksetzen",
                onClick = onReset,
                style = com.example.ui.ds.AppButtonStyle.Tertiary,
                fullWidth = false,
                tag = "explore_filter_reset"
            )
        }
    }
}
