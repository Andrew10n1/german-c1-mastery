package com.example.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.GrammarLibraryTopics
import com.example.data.curriculum.GrammarTopicEntry
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareType
import com.example.ui.ds.daylightSerif

/**
 * Grammatik-Bibliothek (12 Dec 2026, owner wave 4): short explanations of the topics the learner's mistakes fall into.
 * Each topic opens to a short explanation (labelled "modellgeschätzt", owner rule 1), up to three real sentences from the
 * bundled banks with their source, and a link to a free human-written page. Opened from Fortschritt > Werkzeuge and from
 * any mistake (Fehlermuster, Fehler-Journal); [openTopicId] arrives opened and first.
 * Tags: grammar_library_screen, grammar_topic_<id>, grammar_topic_toggle_<id>, grammar_topic_text_<id>, grammar_topic_link_<id>.
 */
@Composable
fun GrammatikBibliothekScreen(
    entries: List<GrammarTopicEntry>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    openTopicId: String? = null,
    onOpenUrl: (String) -> Unit = {},
) {
    val ordered = entries.sortedBy { if (it.topic.id == openTopicId) 0 else 1 }
    LaneHDaylightScreen(
        kicker = "Grammatik",
        hero = LaneHHero.LADDER,
        showScene = false,
        title = "Kurz erklärt.",
        subtitle = "Die Regeln hinter deinen Fehlern, mit echten Sätzen.",
        onBack = onBack,
        modifier = modifier.testTag("grammar_library_screen"),
    ) {
        InsightNote(GrammarLibraryTopics.EXPLANATION_LABEL + " Die Beispiele sind echte Sätze mit Quelle.")
        InsightSection("${ordered.size} Themen") {
            ordered.forEachIndexed { i, entry ->
                GrammarTopicRow(entry, initiallyOpen = entry.topic.id == openTopicId, divider = i < ordered.lastIndex, onOpenUrl = onOpenUrl)
            }
        }
    }
}

@Composable
private fun GrammarTopicRow(entry: GrammarTopicEntry, initiallyOpen: Boolean, divider: Boolean, onOpenUrl: (String) -> Unit) {
    val topic = entry.topic
    var open by rememberSaveable(topic.id) { mutableStateOf(initiallyOpen) }
    InsightRow(Modifier.testTag("grammar_topic_${topic.id}"), divider = divider) {
        Text(topic.titleDe, style = daylightSerif(22.sp), color = SonareColor.TextPrimary)
        AppButton(
            text = if (open) "Schließen" else "Erklärung lesen",
            onClick = { open = !open },
            style = AppButtonStyle.Tertiary,
            tag = "grammar_topic_toggle_${topic.id}",
            fullWidth = false,
        )
        if (open) {
            if (topic.explanationDe.isNotBlank()) {
                Text(
                    topic.explanationDe,
                    style = InsightBodyStyle,
                    color = SonareColor.TextPrimary,
                    modifier = Modifier.testTag("grammar_topic_text_${topic.id}"),
                )
                Text("modellgeschätzt", style = SonareType.kicker, color = SonareColor.TextTertiary)
            } else {
                PublishedGrammarGuide(topic.id, onOpenUrl)
            }
            entry.examples.forEachIndexed { index, ex ->
                Text("„${ex.sentence}“", style = daylightSerif(19.sp), color = SonareColor.TextPrimary)
                GrammarExampleCredit(ex.sourceLabel, ex.author, ex.licence, ex.sourceUrl, ex.licenceUrl,
                    tag = "grammar_topic_credit_${topic.id}_$index", onOpenUrl = onOpenUrl)
            }
            topic.reference?.let { ref ->
                AppButton(
                    text = "Mehr: ${ref.label}",
                    onClick = { onOpenUrl(ref.url) },
                    style = AppButtonStyle.Tertiary,
                    tag = "grammar_topic_link_${topic.id}",
                    fullWidth = false,
                )
            }
        }
    }
}

/** Credit remains visible beside a sourced sentence; source and license are separate optional links. */
@Composable
internal fun GrammarExampleCredit(
    source: String, author: String, licence: String, sourceUrl: String, licenceUrl: String?,
    tag: String, onOpenUrl: (String) -> Unit,
) {
    val attribution = listOf(source, author, licence).filter { it.isNotBlank() }.joinToString(" · ")
    InsightNote("Quelle: $attribution", modifier = Modifier.testTag(tag))
    if (sourceUrl.startsWith("https://")) AppButton(
        "Originalquelle", { onOpenUrl(sourceUrl) }, style = AppButtonStyle.Tertiary,
        fullWidth = false, tag = "${tag}_original",
    )
    if (licenceUrl != null && licenceUrl.startsWith("https://")) AppButton(
        if (licence.contains("Amtlicher Text")) "Rechtsgrundlage" else "Lizenz", { onOpenUrl(licenceUrl) }, style = AppButtonStyle.Tertiary,
        fullWidth = false, tag = "${tag}_licence",
    )
}
