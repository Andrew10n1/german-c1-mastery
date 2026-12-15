package com.example.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import com.example.data.curriculum.GrammarLibraryEntry
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.JournalDigestEntry
import com.example.domain.errorjournal.JournalStats
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import com.example.ui.ds.daylightSerif

/**
 * Fehler-Journal screen — Lane H, 2 Dec 2026 (Instinct). UNCOMPILED locally.
 *
 * Shows the learner's recurring mistake patterns, ranked by the engine's
 * priority. Data comes from [ErrorJournalStore]; this screen renders state
 * only. Honest empty state: nothing is invented before the first observation.
 */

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
fun FehlerJournalScreen(
    digest: List<JournalDigestEntry>,
    stats: JournalStats,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** 12 Dec 2026: the short grammar library entry for a mistake (rule line + real examples), null when none fits. */
    ruleFor: (com.example.domain.errorjournal.MistakeRecord) -> GrammarLibraryEntry? = { null },
    /** 12 Dec 2026: the grammar library topic a mistake opens (title, id), null when none fits. */
    topicFor: (com.example.domain.errorjournal.MistakeRecord) -> com.example.data.curriculum.GrammarLibraryTopic? = { null },
    onOpenTopic: (String) -> Unit = {},
) {
    LaneHDaylightScreen(
        kicker = "Fehler-Journal",
        hero = LaneHHero.JOURNAL,
        showScene = false,
        title = "Deine wiederkehrenden Muster.",
        subtitle = "Aus Schreiben, Sprechen und Quiz. 3× richtig = gemeistert.",
        onBack = onBack,
        modifier = modifier,
    ) {
        InsightLead(
            kicker = "Stand",
            headline = "${stats.active} aktiv",
            support = "${stats.mastered} gemeistert",
        )

        if (digest.isEmpty()) {
            InsightEmpty(
                title = "Noch keine Einträge.",
                body = "Sobald dir in Übungen etwas wiederholt passiert, erscheint es hier mit dem richtigen Muster.",
            )
        } else {
            val maxSeen = digest.maxOf { it.record.occurrences }.coerceAtLeast(1)
            InsightSection("Nach Priorität") {
                digest.forEach { entry ->
                    InsightRow {
                        Text(
                            text = journalCategoryLabel(entry.record.category).uppercase(),
                            style = SonareType.kicker,
                            color = SonareColor.TextTertiary,
                        )
                        Text(
                            text = "„${entry.record.wrongForm}“ → „${entry.record.correctForm}“",
                            style = daylightSerif(22.sp),
                            color = SonareColor.TextPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        InsightBar(entry.record.occurrences.toFloat() / maxSeen, Modifier.padding(vertical = SonareSpace.xs))
                        val skills = entry.record.skills
                            .sortedBy { it.name }
                            .joinToString(", ") { journalSkillLabel(it) }
                        Text(
                            text = "${entry.record.occurrences}× gesehen · $skills",
                            style = InsightBodyStyle,
                            color = SonareColor.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (entry.crossSkill) {
                            Text(
                                text = "Kommt in mehreren Fertigkeiten vor",
                                style = InsightCaptionStyle.copy(fontWeight = FontWeight.SemiBold),
                                color = SonareColor.AccentText,
                            )
                        }
                        ruleFor(entry.record)?.let { rule -> JournalRuleCard(entry.record.key, rule) }
                        topicFor(entry.record)?.let { topic ->
                            AppButton(
                                text = "Grammatik kurz erklärt: ${topic.titleDe}",
                                onClick = { onOpenTopic(topic.id) },
                                style = AppButtonStyle.Tertiary,
                                tag = "journal_library_${entry.record.key.hashCode().toUInt()}",
                                fullWidth = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Short grammar library entry under a mistake: closed by default, opens to the rule line and real sentences. */
@Composable
private fun JournalRuleCard(recordKey: String, rule: GrammarLibraryEntry) {
    var open by rememberSaveable(recordKey) { mutableStateOf(false) }
    val tagKey = rule.pattern.id
    AppButton(
        text = if (open) "Regel ausblenden" else "Regel: ${rule.pattern.nameDe}",
        onClick = { open = !open },
        style = AppButtonStyle.Tertiary,
        tag = "journal_rule_toggle_$tagKey",
    )
    if (open) {
        val uri = androidx.compose.ui.platform.LocalUriHandler.current
        rule.pattern.publishedGuideId?.let { PublishedGrammarGuide(it) { url -> runCatching { uri.openUri(url) } } }
            ?: Text(
                text = rule.pattern.hintDe,
                style = InsightBodyStyle,
                color = SonareColor.TextPrimary,
                modifier = Modifier.testTag("journal_rule_text_$tagKey"),
            )
        rule.examples.forEachIndexed { index, ex ->
            Text(
                text = "„${ex.sentence}“",
                style = daylightSerif(19.sp),
                color = SonareColor.TextPrimary,
            )
            GrammarExampleCredit(ex.sourceLabel, ex.author, ex.licence, ex.sourceUrl, ex.licenceUrl,
                tag = "journal_rule_credit_${tagKey}_$index", onOpenUrl = { runCatching { uri.openUri(it) } })
        }
    }
}

/** Convenience for callers that hold raw records: builds digest + stats in one place. */
fun journalScreenState(records: List<com.example.domain.errorjournal.MistakeRecord>, nowEpochSec: Long) =
    ErrorJournalEngine.digest(records, nowEpochSec) to ErrorJournalEngine.stats(records)
