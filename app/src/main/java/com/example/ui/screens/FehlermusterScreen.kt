package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.GrammarLibraryTopic
import com.example.data.settings.errorJournalDataStore
import com.example.domain.engine.MistakeTrends
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import com.example.ui.ds.daylightSerif

/** One row of the Fehlermuster screen: the pattern now, its weekly curve and the grammar topic it opens. */
data class FehlermusterRow(
    val pattern: MistakeTrends.Pattern,
    val trend: MistakeTrends.Trend,
    val topic: GrammarLibraryTopic?,
)

internal fun fehlermusterSourceLabel(source: MistakeTrends.Source): String = when (source) {
    MistakeTrends.Source.JOURNAL -> "Eigene Sätze"
    MistakeTrends.Source.LEDGER -> "Übungen"
}

/** "1 Muster wird seltener, 2 kommen häufiger." with German singular/plural. */
internal fun fehlermusterLeadSupport(shrinking: Int, growing: Int): String =
    "$shrinking seltener gezählt · $growing häufiger gezählt"

internal fun fehlermusterCountLine(p: MistakeTrends.Pattern): String = buildString {
    append("${p.totalOccurrences}× insgesamt · ${p.open} offen")
    if (p.recurring > 0) append(" · ${p.recurring} wiederholt")
    if (p.mastered > 0) append(" · ${p.mastered} gemeistert")
}

/**
 * Fehlermuster (12 Dec 2026, owner wave 4): which error patterns keep coming back over the weeks and whether they shrink.
 * Rows come from the Fehler-Journal (own sentences) and the mistake ledger (exercises), ranked by recurring open mistakes.
 * Each row shows counts, the newest wrong -> right pair, an 8-week bar curve of new occurrences and a counts-only verdict
 * ([MistakeTrends.sentence]); "Regel ansehen" opens the grammar library at the matching topic.
 * Tags: fehlermuster_screen, fehlermuster_row_<key>, fehlermuster_trend_<key>, fehlermuster_rule_<key>, fehlermuster_practice.
 */
@Composable
fun FehlermusterScreen(
    rows: List<FehlermusterRow>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenTopic: (String) -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onPractice: () -> Unit = {},
) {
    LaneHDaylightScreen(
        kicker = "Fehlermuster",
        hero = LaneHHero.JOURNAL,
        showScene = false,
        title = "Was immer wiederkommt.",
        subtitle = "Deine Fehler nach Muster, Woche für Woche.",
        onBack = onBack,
        modifier = modifier.testTag("fehlermuster_screen"),
    ) {
        if (rows.isEmpty()) {
            InsightEmpty(
                title = "Noch keine Fehler gesammelt.",
                body = "Sobald du in Übungen, beim Schreiben oder Sprechen etwas falsch machst, erscheint hier das Muster dahinter.",
                tag = "fehlermuster_empty",
                action = { AppButton("Grammatik-Bibliothek", onOpenLibrary, style = AppButtonStyle.Secondary, tag = "fehlermuster_library") },
            )
            return@LaneHDaylightScreen
        }
        val shrinking = rows.count { it.trend.verdict == MistakeTrends.Verdict.SHRINKING }
        val growing = rows.count { it.trend.verdict == MistakeTrends.Verdict.GROWING }
        val measured = rows.any { it.trend.verdict != MistakeTrends.Verdict.NOT_ENOUGH_WEEKS }
        InsightLead(
            kicker = "Stand",
            headline = "${rows.sumOf { it.pattern.open }} offen",
            support = if (measured) fehlermusterLeadSupport(shrinking, growing)
            else "Noch fehlen vergleichbare Wochenstände.",
            headlineTag = "fehlermuster_lead",
        )
        AppButton("Schwachstellen üben", onPractice, style = AppButtonStyle.Primary, tag = "fehlermuster_practice")
        val maxWeek = rows.flatMap { it.trend.weekly }.maxOfOrNull { it ?: 0 }?.coerceAtLeast(1) ?: 1
        InsightNote("Balken: Änderung seit dem letzten Wochenstand. Lücke: kein Vergleich. Die laufende Woche bleibt aus dem Trend heraus.")
        InsightSection("Nach Muster") {
            rows.forEachIndexed { i, row -> FehlermusterRowView(row, maxWeek, divider = i < rows.lastIndex, onOpenTopic = onOpenTopic) }
        }

        AppButton("Alle Grammatik-Themen", onOpenLibrary, style = AppButtonStyle.Tertiary, tag = "fehlermuster_library")
    }
}

@Composable
private fun FehlermusterRowView(row: FehlermusterRow, maxWeek: Int, divider: Boolean, onOpenTopic: (String) -> Unit) {
    val p = row.pattern
    InsightRow(Modifier.testTag("fehlermuster_row_${p.key}"), divider = divider) {
        Text(fehlermusterSourceLabel(p.source).uppercase(), style = SonareType.kicker, color = SonareColor.TextTertiary)
        Text(p.labelDe, style = daylightSerif(24.sp), color = SonareColor.TextPrimary)
        Text(fehlermusterCountLine(p), style = InsightBodyStyle, color = SonareColor.TextSecondary)
        val wrong = p.latestWrong
        val right = p.latestRight
        if (wrong != null && right != null) {
            Text(
                "„$wrong“ → „$right“",
                style = daylightSerif(19.sp),
                color = SonareColor.TextPrimary,
            )
        }
        WeekBars(row.trend.weekly, maxWeek, Modifier.testTag("fehlermuster_trend_${p.key}"))
        Text(MistakeTrends.sentence(row.trend), style = InsightCaptionStyle, color = SonareColor.AccentText)
        row.topic?.let { topic ->
            AppButton(
                text = "Regel ansehen · ${topic.titleDe}",
                onClick = { onOpenTopic(topic.id) },
                style = AppButtonStyle.Tertiary,
                tag = "fehlermuster_rule_${p.key}",
                fullWidth = false,
            )
        }
    }
}

/** Eight small columns, oldest left; a missing week is a hairline stub. Decorative: the sentence carries the meaning. */
@Composable
private fun WeekBars(weekly: List<Int?>, maxWeek: Int, modifier: Modifier = Modifier) {
    val desc = weekly.mapIndexed { i, value ->
        val ago = weekly.lastIndex - i
        val week = if (ago == 0) "Laufende Woche" else if (ago == 1) "Vor einer Woche" else "Vor $ago Wochen"
        "$week: ${value?.let { "$it gezählt" } ?: "kein Vergleich"}"
    }.joinToString("; ")
    Column(modifier.fillMaxWidth().semantics { contentDescription = desc }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().height(40.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            weekly.forEachIndexed { i, v ->
                val running = i == weekly.lastIndex
                val h = if (v == null) 2.dp else (4 + 34 * v / maxWeek).dp
                Box(Modifier.weight(1f).height(h).clip(RoundedCornerShape(3.dp)).background(when {
                    v == null -> SonareColor.TextSecondary.copy(alpha = .28f)
                    running -> SonareColor.AccentText.copy(alpha = .65f)
                    else -> SonareColor.Accent
                }))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Früher", style = InsightCaptionStyle, color = SonareColor.TextSecondary, modifier = Modifier.weight(1f))
            Text("Laufende Woche", style = InsightCaptionStyle, color = SonareColor.TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(2f))
        }
    }
}

@Composable
fun FehlermusterLoading(onBack: () -> Unit, modifier: Modifier = Modifier) {
    LaneHDaylightScreen(
        kicker = "Fehlermuster",
        hero = LaneHHero.JOURNAL,
        showScene = false,
        title = "Was immer wiederkommt.",
        onBack = onBack,
        modifier = modifier.testTag("fehlermuster_screen"),
    ) {
        InsightLoading("Deine Fehler werden gezählt …", tag = "fehlermuster_loading")
    }
}

@Composable
internal fun FehlermusterRoute(onBack: () -> Unit, onOpenTopic: (String) -> Unit, onOpenLibrary: () -> Unit, onPractice: () -> Unit) {
    val context = LocalContext.current.applicationContext
    var retry by remember { mutableIntStateOf(0) }
    val result by produceState<Result<List<FehlermusterRow>>?>(null, context, retry) {
        value = null
        value = try { Result.success(withContext(Dispatchers.IO) { loadFehlermusterRows(context) }) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) { Result.failure(error) }
    }
    val read = result
    if (read == null) FehlermusterLoading(onBack)
    else if (read.isFailure) LaneHDaylightScreen("Fehlermuster", "Wochenstände", onBack, hero = LaneHHero.JOURNAL, showScene = false) {
        InsightNote("Die Wochenstände lassen sich gerade nicht öffnen.", modifier = Modifier.testTag("fehlermuster_read_failed"))
        AppButton("Erneut laden", { retry += 1 }, tag = "fehlermuster_retry")
    }
    else FehlermusterScreen(read.getOrThrow(), onBack, onOpenTopic = onOpenTopic, onOpenLibrary = onOpenLibrary, onPractice = onPractice)
}

/** Builds the rows from the ledger, the Fehler-Journal and the stored weeks. IO; call off the main thread. */
suspend fun loadFehlermusterRows(context: android.content.Context): List<FehlermusterRow> {
    val ledger = com.example.data.local.AppDatabase.getInstance(context).diagnosticDao().getMistakeLedgerOnce()
    val journal = com.example.data.settings.ErrorJournalStore.readJournal(context.errorJournalDataStore)
    if (journal !is com.example.data.settings.ErrorJournalStore.JournalRead.Ready || journal.unreadableRows != 0) throw java.io.IOException("Unreadable journal")
    val patterns = MistakeTrends.patterns(ledger, journal.records)
    val now = System.currentTimeMillis()
    val week = com.example.domain.engine.ProgressSeries.weekStart(
        com.example.domain.engine.ProgressSeries.epochDay(now, java.util.TimeZone.getDefault())
    )
    val log = com.example.domain.engine.MistakeWeekLog(com.example.domain.engine.ListeningTime.progressDir(context.filesDir))
    // Keep this week's point current before reading, so the newest bar matches the counts above it.
    if (patterns.isNotEmpty()) log.recordChecked(week, patterns)
    val rows = log.loadChecked()
    return patterns.map { p ->
        FehlermusterRow(p, MistakeTrends.trend(p.key, rows, week), fehlermusterTopic(p))
    }
}

internal fun fehlermusterTopic(p: MistakeTrends.Pattern): GrammarLibraryTopic? {
    val lib = com.example.data.curriculum.GrammarLibraryTopics
    p.journalCategory?.let { cat ->
        val wrong = p.latestWrong
        val right = p.latestRight
        val byExample = if (wrong != null && right != null) lib.forJournalMistake(cat, wrong, right) else null
        return byExample ?: lib.forJournalCategory(cat)
    }
    return p.archetypeId?.let { lib.forArchetype(it) }
}
