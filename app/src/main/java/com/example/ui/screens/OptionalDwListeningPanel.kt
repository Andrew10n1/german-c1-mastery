package com.example.ui.screens

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

// Links only: these are neither playable feed resources nor learner activities.
private data class DwListeningLink(val id: String, val title: String, val openLabel: String, val focus: String, val lesson: String, val task: String, val taskNumber: Int)

private val dwListeningLinks = listOf(
    DwListeningLink(
        id = "taxi",
        title = "Als Taxifahrer unterwegs",
        openLabel = "Taxifahrer-Folge bei DW öffnen",
        focus = "Wenn Heiko von seinen Abenden erzählt, achte darauf, wie er den Ort beschreibt. Fass in einem Satz zusammen, wie sich seine Gewohnheiten verändert haben.",
        lesson = "https://learngerman.dw.com/de/als-taxifahrer-unterwegs/l-49623623",
        task = "https://static.dw.com/downloads/79459563/alltagsdeutsch-2026-10-06-als-taxifahrer-unterwegs-aufgaben.pdf",
        taskNumber = 1
    ),
    DwListeningLink(
        id = "family",
        title = "Wer übernimmt den Familienbetrieb?",
        openLabel = "Familienbetrieb-Folge bei DW öffnen",
        focus = "Wenn Kerstin Zessin von ihrer Ausbildungszeit erzählt, achte darauf, wie sie die Arbeit ihres Vorbilds beschreibt. Sag in neutralen Worten, was diese Person getan hat.",
        lesson = "https://learngerman.dw.com/de/wer-%C3%BCbernimmt-den-familienbetrieb/l-18902578",
        task = "https://static.dw.com/downloads/79435535/alltagsdeutsch-2026-09-22-wer-uebernimmt-den-familienbetrieb-aufgaben.pdf",
        taskNumber = 3
    )
)

private const val DW_ANSWERS = "https://learngerman.dw.com/de/alltagsdeutsch-l%C3%B6sungen-2026/a-75361328"

@Composable
internal fun OptionalDwListeningPanel(openExternal: (String) -> Unit) {
    val palette = LocalVibePalette.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var failedUrl by rememberSaveable { mutableStateOf<String?>(null) }
    fun open(url: String) {
        failedUrl = null
        try {
            openExternal(url)
        } catch (_: ActivityNotFoundException) {
            failedUrl = url
        } catch (_: IllegalArgumentException) {
            failedUrl = url
        }
    }
    DsCard(modifier = Modifier.testTag("explore_dw_panel")) {
        Text("Deutsche Welle · Alltagsdeutsch", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
        Text("Externe Übung · ohne Bewertung", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        AppButton(
            if (expanded) "Alltagssprache ausblenden" else "Alltagssprache hören",
            onClick = { expanded = !expanded; failedUrl = null },
            style = AppButtonStyle.Tertiary,
            tag = "explore_dw_toggle"
        )
        if (expanded) {
            Text("Die Folgen und Aufgaben öffnen sich im Browser.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            for (entry in dwListeningLinks) {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(entry.focus, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    AppButton(entry.openLabel, onClick = { open(entry.lesson) }, style = AppButtonStyle.Secondary,
                        tag = "explore_dw_${entry.id}_lesson")
                    AppButton("DW-Aufgaben (PDF) · Aufgabe ${entry.taskNumber}", onClick = { open(entry.task) }, style = AppButtonStyle.Tertiary,
                        tag = "explore_dw_${entry.id}_task")
                    if (failedUrl == entry.lesson || failedUrl == entry.task) DwLinkError()
                }
            }
            Text("Wähle auf der Lösungsseite den Titel der Folge.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            AppButton("DW-Lösungen öffnen", onClick = { open(DW_ANSWERS) }, style = AppButtonStyle.Tertiary,
                tag = "explore_dw_answers")
            if (failedUrl == DW_ANSWERS) DwLinkError()
        }
    }
}

@Composable
private fun DwLinkError() {
    Text(
        "Der Link ließ sich nicht öffnen. Versuch es mit einem installierten Browser.",
        modifier = Modifier.testTag("explore_dw_link_error").semantics { liveRegion = LiveRegionMode.Polite },
        color = LocalVibePalette.current.warningRed,
        style = MaterialTheme.typography.bodySmall
    )
}
