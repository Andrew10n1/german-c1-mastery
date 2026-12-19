package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.wordsightings.WordSighting
import com.example.ui.ds.AppButton
import com.example.ui.ds.SonareColor
import com.example.ui.ds.daylightSerif
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WortSichtungenScreen(sightings: List<WordSighting>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    WordSightingsRoom(WordSightingsLoad.Results(sightings, sightings.map { it.feedItemId }.distinct().size), onBack, {}, modifier)
}

@Composable
internal fun WordSightingsRoom(load: WordSightingsLoad, onBack: () -> Unit, retry: () -> Unit, modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    val rows = (load as? WordSightingsLoad.Results)?.sightings.orEmpty()
    fun key(s: WordSighting) = "${s.feedItemId}:${s.lemma}:${s.sentence.hashCode()}"
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var sourceError by rememberSaveable { mutableStateOf<String?>(null) }
    val shelfScroll = rememberScrollState()
    LaunchedEffect(load) {
        if (load is WordSightingsLoad.Results && selected != null && rows.none { key(it) == selected }) selected = null
    }
    fun back() { if (selected != null) selected = null else onBack() }
    BackHandler(selected != null) { back() }
    val chapter = if (selected != null) .79f else if (rows.isEmpty()) .21f else .42f
    EditorialWritingRoom(chapter, ::back, backTag = "sighting_back") {
        val currentKey = selected
        val open = rows.firstOrNull { key(it) == currentKey }
        val detailScroll = key(currentKey) { rememberScrollState() }
        Column(modifier.fillMaxSize().verticalScroll(if (open == null) shelfScroll else detailScroll)
            .padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SbeKicker("Wort-Sichtungen")
            SbeTitle(open?.lemma ?: "Deine Wörter in der Presse.")
            if (open != null) {
                Text(open.sentence, style = daylightSerif(23.sp, lineHeightEm = 1.35f).copy(hyphens = Hyphens.None),
                    color = SonareColor.TextPrimary, modifier = Modifier.testTag("sighting_quote"))
                Text(sightingMeta(open), style = MaterialTheme.typography.bodySmall, color = SonareColor.TextSecondary)
                val link = sightingSourceLink(open.sourceUrl)
                if (link != null) AppButton("Quelle öffnen", {
                    try { uri.openUri(link); sourceError = null }
                    catch (_: IllegalArgumentException) { sourceError = key(open) }
                    catch (_: android.content.ActivityNotFoundException) { sourceError = key(open) }
                    catch (_: SecurityException) { sourceError = key(open) }
                }, tag = "sighting-source-link")
                if (sourceError == key(open)) Text("Die Quelle lässt sich gerade nicht öffnen.", color = SonareColor.TextSecondary)
            } else when (load) {
                WordSightingsLoad.NoSavedWords -> SightingNotice("Noch keine gespeicherten Wörter.", "Speichere ein Wort beim Lesen, um es in Originaltexten wiederzufinden.")
                WordSightingsLoad.Loading -> InsightLoading("Originaltexte werden durchsucht …", tag = "sighting_loading")
                WordSightingsLoad.Unreadable -> {
                    SightingNotice("Originaltexte nicht lesbar.", "Die gespeicherten Texte konnten gerade nicht geöffnet werden.")
                    AppButton("Erneut prüfen", retry, tag = "sighting_retry")
                }
                is WordSightingsLoad.Results -> if (rows.isEmpty()) {
                    SightingNotice("Noch keine Sichtungen.", if (load.sourcesRead == 0) "Hier erscheinen Treffer aus Originalartikeln, die auf diesem Gerät gespeichert sind."
                        else "In den ${load.sourcesRead} gespeicherten Originaltexten wurde keines deiner Wörter gefunden.")
                } else {
                    Text("Aus gespeicherten Originaltexten", style = MaterialTheme.typography.bodySmall, color = SonareColor.TextSecondary)
                    rows.forEachIndexed { i, sighting ->
                        val identity = key(sighting)
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(SonareColor.Surface1)
                            .clickable(role = Role.Button) { selected = identity }.testTag("sighting_row_$i")
                            .padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(sighting.lemma, style = MaterialTheme.typography.titleMedium, color = SonareColor.TextPrimary)
                            Text(sightingMeta(sighting), style = MaterialTheme.typography.bodySmall, color = SonareColor.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SightingNotice(title: String, description: String) {
    Column(Modifier.fillMaxWidth().background(SonareColor.Surface1).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = SonareColor.TextPrimary)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = SonareColor.TextSecondary)
    }
}

private fun sightingMeta(sighting: WordSighting): String {
    val base = "${sighting.source} · ${sighting.title}"
    if (sighting.publishedEpochSec <= 0L) return base
    val formatter = DateTimeFormatter.ofPattern("d. MMM yyyy", Locale.GERMANY)
    val date = runCatching { Instant.ofEpochSecond(sighting.publishedEpochSec).atZone(ZoneId.of("Europe/Berlin")).format(formatter) }.getOrNull()
    return if (date == null) base else "$base · $date"
}
