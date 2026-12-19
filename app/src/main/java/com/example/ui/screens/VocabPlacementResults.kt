package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.vocabulary.VocabPlacement
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SonareCard
import com.example.ui.ds.SonareColor
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.sonareHeroWash
import java.text.NumberFormat
import java.util.Locale

private val UnknownSegment = Color(0xFF595E72)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VocabPlacementResults(
    bands: List<VocabPlacement.BandResult>, saving: Boolean, failed: Boolean,
    onApply: () -> Unit, onDiscard: () -> Unit,
    knownToEnroll: Int = bands.sumOf { it.known }, receipt: Int? = null, onFinish: () -> Unit = onDiscard,
    embeddedInVocabRoom: Boolean = false,
) {
    val surface = if (embeddedInVocabRoom) Modifier else Modifier.sonareHeroWash()
    Column(Modifier.fillMaxSize().then(surface).padding(horizontal = 20.dp, vertical = 12.dp).testTag("vocab_placement")) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("WORTSCHATZ · EINSTUFUNG", color = SonareColor.AccentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text("Deine Stichprobe", style = daylightSerif(32.sp), color = SonareColor.TextPrimary, modifier = Modifier.testTag("vocab_placement_result"))
            if (receipt != null) VocabToolReceipt(receipt, "Neue Karten sind in zwei Tagen fällig.", "vocab_placement_done", onFinish)
            Text("Selbsteinschätzung, keine Niveauwertung.", color = SonareColor.TextSecondary, fontSize = 13.sp)
            SonareCard(Modifier.fillMaxWidth(), contentPadding = 10.dp) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LegendKey("Bekannt", SonareColor.SuccessText)
                    LegendKey("Unbekannt", UnknownSegment)
                    LegendKey("Zu wenig Daten", null)
                }
            }
            bands.forEachIndexed { index, band -> VocabBand(index, band) }
            if (receipt == null && knownToEnroll > 0) Column(Modifier.padding(top = 4.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("NACH DEM ÜBERNEHMEN", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = SonareColor.AccentText)
                Text("Neue bekannte Karten: in zwei Tagen fällig.", fontSize = 12.sp, color = SonareColor.TextSecondary)
                Text("Bestehende Termine bleiben gleich.", fontSize = 12.sp, color = SonareColor.TextSecondary)
            }
            if (failed) Text("Speichern nicht bestätigt.", color = SonareColor.ErrorText)
            if (knownToEnroll == 0) Text("Keine bekannte Karte zum Übernehmen.", color = SonareColor.TextSecondary)
        }
        Spacer(Modifier.height(8.dp))
        if (receipt == null && knownToEnroll > 0) {
            AppButton(if (saving) "Wird gespeichert …" else if (failed) "Erneut speichern" else "Übernehmen", onApply, enabled = !saving, tag = "vocab_placement_apply")
            Spacer(Modifier.height(7.dp))
            AppButton("Verwerfen", onDiscard, style = AppButtonStyle.Secondary, enabled = !saving, tag = "vocab_placement_discard")
        } else if (receipt == null) {
            AppButton("Zum Wortschatz", onFinish, tag = "vocab_placement_done")
        }
    }
}

@Composable
private fun LegendKey(label: String, color: Color?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (color == null) Text("?", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = SonareColor.AccentText)
        else Box(Modifier.size(7.dp).background(color, RoundedCornerShape(2.dp)))
        Text(label, color = SonareColor.TextSecondary, fontSize = 11.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VocabBand(index: Int, band: VocabPlacement.BandResult) {
    SonareCard(Modifier.fillMaxWidth().testTag("vocab_band_$index"), contentPadding = 11.dp) {
        val format = NumberFormat.getIntegerInstance(Locale.GERMANY)
        val range = "${format.format(band.range.first)}–${format.format(band.range.last)}"
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(range, color = SonareColor.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (band.signal != VocabPlacement.Signal.NoData) {
                val qualifier = if (band.signal == VocabPlacement.Signal.Unclear) " · unsicher" else ""
                Text("${band.known}/${band.answered} bekannt$qualifier", color = SonareColor.TextSecondary, fontSize = 12.sp,
                    modifier = Modifier.testTag("vocab_band_count_$index"))
            }
        }
        Spacer(Modifier.height(8.dp))
        if (band.signal == VocabPlacement.Signal.NoData) {
            Text("?  Zu wenig Daten", color = SonareColor.AccentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.background(SonareColor.AccentWash, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("vocab_band_no_data_$index"))
        } else {
            Row(Modifier.fillMaxWidth().testTag("vocab_band_segments_$index"), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(band.answered) { answer ->
                    Box(Modifier.weight(1f).height(8.dp).background(
                        if (answer < band.known) SonareColor.SuccessText else UnknownSegment, RoundedCornerShape(3.dp)))
                }
            }
        }
    }
}
