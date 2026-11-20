package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.ui.DrillGenUiState
import com.example.ui.TutorStreamUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.components.pillarAccentColor
import com.example.ui.theme.AmbientVibeBackdrop
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.LuxuryGlassSurface
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.PulsingStatusDot
import com.example.ui.theme.contentColorOnAccent
import com.example.ui.theme.tactilePressScale

@Composable
fun AiC1StudioScreen(
    controlState: MasterControlState,
    writingState: WritingEvalUiState,
    tutorState: TutorStreamUiState,
    drillGenState: DrillGenUiState,
    onEvaluateWriting: (String, String) -> Unit,
    onGenerateDrills: (C1Pillar) -> Unit,
    onLaunchGeneratedDrills: (List<C1QuizItem>) -> Unit,
    onAskCoach: (String) -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val palette = LocalVibePalette.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Stil-Upgrade, 1 = AI Drill Forge, 2 = Socratic Coach
    var draftText by remember {
        mutableStateOf(
            "Obwohl viele Leute glauben, dass Homeoffice die Produktivität senkt, zeigen neue Studien, dass die Mitarbeiter zufriedener sind und besser arbeiten."
        )
    }
    var topicText by remember { mutableStateOf("Digitalisierung der Arbeitswelt (Goethe C1 Erörterung)") }
    var selectedForgePillar by remember { mutableStateOf(controlState.pillarSnapshots.first().pillar) }
    var coachQuestion by remember { mutableStateOf("Erkläre mir den Unterschied zwischen 'infolge' und 'zufolge' mit visuellen Beispielen.") }

    AmbientVibeBackdrop(
        accentColor = palette.primaryAccent,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with Luxury Glass Backdrop
                LuxuryGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    elevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .testTag("ai_studio_back_button")
                                .tactilePressScale()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = palette.textPrimary
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PulsingStatusDot(color = palette.primaryAccent, size = 7.dp)
                                Text(
                                    text = "GEMINI × DIAGNOSTIC ENGINE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryAccent
                                )
                            }
                            Text(
                                text = "C1 AI Atelier",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                    }
                }

                // Live Diagnostic Briefing Pill
                LuxuryGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = palette.elevatedSurface,
                    elevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Psychology,
                            contentDescription = "Controller context",
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "DIAGNOSTIC CONTROLLER FOCUS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryAccent
                            )
                            Text(
                                text = "${controlState.pillarSnapshots.first().pillar.titleDe} · Niveau ${controlState.cefrLevel}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                        }
                    }
                }

                // 3 Studio Mode Tabs with smooth animations and testTags preserved
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LuxuryTabPill(
                        label = "Stil-Upgrade",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_tab_writing")
                    )
                    LuxuryTabPill(
                        label = "Drill Forge",
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_tab_forge")
                    )
                    LuxuryTabPill(
                        label = "C1 Coach",
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_tab_coach")
                    )
                }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    },
                    label = "aiStudioContentAnim"
                ) { currentTab ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (currentTab) {
                            0 -> {
                                // STIL-UPGRADE & WRITING DIAGNOSTIC LAB
                                LuxuryGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    elevation = 4.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "B2 → C1 Bildungssprache Transformer",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        OutlinedTextField(
                                            value = topicText,
                                            onValueChange = { topicText = it },
                                            label = { Text("Essay / Forum Topic") },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = palette.primaryAccent,
                                                unfocusedBorderColor = palette.borderStroke,
                                                focusedLabelColor = palette.primaryAccent,
                                                cursorColor = palette.primaryAccent
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = draftText,
                                            onValueChange = { draftText = it },
                                            label = { Text("Your German Draft") },
                                            minLines = 4,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = palette.primaryAccent,
                                                unfocusedBorderColor = palette.borderStroke,
                                                focusedLabelColor = palette.primaryAccent,
                                                cursorColor = palette.primaryAccent
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("writing_draft_input")
                                        )
                                        Button(
                                            onClick = { onEvaluateWriting(draftText, topicText) },
                                            enabled = writingState !is WritingEvalUiState.Loading,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.primaryAccent,
                                                contentColor = contentColorOnAccent(palette.primaryAccent)
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("evaluate_writing_button")
                                                .tactilePressScale()
                                        ) {
                                            if (writingState is WritingEvalUiState.Loading) {
                                                CircularProgressIndicator(
                                                    color = contentColorOnAccent(palette.primaryAccent),
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("Diagnosing with Gemini...")
                                            } else {
                                                Icon(Icons.Rounded.EditNote, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Diagnose & Upgrade to C1", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                when (writingState) {
                                    is WritingEvalUiState.Error -> {
                                        ErrorCard(writingState.message)
                                    }
                                    is WritingEvalUiState.Success -> {
                                        val res = writingState.result
                                        LuxuryGlassSurface(
                                            shape = RoundedCornerShape(22.dp),
                                            elevation = 4.dp
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Estimated: ${res.estimatedLevel}",
                                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.tertiaryAccent
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(99.dp),
                                                        color = palette.tertiaryAccent.copy(alpha = 0.18f),
                                                        border = BorderStroke(1.dp, palette.tertiaryAccent)
                                                    ) {
                                                        Text(
                                                            text = "C1 Score ${res.c1Score}/100",
                                                            style = MonoTelemetryStyle.copy(fontWeight = FontWeight.Bold),
                                                            color = palette.tertiaryAccent,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = palette.tertiaryAccent.copy(alpha = 0.10f),
                                                    border = BorderStroke(1.dp, palette.tertiaryAccent.copy(alpha = 0.4f))
                                                ) {
                                                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                                        Text(
                                                            text = "C1 BILDUNGSSPRACHE UPGRADE",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = palette.tertiaryAccent
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = res.upgradedText,
                                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                                            color = palette.textPrimary
                                                        )
                                                    }
                                                }

                                                Text(
                                                    text = res.diagnosticFeedback,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.textSecondary
                                                )

                                                if (res.transformations.isNotEmpty()) {
                                                    Text(
                                                        text = "Visual Before → After Upgrades",
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.textPrimary
                                                    )
                                                    res.transformations.forEach { t ->
                                                        Surface(
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = palette.elevatedSurface,
                                                            border = BorderStroke(1.dp, palette.borderStroke)
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Text(
                                                                    text = t.ruleTag.uppercase(),
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                    color = palette.primaryAccent
                                                                )
                                                                Text(
                                                                    text = "✕ ${t.originalPhrase}",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = palette.errorColor
                                                                )
                                                                Text(
                                                                    text = "✓ ${t.upgradedPhrase}",
                                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                                    color = palette.tertiaryAccent
                                                                )
                                                                Text(
                                                                    text = t.explanation,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = palette.textSecondary
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    else -> Unit
                                }
                            }

                            1 -> {
                                // ADAPTIVE AI DRILL FORGE
                                LuxuryGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    elevation = 4.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Synthesize Personalized C1 Probes",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Gemini reads your live Diagnostic Controller state and builds 3 custom exam-grade probes targeting your selected pillar.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            C1Pillar.entries.chunked(2).forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    pair.forEach { pillar ->
                                                        val selected = selectedForgePillar == pillar
                                                        val accent = pillarAccentColor(pillar)
                                                        val pillBg = if (selected) accent.copy(alpha = 0.20f) else palette.elevatedSurface
                                                        val pillBorder = if (selected) accent else palette.borderStroke

                                                        Surface(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(14.dp))
                                                                .clickable { selectedForgePillar = pillar }
                                                                .tactilePressScale(0.97f),
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = pillBg,
                                                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, pillBorder)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                if (selected) {
                                                                    PulsingStatusDot(color = accent, size = 6.dp)
                                                                }
                                                                Text(
                                                                    text = pillar.shortLabel,
                                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                    color = if (selected) accent else palette.textPrimary
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { onGenerateDrills(selectedForgePillar) },
                                            enabled = drillGenState !is DrillGenUiState.Loading,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.primaryAccent,
                                                contentColor = contentColorOnAccent(palette.primaryAccent)
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("forge_drills_button")
                                                .tactilePressScale()
                                        ) {
                                            if (drillGenState is DrillGenUiState.Loading) {
                                                CircularProgressIndicator(
                                                    color = contentColorOnAccent(palette.primaryAccent),
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("Forging Custom Probes...")
                                            } else {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Generate 3 Adaptive Probes", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                when (drillGenState) {
                                    is DrillGenUiState.Error -> ErrorCard(drillGenState.message)
                                    is DrillGenUiState.Success -> {
                                        LuxuryGlassSurface(
                                            shape = RoundedCornerShape(20.dp),
                                            backgroundColor = palette.tertiaryAccent.copy(alpha = 0.12f),
                                            borderColor = palette.tertiaryAccent,
                                            elevation = 3.dp
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "${drillGenState.items.size} Custom C1 Probes Ready",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.tertiaryAccent
                                                )
                                                drillGenState.items.forEachIndexed { idx, item ->
                                                    Text(
                                                        text = "${idx + 1}. ${item.contextSnippet}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textPrimary
                                                    )
                                                }
                                                Button(
                                                    onClick = { onLaunchGeneratedDrills(drillGenState.items) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.primaryAccent,
                                                        contentColor = contentColorOnAccent(palette.primaryAccent)
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("launch_forged_drills_button")
                                                        .tactilePressScale()
                                                ) {
                                                    Icon(Icons.Rounded.Bolt, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Launch in Adaptive Arena", fontWeight = FontWeight.Bold)
                                                    Spacer(Modifier.weight(1f))
                                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                                                }
                                            }
                                        }
                                    }
                                    else -> Unit
                                }
                            }

                            else -> {
                                // STREAMING SOCRATIC COACH
                                LuxuryGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    elevation = 4.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Ask Your C1 Visual Mentor",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        OutlinedTextField(
                                            value = coachQuestion,
                                            onValueChange = { coachQuestion = it },
                                            label = { Text("Grammar, Redemittel or Nuance Question") },
                                            minLines = 3,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = palette.primaryAccent,
                                                unfocusedBorderColor = palette.borderStroke,
                                                focusedLabelColor = palette.primaryAccent,
                                                cursorColor = palette.primaryAccent
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("coach_question_input")
                                        )
                                        Button(
                                            onClick = { onAskCoach(coachQuestion) },
                                            enabled = tutorState !is TutorStreamUiState.Loading,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.primaryAccent,
                                                contentColor = contentColorOnAccent(palette.primaryAccent)
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("ask_coach_button")
                                                .tactilePressScale()
                                        ) {
                                            if (tutorState is TutorStreamUiState.Loading) {
                                                CircularProgressIndicator(
                                                    color = contentColorOnAccent(palette.primaryAccent),
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("Connecting...")
                                            } else {
                                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Stream Visual Explanation", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                when (tutorState) {
                                    is TutorStreamUiState.Error -> ErrorCard(tutorState.message)
                                    is TutorStreamUiState.Streaming -> CoachResponseCard(tutorState.text, isStreaming = true)
                                    is TutorStreamUiState.Success -> CoachResponseCard(tutorState.text, isStreaming = false)
                                    else -> Unit
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LuxuryTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val bg = if (selected) palette.primaryAccent else palette.elevatedSurface
    val text = if (selected) contentColorOnAccent(palette.primaryAccent) else palette.textSecondary
    val border = if (selected) palette.primaryAccent else palette.borderStroke

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .tactilePressScale(0.96f),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = text
            )
        }
    }
}

@Composable
private fun CoachResponseCard(text: String, isStreaming: Boolean) {
    val palette = LocalVibePalette.current
    LuxuryGlassSurface(
        shape = RoundedCornerShape(20.dp),
        elevation = 3.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isStreaming) {
                    PulsingStatusDot(color = palette.primaryAccent, size = 8.dp)
                }
                Text(
                    text = if (isStreaming) "GEMINI C1 MENTOR (STREAMING...)" else "GEMINI C1 MENTOR",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
private fun ErrorCard(message: String) {
    val palette = LocalVibePalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.errorColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, palette.errorColor)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.errorColor,
            modifier = Modifier.fillMaxWidth().padding(14.dp)
        )
    }
}
