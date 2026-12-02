package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.domain.wordsightings.WordSighting
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.daylightSerif
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Wort-Sichtungen screen — Lane H, 2 Dec 2026 (Instinct). UNCOMPILED locally.
 *
 * Shows real sentences from the authentic feeds that contain the learner's
 * saved words. Every sentence shown comes from a feed item supplied by the
 * caller; the screen never invents sightings.
 */
@Composable
fun WortSichtungenScreen(
    sightings: List<WordSighting>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = sighting.sentence,
                        style = daylightSerif(19.sp),
                        color = DaylightColors.Ivory,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${sighting.source} · ${sighting.title} · ${sightingDate(sighting.publishedEpochSec)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaylightColors.Ivory.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun sightingDate(epochSec: Long): String =
    SimpleDateFormat("d. MMM", Locale.GERMANY).format(Date(epochSec * 1000))
