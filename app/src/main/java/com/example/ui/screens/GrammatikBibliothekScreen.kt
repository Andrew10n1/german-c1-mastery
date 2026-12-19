package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.GrammarClozeItem
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.curriculum.GrammarLibraryTopics
import com.example.data.curriculum.GrammarTopicEntry
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.withContext

@Composable
internal fun GrammatikBibliothekRoute(openTopicId: String?, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val uri = LocalUriHandler.current
    var reload by remember { mutableIntStateOf(0) }
    val bank by produceState<Result<List<GrammarClozeItem>>?>(null, context, reload) {
        value = null
        value = withContext(Dispatchers.IO) {
            try {
                val items = GrammarClozeLoader.load(context)
                check(items.isNotEmpty())
                Result.success(items)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
        }
    }
    val entries = remember(bank) {
        GrammarLibraryTopics.all.map { topic -> GrammarLibraryTopics.entry(topic, bank?.getOrNull().orEmpty()) }
    }
    GrammatikBibliothekScreen(entries, onBack, openTopicId = openTopicId, onOpenUrl = uri::openUri,
        loadingExamples = bank == null, onRetryExamples = if (bank?.isFailure == true) { { reload++ } } else null)
}

/** Topic and reference library. A link from a mistake returns directly to that mistake. */
@Composable
fun GrammatikBibliothekScreen(
    entries: List<GrammarTopicEntry>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    openTopicId: String? = null,
    onOpenUrl: (String) -> Unit = {},
    loadingExamples: Boolean = false,
    onRetryExamples: (() -> Unit)? = null,
) {
    var topicId by rememberSaveable(openTopicId) { mutableStateOf(openTopicId) }
    var fromMistake by rememberSaveable(openTopicId) { mutableStateOf(openTopicId != null) }
    var query by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val shelf = rememberLazyListState()
    val filteredShelf = rememberLazyListState()
    LaunchedEffect(filteredShelf) {
        snapshotFlow { query.trim() }.drop(1).collect { if (it.isNotBlank()) filteredShelf.scrollToItem(0) }
    }
    val pages = rememberSaveableStateHolder()
    val selected = entries.firstOrNull { it.topic.id == topicId }
    val visible = remember(entries, query) { entries.filter { it.topic.titleDe.contains(query.trim(), ignoreCase = true) } }
    val close = {
        if (selected == null || fromMistake) onBack() else topicId = null
    }
    BackHandler(enabled = selected != null && !fromMistake, onBack = close)
    val compact = LocalDensity.current.fontScale > 1.2f
    val chapter = rememberSonareCinematicChapter(if (selected == null) .24f else .67f)
    Box(modifier.fillMaxSize().testTag("grammar_library_screen")) {
        EditorialPinnedPracticeRoom("laneh-back", close, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 150.dp else 230.dp, if (compact) .51f else .75f,
                    modifier = Modifier.padding(top = 48.dp, start = 14.dp, end = 14.dp), photoRes = null,
                    surfaceTag = "grammar-library-scene", textLegibilityFade = .88f)
            }
        }) {
            if (selected == null) {
                LazyColumn(Modifier.fillMaxSize().imePadding().padding(horizontal = 20.dp).testTag("grammar_library_shelf"),
                    state = if (query.isBlank()) shelf else filteredShelf, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item("introduction") {
                        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                            Text("GRAMMATIK-BIBLIOTHEK", style = DaylightLabel, color = DaylightColors.Cream)
                            Text("Kurz erklärt.", style = daylightSerif(40.sp), color = DaylightColors.Ivory,
                                modifier = Modifier.semantics { heading() })
                            OutlinedTextField(query, { query = it.take(100) }, singleLine = true,
                                label = { Text("Thema suchen") }, trailingIcon = {
                                    if (query.isNotEmpty()) IconButton({ query = "" }, modifier = Modifier.testTag("grammar_library_clear")) {
                                        Icon(Icons.Rounded.Close, "Suche löschen")
                                    }
                                }, modifier = Modifier.fillMaxWidth().testTag("grammar_library_search"))
                            Text(if (visible.size == 1) "1 Thema" else "${visible.size} Themen", style = MaterialTheme.typography.bodyMedium,
                                color = DaylightColors.Ivory)
                            if (visible.isEmpty()) InsightNote(if (entries.isEmpty()) "Keine Themen verfügbar." else "Kein Thema passt zu deiner Suche.",
                                Modifier.testTag("grammar_library_empty"))
                        }
                    }
                    items(visible, key = { it.topic.id }) { entry ->
                        AppButton(entry.topic.titleDe, { focus.clearFocus(); topicId = entry.topic.id; fromMistake = false },
                            style = AppButtonStyle.Secondary,
                            tag = "grammar_topic_toggle_${entry.topic.id}")
                    }
                    item("foot") { Box(Modifier.padding(bottom = 22.dp)) }
                }
            } else pages.SaveableStateProvider(selected.topic.id) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
                    .padding(top = 10.dp, bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("GRAMMATIK-BIBLIOTHEK", style = DaylightLabel, color = DaylightColors.Cream)
                    Text(selected.topic.titleDe, style = daylightSerif(37.sp), color = DaylightColors.Ivory,
                        modifier = Modifier.semantics { heading() })
                    GrammarTopicDetail(selected, loadingExamples, onRetryExamples, onOpenUrl)
                    AppButton("Alle Themen", { topicId = null; fromMistake = false }, style = AppButtonStyle.Secondary,
                        tag = "grammar_topic_all")
                }
            }
        }
    }
}

@Composable
private fun GrammarTopicDetail(entry: GrammarTopicEntry, loadingExamples: Boolean, onRetryExamples: (() -> Unit)?, onOpenUrl: (String) -> Unit) {
    val topic = entry.topic
    var linkError by rememberSaveable(topic.id) { mutableStateOf(false) }
    val open: (String) -> Unit = { url ->
        linkError = runCatching { onOpenUrl(url) }.isFailure
    }
    if (topic.explanationDe.isNotBlank()) {
        GlassPanel {
            Text(GrammarLibraryTopics.EXPLANATION_LABEL, style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Cream,
                modifier = Modifier.testTag("grammar_topic_model_${topic.id}"))
            Text(topic.explanationDe, style = MaterialTheme.typography.bodyLarge, color = DaylightColors.Ivory,
                modifier = Modifier.testTag("grammar_topic_text_${topic.id}"))
        }
    } else {
        PublishedGrammarGuide(topic.id, open)
    }
    topic.reference?.let { ref ->
        AppButton(ref.label, { open(ref.url) }, style = AppButtonStyle.Tertiary, tag = "grammar_topic_link_${topic.id}")
    }
    if (linkError) Text("Der Link ließ sich nicht öffnen.", style = MaterialTheme.typography.bodyMedium,
        color = DaylightColors.Cream, modifier = Modifier.testTag("grammar_topic_link_error").semantics { liveRegion = LiveRegionMode.Polite })
    if (entry.examples.isNotEmpty()) {
        Text("Echte Beispiele", style = daylightSerif(27.sp), color = DaylightColors.Ivory,
            modifier = Modifier.semantics { heading() })
        entry.examples.forEachIndexed { index, example ->
            GlassPanel {
                Text("„${example.sentence}“", style = daylightSerif(22.sp), color = DaylightColors.Ivory)
                GrammarExampleCredit(example.sourceLabel, example.author, example.licence, example.sourceUrl, example.licenceUrl,
                    tag = "grammar_topic_credit_${topic.id}_$index", onOpenUrl = open)
            }
        }
    } else if (loadingExamples) InsightLoading("Beispiele werden geladen …", tag = "grammar_topic_examples_loading")
    else if (topic.patternIds.isNotEmpty() && onRetryExamples != null) {
        Text("Beispielsätze konnten nicht geladen werden.", style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory,
            modifier = Modifier.testTag("grammar_topic_examples_error").semantics { liveRegion = LiveRegionMode.Polite })
        AppButton("Beispielsätze erneut laden", onRetryExamples, style = AppButtonStyle.Secondary, tag = "grammar_topic_examples_retry")
    } else if (topic.patternIds.isNotEmpty()) InsightNote("Für dieses Thema sind gerade keine Beispielsätze verfügbar.")
}

/** Credit remains visible beside a sourced sentence; source and license are separate optional links. */
@Composable
internal fun GrammarExampleCredit(
    source: String, author: String, licence: String, sourceUrl: String, licenceUrl: String?,
    tag: String, onOpenUrl: (String) -> Unit,
) {
    val attribution = listOf(source, author, licence).filter { it.isNotBlank() }.joinToString(" · ")
    InsightNote("Quelle: $attribution", modifier = Modifier.testTag(tag))
    if (sourceUrl.startsWith("https://")) AppButton(
        "Originalquelle", { onOpenUrl(sourceUrl) }, style = AppButtonStyle.Tertiary,
        fullWidth = false, tag = "${tag}_original",
    )
    if (licenceUrl != null && licenceUrl.startsWith("https://")) AppButton(
        if (licence.contains("Amtlicher Text")) "Rechtsgrundlage" else "Lizenz", { onOpenUrl(licenceUrl) }, style = AppButtonStyle.Tertiary,
        fullWidth = false, tag = "${tag}_licence",
    )
}
