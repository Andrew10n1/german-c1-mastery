package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.engine.LeechPolicy
import com.example.domain.engine.LeechStore
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.ds.SonareType
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One suspended card as the remediation screen shows it. [streak] successful recalls so far, [LeechPolicy.RELEASE_STREAK] release it. */
internal data class LeechCardUi(
    val id: String,
    val expression: String,
    val meaning: String,
    val example: String,
    val trap: String,
    val lapses: Int,
    val streak: Int
)

/**
 * Route (10 Dec 2026, owner-approved 20/10 item 4): cards the learner keeps forgetting are suspended from the due queue and land
 * here. Each is re-taught (meaning, example, trap) and recalled again; [LeechPolicy.RELEASE_STREAK] successes in a row return it to the
 * normal schedule, and the learner can also take it back at once.
 */
@Composable
internal fun LeechRemediationRoute(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = remember(context) { LeechStore(File(context.filesDir, "fsrs")) }
    var reload by remember { mutableStateOf(0) }
    val cards by produceState<List<LeechCardUi>?>(null, reload) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val vocab = C1CurriculumRepository(context).getAllVocabCards().associateBy { it.id }
                store.suspended().mapNotNull { l ->
                    val c = vocab[l.cardId] ?: return@mapNotNull null
                    LeechCardUi(l.cardId, c.expression, c.meaningEn, c.exampleDe, c.trapWarning, l.lapses, l.streak)
                }
            }.getOrDefault(emptyList())
        }
    }
    val scope = rememberCoroutineScope()
    LeechRemediationScreen(
        cards = cards,
        onAnswer = { id, ok -> scope.launch { withContext(Dispatchers.IO) { store.recordRemediation(id, ok) }; reload++ } },
        onRelease = { id -> scope.launch { withContext(Dispatchers.IO) { store.release(id) }; reload++ } },
        onBack = onBack
    )
}

@Composable
internal fun LeechRemediationScreen(
    cards: List<LeechCardUi>?,
    onAnswer: (cardId: String, success: Boolean) -> Unit,
    onRelease: (cardId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var revealed by remember { mutableStateOf<String?>(null) }
    LaneHDaylightScreen(
        kicker = "Wortschatz",
        hero = LaneHHero.LADDER,
        showScene = false,
        title = "Problemwörter",
        subtitle = "Diese Karten hast du oft vergessen. Sie pausieren, bis du sie dreimal hintereinander gewusst hast.",
        onBack = onBack,
        modifier = modifier.testTag("leech_screen")
    ) {
        if (cards == null) {
            InsightLoading(label = "Lädt …", tag = "leech_loading")
            return@LaneHDaylightScreen
        }
        if (cards.isEmpty()) {
            InsightEmpty(
                title = "Keine Problemwörter.",
                body = "Eine Karte landet hier, wenn du sie ${LeechPolicy.LEECH_LAPSES}-mal vergessen hast.",
                tag = "leech_empty",
            )
            return@LaneHDaylightScreen
        }
        InsightLead(
            kicker = "Pausiert",
            headline = if (cards.size == 1) "1 Wort" else "${cards.size} Wörter",
            support = "Sag zuerst die Bedeutung, dann prüfe sie.",
        )
        InsightSection("Deine Problemwörter") {
            cards.forEach { c ->
                InsightRow(modifier = Modifier.testTag("leech_card_${c.id}")) {
                    Text(c.expression, style = SonareType.title2, color = SonareColor.TextPrimary)
                    InsightBar(c.streak.toFloat() / LeechPolicy.RELEASE_STREAK, Modifier.padding(vertical = SonareSpace.xs))
                    Text(
                        "${c.lapses}-mal vergessen · ${c.streak} von ${LeechPolicy.RELEASE_STREAK} richtig",
                        style = InsightCaptionStyle, color = SonareColor.TextTertiary,
                        modifier = Modifier.testTag("leech_streak_${c.id}")
                    )
                    if (revealed == c.id) {
                        if (c.meaning.isNotBlank()) Text(c.meaning, style = InsightBodyStyle.copy(fontSize = 17.sp, lineHeight = 24.sp), color = SonareColor.TextPrimary)
                        if (c.meaning.isNotBlank()) Text(VOCAB_MEANING_PROVENANCE, style = InsightCaptionStyle, color = SonareColor.TextTertiary, modifier = Modifier.testTag("leech_meaning_provenance_${c.id}"))
                        if (c.example.isNotBlank()) Text("„${c.example}“", style = SonareType.readingSm, color = SonareColor.TextSecondary)
                        if (c.trap.isNotBlank()) Text("Achtung: ${c.trap}", style = InsightBodyStyle, color = SonareColor.AccentText)
                        Row(Modifier.fillMaxWidth().padding(top = SonareSpace.sm), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppButton(
                                text = "Noch nicht", onClick = { revealed = null; onAnswer(c.id, false) },
                                modifier = Modifier.weight(1f), style = AppButtonStyle.Secondary, tag = "leech_miss_${c.id}"
                            )
                            AppButton(
                                text = "Gewusst", onClick = { revealed = null; onAnswer(c.id, true) },
                                modifier = Modifier.weight(1f), tag = "leech_hit_${c.id}"
                            )
                        }
                    } else {
                        AppButton(text = "Bedeutung zeigen", onClick = { revealed = c.id }, tag = "leech_reveal_${c.id}")
                    }
                    AppButton(
                        text = "Zurück in den Plan", onClick = { onRelease(c.id) },
                        style = AppButtonStyle.Tertiary, tag = "leech_release_${c.id}"
                    )
                }
            }
        }
    }
}
