package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import com.example.audio.SpeechDurationSource
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.data.curriculum.HoerbuchClip
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchLoader
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.engine.RetellCoverage
import com.example.domain.engine.RetellDelivery
import com.example.domain.engine.WordAlignment
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Clips that suit a retelling: whole Hörbuch clips of 40 s to 100 s (about 100 to 220 words). */
internal fun hoerbuchRetellClips(lib: HoerbuchLibrary): List<HoerbuchClip> =
    lib.clips.filter { it.durationSec in 40.0..100.0 && it.sentences.isNotEmpty() }

private val bodyStyle = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)

/**
 * Nacherzählen (8 Dec 2026): hear a whole Hörbuch clip (a real human reader), then retell it aloud in your own words. The
 * speech recogniser writes down what you said; [RetellCoverage] counts which key words of the original you used. Rules only,
 * no model, no grade: the result says it is a count of content. Recording needs the consent from Profil → Datenschutz (same
 * setting as Nachsprechen). The recogniser stops at a pause, so the learner can speak in several takes; they are joined.
 */
@Composable
fun HoerbuchRetellScreen(
    onBack: () -> Unit,
    library: HoerbuchLibrary? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ac = SkillAccent.Sprechen
    val lib by produceState(library, library) {
        if (library == null) value = withContext(Dispatchers.IO) { HoerbuchLoader.load(context) }
    }
    val clips = remember(lib) { lib?.let { hoerbuchRetellClips(it) }.orEmpty() }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val clip = clips.getOrNull(index % clips.size.coerceAtLeast(1))
    var retell by rememberSaveable(index) { mutableStateOf("") }
    var evaluated by rememberSaveable(index) { mutableStateOf(false) }
    var showOriginal by rememberSaveable(index) { mutableStateOf(false) }
    val takes = remember(index) { mutableStateListOf<RetellDelivery.Take>() }
    var playing by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf<Boolean?>(null) }
    var armed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val ranks = rememberFrequencyRanks()
    val speech = rememberGermanSpeechRecognizerController()
    val player = remember { HoerbuchPlayer(context) }
    var loadedClipId by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { player.release() } }
    LaunchedEffect(Unit) {
        // Bug sweep 8 Dec 2026: a corrupt DataStore must degrade to "no consent yet", not crash.
        consent = try {
            context.applicationContext.contentDataStore.data.first()[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
        } catch (error: java.io.IOException) {
            false
        }
    }
    LaunchedEffect(playing) {
        while (playing) {
            delay(200)
            if (!player.isPlaying()) playing = false
        }
    }
    // Each finished take is appended to the retelling.
    LaunchedEffect(speech.isListening, speech.finalTranscription) {
        val spoken = speech.finalTranscription
        if (armed && !speech.isListening && spoken.isNotBlank()) {
            retell = listOf(retell, spoken.trim()).filter { it.isNotBlank() }.joinToString(" ")
            // Tempo and fillers come from the recogniser's own per-take measurement (existing analyzeProsody run in onResults);
            // only a take with measured speech boundaries gets a duration.
            val m = speech.prosodyMetrics
            takes += RetellDelivery.Take(
                spoken.trim(),
                m?.let { if (it.durationSource == SpeechDurationSource.MEASURED_SPEECH_BOUNDARIES) it.durationSeconds else null },
                m?.detectedFillers.orEmpty()
            )
            armed = false
        }
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        if (granted) { armed = true; speech.startListening() }
    }

    fun togglePlay(c: HoerbuchClip) {
        if (playing) { player.pause(); playing = false; return }
        if (loadedClipId != c.id) {
            if (!player.load("${HoerbuchLoader.DIR}/${c.audioFile}")) return
            loadedClipId = c.id
        }
        player.play()
        playing = true
    }

    fun toggleRecord() {
        when {
            speech.isListening -> speech.stopListening()
            consent != true -> Unit
            hasPerm -> { player.pause(); playing = false; armed = true; speech.startListening() }
            else -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun next() {
        if (speech.isListening) speech.stopListening()
        player.pause(); playing = false; armed = false
        index += 1
    }

    ImmersiveBackdrop(ac, decor = HeroDecor.Dots) {
        Column(modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp).testTag("hoerbuch_retell")) {
            ImmersiveTopBar("Nacherzählen", 0, 1, onBack, "hoerbuch_retell", accent = ac, showProgress = false)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    lib == null -> Text("Wird geladen …", style = daylightSerif(26.sp), color = Color.White)
                    clip == null -> {
                        Text("Noch keine Ausschnitte", style = daylightSerif(30.sp), color = Color.White, modifier = Modifier.testTag("hoerbuch_retell_empty"))
                        Text("Die Hörbuch-Clips sind in diesem Build nicht enthalten.", style = bodyStyle, color = Color.White.copy(alpha = 0.7f))
                    }
                    else -> {
                        val work = lib?.work(clip.workId)
                        Text("${clip.reader} · ${work?.title.orEmpty()}".uppercase(), style = DaylightLabel, color = AccentText, maxLines = 1)
                        Text(clip.sectionTitle.ifBlank { work?.title.orEmpty() }, style = daylightSerif(28.sp), color = Color.White)
                        Text(
                            "Hör den ganzen Ausschnitt, ohne mitzulesen. Erzähl dann in eigenen Worten nach, worum es geht – vier bis sechs Sätze. Du kannst in mehreren Anläufen sprechen.",
                            style = bodyStyle, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("hoerbuch_retell_hint")
                        )
                        ImmersiveButton(
                            if (playing) "Pause" else "Ausschnitt anhören", { togglePlay(clip) }, "hoerbuch_retell_play",
                            primary = false, accent = ac, icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
                        )
                        if (consent == false) {
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(16.dp).testTag("hoerbuch_retell_consent_card"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Sprachaufnahme erlauben?", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 17.sp), color = Color.White)
                                Text(
                                    "Zum Nacherzählen nimmt die App über das Mikrofon auf und lässt deine Sprache erkennen. Das passiert nur mit deiner Zustimmung. Du kannst sie jederzeit in Profil → Datenschutz widerrufen.",
                                    style = bodyStyle, color = Color.White.copy(alpha = 0.85f)
                                )
                                ImmersiveButton(
                                    "Sprachaufnahme erlauben",
                                    {
                                        consent = true
                                        scope.launch { context.applicationContext.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true } }
                                    },
                                    "hoerbuch_retell_consent", accent = ac
                                )
                            }
                        }
                        val live = speech.liveTranscription.takeIf { speech.isListening && it.isNotBlank() }
                        if (retell.isNotBlank() || live != null) {
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("DEINE NACHERZÄHLUNG", style = DaylightLabel, color = AccentText)
                                Text(
                                    listOfNotNull(retell.takeIf { it.isNotBlank() }, live).joinToString(" "),
                                    style = daylightReading(17.sp), color = Color.White, modifier = Modifier.testTag("hoerbuch_retell_text")
                                )
                            }
                        }
                        speech.errorMessage?.takeIf { !speech.isListening }?.let {
                            Text(it, style = bodyStyle.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("hoerbuch_retell_error"))
                        }
                        if (evaluated) {
                            val result = remember(retell, clip.id, ranks) {
                                RetellCoverage.score(clip.sentences.joinToString(" ") { it.text }, retell, ranks)
                            }
                            RetellResultCard(result)
                            val delivery = remember(retell, takes.size) { RetellDelivery.analyze(takes.toList(), retell) }
                            RetellDeliveryCard(delivery)
                            // Word-level feedback (8 Dec 2026): key words hit/missed/other form, one next step; KI-Einschätzung only on tap.
                            val original = remember(clip.id) { clip.sentences.joinToString(" ") { it.text } }
                            val align = remember(retell, clip.id, ranks) {
                                WordAlignment.coverUnordered(RetellCoverage.keyWords(original, ranks), retell)
                            }
                            SpeakingFeedbackSection(
                                kind = SpeakingFeedbackKind.RETELL, report = align,
                                nextStepDe = WordAlignment.nextStepRetell(align, delivery.lengthCheck),
                                target = original, spoken = retell, attemptKey = "retell-${clip.id}-${retell.hashCode()}",
                                unclearIsAcoustic = false, delivery = delivery
                            )
                            ImmersiveButton(
                                if (showOriginal) "Original ausblenden" else "Original lesen", { showOriginal = !showOriginal },
                                "hoerbuch_retell_original_toggle", primary = false, accent = ac
                            )
                            if (showOriginal) {
                                Text(clip.sentences.joinToString(" ") { it.text }, style = daylightReading(16.sp), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.testTag("hoerbuch_retell_original"))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (lib == null || clip == null) {
                ImmersiveButton("Zurück", onBack, "hoerbuch_retell_back2", accent = ac)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MicLevelMeter(speech.rmsLevel, speech.isListening)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ImmersiveButton(
                            when {
                                speech.isListening -> "Aufnahme stoppen"
                                retell.isBlank() -> "Nacherzählen"
                                else -> "Weiter sprechen"
                            },
                            { toggleRecord() }, "hoerbuch_retell_record", Modifier.weight(1f), accent = ac,
                            enabled = (consent == true && !evaluated) || speech.isListening,
                            icon = if (speech.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic
                        )
                        if (retell.isNotBlank() && !evaluated) {
                            ImmersiveButton("Auswerten", { if (speech.isListening) speech.stopListening(); evaluated = true }, "hoerbuch_retell_evaluate", Modifier.weight(1f), primary = false, accent = ac)
                        } else {
                            ImmersiveButton(if (evaluated) "Nächster Ausschnitt" else "Überspringen", { next() }, "hoerbuch_retell_next", Modifier.weight(1f), primary = false, accent = ac)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RetellResultCard(result: RetellCoverage.Result) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(16.dp).testTag("hoerbuch_retell_result"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("SCHLÜSSELWÖRTER DES ORIGINALS", style = DaylightLabel, color = AccentText)
        Text(
            "${result.used.size} von ${result.used.size + result.missed.size} verwendet · ${result.retellWords} Wörter gesprochen",
            style = daylightSerif(22.sp), color = Color.White, modifier = Modifier.testTag("hoerbuch_retell_score")
        )
        if (result.used.isNotEmpty()) {
            Text("Verwendet: " + result.used.joinToString(", "), style = bodyStyle, color = Color.White.copy(alpha = 0.9f))
        }
        if (result.missed.isNotEmpty()) {
            Text("Nicht vorgekommen: " + result.missed.joinToString(", "), style = bodyStyle, color = Color.White.copy(alpha = 0.7f))
        }
        Text(
            "Regelbasiert gezählt, ohne KI: welche Inhaltswörter des Originals in deiner Nacherzählung vorkommen. Das ist keine Note für dein Deutsch; eigene Worte für denselben Inhalt zählen hier nicht mit.",
            style = bodyStyle.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("hoerbuch_retell_note")
        )
    }
}

@Composable
private fun RetellDeliveryCard(d: RetellDelivery.Result) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(16.dp).testTag("hoerbuch_retell_delivery"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("TEMPO, ZÖGERUNGEN, LÄNGE", style = DaylightLabel, color = AccentText)
        val sentenceText = d.sentences?.let { "$it Sätze" } ?: "Sätze nicht erkannt"
        Text(
            "$sentenceText, ${d.words} Wörter", style = daylightSerif(22.sp), color = Color.White,
            modifier = Modifier.testTag("hoerbuch_retell_length")
        )
        Text(
            when (d.lengthCheck) {
                RetellDelivery.LengthCheck.BELOW -> "Gewünscht waren vier bis sechs Sätze; das waren weniger."
                RetellDelivery.LengthCheck.IN_RANGE -> "Das liegt im gewünschten Rahmen von vier bis sechs Sätzen."
                RetellDelivery.LengthCheck.ABOVE -> "Gewünscht waren vier bis sechs Sätze; das waren mehr."
                RetellDelivery.LengthCheck.UNKNOWN ->
                    "Die Spracherkennung hat keine Satzzeichen geliefert, deshalb lässt sich die Satzzahl (gewünscht: vier bis sechs) nicht zählen."
            },
            style = bodyStyle, color = Color.White.copy(alpha = 0.85f)
        )
        Text(
            d.wordsPerMinute?.let { "$it Wörter pro Minute (WPM, Tempo)" }
                ?: "Tempo nicht gemessen: Die Spracherkennung hat zu wenig Sprechzeit erfasst.",
            style = bodyStyle, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("hoerbuch_retell_tempo")
        )
        Text(
            if (d.fillers.isEmpty()) "Keine Zögerungen erkannt (Zögerlaute wie „ähm“ lässt die Spracherkennung oft weg)."
            else "${d.fillers.size} erkannte Zögerungen oder Wiederholungen: " + d.fillers.joinToString(", "),
            style = bodyStyle, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("hoerbuch_retell_fillers")
        )
        Text(
            "Regelbasiert gezählt, ohne KI und ohne Bewertung deiner Grammatik oder Aussprache. Das Tempo gilt nur für die gemessene Sprechzeit; Pausen zwischen den Anläufen zählen nicht.",
            style = bodyStyle.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("hoerbuch_retell_delivery_note")
        )
    }
}
