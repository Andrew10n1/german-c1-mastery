package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.BundestagPrompt
import com.example.data.curriculum.BundestagPromptLoader
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.ExamInfoRow
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.daylightSerif
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Read the original protocol excerpt and rehearse aloud privately, with no mic or score. */
@Composable
fun BundestagSprechenScreen(
    onBack: () -> Unit,
    prompts: List<BundestagPrompt>? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val loaded by produceState(prompts, prompts) {
        if (prompts == null) value = withContext(Dispatchers.IO) { BundestagPromptLoader.load(context) }
    }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var rehearsal by rememberSaveable { mutableStateOf(false) }
    val prompt = loaded?.getOrNull(index)
    val position = when {
        prompt == null -> .18f
        rehearsal -> .78f
        else -> .32f + .32f * (index % 6) / 5f
    }
    val chapter = rememberSonareCinematicChapter(position)
    val compact = LocalDensity.current.fontScale > 1.2f
    val leave = { if (rehearsal) rehearsal = false else onBack() }
    BackHandler(enabled = rehearsal, onBack = leave)
    val pages = rememberSaveableStateHolder()
    Box(modifier.fillMaxSize()) {
        EditorialPinnedPracticeRoom("laneh-back", leave, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 164.dp else 244.dp, if (compact) .53f else .89f,
                    modifier = Modifier.padding(top = 45.dp, start = 14.dp, end = 14.dp),
                    photoRes = com.example.uicomponents.R.drawable.img_reader_hero_politics,
                    surfaceTag = "bundestag-scene", textLegibilityFade = if (compact) .94f else .81f)
            }
        }) {
            val content = @Composable {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 21.dp).padding(top = 10.dp, bottom = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(if (prompt == null) "BUNDESTAG" else "BUNDESTAG · Auszug ${index + 1} von ${loaded?.size}",
                        style = DaylightLabel, color = DaylightColors.Cream)
                    Text(if (rehearsal) "Sprich frei." else "Lies, dann sprich.",
                        style = daylightSerif(40.sp), color = DaylightColors.Ivory,
                        modifier = Modifier.semantics { heading() })
                    if (prompt == null) {
                        GlassPanel {
                            Text(if (loaded == null) "Auszüge werden geladen …" else "Kein Redeauszug verfügbar.",
                                color = DaylightColors.Ivory, modifier = Modifier.testTag("bundestag-empty"))
                        }
                        return@Column
                    }
                    Text("${prompt.speaker} · ${prompt.party}", style = MaterialTheme.typography.titleMedium,
                        color = DaylightColors.Cream, modifier = Modifier.testTag("bundestag-speaker"))
                    Text("Sitzung vom ${bundestagDate(prompt.sessionDate)}", style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory)
                    Text(bundestagContext(prompt.politicalNote), style = MaterialTheme.typography.bodyMedium, color = DaylightColors.Ivory.copy(alpha = .82f),
                        modifier = Modifier.testTag("bundestag-context"))
                    if (rehearsal) {
                        GlassPanel {
                            Text(prompt.instructionDe, style = daylightSerif(25.sp, lineHeightEm = 1.28f), color = DaylightColors.Ivory,
                                modifier = Modifier.testTag("bundestag-instruction"))
                            Text("Du sprichst für dich. Kein Mikrofon, keine Aufnahme und keine Bewertung.", style = MaterialTheme.typography.bodyMedium,
                                color = DaylightColors.Ivory, modifier = Modifier.testTag("bundestag-private"))
                        }
                        AppButton("Zurück zum Auszug", { rehearsal = false }, style = AppButtonStyle.Secondary, tag = "bundestag-read")
                    } else {
                        AppButton("Zur Sprechaufgabe", { rehearsal = true }, style = AppButtonStyle.Secondary, tag = "bundestag-rehearse")
                        Text("\u201E${prompt.promptTextDe}\u201C", style = daylightSerif(25.sp, lineHeightEm = 1.35f), color = DaylightColors.Ivory,
                            modifier = Modifier.testTag("bundestag-text"))
                        AppButton("Jetzt frei sprechen", { rehearsal = true }, tag = "bundestag-rehearse-after-read")
                    }
                    BundestagSources(prompt)
                    if (!rehearsal && index + 1 < (loaded?.size ?: 0)) {
                        AppButton("Nächster Auszug", { index++ }, tag = "bundestag-next")
                    }
                    if (!rehearsal && index > 0) {
                        AppButton("Voriger Auszug", { index-- }, style = AppButtonStyle.Secondary, tag = "bundestag-previous")
                    }
                }
            }
            if (prompt == null) key("loading") { content() } else pages.SaveableStateProvider("${prompt.id}:$rehearsal") { content() }
        }
    }
}

@Composable
private fun BundestagSources(prompt: BundestagPrompt) {
    val uriHandler = LocalUriHandler.current
    var linkFailed by rememberSaveable(prompt.id) { mutableStateOf(false) }
    ExamInfoRow("Protokoll und Bildnachweis", listOf(
        "${prompt.protocolTitle} · ${bundestagDate(prompt.sessionDate)}", prompt.attributionDe, prompt.licence,
        "Foto: De-okin · CC BY-SA 3.0",
    ), "bundestag-attribution")
    AppButton(if (linkFailed) "Originalprotokoll erneut öffnen" else "Originalprotokoll öffnen", {
        linkFailed = runCatching { uriHandler.openUri(prompt.url) }.isFailure
    }, style = AppButtonStyle.Tertiary, tag = "bundestag-source-open")
    if (linkFailed) Text("Das Originalprotokoll ließ sich nicht öffnen.", style = MaterialTheme.typography.bodyMedium,
        color = DaylightColors.Ivory, modifier = Modifier.testTag("bundestag-source-error")
            .semantics { liveRegion = LiveRegionMode.Polite })
}

private val BundestagDateFormat = DateTimeFormatter.ofPattern("dd.MM.uuuu")
private fun bundestagDate(sourceIso: String): String =
    runCatching { LocalDate.parse(sourceIso).format(BundestagDateFormat) }.getOrDefault(sourceIso)

private fun bundestagContext(note: String): String = when (note) {
    "Excerpt is a party-political speech; shown as authentic language sample, not as neutral information." ->
        "Parteipolitische Rede. Sprachbeispiel, keine neutrale Information."
    else -> note
}
