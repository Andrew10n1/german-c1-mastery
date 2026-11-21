package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.audio.GeminiLiveVoiceController
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.ui.components.AnimatedVisualSceneHero
import com.example.ui.components.GermanVoiceInputDeck
import com.example.ui.components.LiveVoiceRoleplayDeck
import com.example.ui.components.SentenceShadowingDeck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1VocabCard
import com.example.domain.model.PersonalizedExercise
import com.example.ui.SpontaneousEvalUiState
import com.example.ui.components.ImprintTierMeterPills
import com.example.ui.components.InteractiveRegisterSpectrumDial
import com.example.ui.components.InteractiveSpeechMorphStrip
import com.example.ui.components.VisualChunkBlueprintBoard
import com.example.ui.components.VisualComicDialogueStage
import com.example.ui.components.VisualConceptInfographic
import com.example.ui.components.VisualMemoryBatteryBar
import com.example.ui.components.VisualSituationStoryboardBanner
import com.example.ui.components.pillarAccentColor
import com.example.ui.components.visualIllustrationResFor
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

@Composable
internal fun EmbeddedAdaptiveProbeBeat(
    beat: DailySessionBeat,
    onSubmitProbe: (C1QuizItem, Int, Long, Boolean) -> Unit,
    onSectorDone: () -> Unit,
    onSpeakPhrase: (String) -> Unit = {}
) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    val probes = beat.quizProbes
    var probeIdx by remember(beat.id) { mutableIntStateOf(0) }
    var selectedOpt by remember(beat.id, probeIdx) { mutableStateOf<Int?>(null) }
    var submitted by remember(beat.id, probeIdx) { mutableStateOf(false) }
    val startTimeMs = remember(beat.id, probeIdx) { System.currentTimeMillis() }

    val item = probes.getOrNull(probeIdx) ?: return
    val accent = pillarAccentColor(item.pillar)
    val isReading = item.assessedSkillId == C1SkillDomain.READING.id
    val badges = listOf("A", "B", "C", "D")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.2.dp, palette.borderStroke)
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
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = if (isReading) "LESEVERSTEHEN" else item.pillar.shortLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ImprintTierMeterPills(tier = item.difficulty, accent = palette.primaryAccent)
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.elevatedSurface
                        ) {
                            Text(
                                text = "${probeIdx + 1}/${probes.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Segmented telemetry bar for multi-probe burst
                if (probes.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (pIdx in probes.indices) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        when {
                                            pIdx < probeIdx -> palette.tertiaryAccent
                                            pIdx == probeIdx -> palette.primaryAccent
                                            else -> palette.elevatedSurface
                                        }
                                    )
                            )
                        }
                    }
                }

                if (!isReading) {
                    VisualConceptInfographic(
                        diagramType = item.visualDiagram,
                        formulaBefore = if (submitted) item.trapNote.ifBlank { item.promptDe } else "Kontext lesen · Antwort wählen",
                        formulaAfter = if (submitted) item.options[item.correctIndex] else "[ ? · C1-Muster wählen ]",
                        highlightRule = if (submitted) item.explanationDe else item.promptDe
                    )
                } else {
                    Text(
                        text = "Lies den Text und beantworte anschließend drei Fragen zu Aussage, Begründung und Schlussfolgerung.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                // Dark Imprint Focal Stage with Spoken Audio Trigger
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.imprintStageBg,
                    border = BorderStroke(
                        1.2.dp,
                        if (submitted) palette.tertiaryAccent else palette.primaryAccent.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            val spoken = if (submitted) {
                                item.contextSnippet.replace("___", item.options[item.correctIndex])
                            } else {
                                item.contextSnippet.replace("___", "hm")
                            }
                            onSpeakPhrase(spoken)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.primaryAccent.copy(alpha = 0.2f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Satz anhören",
                                    tint = palette.primaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = if (submitted) {
                                item.contextSnippet.replace("___", "【 ${item.options[item.correctIndex]} 】")
                            } else {
                                item.contextSnippet
                            },
                            style = if (isReading || item.contextSnippet.length > 400) MaterialTheme.typography.bodyMedium
                            else MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.imprintStageText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (isReading) {
                    Text(
                        text = item.promptDe,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    val sourceTitle = item.sourceResourceTitle
                    val sourceUrl = item.sourceResourceUrl
                    Text(
                        text = buildString {
                            if (!sourceTitle.isNullOrBlank() && !sourceUrl.isNullOrBlank()) {
                                append("Der Übungstext ist neu verfasst; die Quelle dient nur als Themenimpuls.")
                                item.sourceResourceAccessNote?.takeIf { it.isNotBlank() }?.let {
                                    append(" Zugriff: $it.")
                                }
                            } else {
                                append("Eigenständig erstellter Übungstext; keine externe Quelle verfügbar.")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    if (!sourceTitle.isNullOrBlank() && !sourceUrl.isNullOrBlank()) {
                        TextButton(onClick = { uriHandler.openUri(sourceUrl) }) {
                            Text("Themenquelle öffnen: $sourceTitle", maxLines = 1)
                        }
                    }
                }

                item.options.forEachIndexed { idx, opt ->
                    val isSelected = selectedOpt == idx
                    val isCorrect = idx == item.correctIndex
                    val borderCol = when {
                        submitted && isCorrect -> palette.tertiaryAccent
                        submitted && isSelected && !isCorrect -> palette.warningRed
                        isSelected -> palette.primaryAccent
                        else -> palette.borderStroke
                    }
                    val bgCol = when {
                        submitted && isCorrect -> palette.tertiaryAccent.copy(alpha = 0.15f)
                        submitted && isSelected && !isCorrect -> palette.warningRed.copy(alpha = 0.15f)
                        isSelected -> palette.primaryAccent.copy(alpha = 0.14f)
                        else -> palette.elevatedSurface.copy(alpha = 0.72f)
                    }
                    val optScale by animateFloatAsState(
                        targetValue = if (submitted && isCorrect) 1.02f else if (submitted && !isSelected) 0.98f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "probeOpt_$idx"
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(optScale)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !submitted) {
                                selectedOpt = idx
                                submitted = true
                                val elapsed = System.currentTimeMillis() - startTimeMs
                                onSubmitProbe(item, idx, elapsed, probeIdx == probes.lastIndex)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = bgCol,
                        border = BorderStroke(1.3.dp, borderCol)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (submitted && isCorrect) palette.tertiaryAccent
                                else if (submitted && isSelected) palette.warningRed
                                else palette.cardSurface,
                                border = BorderStroke(1.dp, borderCol),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = badges.getOrElse(idx) { "${idx + 1}" },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (submitted && (isCorrect || isSelected)) Color.White else palette.textPrimary
                                    )
                                }
                            }
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (submitted && isCorrect) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.tertiaryAccent, modifier = Modifier.size(20.dp))
                            } else if (submitted && isSelected && !isCorrect) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.warningRed, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = submitted,
                    enter = expandVertically(tween(340)) + fadeIn(tween(340)) + scaleIn(initialScale = 0.96f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (item.trapNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.goldAccent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = palette.goldAccent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Falle vermeiden: ${item.trapNote}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (probeIdx < probes.lastIndex) {
                                    probeIdx++
                                } else {
                                    onSectorDone()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("next_sector_btn")
                        ) {
                            val fg = contentColorOnAccent(palette.primaryAccent)
                            Text(
                                text = if (probeIdx < probes.lastIndex) "Nächster Impuls →" else "Weiter zum nächsten Schritt →",
                                color = fg,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmbeddedBlindListeningBeat(
    ex: PersonalizedExercise,
    isPlayingAudio: Boolean,
    isLoadingAudio: Boolean,
    fastNaturalRate: Boolean,
    engineBadge: String,
    audioErrorMessage: String?,
    onPlayDialogue: () -> Unit,
    onToggleSpeed: () -> Unit,
    onSpeakLine: (String) -> Unit,
    onSectorDone: () -> Unit
) {
    val palette = LocalVibePalette.current
    val compAnswers = remember(ex.id) { mutableStateMapOf<Int, Int>() }
    var manualUnlock by remember(ex.id) { mutableStateOf(false) }
    var showMotionRadar by remember(ex.id) { mutableStateOf(true) }
    val allAnswered = compAnswers.size >= ex.comprehensionTasks.size
    val unlocked = allAnswered || manualUnlock
    val badges = listOf("A", "B", "C", "D")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VisualSituationStoryboardBanner(
            illustrationRes = visualIllustrationResFor(sceneType = ex.visualSceneType, familyId = ex.scenarioFamilyId),
            sceneBadge = "${ex.difficulty} · BLIND-HÖREN",
            registerChip = ex.subRegister.substringBefore("(").trim(),
            goalSummary = ex.title,
            fullSceneNote = ex.learningObjective,
            isPlayingAudio = isPlayingAudio,
            isLoadingAudio = isLoadingAudio,
            fastRateLabel = if (fastNaturalRate) "1.15× Echt" else "0.96× Klar",
            ttsDisclosureShort = "$engineBadge · Mehrsprecher ohne Text hören",
            onTogglePlay = onPlayDialogue,
            onToggleSpeed = onToggleSpeed
        )

        // Visual Animated Acoustic/Scene Radar + Speaker Nodes
        if (ex.speakers.isNotEmpty() || isPlayingAudio) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE SZENEN-RADAR & SPRECHER",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.secondaryAccent
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { showMotionRadar = !showMotionRadar },
                            shape = RoundedCornerShape(99.dp),
                            color = palette.secondaryAccent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (showMotionRadar) "Kompakt" else "Radar zeigen",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.secondaryAccent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showMotionRadar) {
                        AnimatedVisualSceneHero(
                            sceneType = ex.visualSceneType,
                            isPlayingAudio = isPlayingAudio,
                            speakers = ex.speakers,
                            difficulty = ex.difficulty,
                            subRegister = ex.subRegister
                        )
                    }
                }
            }
        }

        if (!audioErrorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.warningRed.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.45f))
            ) {
                Text(
                    text = audioErrorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.warningRed,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        ex.comprehensionTasks.forEachIndexed { qIdx, task ->
            val chosen = compAnswers[qIdx]
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.borderStroke)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.primaryAccent.copy(alpha = 0.16f),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${qIdx + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryAccent
                                )
                            }
                        }
                        Text(
                            text = task.question,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    task.options.forEachIndexed { oIdx, opt ->
                        val isChosen = chosen == oIdx
                        val isRight = oIdx == task.correctIndex
                        val col = when {
                            chosen != null && isRight -> palette.tertiaryAccent
                            isChosen && !isRight -> palette.warningRed
                            else -> palette.borderStroke
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { compAnswers[qIdx] = oIdx },
                            shape = RoundedCornerShape(12.dp),
                            color = if (chosen != null && isRight) palette.tertiaryAccent.copy(alpha = 0.14f)
                            else if (isChosen) palette.warningRed.copy(alpha = 0.14f)
                            else palette.elevatedSurface.copy(alpha = 0.7f),
                            border = BorderStroke(1.2.dp, col)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (chosen != null && isRight) palette.tertiaryAccent
                                    else if (isChosen) palette.warningRed
                                    else palette.cardSurface,
                                    border = BorderStroke(1.dp, col),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = badges.getOrElse(oIdx) { "${oIdx + 1}" },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (chosen != null && (isRight || isChosen)) Color.White else palette.textPrimary
                                        )
                                    }
                                }
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!unlocked) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { manualUnlock = true },
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.2.dp, palette.goldAccent.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.goldAccent, modifier = Modifier.size(18.dp))
                        Text("Comic-Dialog & Reduktionen gesperrt", style = MaterialTheme.typography.labelMedium, color = palette.goldAccent)
                    }
                    Surface(shape = RoundedCornerShape(99.dp), color = palette.secondaryAccent.copy(alpha = 0.16f)) {
                        Text(
                            "Freischalten",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.secondaryAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        } else {
            InteractiveSpeechMorphStrip(reductions = ex.connectedSpeechReductions)
            VisualComicDialogueStage(
                turns = ex.transcriptTurns,
                onSpeakLine = onSpeakLine
            )
            SentenceShadowingDeck(
                turns = ex.transcriptTurns,
                onSpeakLine = onSpeakLine
            )
            Button(
                onClick = onSectorDone,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("next_sector_btn")
            ) {
                Text(
                    "Weiter zu Spontan-Reaktion →",
                    color = contentColorOnAccent(palette.primaryAccent),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
internal fun EmbeddedSpontaneousSpeakingBeat(
    ex: PersonalizedExercise,
    evalState: SpontaneousEvalUiState,
    onEvaluate: (String) -> Unit,
    onSpeakPhrase: (String) -> Unit,
    onSectorDone: () -> Unit,
    liveVoiceController: GeminiLiveVoiceController = rememberGeminiLiveVoiceController()
) {
    val palette = LocalVibePalette.current
    var draft by remember(ex.id) { mutableStateOf("") }
    var submitted by remember(ex.id) { mutableStateOf(false) }
    // 0 = Gemini Live Voice Roleplay (hands-free), 1 = Diktat & Phonem-Check, 2 = Schreiben
    var inputMode by remember(ex.id) { mutableIntStateOf(0) }
    val speechController = rememberGermanSpeechRecognizerController()

    androidx.compose.runtime.LaunchedEffect(speechController.liveTranscription, speechController.finalTranscription) {
        val st = speechController.finalTranscription.ifBlank { speechController.liveTranscription }
        if (st.isNotBlank()) {
            draft = st
        }
    }

    val hasLiveUserTurn = liveVoiceController.conversationTurns.any { it.isUser }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Illustrated Visual Comic Stage for Spontaneous Speaking Mission
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.imprintStageBg,
            border = BorderStroke(1.3.dp, palette.primaryAccent.copy(alpha = 0.55f))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                ) {
                    Image(
                        painter = painterResource(
                            id = visualIllustrationResFor(
                                sceneType = ex.visualSceneType,
                                familyId = ex.scenarioFamilyId
                            )
                        ),
                        contentDescription = ex.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        palette.imprintStageBg.copy(alpha = 0.22f),
                                        palette.imprintStageBg.copy(alpha = 0.72f),
                                        palette.imprintStageBg.copy(alpha = 0.98f)
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.primaryAccent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = contentColorOnAccent(palette.primaryAccent),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "SZENEN-ROLLENSPIEL · ${ex.difficulty}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = contentColorOnAccent(palette.primaryAccent)
                                )
                            }
                        }
                        Icon(
                            Icons.Rounded.VisibilityOff,
                            contentDescription = "Ohne Textvorlage",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = ex.speakingTask,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.imprintStageText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }

                // 2-Turn Visual Comic Speech Bubble (Partner Einwand + Speak Button)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.warningRed.copy(alpha = 0.22f),
                            border = BorderStroke(1.3.dp, palette.warningRed),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = palette.warningRed, modifier = Modifier.size(17.dp))
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp))
                                .clickable { onSpeakPhrase(ex.interactionTask) },
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
                            color = palette.warningRed.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "GEGENWIND-EINWAND · ANTIPPEN = HÖREN",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.warningRed
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Einwand anhören",
                                        tint = palette.warningRed,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = ex.interactionTask,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.imprintStageText
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
                            color = palette.tertiaryAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.tertiaryAccent.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.tertiaryAccent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Jetzt bist du dran · Direkt C1 reagieren",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.tertiaryAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // Clean 3-Mode Pill Switcher (Live Voice / Diktat-Check / Schreiben)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(99.dp))
                .background(palette.elevatedSurface.copy(alpha = 0.9f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple(0, "Live Voice", "spontaneous_mode_live"),
                Triple(1, "Diktat-Check", "spontaneous_mode_voice"),
                Triple(2, "Schreiben", "spontaneous_mode_keyboard")
            ).forEach { (idx, label, tag) ->
                val active = inputMode == idx
                val ico = when (idx) {
                    0 -> Icons.Rounded.GraphicEq
                    1 -> Icons.Rounded.Mic
                    else -> Icons.Rounded.Keyboard
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { inputMode = idx }
                        .testTag(tag),
                    color = if (active) palette.primaryAccent else Color.Transparent,
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            ico,
                            contentDescription = null,
                            tint = if (active) contentColorOnAccent(palette.primaryAccent) else palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (active) contentColorOnAccent(palette.primaryAccent) else palette.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (inputMode) {
            0 -> {
                // Full-duplex bidirectional Gemini Live Voice Roleplay + Automatic Phoneme Feedback
                LiveVoiceRoleplayDeck(
                    liveController = liveVoiceController,
                    scenarioContextHint = "${ex.speakingTask} Unerwarteter Einwand des Partners: ${ex.interactionTask}",
                    onSpeakWord = onSpeakPhrase
                )
                if (!submitted) {
                    Button(
                        onClick = { submitted = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasLiveUserTurn) palette.tertiaryAccent else palette.elevatedSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reveal_live_register_btn")
                    ) {
                        val btnFg = if (hasLiveUserTurn) Color.White else palette.textPrimary
                        Text(
                            text = if (hasLiveUserTurn) "✓ Gespräch auswerten & Muster-Register ansehen" else "Muster-Register & C1-Bausteine öffnen",
                            color = btnFg,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
            1 -> {
                // Focused Dictation + Phoneme Diagnostics (No duplicate text box below)
                GermanVoiceInputDeck(
                    speechController = speechController,
                    targetReferenceText = ex.acceptableAlternatives.firstOrNull()?.text ?: ex.understandableBaseline.userPhrase,
                    onSpeakWord = onSpeakPhrase,
                    onTranscriptionAccepted = { transcribedText ->
                        draft = transcribedText
                        submitted = true
                        onEvaluate(transcribedText)
                    }
                )
            }
            else -> {
                // Focused Keyboard Input
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Spontan auf Deutsch antworten (ohne Übersetzen)...") },
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("daily_spontaneous_input")
                        )

                        Button(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    submitted = true
                                    onEvaluate(draft)
                                }
                            },
                            enabled = draft.isNotBlank() && evalState !is SpontaneousEvalUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("daily_spontaneous_submit")
                        ) {
                            val fg = contentColorOnAccent(palette.primaryAccent)
                            if (evalState is SpontaneousEvalUiState.Loading) {
                                CircularProgressIndicator(color = fg, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("KI prüft Natürlichkeit...", color = fg)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Reaktion prüfen & Register-Regler öffnen", color = fg, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }

        when (evalState) {
            is SpontaneousEvalUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.warningRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.warningRed)
                ) {
                    Text(
                        text = evalState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warningRed,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                }
            }
            is SpontaneousEvalUiState.Success -> {
                val ev = evalState.evaluation
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.tertiaryAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, palette.tertiaryAccent)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "✓ NATÜRLICHKEIT ${ev.naturalnessPercent}% · ${ev.primaryErrorCategory.labelDe.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.tertiaryAccent
                        )
                        Text(ev.meaningFeedbackDe, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        Text(
                            text = "Tipp: ${ev.targetedRepetitionPromptDe}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent
                        )
                    }
                }
            }
            else -> Unit
        }

        AnimatedVisibility(
            visible = submitted,
            enter = expandVertically(tween(360)) + fadeIn(tween(340))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                InteractiveRegisterSpectrumDial(
                    baseline = ex.understandableBaseline,
                    alternatives = ex.acceptableAlternatives,
                    onSpeakPhrase = onSpeakPhrase
                )
                VisualChunkBlueprintBoard(
                    expressions = ex.usefulExpressions,
                    collocations = ex.vocabulary,
                    grammarPatterns = ex.grammarPatterns,
                    onSpeakChunk = onSpeakPhrase
                )
                Button(
                    onClick = onSectorDone,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("next_sector_btn")
                ) {
                    Text(
                        "Weiter zum nächsten Sektor →",
                        color = contentColorOnAccent(palette.primaryAccent),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
internal fun EmbeddedSrsVocabBurstBeat(
    beat: DailySessionBeat,
    onSpeakExpression: (String) -> Unit,
    onRateCard: (C1VocabCard, Int) -> Unit,
    onSectorDone: () -> Unit
) {
    val palette = LocalVibePalette.current
    val cards = beat.srsCards
    var idx by remember(beat.id) { mutableIntStateOf(0) }
    var flipped by remember(beat.id, idx) { mutableStateOf(false) }

    val item = cards.getOrNull(idx) ?: return
    val card = item.card
    val accent = pillarAccentColor(card.pillar)

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "srsCard3DFlip"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = card.pillar.shortLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${idx + 1}/${cards.size} · ${card.register.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = palette.tertiaryAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${item.retrievabilityPercent}% Abruf",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.tertiaryAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                VisualMemoryBatteryBar(
                    stabilityDays = item.state?.stabilityDays ?: 0.5f,
                    accent = accent
                )
            }
        }

        // Visual progress track across SRS burst deck
        if (cards.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (cIdx in cards.indices) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                when {
                                    cIdx < idx -> palette.tertiaryAccent
                                    cIdx == idx -> accent
                                    else -> palette.elevatedSurface
                                }
                            )
                    )
                }
            }
        }

        // Real 3D Y-Axis Flip Flashcard
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("srs_flashcard")
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * density
                }
                .clip(RoundedCornerShape(24.dp))
                .clickable { flipped = !flipped },
            shape = RoundedCornerShape(24.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f))
        ) {
            if (rotation <= 90f) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = palette.primaryAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onSpeakExpression(card.expression) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Anhören", tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                            Text(
                                text = card.expression,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Was bedeutet diese Wendung? Bilde einen eigenen Satz, bevor du die Karte aufdeckst.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.elevatedSurface
                        ) {
                            Text(
                                text = card.grammarTag,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                            Text("Tippen zum 3D-Wenden", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { rotationY = 180f }
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${card.grammarTag} · ${card.register.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.tertiaryAccent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "C1-AKTIV",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.tertiaryAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(card.expression, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    Text(card.meaningEn, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    if (card.visualHint.isNotBlank()) {
                        Text("Muster: ${card.visualHint}", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    }
                    Text("↓ IM KONTEXT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.imprintStageBg,
                        border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSpeakExpression(card.exampleDe) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.secondaryAccent.copy(alpha = 0.2f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Beispiel anhören", tint = palette.secondaryAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "BEISPIEL (ANTIPPEN = HÖREN)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondaryAccent
                                )
                                Text("„${card.exampleDe}“", style = DsReadingBody.copy(fontSize = 15.sp, lineHeight = 24.sp), color = palette.imprintStageText)
                            }
                        }
                    }

                    Text("↓ DARAUF ACHTEN", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.warningRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = palette.warningRed, modifier = Modifier.size(17.dp))
                            Text(card.trapWarning, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                    }
                }
            }
        }

        if (!flipped) {
            Button(
                onClick = { flipped = true },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Aufdecken", color = contentColorOnAccent(palette.primaryAccent), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Wie gut konntest du dich erinnern?", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                listOf(listOf("Nochmal" to 1, "Schwer" to 2), listOf("Gut" to 3, "Sicher" to 4)).forEach { choices ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        choices.forEach { (label, quality) ->
                            Button(
                                onClick = {
                                    onRateCard(card, quality)
                                    if (idx < cards.lastIndex) idx++ else onSectorDone()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.elevatedSurface, contentColor = palette.textPrimary),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                            ) {
                                Text("$quality · $label", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}
