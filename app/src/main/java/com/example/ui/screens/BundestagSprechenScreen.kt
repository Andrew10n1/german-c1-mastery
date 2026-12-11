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
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        // 11 Dec 2026: the speech is the stage, set large on the bare canvas; the instruction is a quiet line under it.
        androidx.compose.foundation.layout.Column(
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text(
                text = "${p.speaker} (${p.party})".uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                color = Color(0xFFB4A9FA),
                modifier = Modifier.testTag("bundestag-speaker"),
            )
            Text(
                text = "\u201E${p.promptTextDe}\u201C",
                style = com.example.ui.ds.daylightSerif(26.sp, lineHeightEm = 1.35f),
                color = DaylightColors.Ivory,
                modifier = Modifier.fillMaxWidth().testTag("bundestag-text"),
            )
            androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Text(
                text = p.instructionDe,
                style = MaterialTheme.typography.bodyLarge,
                color = DaylightColors.Ivory.copy(alpha = 0.78f),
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
