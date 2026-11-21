package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1SkillDomain
import com.example.ui.components.ThemeIcon
import com.example.ui.components.VibeSignatureMark
import com.example.ui.components.WeeklyActivityGraph
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

private val SessionDurationOptions = listOf(10, 15, 20, 25, 30, 45)

private data class HomeLearningCard(
    val title: String,
    val subtitle: String,
    val icon: com.example.ui.icons.AppIcon,
    val skill: C1SkillDomain,
    val accent: Color
)

@Composable
fun CoachHomeScreen(
    controlState: MasterControlState,
    learningObservations: List<LearningObservationEntity>,
    onSelectDuration: (Int) -> Unit,
    onStartSession: (Int) -> Unit,
    onOpenController: () -> Unit,
    onOpenLibrary: () -> Unit,
    isAdaptiveTaskPreparing: Boolean = false,
    adaptiveTaskPreparationError: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var selectedDuration by remember(controlState.dailyGoalMinutes) {
        mutableIntStateOf(controlState.dailyGoalMinutes)
    }
    var selectedModule by remember { mutableStateOf("Conversations") }
    val hasScoredEvidence = learningObservations.any { it.isValid && it.scorePercent != null }
    val skillScore: (C1SkillDomain) -> Int? = { skill ->
        controlState.skillEvidence.firstOrNull { it.skill == skill }?.averageScorePercent
    }
    val cards = listOf(
        HomeLearningCard("Conversations", "Sprich sicherer im Kontext", com.example.ui.icons.AppIcon.CONVERSATION, C1SkillDomain.SPEAKING, palette.primaryAccent),
        HomeLearningCard("Grammar Basics", "Strukturen präzise einsetzen", com.example.ui.icons.AppIcon.GRAMMAR, C1SkillDomain.GRAMMAR, palette.heroSecondaryAccent),
        HomeLearningCard("Vocabulary Boost", "Wortschatz aktiv abrufen", com.example.ui.icons.AppIcon.VOCABULARY, C1SkillDomain.VOCABULARY, palette.goldAccent),
        HomeLearningCard("Fluent Speaking", "Spontan und souverän reagieren", com.example.ui.icons.AppIcon.SPEAK, C1SkillDomain.SPEAKING, palette.tertiaryAccent)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = palette.heroSecondaryAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, palette.heroSecondaryAccent.copy(alpha = 0.60f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "A",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.heroSecondaryAccent
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Hallo, Andrew", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Text("Bereit für C1?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                }
                Surface(
                    shape = CircleShape,
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Icon(
                        Icons.Rounded.MoreHoriz,
                        contentDescription = "Mehr Optionen",
                        tint = palette.textSecondary,
                        modifier = Modifier.padding(10.dp).size(20.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.dp, palette.heroSecondaryAccent.copy(alpha = 0.55f))
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                    Image(
                        painter = androidx.compose.ui.res.painterResource(palette.heroDrawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.34f,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(
                                listOf(palette.imprintStageBg, palette.imprintStageBg.copy(alpha = 0.70f), Color.Transparent)
                            )
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${palette.theme.shortChip} · PERSONAL STUDIO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.heroSecondaryAccent)
                            Text("Dein C1-Training,\ndein Rhythmus.", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        }
                        VibeSignatureMark(theme = palette.theme, modifier = Modifier.size(width = 92.dp, height = 66.dp), opacity = 0.90f)
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenController,
                modifier = Modifier.fillMaxWidth().testTag("open_controller_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Controller öffnen · Session bearbeiten")
            }

            OutlinedButton(
                onClick = onOpenLibrary,
                modifier = Modifier.fillMaxWidth().testTag("open_library_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Lernbibliothek öffnen · Visual Lessons")
            }

            Text(
                "Was möchtest du heute lernen?",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                "Wähle einen Fokus oder lass den adaptiven Coach entscheiden.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                cards.take(2).forEach { card ->
                    HomeLearningCardView(card, skillScore(card.skill), selectedModule == card.title, palette, Modifier.weight(1f)) { selectedModule = card.title }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                cards.drop(2).forEach { card ->
                    HomeLearningCardView(card, skillScore(card.skill), selectedModule == card.title, palette, Modifier.weight(1f)) { selectedModule = card.title }
                }
            }

            controlState.activeAdaptiveTask?.let { task ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.heroSecondaryAccent.copy(alpha = 0.55f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(palette.heroSecondaryAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.heroSecondaryAccent)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("ADAPTIVER VORSCHLAG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.heroSecondaryAccent)
                            Text(task.objectiveDe, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                when {
                                    isAdaptiveTaskPreparing -> "Aufgabe wird vorbereitet …"
                                    adaptiveTaskPreparationError != null -> "Vorbereitung fehlgeschlagen — erneut versuchen"
                                    else -> task.evidenceSummaryDe
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (adaptiveTaskPreparationError != null) palette.warningRed else palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.dp, palette.surfaceBorderRim.copy(alpha = 0.82f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("DAILY TIME SPENT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.heroSecondaryAccent)
                            Text("Dein Lernrhythmus", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                        }
                        Text("${controlState.streakDays} Tage Serie", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    }
                    WeeklyActivityGraph(controlState.recentStudyDaysActive)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text("Wie viel Zeit hast du heute?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        SessionDurationOptions.take(4).forEach { minutes ->
                            val selected = selectedDuration == minutes
                            Surface(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { selectedDuration = minutes; onSelectDuration(minutes) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.primaryAccent else palette.elevatedSurface,
                                border = BorderStroke(1.dp, if (selected) palette.primaryAccent else palette.borderStroke)
                            ) {
                                Text("$minutes m", modifier = Modifier.padding(vertical = 9.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (selected) contentColorOnAccent(palette.primaryAccent) else palette.textPrimary)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onStartSession(selectedDuration) },
                modifier = Modifier.fillMaxWidth().height(58.dp),
                enabled = !isAdaptiveTaskPreparing,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent, contentColor = contentColorOnAccent(palette.primaryAccent))
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isAdaptiveTaskPreparing) "Session wird vorbereitet …" else "${selectedModule} starten · $selectedDuration Min.",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(
                if (hasScoredEvidence) "Der Coach nutzt deine bewerteten Antworten für den nächsten Schritt." else "Deine persönliche Baseline entsteht mit den ersten bewerteten Aufgaben.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun HomeLearningCardView(
    card: HomeLearningCard,
    score: Int?,
    selected: Boolean,
    palette: com.example.ui.theme.VibePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) card.accent.copy(alpha = 0.16f) else palette.cardSurface,
        border = BorderStroke(1.dp, if (selected) card.accent else palette.borderStroke)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(card.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                    ThemeIcon(card.icon, size = 21.dp, tint = card.accent)
                }
                Surface(shape = RoundedCornerShape(99.dp), color = card.accent.copy(alpha = 0.14f)) {
                    Text(score?.let { "$it%" } ?: "NEW", modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = card.accent)
                }
            }
            Text(card.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
