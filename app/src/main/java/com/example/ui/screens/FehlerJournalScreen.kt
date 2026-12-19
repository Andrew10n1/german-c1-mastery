package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.GrammarClozeItem
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.curriculum.GrammarLibrary
import com.example.data.curriculum.GrammarLibraryEntry
import com.example.data.curriculum.GrammarLibraryTopic
import com.example.data.curriculum.GrammarLibraryTopics
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.JournalDigestEntry
import com.example.domain.errorjournal.JournalStats
import com.example.domain.errorjournal.MASTERY_STREAK
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.ImmersiveLoading
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SonareColor
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun journalCategoryLabel(category: MistakeCategory): String = when (category) {
    MistakeCategory.GRAMMAR -> "Grammatik"
    MistakeCategory.GENDER_ARTICLE -> "Genus"
    MistakeCategory.CASE_ENDING -> "Kasus"
    MistakeCategory.WORD_ORDER -> "Wortstellung"
    MistakeCategory.WORD_CHOICE -> "Wortwahl"
    MistakeCategory.SPELLING -> "Rechtschreibung"
    MistakeCategory.REGISTER -> "Register"
    MistakeCategory.PRONUNCIATION -> "Aussprache"
}

internal fun journalSkillLabel(skill: MistakeSkill): String = when (skill) {
    MistakeSkill.WRITING -> "Schreiben"
    MistakeSkill.SPEAKING -> "Sprechen"
    MistakeSkill.READING -> "Lesen"
    MistakeSkill.LISTENING -> "Hören"
    MistakeSkill.QUIZ -> "Quiz"
}

@Composable
internal fun FehlerJournalRoute(onBack: () -> Unit, onOpenTopic: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    var reload by remember { mutableIntStateOf(0) }
    val state by produceState<ErrorJournalStore.JournalRead?>(null, context, reload) {
        value = null
        value = withContext(Dispatchers.IO) { ErrorJournalStore.readJournal(context.errorJournalDataStore) }
    }
    val examples by produceState<List<GrammarClozeItem>?>(null, context) {
        value = withContext(Dispatchers.IO) { GrammarClozeLoader.load(context) }
    }
    when (val data = state) {
        null -> JournalRoom(.12f, onBack) {
            ImmersiveLoading(SkillAccent.Schreiben, "fehler_journal_loading", Modifier.fillMaxSize(), label = "Dein Fehler-Journal wird geladen …")
        }
        ErrorJournalStore.JournalRead.Unavailable -> JournalRoom(.18f, onBack) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(21.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                JournalTitle("Fehler-Journal")
                InsightNote("Das Fehler-Journal lässt sich gerade nicht lesen.", modifier = Modifier.testTag("journal_read_failed"))
                AppButton("Erneut laden", { reload += 1 }, tag = "journal_retry")
            }
        }
        is ErrorJournalStore.JournalRead.Ready -> {
            val (digest, stats) = remember(data) {
                ErrorJournalEngine.digest(data.records, System.currentTimeMillis() / 1000, limit = data.records.size) to ErrorJournalEngine.stats(data.records)
            }
            FehlerJournalScreen(digest, stats, onBack, ruleFor = { r ->
                GrammarLibrary.forMistake(r.category, r.wrongForm, r.correctForm, examples.orEmpty())
            }, topicFor = { r -> GrammarLibraryTopics.forJournalMistake(r.category, r.wrongForm, r.correctForm) },
                onOpenTopic = onOpenTopic, incompleteRead = data.unreadableRows > 0)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FehlerJournalScreen(
    digest: List<JournalDigestEntry>,
    stats: JournalStats,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    ruleFor: (MistakeRecord) -> GrammarLibraryEntry? = { null },
    topicFor: (MistakeRecord) -> GrammarLibraryTopic? = { null },
    onOpenTopic: (String) -> Unit = {},
    incompleteRead: Boolean = false,
) {
    var filterName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val shelf = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selected = digest.firstOrNull { it.record.key == selectedKey }
    val activeSkills = remember(digest) { MistakeSkill.entries.filter { skill -> digest.any { skill in it.record.skills } } }
    val filter = activeSkills.firstOrNull { it.name == filterName }
    val visible = remember(digest, filter) { digest.filter { filter == null || filter in it.record.skills } }
    fun close() { if (selected != null) selectedKey = null else onBack() }
    BackHandler(enabled = selected != null, onBack = ::close)
    Box(modifier.fillMaxSize().testTag("fehler_journal_screen")) {
        JournalRoom(if (selected == null) .27f else .81f, ::close) {
            if (selected == null) {
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp).testTag("journal_shelf"), state = shelf) {
                    item(key = "intro") {
                        Column(Modifier.padding(top = 8.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            JournalKicker("Fehler-Journal")
                            JournalTitle("Deine wiederkehrenden Muster.")
                            InsightLead("Stand", "${stats.active} aktiv", support = "${stats.mastered} gemeistert")
                            if (incompleteRead) InsightNote("Einige Einträge sind unlesbar. Nur die lesbaren zählen.",
                                modifier = Modifier.testTag("journal_partial_read"))
                            if (activeSkills.size > 1) FlowRow(Modifier.fillMaxWidth().selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                (listOf<MistakeSkill?>(null) + activeSkills).forEach { skill ->
                                    val chosen = skill == filter
                                    val text = skill?.let(::journalSkillLabel) ?: "Alle"
                                    Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(26.dp))
                                        .selectable(chosen, role = Role.RadioButton) {
                                            if (!chosen) { filterName = skill?.name; scope.launch { shelf.scrollToItem(0) } }
                                        }.testTag("journal_filter_${skill?.name ?: "all"}"), contentAlignment = Alignment.Center) {
                                        Text(text, style = DaylightLabel.copy(letterSpacing = 0.sp),
                                            color = if (chosen) SonareColor.Canvas else SonareColor.TextPrimary,
                                            modifier = Modifier.background(if (chosen) SonareColor.AccentText else SonareColor.TextPrimary.copy(alpha = .08f), RoundedCornerShape(26.dp))
                                                .padding(horizontal = 14.dp, vertical = 8.dp))
                                    }
                                }
                            }
                            if (digest.isNotEmpty()) JournalKicker("Nach Priorität")
                        }
                    }
                    if (digest.isEmpty()) item(key = "empty") {
                        InsightEmpty(
                            title = if (stats.total == 0) "Noch keine Einträge." else "Keine offenen Einträge.",
                            body = if (stats.total == 0) "Wenn eine Übung einen Fehler festhält, findest du die Form hier wieder." else "Neue Beobachtungen zu deinen Fehlern erscheinen hier.",
                        )
                    }
                    items(visible, key = { it.record.key }) { entry ->
                        JournalShelfRow(entry) { selectedKey = entry.record.key }
                    }
                    item(key = "end") { Box(Modifier.height(24.dp)) }
                }
            } else androidx.compose.runtime.key(selected.record.key) {
                JournalEntryRoom(selected, ruleFor(selected.record), topicFor(selected.record), onOpenTopic)
            }
        }
    }
}

@Composable
private fun JournalRoom(depth: Float, onBack: () -> Unit, content: @Composable () -> Unit) {
    val large = LocalDensity.current.fontScale > 1.3f
    val chapter = rememberSonareCinematicChapter(depth)
    EditorialPinnedPracticeRoom("laneh-back", onBack, artwork = {
        SonareCinematicBay(chapter, if (large) 153.dp else 224.dp, if (large) .41f else .54f,
            Modifier.padding(start = 10.dp, end = 10.dp, top = 25.dp), photoRes = DaylightPlaces.heidelberg,
            surfaceTag = "journal_study_window", textLegibilityFade = .86f)
    }, content = content)
}

@Composable
private fun JournalShelfRow(entry: JournalDigestEntry, onOpen: () -> Unit) {
    val r = entry.record
    val key = r.key.hashCode().toUInt()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = "Eintrag öffnen", onClick = onOpen)
        .testTag("journal_row_$key").padding(top = 14.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        JournalKicker(journalCategoryLabel(r.category).uppercase())
        Text("„${r.wrongForm}“ → „${r.correctForm}“", style = daylightSerif(23.sp), color = SonareColor.TextPrimary)
        Text(journalSightings(r), style = InsightBodyStyle, color = SonareColor.TextSecondary)
        if (entry.crossSkill) Text("Kommt in mehreren Fertigkeiten vor", style = InsightCaptionStyle.copy(fontWeight = FontWeight.SemiBold), color = SonareColor.AccentText)
        Box(Modifier.fillMaxWidth().padding(top = 7.dp).height(1.dp).background(SonareColor.TextPrimary.copy(alpha = .13f)))
    }
}

@Composable
private fun JournalEntryRoom(entry: JournalDigestEntry, rule: GrammarLibraryEntry?, topic: GrammarLibraryTopic?, onOpenTopic: (String) -> Unit) {
    val r = entry.record
    val uri = LocalUriHandler.current
    var sourceFailed by remember { mutableStateOf(false) }
    fun openSource(url: String) { sourceFailed = runCatching { uri.openUri(url) }.isFailure }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 9.dp).testTag("journal_entry"),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        JournalKicker(journalCategoryLabel(r.category).uppercase())
        JournalTitle(r.correctForm, Modifier.testTag("journal_correct_form"))
        Text("Notierte Form: „${r.wrongForm}“", style = InsightBodyStyle, color = SonareColor.TextSecondary)
        Text(journalSightings(r), style = InsightBodyStyle, color = SonareColor.TextSecondary)
        Text("${r.consecutiveCorrect} von $MASTERY_STREAK in Folge richtig", style = InsightBodyStyle, color = SonareColor.TextSecondary,
            modifier = Modifier.testTag("journal_streak"))
        if (r.exampleContext.isNotBlank()) {
            JournalKicker("Kontext aus deiner Übung")
            Text(r.exampleContext, style = daylightReading(20.sp, 1.25f), color = SonareColor.TextPrimary, modifier = Modifier.testTag("journal_context"))
        }
        if (rule != null) {
            JournalTitle(rule.pattern.nameDe)
            val guide = rule.pattern.publishedGuideId
            if (guide != null) PublishedGrammarGuide(guide, onOpenUrl = ::openSource)
            else Text(rule.pattern.hintDe, style = InsightBodyStyle, color = SonareColor.TextPrimary,
                modifier = Modifier.testTag("journal_rule_text_${rule.pattern.id}"))
            rule.examples.forEachIndexed { index, ex ->
                Text("„${ex.sentence}“", style = daylightSerif(19.sp), color = SonareColor.TextPrimary)
                GrammarExampleCredit(ex.sourceLabel, ex.author, ex.licence, ex.sourceUrl, ex.licenceUrl,
                    tag = "journal_rule_credit_${rule.pattern.id}_$index", onOpenUrl = ::openSource)
            }
        }
        if (sourceFailed) Text("Die Quelle konnte nicht geöffnet werden.", style = InsightBodyStyle, color = SonareColor.TextSecondary,
            modifier = Modifier.testTag("journal_source_failed").semantics { liveRegion = LiveRegionMode.Polite })
        if (topic != null) {
            Text(topic.titleDe, style = InsightBodyStyle, color = SonareColor.TextSecondary)
            AppButton("Grammatik öffnen", { onOpenTopic(topic.id) }, style = AppButtonStyle.Secondary,
                tag = "journal_library_${r.key.hashCode().toUInt()}")
        }
        Box(Modifier.height(18.dp))
    }
}

private fun journalSightings(r: MistakeRecord): String = listOf(
    "${r.occurrences}× gesehen", r.skills.sortedBy { it.name }.joinToString(", ", transform = ::journalSkillLabel)
).filter(String::isNotBlank).joinToString(" · ")

@Composable
private fun JournalKicker(text: String) {
    Text(text, style = DaylightLabel, color = SonareColor.AccentText)
}

@Composable
private fun JournalTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = daylightSerif(34.sp, lineHeightEm = 1.06f), color = SonareColor.TextPrimary, modifier = modifier.semantics { heading() })
}

fun journalScreenState(records: List<MistakeRecord>, nowEpochSec: Long) =
    ErrorJournalEngine.digest(records, nowEpochSec) to ErrorJournalEngine.stats(records)
