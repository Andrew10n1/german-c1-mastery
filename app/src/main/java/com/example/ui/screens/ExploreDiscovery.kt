package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceVerificationState
import com.example.ui.ds.DaylightColors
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
internal fun verificationLabel(resource: GermanLearningResource): String = when (resource.verificationState) {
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
    if (resource.verificationState == ResourceVerificationState.UNAVAILABLE) {
        ExploreResourceClass.PREVIEW_ONLY
    } else when (exploreOpenRoute(resource)) {
        ExploreOpenRoute.READER, ExploreOpenRoute.AUDIO_SHEET -> ExploreResourceClass.FULL_IN_APP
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

@Composable
internal fun ExploreFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Secondary filters: a quieter 36dp chip inside the same 48dp touch target, no border. */
    compact: Boolean = false
) {
    // 6 Dec 2026 (worker 2, Entdecken filters): two levels. The format tabs are the primary row
    // (radius 12, violet fill plus hairline when selected). Source, level and duration are
    // secondary: compact chips, 13sp, violet 16% fill with violet text when selected.
    val violet = com.example.ui.ds.PaletteB.AccentViolet
    val fill = when {
        selected && compact -> violet.copy(alpha = 0.16f)
        selected -> violet.copy(alpha = 0.24f)
        else -> com.example.ui.ds.PaletteB.ElevatedSurface
    }
    val ink = if (selected) com.example.ui.ds.PaletteB.AccentVioletLight else com.example.ui.ds.PaletteB.TextPrimary
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(fill)
                .then(
                    if (selected && !compact) Modifier.border(1.dp, violet, shape) else Modifier
                )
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

@Composable
private fun ExploreFilterCaption(text: String) {
    Text(
        text = text,
        style = DaylightLabel.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp),
        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.64f),
        maxLines = 1
    )
}

/**
 * Thema (active topic, tap to clear), then the secondary filters in captioned groups: Quelle
 * scrolls in one row (many sources), Niveau and Dauer wrap (five chips), so nothing is clipped
 * at 320dp.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun ExploreFilterBlock(
    topicLabel: String?,
    onClearTopic: () -> Unit,
    sources: List<String>,
    selectedSource: String?,
    onPickSource: (String?) -> Unit,
    difficulty: ExploreDifficulty?,
    onPickDifficulty: (ExploreDifficulty?) -> Unit,
    duration: ExploreDuration?,
    onPickDuration: (ExploreDuration?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().testTag("explore_filters"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (topicLabel != null) {
            ExploreFilterChip(
                label = "Thema: $topicLabel  ✕",
                selected = true,
                onClick = onClearTopic,
                compact = true,
                modifier = Modifier.testTag("explore_filter_topic_active")
            )
        }
        if (sources.size > 1) {
            ExploreFilterCaption("QUELLE")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(end = 24.dp),
                modifier = Modifier.fadeEndEdge()
            ) {
                items(sources) { name ->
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
        ExploreFilterCaption("NIVEAU UND DAUER")
        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExploreDifficulty.entries.forEach { d ->
                ExploreFilterChip(
                    label = d.label,
                    selected = difficulty == d,
                    onClick = { onPickDifficulty(if (difficulty == d) null else d) },
                    compact = true,
                    modifier = Modifier.testTag("explore_filter_difficulty_${d.name}")
                )
            }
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
