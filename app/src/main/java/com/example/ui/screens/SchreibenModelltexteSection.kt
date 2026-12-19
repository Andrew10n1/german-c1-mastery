package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.SchreibenModelltext
import com.example.data.curriculum.SchreibenModelltexteReal
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.PaletteB

/**
 * Real Schreiben model texts in the UI (10 Dec 2026, owner directive item 7b): the provenance bank
 * c1_schreiben_modelltexte_real.json, surfaced where learners actually write. Every text keeps its
 * attribution and licence line visible; edits against the source are declared in the data itself.
 *
 * [SchreibenModelltexteList] renders one collapsible per text; [schreibenGenreForFormat] maps a
 * Schreiben task format to the closest real genre (null when there is no honest match, so nothing
 * misleading is shown).
 */
internal fun schreibenGenreForFormat(format: String?): String? = when (format) {
    "LESERBRIEF" -> "leserbrief"
    "FORUMSBEITRAG" -> "eroerterung"
    else -> null
}

@Composable
internal fun SchreibenModelltexteList(texts: List<SchreibenModelltext>, modifier: Modifier = Modifier) {
    val body = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp)
    val uri = LocalUriHandler.current
    Column(modifier) {
        texts.forEach { t ->
            key(t.id) {
                Fold(t.titleDe, "schreiben_modelltext_${t.id}") {
                    var linkFailed by rememberSaveable { mutableStateOf(false) }
                    Text(t.topicDe, style = body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold), color = PaletteB.TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(t.textDe, style = body.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.88f), modifier = Modifier.testTag("schreiben_modelltext_text_${t.id}"))
                    Spacer(Modifier.height(8.dp))
                    Text("Warum das ein gutes Vorbild ist: ${t.examFitDe}", style = body.copy(fontSize = 13.sp, lineHeight = 19.sp), color = PaletteB.TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Text("Quelle: ${t.attributionDe} Lizenz: ${t.licenseName}.", style = body.copy(fontSize = 12.sp, lineHeight = 17.sp), color = PaletteB.TextSecondary.copy(alpha = 0.8f), modifier = Modifier.testTag("schreiben_modelltext_quelle_${t.id}"))
                    AppButton(
                        text = "Originalquelle öffnen",
                        onClick = { linkFailed = runCatching { uri.openUri(t.sourceUrl) }.isFailure },
                        style = AppButtonStyle.Tertiary,
                        tag = "schreiben_modelltext_link_${t.id}"
                    )
                    if (linkFailed) {
                        Text("Die Originalquelle ließ sich nicht öffnen. Der Text bleibt hier lesbar.",
                            style = body.copy(fontSize = 14.sp, lineHeight = 20.sp), color = PaletteB.TextPrimary,
                            modifier = Modifier.testTag("schreiben_modelltext_link_error_${t.id}")
                                .semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    if (t.editsDe.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Übernahme: ${t.editsDe}", style = body.copy(fontSize = 12.sp, lineHeight = 17.sp), color = PaletteB.TextSecondary.copy(alpha = 0.8f))
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

/** The whole bank, grouped by genre (step 0 entry point: "Echte Modelltexte"). */
@Composable
internal fun SchreibenModelltexteAlle(bank: SchreibenModelltexteReal, modifier: Modifier = Modifier) {
    val body = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp)
    val genreTitles = mapOf(
        "leserbrief" to "Leserbriefe und offene Briefe",
        "eroerterung" to "Erörterung / Kommentar",
        "gutachten" to "Gutachten / Analyse"
    )
    Column(modifier) {
        Text(bank.noticeDe, style = body.copy(fontSize = 13.sp, lineHeight = 19.sp), color = PaletteB.TextSecondary, modifier = Modifier.testTag("schreiben_modelltexte_notice"))
        Spacer(Modifier.height(12.dp))
        genreTitles.forEach { (genre, title) ->
            val texts = bank.byGenre(genre)
            if (texts.isNotEmpty()) {
                Text(title, style = body.copy(fontWeight = FontWeight.SemiBold), color = PaletteB.TextPrimary, modifier = Modifier.testTag("schreiben_modelltexte_genre_$genre").semantics { heading() })
                Spacer(Modifier.height(8.dp))
                SchreibenModelltexteList(texts)
            }
        }
    }
}
