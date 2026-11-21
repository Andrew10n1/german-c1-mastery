package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.LiveRoleplayPersona
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.domain.engine.MasterControlState
import com.example.ui.components.GlowHero
import com.example.ui.components.LiveVoiceRoleplayDeck
import com.example.ui.components.ThemeIcon
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.launch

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
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GlowHero(
            title = "Sag es auf Deutsch.",
            subtitle = "Ein Gesprächspartner, der zuhört, nachfragt und dich nicht aus dem Gespräch reißt.",
            primaryLabel = "Zum Live-Gespräch",
            onPrimary = {
                coroutineScope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
            }
        )

        Text(
            text = "Szenarien",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )

        LiveRoleplayPersona.entries.chunked(2).forEach { personaRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                personaRow.forEach { persona ->
                    CategoryTile(
                        persona = persona,
                        selected = persona == voiceController.activePersona,
                        onClick = { voiceController.selectPersona(persona) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (personaRow.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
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

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.borderStroke)
        ) {
            LiveVoiceRoleplayDeck(
                liveController = voiceController,
                scenarioContextHint = contextHint,
                onSpeakWord = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            )
        }
    }
}

@Composable
private fun CategoryTile(
    persona: LiveRoleplayPersona,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) palette.imprintStageBg else palette.cardSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.primaryAccent.copy(alpha = 0.78f) else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeIcon(
                    icon = AppIcon.SPEAK,
                    modifier = Modifier.size(18.dp),
                    tint = palette.primaryAccent
                )
                Text(
                    text = persona.badgeDe,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) palette.primaryAccent else palette.textPrimary
                )
                if (selected) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = palette.primaryAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "AKTIV",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent
                        )
                    }
                }
            }
            Text(
                text = persona.scenarioHookDe,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 3
            )
            Text(
                text = persona.roleDe,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}
