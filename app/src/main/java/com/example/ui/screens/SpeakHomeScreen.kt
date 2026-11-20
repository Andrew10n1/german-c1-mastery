package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.domain.engine.MasterControlState
import com.example.ui.components.LiveVoiceRoleplayDeck
import com.example.ui.theme.LocalVibePalette

@Composable
fun SpeakHomeScreen(
    controlState: MasterControlState,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val voiceController = rememberGeminiLiveVoiceController()
    val task = controlState.remediationPlan
    val objective = task?.takeIf {
        it.skill.id == "SPEAKING" || it.skill.id == "TRANSFER"
    }?.objectiveDe ?: "Sprich frei, reagiere auf Rückfragen und bringe deine Gedanken präzise auf den Punkt."
    val contextHint = task?.takeIf {
        it.skill.id == "SPEAKING" || it.skill.id == "TRANSFER"
    }?.let { "${it.objectiveDe} ${it.taskConstraintDe}" }
        ?: "Führe ein natürliches Gespräch auf C1-Niveau. Greife ein interessantes Thema auf, widersprich respektvoll und stelle Rückfragen."

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "SPRECHEN · ECHTZEIT",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            Text(
                text = "Sag es auf Deutsch.",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = "Ein Gesprächspartner, der zuhört, nachfragt und dich nicht aus dem Gespräch reißt.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = palette.imprintStageBg
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = palette.secondaryAccent
                )
                Text(
                    text = "Dein Fokus",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.secondaryAccent
                )
                Text(
                    text = objective,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.imprintStageText
                )
                Text(
                    text = task?.evidenceSummaryDe
                        ?: "Die nächste Übung richtet sich nach deinen bewerteten Ergebnissen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.imprintStageSubtext
                )
            }
        }

        LiveVoiceRoleplayDeck(
            liveController = voiceController,
            scenarioContextHint = contextHint,
            onSpeakWord = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}
