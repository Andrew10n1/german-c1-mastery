package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.ui.ds.ExamInfoRow
import com.example.data.curriculum.BundestagPrompt
import com.example.data.curriculum.BundestagPromptLoader
import com.example.ui.ds.DaylightColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Sprechen mit Bundestagsreden (4 Dec 2026, Instinct; UNCOMPILED until CI). Prototype: shows one real
 * Bundestag excerpt with speaker, party and protocol, the task wording and the political note. The
 * learner answers aloud; nothing is recorded or scored here. [prompts] is injectable for tests.
 */
@Composable
fun BundestagSprechenScreen(
    onBack: () -> Unit,
    prompts: List<BundestagPrompt>? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded by produceState(prompts ?: emptyList(), prompts) {
        if (prompts == null) value = withContext(Dispatchers.IO) { BundestagPromptLoader.load(context) }
    }
    var index by remember { mutableStateOf(0) }
    val p = loaded.getOrNull(index % loaded.size.coerceAtLeast(1))

    LaneHDaylightScreen(
        kicker = "Sprechen",
        hero = LaneHHero.DIKTAT,
        title = "Lies, dann sprich.",
        subtitle = "Ein Auszug aus dem Bundestag.",
        onBack = onBack,
        modifier = modifier,
    ) {
        if (p == null) {
            DaylightCard {
                Text(
                    text = "Noch keine Rede verfügbar.",
                    style = MaterialTheme.typography.titleMedium,
                    color = DaylightColors.Ivory,
                )
            }
            return@LaneHDaylightScreen
        }
        DaylightCard {
            Text(
                text = "${p.speaker} (${p.party})",
                style = MaterialTheme.typography.labelSmall,
                color = DaylightColors.Cream.copy(alpha = 0.85f),
                modifier = Modifier.testTag("bundestag-speaker"),
            )
            Text(
                text = p.promptTextDe,
                style = MaterialTheme.typography.bodyLarge,
                color = DaylightColors.Ivory,
                modifier = Modifier.fillMaxWidth().testTag("bundestag-text"),
            )
        }
        DaylightCard {
            Text(
                text = p.instructionDe,
                style = MaterialTheme.typography.titleMedium,
                color = DaylightColors.Ivory,
                modifier = Modifier.testTag("bundestag-instruction"),
            )
        }
        if (loaded.size > 1) {
            DaylightPrimaryButton(
                text = "Nächste Rede",
                onClick = { index = (index + 1) % loaded.size },
                mood = com.example.ui.ds.DsMood.SECONDARY,
                testTag = "bundestag-next",
            )
        }
        ExamInfoRow("Hinweis und Quelle", listOf(p.politicalNote, "Quelle: ${p.attributionDe}. ${p.licence}. ${p.url}"), "bundestag-attribution")
    }
}
