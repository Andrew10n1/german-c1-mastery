package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.StudioRetellAudio
import com.example.audio.studioRetellTranscript
import com.example.data.curriculum.HoerbuchLoader
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

private const val STUDIO_CLIP = "kafka_strafkolonie_s01_04"
private const val STUDIO_SENTENCE = 1
private val Ink = Color(0xFFFDF7F1)
private val Muted = Color(0xFFC1BAC3)
private val Teal = Color(0xFF92DFD2)
private val Coral = Color(0xFFF08B75)
private val Backdrop = Color(0xFF0B0B10)
private val Card = Color(0xFF191820)
private val AudioCard = Color(0xFF192421)
private val Stroke = Color(0xFF493F4A)
private val AudioStroke = Color(0xFF55736D)

private data class StudioTake(val number: Int, val file: File)

@Composable
fun StudioRetellScreen(onBack: () -> Unit, consent: Boolean, onConsent: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val library by produceState<com.example.data.curriculum.HoerbuchLibrary?>(null) {
        value = withContext(Dispatchers.IO) { HoerbuchLoader.load(context) }
    }
    val clip = library?.clips?.firstOrNull { it.id == STUDIO_CLIP }
    val sentence = clip?.sentences?.getOrNull(STUDIO_SENTENCE)
    val work = clip?.let { library?.work(it.workId) }
    val audio = remember(context) { StudioRetellAudio(context) }
    val source = remember(context) { HoerbuchPlayer(context) }
    var sourcePlaying by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var playId by remember { mutableStateOf<Int?>(null) }
    var showText by remember { mutableStateOf(false) }
    var modelReady by remember { mutableStateOf<Boolean?>(null) }
    val takes = remember { mutableStateListOf<StudioTake>() }
    val text = remember { mutableStateMapOf<Int, String?>() }
    var nextNumber by remember { mutableIntStateOf(1) }
    var error by remember { mutableStateOf<String?>(null) }

    fun stopAllPlayback() {
        source.pause()
        source.clearSegment()
        sourcePlaying = false
        audio.stopPlayback()
        playId = null
    }

    fun finishRecording() {
        val file = audio.finish()
        recording = false
        if (file == null) {
            error = "Die Aufnahme hat nicht geklappt. Versuch es noch einmal."
            return
        }
        if (takes.size == 2) {
            val old = takes.removeAt(0)
            audio.discard(old.file)
            text.remove(old.number)
        }
        takes.add(StudioTake(nextNumber++, file))
    }

    fun startRecording() {
        if (!consent || recording) return
        stopAllPlayback()
        error = null
        recording = audio.start()
        if (!recording) error = "Das Mikrofon konnte nicht gestartet werden."
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) startRecording() else error = "Ohne Mikrofon-Berechtigung ist keine Aufnahme möglich."
    }
    DisposableEffect(lifecycle, audio, source) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                audio.cancelCapture()
                recording = false
                showText = false
                stopAllPlayback()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            source.release()
            audio.close()
        }
    }
    LaunchedEffect(consent) {
        if (!consent) {
            recording = false
            showText = false
            stopAllPlayback()
            audio.close()
            takes.clear()
            text.clear()
            nextNumber = 1
        }
    }
    LaunchedEffect(recording) {
        if (recording) {
            delay(90_000)
            finishRecording()
        }
    }
    LaunchedEffect(sourcePlaying) {
        while (sourcePlaying) {
            delay(60)
            if (source.tickSegment() || !source.isPlaying()) sourcePlaying = false
        }
    }
    val visibleTakes = takes.toList()
    LaunchedEffect(showText, visibleTakes, recording, consent) {
        if (!showText || recording || !consent) return@LaunchedEffect
        modelReady = withContext(Dispatchers.IO) { PodcastLocalAsrRepository(context).modelReady }
        if (modelReady == true) {
            for (take in visibleTakes) {
                if (!text.containsKey(take.number)) {
                    val result = studioRetellTranscript(context, take.file)
                    if (takes.any { it.number == take.number }) text[take.number] = result
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Backdrop).systemBarsPadding().padding(horizontal = 20.dp).testTag("studio_retell")) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(48.dp).clip(CircleShape).semantics { contentDescription = "Zurück" }
                .clickable(role = Role.Button, onClick = onBack), contentAlignment = Alignment.Center) {
                Text("‹", color = Muted, fontSize = 28.sp)
            }
            RetellLabel("STUDIO / NACHERZÄHLEN")
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (clip == null || work == null || sentence == null) {
                Text(if (library == null) "Hörstelle wird geladen …" else "Diese Hörstelle ist in diesem Build nicht verfügbar.", color = Ink)
            } else {
                val start = (sentence.startMs + 500) / 1000
                val end = (sentence.endMs + 500) / 1000
                val sourceTime = "${start / 60}:${(start % 60).toString().padStart(2, '0')} bis ${end / 60}:${(end % 60).toString().padStart(2, '0')} im Clip"
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(AudioCard)
                    .border(1.dp, AudioStroke, RoundedCornerShape(18.dp))) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.studio_kafka_archive), "Archivporträt von Franz Kafka",
                            Modifier.fillMaxWidth(.41f).height(174.dp), contentScale = ContentScale.Crop)
                        Column(Modifier.weight(1f).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            RetellLabel("HÖRSTELLE · ${work.author.uppercase()}", Teal)
                            Text(work.title, style = daylightSerif(25.sp), color = Ink)
                            Text("${clip.reader} · LibriVox", fontSize = 11.sp, color = Muted)
                            RetellControl(Modifier.fillMaxWidth().testTag("studio_retell_source"),
                                if (sourcePlaying) "Pause" else "Stelle anhören", sourceTime,
                                if (sourcePlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                selected = true, enabled = !recording) {
                                val wasPlaying = sourcePlaying
                                stopAllPlayback()
                                if (!wasPlaying) {
                                    error = null
                                    val loaded = source.loaded || source.load("${HoerbuchLoader.DIR}/${clip.audioFile}")
                                    sourcePlaying = loaded && source.playSegment(sentence.startMs, sentence.endMs)
                                    if (!sourcePlaying) error = "Die Hörstelle ließ sich nicht abspielen."
                                }
                            }
                        }
                    }
                    Text("Kafka, um 1923 · Fotograf unbekannt · Wikimedia Commons, gemeinfrei", modifier = Modifier.padding(9.dp), color = Muted, fontSize = 10.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetellLabel("ERZÄHL IN EIGENEN WORTEN", Coral)
                    Text("Warum hält der Reisende seinen Einfluss für gering?", style = daylightSerif(28.sp), color = Ink)
                    if (!consent) Text("Mit deiner Zustimmung bleiben die Aufnahmen für diese Übung im App-Cache. Beim Verlassen der Übung werden sie gelöscht.",
                        color = Muted, fontSize = 13.sp)
                    val micLabel = when {
                        !consent -> "Sprachaufnahme erlauben"
                        recording -> "Aufnahme stoppen"
                        takes.isEmpty() -> "Antwort aufnehmen"
                        else -> "Neue Antwort aufnehmen"
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(Coral)
                        .testTag("studio_retell_record").clickable(role = Role.Button) {
                            when {
                                recording -> finishRecording()
                                !consent -> onConsent()
                                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ->
                                    permission.launch(Manifest.permission.RECORD_AUDIO)
                                else -> startRecording()
                            }
                        }.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (recording) Icons.Rounded.Stop else Icons.Rounded.Mic, null, tint = Backdrop)
                        Text(micLabel, color = Backdrop, fontWeight = FontWeight.Bold)
                    }
                    error?.let { Text(it, color = Coral, fontSize = 13.sp, modifier = Modifier.testTag("studio_retell_error")) }
                }
                if (takes.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetellLabel("DEINE AUFNAHMEN ANHÖREN")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (take in visibleTakes) {
                            val playing = playId == take.number
                            RetellControl(Modifier.weight(1f).border(1.dp, if (playing) AudioStroke else Stroke, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp)).background(if (playing) AudioCard else Card)
                                .testTag("studio_retell_take_${take.number}"),
                                if (playing) "Versuch ${take.number} stoppen" else "Versuch ${take.number}", null,
                                if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, selected = playing, enabled = !recording) {
                                stopAllPlayback()
                                error = null
                                if (!playing) {
                                    val preparing = audio.play(take.file, onStarted = { playId = take.number }) { ok ->
                                        playId = null
                                        if (!ok) error = "Die Aufnahme ließ sich nicht abspielen."
                                    }
                                    if (!preparing) error = "Die Aufnahme ließ sich nicht abspielen."
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("studio_retell_text_toggle")
                        .clickable(enabled = !recording, role = Role.Button) { showText = !showText },
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (showText) "Erkannten Text ausblenden" else "Erkannten Text anzeigen", color = Muted)
                        Icon(if (showText) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = Muted)
                    }
                    if (showText) Column(Modifier.testTag("studio_retell_text"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (modelReady == false) Text("Für den erkannten Text ist das lokale Whisper-Modell nötig (Profil → Datenschutz). Die Aufnahmen kannst du trotzdem anhören.", color = Muted, fontSize = 13.sp)
                        else for (take in visibleTakes) {
                            RetellLabel("VERSUCH ${take.number} · AUTOMATISCH ERKANNT")
                            Text(when {
                                !text.containsKey(take.number) -> "Wird auf diesem Gerät erkannt …"
                                else -> text[take.number] ?: "Kein Text verfügbar."
                            }, color = Ink, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("studio_retell_finish")) {
            Text("Übung beenden", color = Muted)
        }
    }
}

@Composable private fun RetellLabel(text: String, color: Color = Muted) {
    Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = .7.sp)
}

@Composable private fun RetellControl(modifier: Modifier, text: String, detail: String?, icon: ImageVector,
    selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(modifier.heightIn(min = 48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(if (selected && enabled) Teal else Stroke), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(18.dp), tint = if (selected && enabled) Backdrop else Ink)
        }
        Column(Modifier.weight(1f)) {
            Text(text, color = if (enabled) Ink else Muted, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp)
            detail?.let { Text(it, color = Muted, fontSize = 10.sp, lineHeight = 13.sp) }
        }
    }
}
