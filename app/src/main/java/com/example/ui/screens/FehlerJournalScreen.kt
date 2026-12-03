package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.JournalDigestEntry
import com.example.domain.errorjournal.JournalStats
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DsSpace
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
) {
    LaneHDaylightScreen(
        kicker = "Fehler-Journal",
        hero = LaneHHero.JOURNAL,
        title = "Deine wiederkehrenden Muster.",
        subtitle = "Gesammelt aus Schreiben, Sprechen und Quiz. Dreimal richtig hintereinander, und ein Muster gilt als gemeistert.",
        onBack = onBack,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.lg),
        ) {
            Text(
                text = "${stats.active} aktiv",
                style = MaterialTheme.typography.labelLarge,
                color = DaylightColors.Ivory,
            )
            Text(
                text = "${stats.mastered} gemeistert",
                style = MaterialTheme.typography.labelLarge,
                color = DaylightColors.Ivory.copy(alpha = 0.72f),
            )
        }

        if (digest.isEmpty()) {
            DaylightCard {
                Text(
                    text = "Noch keine Einträge.",
                    style = MaterialTheme.typography.titleMedium,
                    color = DaylightColors.Ivory,
                )
                Text(
                    text = "Sobald dir in Übungen etwas wiederholt passiert, erscheint es hier mit dem richtigen Muster.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DaylightColors.Ivory.copy(alpha = 0.72f),
                )
            }
        } else {
            digest.forEach { entry ->
                DaylightCard {
                    Text(
                        text = journalCategoryLabel(entry.record.category).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = DaylightColors.Cream.copy(alpha = 0.85f),
                    )
                    Text(
                        text = "„${entry.record.wrongForm}“ → „${entry.record.correctForm}“",
                        style = daylightSerif(20.sp),
                        color = DaylightColors.Ivory,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val skills = entry.record.skills
                        .sortedBy { it.name }
                        .joinToString(", ") { journalSkillLabel(it) }
                    Text(
                        text = "${entry.record.occurrences}× gesehen · $skills",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = DaylightColors.Ivory.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.crossSkill) {
                        Text(
                            text = "Kommt in mehreren Fertigkeiten vor",
                            style = MaterialTheme.typography.bodySmall,
                            color = DaylightColors.Cream,
                        )
                    }
                }
            }
        }
    }
}

/** Convenience for callers that hold raw records: builds digest + stats in one place. */
fun journalScreenState(records: List<com.example.domain.errorjournal.MistakeRecord>, nowEpochSec: Long) =
    ErrorJournalEngine.digest(records, nowEpochSec) to ErrorJournalEngine.stats(records)
