package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CheckIn
import com.example.domain.engine.LevelHistoryStore
import com.example.domain.engine.ListeningTime
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.GlassPanel
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fortschritt card for the 4-week Check-in (9 Dec 2026, slice placement-checkin). Shown only when [CheckIn.status] is Due:
 * 28 or more days since the last level measurement. No notification is involved; the learner sees it when they look at
 * their progress. Tags: checkin_card, checkin_start_btn.
 */
@Composable
internal fun CheckInCard(onStart: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val status by produceState<CheckIn.Status?>(null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                CheckIn.status(
                    LevelHistoryStore(ListeningTime.progressDir(context.applicationContext.filesDir)).load(),
                    System.currentTimeMillis()
                )
            }.getOrNull()
        }
    }
    (status as? CheckIn.Status.Due)?.let { CheckInCardContent(it, onStart, modifier) }
    // 12 Dec 2026 (owner wave 3): between checks, a quiet summary of what the last check measured against the one before.
    (status as? CheckIn.Status.NotYet)?.let { CheckInProgressPanel(it.daysLeft) }
}

/** Comparison lines for the newest check (overall + per skill), honest about the measurement's range. IO. */
internal fun checkInComparisonLines(dir: java.io.File, latestOnly: Boolean = false): List<String> {
    val history = LevelHistoryStore(dir).load()
    val overall = com.example.domain.engine.CheckInProgress.overall(history)
    val skills = com.example.domain.engine.CheckInProgress.skills(com.example.domain.engine.CheckInSkillStore(dir).load(),
        history.lastOrNull()?.timeMs?.takeIf { latestOnly })
    return listOfNotNull(overall).plus(skills).map { com.example.domain.engine.CheckInProgress.sentence(it) }
}

/**
 * Between two check-ins: when the next one is due and what the last one showed. Tags: checkin_progress_panel,
 * checkin_progress_line. Without two measurements it says so instead of inventing a comparison.
 */
@Composable
internal fun CheckInProgressPanel(daysLeft: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lines by produceState<List<String>?>(null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching { checkInComparisonLines(ListeningTime.progressDir(context.applicationContext.filesDir)) }.getOrNull()
        }
    }
    CheckInProgressContent(daysLeft, lines.orEmpty(), modifier)
}

@Composable
internal fun CheckInProgressContent(daysLeft: Int, lines: List<String>, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    GlassPanel(modifier = modifier.testTag("checkin_progress_panel")) {
        DsSectionHeader(title = "Check-in alle 4 Wochen")
        Text(
            if (daysLeft <= 1) "Das nächste Check-in ist morgen fällig." else "Das nächste Check-in ist in $daysLeft Tagen fällig.",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )
        if (lines.isEmpty()) {
            Text(
                "Ab dem zweiten Check-in siehst du hier, was sich messbar verändert hat.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        } else {
            Text(
                "Seit dem Check davor:",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
            lines.forEach { line ->
                // "Hören: messbar gestiegen (B2.1 → B2.2)." reads as a label plus a result: bold the label so the
                // panel scans as rows, not as paragraphs.
                val cut = line.indexOf(':')
                val text = if (cut in 1..28) androidx.compose.ui.text.buildAnnotatedString {
                    pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
                    append(line.substring(0, cut + 1))
                    pop()
                    append(line.substring(cut + 1))
                } else androidx.compose.ui.text.AnnotatedString(line)
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(top = 6.dp).testTag("checkin_progress_line")
                )
            }
        }
        Text(
            com.example.domain.engine.CheckInProgress.NOT_MEASURED_NOTE + " Eine Schätzung, keine GER-Prüfung.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.padding(top = 12.dp)
        )
        SpeechCoverageRow()
    }
}

/** Range lines (before/after level band per skill) for the newest check. IO. */
internal fun checkInRangeLines(dir: java.io.File): List<String> =
    com.example.domain.engine.CheckInProgress.rangeLines(
        LevelHistoryStore(dir).load(), com.example.domain.engine.CheckInSkillStore(dir).load()
    )

/**
 * One compact row: "Verstehen und Nachsprechen" from the learner's own Nachsprech attempts, with range and the label that it
 * is transcript coverage. Behind [com.example.Feature.SPEECH_COVERAGE]; empty without attempts. Tags: speech_coverage_row,
 * speech_coverage_note.
 */
@Composable
internal fun SpeechCoverageRow(modifier: Modifier = Modifier) {
    if (!com.example.FeatureFlags.isEnabled(com.example.Feature.SPEECH_COVERAGE)) return
    val context = LocalContext.current
    val text by produceState<String?>(null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val dir = ListeningTime.progressDir(context.applicationContext.filesDir)
                com.example.domain.engine.SpeechCoverage.rowText(
                    com.example.domain.engine.SpeechCoverage.trend(
                        com.example.domain.engine.SpeechCoverageStore(dir).load(), System.currentTimeMillis()
                    )
                )
            }.getOrNull()
        }
    }
    text?.let { SpeechCoverageRowContent(it, modifier) }
}

@Composable
internal fun SpeechCoverageRowContent(text: String, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    androidx.compose.foundation.layout.Column(modifier.padding(top = 12.dp)) {
        val cut = text.indexOf(':')
        Text(
            if (cut in 1..40) androidx.compose.ui.text.buildAnnotatedString {
                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
                append(text.substring(0, cut + 1))
                pop()
                append(text.substring(cut + 1))
            } else androidx.compose.ui.text.AnnotatedString(text),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
            modifier = Modifier.testTag("speech_coverage_row")
        )
        Text(
            com.example.domain.engine.SpeechCoverage.NOTE,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.padding(top = 2.dp).testTag("speech_coverage_note")
        )
    }
}

internal fun checkInCardBody(due: CheckIn.Status.Due): String =
    "Deine letzte Niveau-Schätzung ist ${due.daysSinceLast} Tage alt. Das Check-in dauert etwa 12 bis 16 Fragen und trägt " +
        "einen neuen Punkt in deine Verlaufslinie ein. Schon gesehene Fragen kommen nach Möglichkeit nicht wieder."

@Composable
internal fun CheckInCardContent(due: CheckIn.Status.Due, onStart: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    GlassPanel(modifier = modifier.testTag("checkin_card")) {
        DsSectionHeader(title = "Check-in")
        Text(
            "Zeit für ein kurzes Check-in?",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )
        Text(
            checkInCardBody(due),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp).testTag("checkin_card_body")
        )
        SpeechCoverageRow(Modifier.padding(bottom = 10.dp))
        DsButton("Check-in starten", onStart, tag = "checkin_start_btn")
    }
}
