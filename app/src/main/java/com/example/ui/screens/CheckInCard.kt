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
        DsButton("Check-in starten", onStart, tag = "checkin_start_btn")
    }
}
