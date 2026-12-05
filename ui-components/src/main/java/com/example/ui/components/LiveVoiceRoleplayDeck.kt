package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import com.example.ui.ds.DialogText
import com.example.ui.ds.ImmersiveDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.ui.ds.DsShape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.datastore.preferences.core.edit
import com.example.data.settings.contentDataStore
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.audio.GeminiLiveVoiceController
import com.example.audio.LiveConnectionState
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.theme.contentColorOnAccent

/**
 * Clean, Breathable Bidirectional Gemini Live Voice Roleplay Stage:
 * - Full-duplex audio conversation with zero manual "tap analyze" button
 * - Live dual waveform + streaming transcripts (Partner vs. Du)
 * - Instant interruption / barge-in practice
 * - Automatic phoneme-level German pronunciation diagnostics below each spoken turn
 */
@Composable
private fun LiveVoiceConsentDialog(
    onDismiss: () -> Unit,
    onConsent: () -> Unit
) {
        // Immersive dialog (4 Dec 2026, worker 4, UNCOMPILED). Texts, buttons and callbacks unchanged.
        ImmersiveDialog(
            title = "Sprachaufnahme (§38)",
            onDismiss = onDismiss,
            tag = "live_voice_consent_dialog",
            confirmText = "Zustimmen",
            onConfirm = onConsent,
            dismissText = "Nicht jetzt"
        ) {
            // 29 Nov 2026 (privacy review, item 9): the dialog discloses that Live streams microphone audio
            // to Google Gemini Live for the whole session. Wording kept verbatim.
            DialogText(
                        "Für Sprechübungen nutzt die App das Mikrofon. Im Live-Gespräch wird deine Stimme " +
                            "in Echtzeit an Google Gemini Live übertragen, damit die KI antworten kann — " +
                            "nur während des Gesprächs. Aufnahmen werden nur nach deiner " +
                            "Einstellung (Profil → „Sprachaufnahmen lokal speichern“) lokal behalten. " +
                            "Du kannst die Zustimmung jederzeit in den Einstellungen widerrufen."
            )
        }
}

@Composable
private fun LiveVoiceTranscriptSurface(
    palette: VibePalette,
    isLive: Boolean,
    liveController: GeminiLiveVoiceController,
    scenarioContextHint: String?
) {
    val persona = liveController.activePersona
    val lastTurn = liveController.conversationTurns.lastOrNull()
    LiveOrbStage(
        caption = "${persona.speakerName} \u00B7 ${persona.roleDe}",
        status = when {
            liveController.isPartnerSpeaking -> "Partner spricht"
            liveController.isUserSpeaking -> "Du sprichst"
            isLive -> "Bereit"
            else -> "Tippe Start"
        },
        bigLine = when {
            liveController.livePartnerTranscript.isNotBlank() -> liveController.livePartnerTranscript
            liveController.liveUserTranscript.isNotBlank() -> liveController.liveUserTranscript
            lastTurn != null -> lastTurn.textDe
            else -> scenarioContextHint ?: persona.scenarioHookDe
        },
        level = (if (liveController.isPartnerSpeaking) liveController.partnerRmsLevel else liveController.userRmsLevel),
        isLive = isLive
    )
}

@Composable
private fun LiveMicDeniedCard(
    palette: VibePalette,
    onRetryPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.elevatedSurface,
                        border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Mikrofon-Zugriff abgelehnt. Sprechübungen brauchen das Mikrofon. " +
                                    "Erlaube den Zugriff erneut oder in den Android-Einstellungen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.warningRed,
                                modifier = Modifier.testTag("live_mic_denied_text")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                com.example.ui.ds.AppButton(
                                    text = "Erneut versuchen",
                                    onClick = { onRetryPermission() },
                                    style = com.example.ui.ds.AppButtonStyle.Tertiary,
                                    tag = "live_mic_retry_btn",
                                    fullWidth = false
                                )
                                com.example.ui.ds.AppButton(
                                    text = "Einstellungen öffnen",
                                    onClick = onOpenSettings,
                                    style = com.example.ui.ds.AppButtonStyle.Tertiary,
                                    tag = "live_mic_settings_btn",
                                    fullWidth = false
                                )
                            }
                        }
                    }
}

@Composable
private fun LiveVoiceControlsRow(
    palette: VibePalette,
    isLive: Boolean,
    isConnecting: Boolean,
    orbScale: Float,
    liveController: GeminiLiveVoiceController,
    onPrimaryClick: () -> Unit
) {
    if (!isLive && !isConnecting) {
        // Lane N: one dominant ember orb, no label slab. The mic icon says it.
        // Palette B voice orb: lavender core, violet, blue falloff to transparent.
        val pb = com.example.ui.ds.PaletteB
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(pb.AccentVioletLight)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onPrimaryClick)
                    .testTag("live_voice_toggle_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Mic,
                    contentDescription = "Live-Gespräch starten",
                    tint = pb.BgBase,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        return
    }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ink = com.example.ui.ds.PaletteB.BgBase
                    com.example.ui.ds.DsButton(
                        text = when {
                            isConnecting -> "Verbinde..."
                            isLive -> "Gespräch beenden"
                            else -> "Live-Gespräch starten"
                        },
                        onClick = onPrimaryClick,
                        tone = if (isLive) com.example.ui.ds.DsButtonTone.Secondary else com.example.ui.ds.DsButtonTone.Primary,
                        tag = "live_voice_toggle_btn",
                        leadingIcon = {
                            when {
                                isConnecting -> CircularProgressIndicator(color = ink, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                isLive -> Icon(Icons.Rounded.CallEnd, contentDescription = "Beenden", tint = com.example.ui.ds.DaylightColors.Ivory, modifier = Modifier.size(18.dp))
                                else -> Icon(Icons.Rounded.Mic, contentDescription = "Live-Gespräch starten", tint = ink, modifier = Modifier.size(18.dp))
                            }
                        }
                    )

                    if (isLive) {
                        com.example.ui.ds.DsButton(
                            text = if (liveController.isPartnerSpeaking) "Einfallen!" else "Einwand",
                            onClick = {
                                if (liveController.isPartnerSpeaking) {
                                    liveController.triggerUserBargeIn()
                                } else {
                                    liveController.triggerPartnerInterruptionChallenge()
                                }
                            },
                            tone = com.example.ui.ds.DsButtonTone.Secondary,
                            tag = "live_interrupt_btn",
                            leadingIcon = {
                                Icon(
                                    imageVector = if (liveController.isPartnerSpeaking) Icons.Rounded.PanTool else Icons.Rounded.Bolt,
                                    contentDescription = "Unterbrechen üben",
                                    tint = com.example.ui.ds.PaletteB.AccentVioletLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
}

@Composable
fun LiveVoiceRoleplayDeck(
    liveController: GeminiLiveVoiceController,
    scenarioContextHint: String? = null,
    onSpeakWord: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var voiceConsent by remember {
        mutableStateOf(false)
    }
    LaunchedEffect(Unit) {
        val savedPrefs = context.applicationContext.contentDataStore.data.first()
        voiceConsent = savedPrefs[com.example.data.settings.ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
        // 2 Dec 2026 (Instinct): the Profil toggle "Aufnahmen lokal speichern" is
        // the single source of truth; the deck switch below reads and writes it.
        liveController.updateSpeakingRecordingConsent(
            savedPrefs[com.example.data.settings.ContentPrefs.SAVE_RECORDINGS_LOCALLY] ?: true
        )
    }
    var showConsentDialog by remember { mutableStateOf(false) }
    // 29 Nov 2026 (consent gate backstop): the controller refuses to connect
    // when the consent setting is off — e.g. revoked in Profile after this
    // screen read it, or the cached voiceConsent above is stale. Show the
    // consent dialog instead of failing silently.
    LaunchedEffect(liveController.liveConsentRequired) {
        if (liveController.liveConsentRequired) {
            showConsentDialog = true
            liveController.clearLiveConsentRequired()
        }
    }

    // Denial handling (30 Nov 2026, Instinct): after a denial the request
    // button alone is a dead end — Android stops showing the dialog once the
    // learner picks „Nicht erneut fragen“. Track the denial and offer an
    // honest way out: retry, or open the app's system settings.
    var micPermDenied by remember { mutableStateOf(false) }
    // Returning from the system settings does not re-run the launcher: re-read
    // the grant on resume so a permission enabled there unlocks the deck.
    val lifecycleOwner: androidx.lifecycle.LifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                hasMicPerm = granted
                if (granted) micPermDenied = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPerm = granted
        micPermDenied = !granted
        if (granted) {
            liveController.startLiveRoleplay(
                persona = liveController.activePersona,
                customContextPrompt = scenarioContextHint
            )
        }
    }

    val isLive = liveController.connectionState == LiveConnectionState.LIVE
    val isConnecting = liveController.connectionState == LiveConnectionState.CONNECTING

    val inf = rememberInfiniteTransition(label = "liveOrb")
    val orbScale = inf.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orbPulse"
    ).value

    if (showConsentDialog) {
        LiveVoiceConsentDialog(
            onDismiss = { showConsentDialog = false },
            onConsent = {
                voiceConsent = true
                showConsentDialog = false
                scope.launch {
                    // 29 Nov 2026 (consent gate): persist consent BEFORE
                    // starting anything — the controller re-reads this key
                    // before connecting, so the write must land first or
                    // the gate refuses the start.
                    context.applicationContext.contentDataStore.edit {
                        it[com.example.data.settings.ContentPrefs.VOICE_RECORDING_CONSENT] = true
                    }
                    permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_voice_roleplay_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
            // Lane N: no box in a box. Idle is just the orb on the canvas; the stage
            // surface only appears while a session is running.
            color = if (isLive || isConnecting) palette.imprintStageBg else androidx.compose.ui.graphics.Color.Transparent,
            border = if (isLive || isConnecting) BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.6f)) else null
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLive || isConnecting || liveController.connectionState == LiveConnectionState.ERROR || liveController.interruptionCount > 0) {
                // Header: Live Status + Interruption counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    when (liveController.connectionState) {
                                        LiveConnectionState.ERROR -> com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.4f)
                                        else -> com.example.ui.ds.PaletteB.AccentVioletLight
                                    }
                                )
                        )
                        Text(
                            text = when (liveController.connectionState) {
                                LiveConnectionState.LIVE -> "LIVE-GESPRÄCH · ECHTZEIT-AUDIO"
                                LiveConnectionState.CONNECTING -> "VERBINDE LIVE-PARTNER..."
                                LiveConnectionState.ERROR -> "VERBINDUNG PAUSIERT"
                                LiveConnectionState.IDLE -> "GEMINI LIVE · ECHTZEIT-ROLLENSPIEL"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = com.example.ui.ds.DaylightColors.Ivory.copy(alpha = 0.8f)
                        )
                    }

                    if (liveController.interruptionCount > 0) {
                        Surface(
                            shape = DsShape.pill,
                            color = com.example.ui.ds.PaletteB.ElevatedSurface
                        ) {
                            Text(
                                text = "${liveController.interruptionCount}× Einwand",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = com.example.ui.ds.DaylightColors.Ivory,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Aufnahmen lokal behalten",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.imprintStageText
                        )
                    }
                    Switch(
                        colors = androidx.compose.material3.SwitchDefaults.colors(
                            checkedThumbColor = com.example.ui.ds.PaletteB.BgBase,
                            checkedTrackColor = com.example.ui.ds.PaletteB.AccentVioletLight,
                            checkedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                            uncheckedThumbColor = com.example.ui.ds.DaylightColors.Ivory,
                            uncheckedTrackColor = com.example.ui.ds.PaletteB.ElevatedSurface,
                            uncheckedBorderColor = androidx.compose.ui.graphics.Color.Transparent
                        ),
                        checked = liveController.keepSpeakingRecordings,
                        onCheckedChange = { enabled ->
                            liveController.updateSpeakingRecordingConsent(enabled)
                            scope.launch {
                                context.applicationContext.contentDataStore.edit {
                                    it[com.example.data.settings.ContentPrefs.SAVE_RECORDINGS_LOCALLY] = enabled
                                }
                            }
                        }
                    )
                }

                }

                // Active Persona Hook + Live Dual-Waveform Visualizer
                if (isLive || isConnecting || liveController.conversationTurns.isNotEmpty()) {
                    LiveVoiceTranscriptSurface(
                        palette = palette,
                        isLive = isLive,
                        liveController = liveController,
                        scenarioContextHint = scenarioContextHint
                    )
                }

                // Surface direct Gemini API errors to the learner.
                liveController.errorMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                        color = palette.warningRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.warningRed,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }

                if (micPermDenied && !hasMicPerm) {
                    LiveMicDeniedCard(
                        palette = palette,
                        onRetryPermission = {
                            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onOpenSettings = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(intent) }
                        }
                    )
                }

                // Primary Controls: Single 1-tap Live Voice Button + Interruption Practice
                LiveVoiceControlsRow(
                    palette = palette,
                    isLive = isLive,
                    isConnecting = isConnecting,
                    orbScale = orbScale,
                    liveController = liveController,
                    onPrimaryClick = {
                        when {
                            isLive || isConnecting -> liveController.stopSession()
                            // 29 Nov 2026 (consent gate): consent is checked
                            // BEFORE mic permission — at 1c4f402 the hasMicPerm
                            // branch came first, so Live started without
                            // consent whenever Android permission was already
                            // granted.
                            !voiceConsent -> showConsentDialog = true
                            hasMicPerm -> liveController.startLiveRoleplay(
                                persona = liveController.activePersona,
                                customContextPrompt = scenarioContextHint
                            )
                            else -> permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                )
            }
        }

        // Automatic Phoneme-Level Pronunciation Diagnostics after each spoken turn
        AnimatedVisibility(
            visible = liveController.latestPhonemeReport != null,
            enter = expandVertically(tween(300)) + fadeIn(tween(260))
        ) {
            liveController.latestPhonemeReport?.let { report ->
                PhonemeFeedbackVisualCard(
                    report = report,
                    isCloudAnalyzing = liveController.isAnalyzingCloudPhonemes,
                    onSpeakWord = onSpeakWord
                )
            }
        }
    }
}

/**
 * Sprechen stage (4 Dec 2026, worker 4, UNCOMPILED; was Lane J flat stage). Orb with three level-reactive
 * rings in the Sprechen rose hue (no gold/amber), glass status chip, 28sp serif line. Signature and tag live_orb unchanged.
 */
@Composable
fun LiveOrbStage(
    caption: String,
    status: String,
    bigLine: String,
    level: Float,
    isLive: Boolean,
    modifier: Modifier = Modifier,
    onRepeat: (() -> Unit)? = null,
    onSkip: (() -> Unit)? = null
) {
    val accent = com.example.ui.ds.SkillAccent.Sprechen
    val lv = level.coerceIn(0f, 1f)
    var elapsedSec by remember { mutableStateOf(0) }
    LaunchedEffect(isLive) {
        elapsedSec = 0
        while (isLive) {
            kotlinx.coroutines.delay(1000)
            elapsedSec += 1
        }
    }
    val clock = "%d:%02d".format(elapsedSec / 60, elapsedSec % 60)
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = caption.uppercase(),
            style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 1.sp, fontSize = 13.sp),
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        // Status line: small level meter plus "<status> · <time>". No orb (restraint pass).
        Row(
            modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .background(com.example.ui.ds.Immersive.Glass, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.height(18.dp).testTag("live_orb"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val weights = floatArrayOf(0.45f, 0.8f, 1f, 0.7f, 0.5f)
                for (k in 0 until 5) {
                    val h = if (isLive) (4f + 14f * lv * weights[k]).coerceAtMost(18f) else 4f
                    Box(
                        Modifier
                            .width(3.dp)
                            .height(h.dp)
                            .background(androidx.compose.ui.graphics.Color.White.copy(alpha = if (isLive) 0.92f else 0.4f), androidx.compose.foundation.shape.RoundedCornerShape(2.dp))
                    )
                }
            }
            Text(
                text = if (isLive) "$status \u00B7 $clock" else status,
                style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp),
                color = androidx.compose.ui.graphics.Color.White
            )
        }
        Text(
            text = bigLine,
            style = com.example.ui.ds.daylightSerif(28.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, lineHeight = 34.sp),
            color = androidx.compose.ui.graphics.Color.White,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
        )
        if (onRepeat != null || onSkip != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onRepeat != null) {
                    Text(
                        text = "Nochmal hören",
                        style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp),
                        color = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onRepeat)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .testTag("live_repeat_btn")
                    )
                }
                if (onSkip != null) {
                    Text(
                        text = "Überspringen",
                        style = com.example.ui.ds.DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp),
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onSkip)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .testTag("live_skip_btn")
                    )
                }
            }
        }
    }
}
