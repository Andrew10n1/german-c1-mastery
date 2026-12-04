package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.PlacementEvidence
import com.example.domain.engine.SkillProfile
import com.example.domain.engine.SkillRow
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif

/**
 * Flat five-row result of the per-skill placement (4 Dec 2026, Instinct): one row per skill with its
 * level, a thin bar and how it was measured. No cards inside cards, PaletteB tokens only, du-form.
 * Recording-based speaking estimates are shown as a separate, labelled extra line.
 */
@Composable
fun PlacementSkillResultScreen(
    profile: SkillProfile,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize().background(PaletteB.BgBase).testTag("placement_skill_result")) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Text("Dein Start", style = DaylightLabel, color = PaletteB.AccentVioletLight)
            Spacer(Modifier.height(8.dp))
            Text("So starten wir in jeder Fertigkeit", style = daylightSerif(30.sp), color = PaletteB.TextPrimary)
            Spacer(Modifier.height(8.dp))
            val weakest = profile.weakest
            Text(
                if (weakest != null) "${weakest.skill.labelDe} üben wir zuerst. Du kannst das Ergebnis später jederzeit neu messen."
                else "Noch keine Angaben. Beantworte ein paar Aufgaben, dann siehst du hier deinen Start.",
                style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 20.sp),
                color = PaletteB.TextSecondary.copy(alpha = 0.75f),
                modifier = Modifier.testTag("placement_skill_summary")
            )
            Spacer(Modifier.height(28.dp))
            profile.rows.forEach { row ->
                SkillResultRow(row)
                Spacer(Modifier.height(22.dp))
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                DsButton("Weiter", onContinue, tag = "placement_skill_continue")
            }
        }
    }
}

@Composable
private fun SkillResultRow(row: SkillRow) {
    val open = row.evidence == PlacementEvidence.OFFEN
    Column(Modifier.fillMaxWidth().testTag("placement_skill_row_${row.skill.name}")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(row.skill.labelDe, style = daylightSerif(22.sp), color = PaletteB.TextPrimary, modifier = Modifier.weight(1f))
            Text(
                if (open) "offen" else row.levelLabel,
                style = daylightSerif(22.sp),
                color = if (open) PaletteB.TextSecondary.copy(alpha = 0.5f) else PaletteB.AccentVioletLight
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(PaletteB.BorderStroke)) {
            if (!open) {
                val fraction = ((row.score - 25f) / 70f).coerceIn(0.04f, 1f)
                Box(Modifier.fillMaxWidth(fraction).height(4.dp).background(PaletteB.AccentViolet))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (open) row.evidence.labelDe else "${row.evidence.labelDe} · ${row.evidenceCount} ${if (row.evidenceCount == 1) "Angabe" else "Angaben"}",
            style = DaylightLabel.copy(letterSpacing = 0.sp),
            color = PaletteB.TextSecondary.copy(alpha = 0.6f)
        )
        if (row.extraRecordingLevel != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Zusätzlich aus deiner Aufnahme: ${row.extraRecordingLevel} (grobe Schätzung, weniger sicher)",
                style = DaylightLabel.copy(letterSpacing = 0.sp),
                color = PaletteB.TextSecondary.copy(alpha = 0.6f),
                modifier = Modifier.testTag("placement_skill_extra_${row.skill.name}")
            )
        }
    }
}
