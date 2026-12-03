package com.example.ui.screens

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.domain.wordsightings.WordSighting
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.daylightSerif
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Wort-Sichtungen screen — Lane H, 2 Dec 2026 (Instinct). Source link + no
 * 1970 date 3 Dec 2026 (Instinct). UNCOMPILED locally.
 *
 * Shows real sentences from the authentic feeds that contain the learner's
 * saved words. Every sentence shown comes from a feed item supplied by the
 * caller; the screen never invents sightings. Items without a parseable
 * publication date show no date at all (never 1970); items with a URL link
 * out to the original source.
 */
@Composable
fun WortSichtungenScreen(
    sightings: List<WordSighting>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    LaneHDaylightScreen(
        kicker = "Wort-Sichtungen",
        title = "Deine Wörter in der Presse.",
        subtitle = "Echte Sätze aus den Quellen, in denen deine gespeicherten Wörter gerade vorkommen.",
        onBack = onBack,
        modifier = modifier,
    ) {
        if (sightings.isEmpty()) {
            DaylightCard {
                Text(
                    text = "Noch keine Sichtungen.",
                    style = MaterialTheme.typography.titleMedium,
                    color = DaylightColors.Ivory,
                )
                Text(
                    text = "Sobald eines deiner Wörter in einem neuen Artikel oder Transkript auftaucht, siehst du den Satz hier.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DaylightColors.Ivory.copy(alpha = 0.72f),
                )
            }
        } else {
            sightings.forEach { sighting ->
                DaylightCard {
                    Text(
                        text = sighting.lemma,
                        style = MaterialTheme.typography.labelLarge,
                        color = DaylightColors.Cream,
                        maxLines = adaptiveMaxLines(1),
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = sighting.sentence,
                        style = daylightSerif(19.sp),
                        color = DaylightColors.Ivory,
                        maxLines = adaptiveMaxLines(5),
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = sightingMeta(sighting)
                    val url = sighting.sourceUrl
                    Text(
                        text = if (url != null) "$meta · Quelle öffnen" else meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (url != null) {
                            com.example.ui.ds.PaletteB.AccentVioletLight
                        } else {
                            DaylightColors.Ivory.copy(alpha = 0.72f)
                        },
                        maxLines = adaptiveMaxLines(2),
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (url != null) {
                            Modifier
                                .heightIn(min = 48.dp)
                                .clickable(onClickLabel = "Quelle öffnen", role = androidx.compose.ui.semantics.Role.Button) { uriHandler.openUri(url) }
                                .testTag("sighting-source-link")
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }
    }
}

/** "Quelle · Titel · Datum", with the date only when it is real (never 1970). */
private fun sightingMeta(sighting: WordSighting): String {
    val base = "${sighting.source} · ${sighting.title}"
    if (sighting.publishedEpochSec <= 0L) return base
    return base + " · " + sightingDate(sighting.publishedEpochSec)
}

private fun sightingDate(epochSec: Long): String =
    SimpleDateFormat("d. MMM", Locale.GERMANY).format(Date(epochSec * 1000))
