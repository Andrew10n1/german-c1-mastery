package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.testTag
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import com.example.domain.engine.RegisterOption
import com.example.domain.engine.RepairDrillFactory
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.components.GlowHero
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsSectionHeader
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.components.LiveVoiceRoleplayDeck
import com.example.ui.components.ThemeIcon
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.launch

@Composable
fun SpeakHomeScreen(
    controlState: MasterControlState,
    naturalnessState: NaturalnessCoachUiState,
    onCoachNaturalness: (String, String) -> Unit,
    onSaveCorrection: (RegisterOption) -> Unit,
    onResetCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val voiceController = rememberGeminiLiveVoiceController()
    val wordAudio = com.example.audio.rememberHybridC1AudioController()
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

        RepairDrillCard()

        NaturalnessCoachCard(
            state = naturalnessState,
            onCoach = onCoachNaturalness,
            onSave = onSaveCorrection,
            onReset = onResetCoach
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.borderStroke)
        ) {
            androidx.compose.foundation.layout.Column {
            LiveVoiceRoleplayDeck(
                liveController = voiceController,
                scenarioContextHint = contextHint,
                onSpeakWord = { word -> wordAudio.speakPhrase(word, speed = 0.85f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            )
                wordAudio.errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = palette.warningRed,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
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


@Composable
private fun RepairDrillCard() {
    val palette = LocalVibePalette.current
    // One curated drill per day, deterministic rotation — no AI generation.
    val drill = remember { RepairDrillFactory.todaysDrill(System.currentTimeMillis() / 86_400_000L) }
    DsCard(modifier = Modifier.testTag("speak_repair_drill")) {
        DsSectionHeader(title = "Reparatur-Drill des Tages")
        Text(
            drill.titleDe,
            style = DsArticleTitle.copy(fontSize = 20.sp, lineHeight = 26.sp),
            color = palette.imprintStageText
        )
        Text(drill.contextDe, style = DsReadingBody.copy(fontSize = 14.sp, lineHeight = 22.sp), color = palette.textPrimary)
        Text(drill.instructionDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        if (drill.targetObjectiveDe.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("ZIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                Text(drill.targetObjectiveDe, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            }
        }
        Text(
            "Kuratiertes Training, kein KI-Inhalt. Sag deine Antwort laut — das Live-Gespräch unten ist dein Übungsraum.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
    }
}

@Composable
private fun NaturalnessCoachCard(
    state: NaturalnessCoachUiState,
    onCoach: (String, String) -> Unit,
    onSave: (RegisterOption) -> Unit,
    onReset: () -> Unit
) {
    val palette = LocalVibePalette.current
    var utterance by remember { mutableStateOf("") }
    var contextDe by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Int?>(null) }
    DsCard(modifier = Modifier.testTag("speak_naturalness_coach")) {
        DsSectionHeader(title = "Natürlichkeits-Coach")
        Text(
            "KI-Einschätzung, kein Muttersprachler-Urteil. Der Coach prüft, ob dein Satz so klingt, wie ein deutscher Sprecher ihn formulieren würde — und zeigt natürlichere Varianten in drei Registern.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        when (state) {
            is NaturalnessCoachUiState.Success -> {
                val guidance = state.guidance
                val unnatural = guidance.unnaturalFormDe?.takeIf { it.isNotBlank() }
                Text(
                    if (unnatural != null) "Verständlich, aber unnatürlich: „$unnatural“" else "Klingt bereits natürlich — hier sind Register-Varianten.",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (unnatural != null) palette.primaryAccent else palette.tertiaryAccent
                )
                Text(guidance.whyDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                guidance.options.forEachIndexed { index, option ->
                    val chosen = selected == index
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (chosen) palette.primaryAccent.copy(alpha = 0.12f) else palette.elevatedSurface,
                        border = BorderStroke(1.dp, if (chosen) palette.primaryAccent else palette.borderStroke),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selected = index }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(option.labelDe, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                            Text(option.textDe, style = DsReadingBody.copy(fontSize = 14.sp, lineHeight = 22.sp), color = palette.textPrimary)
                        }
                    }
                }
                if (guidance.reusePromptDe.isNotBlank()) {
                    Text("Wende es wieder an:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    Text(guidance.reusePromptDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                if (state.saved) {
                    Text(
                        "Gespeichert — die Spaced-Repetition bringt die Formulierung später zurück.",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.tertiaryAccent
                    )
                } else {
                    DsGlowButton(
                        text = "Zum Wiederholen speichern",
                        onClick = { selected?.let { onSave(guidance.options[it]) } },
                        enabled = selected != null
                    )
                }
                DsGhostAction(
                    text = "Neuer Satz",
                    onClick = {
                        onReset()
                        utterance = ""
                        contextDe = ""
                        selected = null
                    }
                )
            }
            NaturalnessCoachUiState.Loading -> {
                // Skeleton rows, no spinner.
                listOf(14, 64, 14).forEach { h ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.elevatedSurface,
                        modifier = Modifier.fillMaxWidth().height(h.dp)
                    ) {}
                }
            }
            else -> {
                OutlinedTextField(
                    value = utterance,
                    onValueChange = { utterance = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    label = { Text("Dein Satz auf Deutsch") }
                )
                OutlinedTextField(
                    value = contextDe,
                    onValueChange = { contextDe = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Situation (optional)") }
                )
                if (state is NaturalnessCoachUiState.Error) {
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
                }
                DsGlowButton(
                    text = "Coach fragen",
                    onClick = { selected = null; onCoach(utterance, contextDe) },
                    enabled = utterance.isNotBlank()
                )
            }
        }
    }
}
