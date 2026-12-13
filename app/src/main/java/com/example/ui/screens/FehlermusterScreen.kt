package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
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
    "$shrinking Muster " + (if (shrinking == 1) "wird" else "werden") + " seltener, " +
        "$growing " + (if (growing == 1) "kommt" else "kommen") + " häufiger."

internal fun fehlermusterCountLine(p: MistakeTrends.Pattern): String = buildString {
    append("${p.totalOccurrences}× insgesamt · ${p.open} offen")
    if (p.recurring > 0) append(" · ${p.recurring} kommen wieder")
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
        val shrinking = rows.count { it.trend.verdict == MistakeTrends.Verdict.SHRINKING || it.trend.verdict == MistakeTrends.Verdict.QUIET }
        val growing = rows.count { it.trend.verdict == MistakeTrends.Verdict.GROWING }
        val measured = rows.any { it.trend.verdict != MistakeTrends.Verdict.NOT_ENOUGH_WEEKS }
        InsightLead(
            kicker = "Stand",
            headline = "${rows.sumOf { it.pattern.open }} offen",
            support = if (measured) fehlermusterLeadSupport(shrinking, growing)
            else "Der Wochenverlauf beginnt jetzt; nach vier Wochen siehst du, was seltener wird.",
            headlineTag = "fehlermuster_lead",
        )
        AppButton("Schwachstellen üben", onPractice, style = AppButtonStyle.Primary, tag = "fehlermuster_practice")
        val maxWeek = rows.flatMap { it.trend.weekly }.maxOfOrNull { it ?: 0 }?.coerceAtLeast(1) ?: 1
        InsightSection("Nach Muster") {
            rows.forEachIndexed { i, row -> FehlermusterRowView(row, maxWeek, divider = i < rows.lastIndex, onOpenTopic = onOpenTopic) }
        }
        InsightNote(
            "Die Balken zählen, wie oft ein Muster pro Woche neu vorkam (die letzten ${MistakeTrends.WEEKS} Wochen, rechts die aktuelle). " +
                "Eine Lücke heißt: in der Woche keine Zählung. Seltener heißt weniger gezählt, nicht automatisch gelernt."
        )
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
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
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
    val desc = weekly.joinToString(", ") { it?.toString() ?: "keine Zählung" }
    Row(
        modifier.fillMaxWidth().height(36.dp).semantics { contentDescription = "Neu pro Woche: $desc" },
        horizontalArrangement = Arrangement.spacedBy(SonareSpace.xs),
        verticalAlignment = Alignment.Bottom,
    ) {
        weekly.forEachIndexed { i, v ->
            val h = if (v == null) 2.dp else (4 + 32 * v / maxWeek).dp
            Box(
                Modifier.width(18.dp).height(h).clip(RoundedCornerShape(2.dp)).background(
                    when {
                        v == null -> SonareColor.Surface2
                        i == weekly.lastIndex -> SonareColor.AccentText
                        else -> SonareColor.Accent.copy(alpha = 0.55f)
                    }
                )
            )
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

/** Builds the rows from the ledger, the Fehler-Journal and the stored weeks. IO; call off the main thread. */
suspend fun loadFehlermusterRows(context: android.content.Context): List<FehlermusterRow> {
    val ledger = com.example.data.local.AppDatabase.getInstance(context).diagnosticDao().getMistakeLedgerOnce()
    val journal = com.example.data.settings.ErrorJournalStore.load(context.errorJournalDataStore)
    val patterns = MistakeTrends.patterns(ledger, journal)
    val now = System.currentTimeMillis()
    val week = com.example.domain.engine.ProgressSeries.weekStart(
        com.example.domain.engine.ProgressSeries.epochDay(now, java.util.TimeZone.getDefault())
    )
    val log = com.example.domain.engine.MistakeWeekLog(com.example.domain.engine.ListeningTime.progressDir(context.filesDir))
    // Keep this week's point current before reading, so the newest bar matches the counts above it.
    if (patterns.isNotEmpty()) log.record(week, patterns)
    val rows = log.load()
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
