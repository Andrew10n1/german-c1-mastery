package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.ui.ds.DsShape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.example.data.settings.contentDataStore
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.GermanPhonemeAnalyzer
import com.example.audio.GermanSpeechRecognizerController
import com.example.audio.SpeechDurationSource
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.theme.contentColorOnAccent
import kotlin.math.abs
import kotlin.math.sin

/**
 * Animated Real-Time Live Microphone Waveform Visualizer.
 * Displays 18 dynamic audio frequency bars driven by microphone decibel amplitude (rmsLevel).
 */
@Composable
fun LiveMicrophoneWaveformCanvas(
    isListening: Boolean,
    rmsLevel: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    // 28 Nov 2026 (completion run, worker A): the idle phase loop is
    // decorative motion, so it holds a static phase under reduced motion
    // (same pattern as DsSkeletonBox: static fallback, no infinite
    // transition). The bars still follow the live rmsLevel while listening —
    // that is data, not decoration — and hold a static breathing line idle.
    val reducedMotion = LocalReducedMotion.current
    val phase = if (reducedMotion) {
        0f
    } else {
        val inf = rememberInfiniteTransition(label = "micWaveInf")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 6.283f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isListening) 650 else 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "micPhase"
        ).value
    }

    Canvas(modifier = modifier.fillMaxWidth().height(56.dp)) {
        val barCount = 22
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.46f).coerceIn(3f, 9f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            // Per-bar envelope keeps the silhouette organic, not a straight sine.
            val envelope = 0.55f + 0.45f * sin(i * 1.7f)
            val wave = sin(phase + i * 0.45f)
            val baseAmp = if (isListening) {
                0.22f + (rmsLevel * 0.70f) * abs(wave) * envelope
            } else {
                // Idle: a slow breathing line, clearly "ready", not "recording".
                0.10f + 0.05f * (sin(phase * 0.6f + i * 0.8f) + 1f) / 2f
            }
            val barHeight = (size.height * baseAmp.coerceIn(0.06f, 0.95f))
            val x = i * spacing + spacing / 2f
            val yStart = centerY - barHeight / 2f
            val yEnd = centerY + barHeight / 2f

            drawLine(
                color = if (isListening) accentColor else accentColor.copy(alpha = 0.30f),
                start = Offset(x, yStart),
                end = Offset(x, yEnd),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
        // Center guide: the "rest line" both halves mirror around.
        drawLine(
            color = accentColor.copy(alpha = 0.12f),
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 1.dp.toPx()
        )
    }
}

/**
 * State-of-the-Art German Voice Input Deck:
 * Integrates speech-to-text, live waveform feedback, real-time WPM,
 * German filler-word detection (ähm/halt/sozusagen), and prosody scoring.
 */
@Composable
private fun VoiceInputPhonemeSection(
    speechController: GermanSpeechRecognizerController,
    targetReferenceText: String?,
    onSpeakWord: ((String) -> Unit)?
) {
            // Automatic Phoneme-Level Pronunciation Diagnostics (ch [ç/x], ü/ö, r/-er, sp/st)
            val phonemeSource = speechController.finalTranscription.ifBlank { "" }
            val phonemeReport = remember(phonemeSource, speechController.prosodyMetrics, targetReferenceText) {
                if (phonemeSource.isNotBlank()) {
                    GermanPhonemeAnalyzer.analyzeTranscriptAndAudio(
                        transcript = phonemeSource,
                        targetReference = targetReferenceText,
                        durationSecOverride = speechController.prosodyMetrics?.durationSeconds
                    )
                } else null
            }
            AnimatedVisibility(
                visible = phonemeReport != null,
                enter = expandVertically(tween(260)) + fadeIn(tween(220))
            ) {
                phonemeReport?.let { report ->
                    PhonemeFeedbackVisualCard(
                        report = report,
                        onSpeakWord = { word -> onSpeakWord?.invoke(word) }
                    )
                }
            }
}

@Composable
private fun VoiceInputControlsRow(
    speechController: GermanSpeechRecognizerController,
    palette: VibePalette,
    pulseScale: Float,
    onTranscriptionAccepted: (String) -> Unit,
    onMicToggle: () -> Unit
) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mic Button with animated pulse when recording
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(56.dp)
                ) {
                    if (speechController.isListening) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(palette.primaryAccent.copy(alpha = 0.28f))
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .clickable { onMicToggle() }
                            .testTag("mic_record_toggle_btn"),
                        shape = CircleShape,
                        color = if (speechController.isListening) palette.warningRed else palette.primaryAccent
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = if (speechController.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (speechController.isListening) "Stopp" else "Aufnahme starten",
                                tint = contentColorOnAccent(if (speechController.isListening) palette.warningRed else palette.primaryAccent),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Accept & Analyze Button
                val hasText = speechController.finalTranscription.isNotBlank() || speechController.liveTranscription.isNotBlank()
                Button(
                    onClick = {
                        val text = speechController.finalTranscription.ifBlank { speechController.liveTranscription }
                        if (text.isNotBlank()) {
                            onTranscriptionAccepted(text)
                        }
                    },
                    enabled = hasText && !speechController.isListening,
                    shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("apply_transcription_btn")
                ) {
                    val fg = contentColorOnAccent(palette.primaryAccent)
                    // Decorative icon: the "Antwort analysieren" label next
                    // to it carries the meaning, so the icon stays
                    // undescribed (28 Nov 2026, worker A).
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (speechController.isListening) "Sprechen..." else "Antwort analysieren",
                        color = fg,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
}

@Composable
fun GermanVoiceInputDeck(
    speechController: GermanSpeechRecognizerController,
    onTranscriptionAccepted: (String) -> Unit,
    targetReferenceText: String? = null,
    onSpeakWord: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val context = LocalContext.current
    var consentSnapshot by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        consentSnapshot = context.applicationContext.contentDataStore.data
            .first()[com.example.data.settings.ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
    }
    var hasRecordPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRecordPermission = granted
        if (granted) {
            speechController.startListening()
        }
    }

    // 28 Nov 2026 (completion run, worker A): the recording pulse ring is
    // decorative motion, so it holds a static scale under reduced motion
    // (same pattern as DsSkeletonBox). The red/listening state itself is
    // unchanged — only the 800 ms scale loop stops.
    val reducedMotion = LocalReducedMotion.current
    val pulseScale = if (reducedMotion) {
        1f
    } else {
        val inf = rememberInfiniteTransition(label = "pulseRing")
        inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.28f,
            animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "micScale"
        ).value
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("german_voice_input_deck"),
        shape = RoundedCornerShape(palette.visualStyle.heroRadiusDp.dp),
        color = palette.imprintStageBg,
        border = BorderStroke(
            width = if (speechController.isListening) 1.8.dp else 1.dp,
            color = if (speechController.isListening) palette.primaryAccent else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Status + Listening Mode Label
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (speechController.isListening) palette.warningRed else palette.tertiaryAccent)
                    )
                    Text(
                        text = if (speechController.isListening) "MIKROFON AKTIV · SPRACHE WIRD ERKANNT" else "DEUTSCH SPRACH-INPUT (C1)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (speechController.isListening) palette.warningRed else palette.imprintStageSubtext
                    )
                }

                Surface(
                    shape = DsShape.pill,
                    color = palette.secondaryAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "de-DE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.secondaryAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Real-time live audio waveform canvas
            LiveMicrophoneWaveformCanvas(
                isListening = speechController.isListening,
                rmsLevel = speechController.rmsLevel,
                accentColor = palette.primaryAccent
            )

            // Transcription text preview (live updates while speaking)
            Surface(
                shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
                color = palette.imprintStageSurface,
                border = BorderStroke(1.dp, palette.borderStroke.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val displayCaption = when {
                        speechController.isListening && speechController.liveTranscription.isBlank() -> "Ich höre zu... Jetzt auf Deutsch sprechen."
                        speechController.liveTranscription.isNotBlank() -> speechController.liveTranscription
                        speechController.finalTranscription.isNotBlank() -> speechController.finalTranscription
                        else -> "Tippe auf das Mikrofon, um deine C1-Antwort frei einzusprechen."
                    }
                    Text(
                        text = displayCaption,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (speechController.isListening) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (speechController.isListening) palette.primaryAccent else palette.imprintStageText
                    )
                }
            }

            // Error display if speech recognition encounters an issue
            speechController.errorMessage?.let { error ->
                Text(
                    text = "Hinweis: $error",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.warningRed
                )
            }

            // Prosody & Fluency Telemetry Metrics Card (WPM, Fillers, Flow)
            speechController.prosodyMetrics?.let { metrics ->
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                    color = palette.elevatedSurface,
                    border = BorderStroke(1.2.dp, palette.secondaryAccent.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Decorative icon: the "SPRECHFLUSS & PROSODIE"
                                // label next to it carries the meaning, so the
                                // icon stays undescribed (28 Nov 2026, worker A).
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "SPRECHFLUSS & PROSODIE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondaryAccent
                                )
                            }
                            Text(
                                text = metrics.flowScorePercent?.let { "$it% C1 Flow" } ?: "Tempo nicht bewertet",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if ((metrics.flowScorePercent ?: 0) >= 80) palette.tertiaryAccent else palette.goldAccent
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
                                color = palette.imprintStageBg,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        if (metrics.durationSource == SpeechDurationSource.MEASURED_SPEECH_BOUNDARIES) {
                                            "${metrics.wordsPerMinute}"
                                        } else {
                                            "—"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.imprintStageText
                                    )
                                    Text("WPM (Tempo)", style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
                                color = palette.imprintStageBg,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    val fillerCol = if (metrics.fillerWordCount == 0) palette.tertiaryAccent else palette.warningRed
                                    Text("${metrics.fillerWordCount}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = fillerCol)
                                    Text("Füllwörter", style = MaterialTheme.typography.labelSmall, color = palette.imprintStageSubtext)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
                                color = palette.imprintStageBg,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        metrics.durationSeconds?.let { "%.1fs".format(it) }
                                            ?: metrics.estimatedDurationSeconds?.let { "~%.1fs".format(it) }
                                            ?: "—",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.imprintStageText
                                    )
                                    Text(
                                        if (metrics.durationSource == SpeechDurationSource.ESTIMATED_FROM_TRANSCRIPT) "geschätzt" else "Dauer",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.imprintStageSubtext
                                    )
                                }
                            }
                        }

                        Text(
                            text = metrics.summaryFeedbackDe,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            VoiceInputPhonemeSection(
                speechController = speechController,
                targetReferenceText = targetReferenceText,
                onSpeakWord = onSpeakWord
            )

            // Controls: Big Microphone Button + Submit Button
            VoiceInputControlsRow(
                speechController = speechController,
                palette = palette,
                pulseScale = pulseScale,
                onTranscriptionAccepted = onTranscriptionAccepted,
                onMicToggle = {
                    if (speechController.isListening) {
                        speechController.stopListening()
                    } else {
                        if (hasRecordPermission) {
                            speechController.startListening()
                        } else if (consentSnapshot) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            // §38: explicit consent required first; grant it in Profile → Datenschutz.
                            android.widget.Toast.makeText(
                                context,
                                "Bitte zuerst in Profil → Datenschutz der Sprachaufnahme zustimmen.",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )
        }
    }
}
