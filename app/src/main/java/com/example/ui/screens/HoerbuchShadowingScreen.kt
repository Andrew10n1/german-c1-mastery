package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.GermanPhonemeAnalyzer
import com.example.audio.GermanPhonemeReport
import com.example.audio.PhonemeStatus
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchLoader
import com.example.data.settings.ContentPrefs
import com.example.data.settings.PodcastSpeedPrefs
import com.example.data.settings.contentDataStore
import com.example.data.settings.podcastDataStore
import com.example.domain.engine.ListeningTime
import com.example.domain.engine.SentenceAttemptStore
import com.example.domain.engine.ShadowingCue
import com.example.domain.engine.ShadowingCueAttempt
import com.example.domain.engine.ShadowingCueResult
import com.example.domain.engine.ShadowingSessionEngine
import com.example.domain.engine.SpeakingRetry
import com.example.domain.engine.SpeechCoverageStore
import com.example.domain.engine.WordAlignment
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DaylightPlaces
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SonareColor
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.screenHeading
import com.example.ui.theme.renderAnimationsStatic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID
import kotlin.random.Random

internal fun shadowPronunciationScore(report: GermanPhonemeReport): Int? =
    report.overallAccuracyPercent?.takeIf { report.hasModelEstimatedPhonemeAlignment }

internal fun encodeCoverages(values: List<Int>): String = values.joinToString(",")
internal fun decodeCoverages(encoded: String): List<Int> = encoded.split(',').mapNotNull { it.trim().toIntOrNull()?.takeIf { p -> p in 0..100 } }
internal fun meanCoverage(values: List<Int>): Int = if (values.isEmpty()) 0 else values.sum() / values.size

internal fun hoerbuchShadowItems(lib: HoerbuchLibrary): List<HoerbuchDiktatItem> = lib.clips.flatMap { clip ->
    clip.sentences.filter { s ->
        s.text.trim().split(Regex("\\s+")).size in 6..22 && s.startMs >= 0 && s.endMs - s.startMs in 1..12_000
    }.map { HoerbuchDiktatItem(clip, it) }
}.distinctBy(::shadowCueKey).shuffled(Random(11))

internal data class ShadowTakeLog(val cue: String, val heard: Int, val compared: Int, val snapshot: SpeakingRetry.Snapshot)

@Composable
fun HoerbuchShadowingScreen(
    onBack: () -> Unit,
    library: HoerbuchLibrary? = null,
    onPronunciationResult: (line: String, accuracyPercent: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext
    val parentScope = rememberCoroutineScope()
    var readRetry by remember { mutableIntStateOf(0) }
    val loaded by produceState<Result<HoerbuchLibrary>?>(library?.let { Result.success(it) }, library, readRetry) {
        if (library != null) value = Result.success(library)
        else {
            value = null
            value = try {
                Result.success(withContext(Dispatchers.IO) {
                    app.assets.open(HoerbuchLoader.FILE).bufferedReader().use { HoerbuchLoader.parse(JSONObject(it.readText())) }
                })
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { Result.failure(e) }
        }
    }
    var consentRevision by remember { mutableIntStateOf(0) }
    val consent by produceState<Boolean?>(null, app, consentRevision) {
        app.contentDataStore.data.catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }.collect {
            value = it[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
        }
    }
    var consentSaving by remember { mutableStateOf(false) }
    var consentProblem by remember { mutableStateOf<String?>(null) }
    val recognizer = rememberGermanSpeechRecognizerController(onDeviceOnly = true)
    val mic = remember(recognizer) { ShadowSystemMic(recognizer) }
    val audio = remember(context) { ShadowBundledAudio(context) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    fun hasPermission() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    var hasPerm by remember { mutableStateOf(hasPermission()) }
    var permissionProblem by remember { mutableStateOf<String?>(null) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) hasPerm = hasPermission() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        permissionProblem = if (granted) "Mikrofon bereit. Tippe erneut auf Nachsprechen." else "Mikrofon-Berechtigung fehlt. Du kannst weiter zuhören."
    }
    val dir = remember(app) { ListeningTime.progressDir(app.filesDir) }
    val history = remember(dir) { SentenceAttemptStore(dir) }
    val coverage = remember(dir) { SpeechCoverageStore(dir) }
    val initialSpeed by produceState(AudioTransportLogic.DEFAULT_SPEED_INDEX, app) {
        value = AudioTransportLogic.indexOfSpeed(PodcastSpeedPrefs.read(app.podcastDataStore))
    }
    ShadowPracticeRoom(
        library = loaded?.getOrNull(), audio = audio, mic = mic, onBack = onBack, modifier = modifier,
        loadFailed = loaded?.isFailure == true, onReload = { readRetry++ }, consent = consent, consentSaving = consentSaving,
        consentProblem = consentProblem ?: permissionProblem, onConsent = {
            if (!consentSaving) {
                consentSaving = true
                consentProblem = null
                parentScope.launch {
                    try { app.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true }; consentRevision++ }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { consentProblem = "Zustimmung nicht gespeichert. Bitte erneut versuchen." }
                    finally { consentSaving = false }
                }
            }
        }, hasPermission = hasPerm, onPermission = { permission.launch(Manifest.permission.RECORD_AUDIO) }, initialSpeedIndex = initialSpeed,
        saveSpeed = { i -> PodcastSpeedPrefs.write(app.podcastDataStore, AudioTransportLogic.speedAt(i)) },
        readPrior = { cue -> withContext(Dispatchers.IO) { history.load("shadow-$cue") } },
        persist = { use -> withContext(Dispatchers.IO) {
            coverage.append(use.snapshot.timeMs, "hoerbuch_nachsprechen", use.heard, use.compared)
            history.save("shadow-${use.cue}", use.snapshot)
        } }, onPronunciationResult = onPronunciationResult,
    )
}

private enum class ShadowModelState { IDLE, OPENING, PLAYING, FAILED }
private data class ShadowArm(val cue: String, val id: String)
private data class ShadowDetail(val id: String, val result: ShadowingCueResult, val marks: List<MarkedWord>, val transcript: String, val rhythm: RhythmFeedback)

@Composable
internal fun ShadowPracticeRoom(
    library: HoerbuchLibrary?, audio: ShadowRoomAudio, mic: ShadowRoomMic, onBack: () -> Unit, modifier: Modifier = Modifier,
    loadFailed: Boolean = false, onReload: () -> Unit = {}, consent: Boolean? = true, consentSaving: Boolean = false,
    consentProblem: String? = null, onConsent: () -> Unit = {}, hasPermission: Boolean = true, onPermission: () -> Unit = {},
    initialSpeedIndex: Int = AudioTransportLogic.DEFAULT_SPEED_INDEX, saveSpeed: suspend (Int) -> Unit = {},
    readPrior: suspend (String) -> SpeakingRetry.Snapshot? = { null }, persist: suspend (ShadowTakeLog) -> Unit = {},
    onPronunciationResult: (String, Int) -> Unit = { _, _ -> },
) {
    val scope = rememberCoroutineScope()
    val haptic = rememberResultHaptics()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestBack by rememberUpdatedState(onBack)
    val latestPronunciation by rememberUpdatedState(onPronunciationResult)
    val candidates = remember(library) { library?.let(::hoerbuchShadowItems).orEmpty() }
    var round by rememberSaveable { mutableIntStateOf(0) }
    var saved by rememberSaveable { mutableStateOf<String?>(null) }
    val deck = remember(candidates, round) { shadowRound(candidates, round) }
    val keys = remember(deck) { deck.map(::shadowCueKey) }
    val session = ShadowRoundState.restore(saved, keys)
    val item = deck.getOrNull(session.position)
    val cue = session.currentKey
    val percent = session.outcomes[cue]?.takeIf { it >= 0 }
    val details = remember(round, keys) { mutableStateMapOf<String, ShadowDetail>() }
    val current = details[cue]
    var model by remember { mutableStateOf(ShadowModelState.IDLE) }
    var mediaGeneration by remember { mutableIntStateOf(0) }
    var modelHeardFor by remember { mutableStateOf<String?>(null) }
    var armed by remember { mutableStateOf<ShadowArm?>(null) }
    var takeError by remember { mutableStateOf<String?>(null) }
    var speedOverride by rememberSaveable { mutableStateOf<Int?>(null) }
    val speed = speedOverride ?: initialSpeedIndex
    var previous by remember(cue) { mutableStateOf<SpeakingRetry.Snapshot?>(null) }
    var previousFromRound by remember(cue) { mutableStateOf(false) }
    LaunchedEffect(cue) { if (cue != null) readPrior(cue)?.let { if (!previousFromRound) previous = it } }

    fun stopModel() {
        mediaGeneration++
        audio.stop()
        model = ShadowModelState.IDLE
    }
    fun stopTake() { armed = null; mic.cancel(); takeError = null }
    fun leave() { stopTake(); modelHeardFor = null; stopModel(); latestBack() }
    BackHandler { leave() }
    DisposableEffect(lifecycle, audio, mic) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                stopTake(); modelHeardFor = null; stopModel(); audio.close()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            stopTake(); modelHeardFor = null; stopModel(); audio.close()
        }
    }
    LaunchedEffect(consent) { if (consent != true && armed != null) stopTake() }
    if (!renderAnimationsStatic && model == ShadowModelState.PLAYING) LaunchedEffect(audio) {
        while (true) { delay(60); audio.tick() }
    }
    if (model == ShadowModelState.OPENING) LaunchedEffect(mediaGeneration) {
        delay(3500)
        if (model == ShadowModelState.OPENING) { stopModel(); model = ShadowModelState.FAILED }
    }
    if (armed != null && mic.waiting) LaunchedEffect(armed) {
        delay(12_000)
        if (mic.waiting) { stopTake(); takeError = "Keine Rückmeldung. Versuch es noch einmal." }
    }

    val recognition = armed
    val listening = mic.listening
    val waiting = mic.waiting
    val reported = mic.transcript
    val recognitionError = mic.error
    LaunchedEffect(recognition, listening, waiting, reported, recognitionError) {
        val active = recognition ?: return@LaunchedEffect
        val source = item ?: return@LaunchedEffect
        if (active != armed || active.cue != cue || consent != true || listening || waiting) return@LaunchedEffect
        val spoken = reported.trim()
        if (WordAlignment.words(spoken).isEmpty()) {
            armed = null
            takeError = recognitionError ?: "Kein Wortlaut erkannt. Versuch es noch einmal."
            return@LaunchedEffect
        }
        val target = source.sentence.text
        val report = GermanPhonemeAnalyzer.analyzeTranscriptAndAudio(transcript = spoken, targetReference = target)
        val result = ShadowingSessionEngine.scoreCue(ShadowingCue(active.cue, target, source.clip.audioFile, "LibriVox · ${source.clip.reader}"),
            ShadowingCueAttempt(active.cue, spoken, report.wordBreakdown))
        val marks = ShadowingResultLogic.markWords(target, spoken, report.wordBreakdown)
        val heard = ShadowingResultLogic.heardCount(marks)
        val compared = ShadowingResultLogic.scoredWordCount(marks)
        val (rhythm, snapshot) = RhythmFeedback.build(target, WordAlignment.words(spoken).size, mic.trace,
            (source.sentence.endMs - source.sentence.startMs).takeIf { it > 0 }, previous, previousFromRound,
            result.coverage.coveragePercent, WordAlignment.alignOrdered(target, spoken).missed, System.currentTimeMillis())
        armed = null
        details[active.cue] = ShadowDetail(active.id, result, marks, spoken, rhythm)
        saved = ShadowRoundState.restore(saved, keys).record(active.cue, result.coverage.coveragePercent).save()
        previous = snapshot
        previousFromRound = true
        haptic(ShadowingResultLogic.hapticFor(result.coverage.coveragePercent))
        shadowPronunciationScore(report)?.let { latestPronunciation(target, it) }
        scope.launch { persist(ShadowTakeLog(active.cue, heard, compared, snapshot)) }
    }

    fun playModel() {
        val source = item ?: return
        val id = cue ?: return
        if (armed != null || mic.listening || mic.waiting) return
        if (model == ShadowModelState.PLAYING || model == ShadowModelState.OPENING) { stopModel(); return }
        takeError = null
        val token = ++mediaGeneration
        model = ShadowModelState.OPENING
        audio.play(source, AudioTransportLogic.speedAt(speed)) action@{ event ->
            if (mediaGeneration != token) return@action
            when (event) {
                ShadowPlayback.STARTED -> model = ShadowModelState.PLAYING
                ShadowPlayback.ENDED -> {
                    if (model == ShadowModelState.PLAYING) modelHeardFor = id
                    model = ShadowModelState.IDLE
                }
                ShadowPlayback.FAILED -> model = ShadowModelState.FAILED
            }
        }
    }

    fun record() {
        if (mic.listening) { mic.stop(); return }
        if (armed != null || mic.waiting || consent != true || !mic.available || cue == null || cue != modelHeardFor) return
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        if (!hasPermission) { onPermission(); return }
        stopModel()
        takeError = null
        armed = ShadowArm(cue, UUID.randomUUID().toString())
        if (!mic.start()) { armed = null; takeError = mic.error ?: "Aufnahme nicht gestartet." }
    }

    fun advance() {
        val active = cue ?: return
        stopTake(); modelHeardFor = null; stopModel()
        saved = session.advance(active).save()
    }

    val compact = LocalDensity.current.fontScale > 1.25f
    val pendingTake = armed != null || mic.listening || mic.waiting
    val position = when {
        session.finished -> .94f
        loadFailed || model == ShadowModelState.FAILED -> .19f
        mic.listening || mic.waiting -> .64f
        model == ShadowModelState.PLAYING -> .48f
        percent != null -> .83f
        else -> .25f + .04f * session.position.coerceAtMost(5)
    }
    val chapter = rememberSonareCinematicChapter(position)
    val ac = SkillAccent.Sprechen
    val readOnly = !mic.available
    Box(modifier.fillMaxSize().testTag("hoerbuch_shadowing")) {
        EditorialPinnedPracticeRoom("hoerbuch_shadowing_back", { leave() }, artwork = {
            Box(Modifier.matchParentSize().statusBarsPadding()) {
                SonareCinematicBay(chapter, if (compact) 147.dp else 219.dp, if (compact) .51f else .80f,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 42.dp),
                    photoRes = DaylightPlaces.rothenburg, surfaceTag = "shadow_cue_scene",
                    textLegibilityFade = if (compact) .94f else .83f)
            }
        }) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 610.dp).fillMaxSize()) {
                    key(cue ?: "shadow-status") {
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(start = 21.dp, end = 21.dp, top = 10.dp, bottom = 15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(if (cue == null) "ECHTE STIMMEN" else "SATZ ${session.position + 1} VON ${deck.size}",
                                style = DaylightLabel, color = SonareColor.AccentText, modifier = Modifier.testTag("shadow_cue_number"))
                            Text("Nachsprechen", style = daylightSerif(39.sp, lineHeightEm = 1.08f), color = SonareColor.TextPrimary, modifier = Modifier.screenHeading())
                            when {
                                loadFailed -> InsightError("Satzliste nicht geladen", "Die Hörbuchliste konnte nicht geöffnet werden.", onReload, tag = "shadow_load_error")
                                library == null -> InsightLoading("Sätze werden geladen …", "shadow_loading")
                                session.finished -> {
                                    val summary = ShadowingSessionEngine.summarize(details.values.map { it.result }, deck.size)
                                    ShadowingSummaryCard(meanCoverage(session.coverage), session.coverage.size, deck.size, summary.topFocusWords,
                                        "Textabdeckung ist erkannter Wortlaut, keine Bewertung deiner Aussprache.")
                                    if (session.skipped > 0) Text("${session.skipped} übersprungen", style = InsightBodyStyle, color = SonareColor.TextSecondary,
                                        modifier = Modifier.testTag("shadow_skipped_total"))
                                }
                                item == null -> InsightEmpty("Noch keine Sätze", "In dieser Hörbuchliste gibt es keine geeigneten Textabschnitte.",
                                    tag = "hoerbuch_shadowing_empty")
                                else -> {
                                    Text("LibriVox · ${item.clip.reader}", color = SonareColor.AccentText, style = InsightCaptionStyle)
                                    val work = library.work(item.clip.workId)
                                    work?.title?.let {
                                        Text(it, color = SonareColor.TextSecondary, style = InsightBodyStyle, modifier = Modifier.testTag("hoerbuch_shadowing_source"))
                                    }
                                    GlassPanel(Modifier.fillMaxWidth()) {
                                        if (current != null) MarkedSentenceText(current.marks, Modifier.testTag("hoerbuch_shadowing_sentence"))
                                        else Text(item.sentence.text, style = daylightReading(if (compact) 21.sp else 30.sp, 1.28f),
                                            color = SonareColor.TextPrimary, modifier = Modifier.testTag("hoerbuch_shadowing_sentence"))
                                        Text(library.labels.alignDe, style = InsightCaptionStyle, color = SonareColor.TextSecondary)
                                    }
                                    if (readOnly) InsightNote("Deutsche Offline-Spracherkennung ist auf diesem Gerät nicht verfügbar. Du kannst zuhören oder den Satz überspringen.",
                                        modifier = Modifier.testTag("shadow_mic_unavailable"))
                                    else if (consent == false) {
                                        GlassPanel(Modifier.fillMaxWidth().testTag("hoerbuch_shadowing_consent_card")) {
                                            Text("Sprachaufnahme erlauben?", style = DaylightLabel, color = SonareColor.TextPrimary)
                                            Text("Android erkennt deine Wiederholung auf diesem Gerät. Du kannst deine Zustimmung unter Profil → Datenschutz ändern.",
                                                style = InsightBodyStyle, color = SonareColor.TextSecondary)
                                            ImmersiveButton(if (consentSaving) "Wird gespeichert …" else "Sprachaufnahme erlauben", onConsent,
                                                "hoerbuch_shadowing_consent", accent = ac, enabled = !consentSaving)
                                        }
                                    }
                                    if (!pendingTake && model != ShadowModelState.OPENING) {
                                        SpeedChips(speed, { new -> speedOverride = new; audio.setSpeed(AudioTransportLogic.speedAt(new)); scope.launch { saveSpeed(new) } }, "hoerbuch_shadowing")
                                    }
                                    if (work?.textSource?.isNotBlank() == true) Text(library.labels.textDe, color = SonareColor.TextSecondary,
                                        style = InsightCaptionStyle, modifier = Modifier.testTag("shadow_text_credit"))
                                    if (percent != null && current == null) {
                                        Text("Letzter Versuch: $percent % Textabdeckung", style = InsightBodyStyle, color = SonareColor.TextPrimary,
                                            modifier = Modifier.testTag("shadow_restored_result"))
                                        InsightNote("Der Wortlaut wird bei einem Neustart nicht gespeichert. Keine Lautbewertung.")
                                    }
                                    if (current != null) {
                                        Text("Erkannter Wortlaut. Keine Lautbewertung ohne passende Audioevidenz.", color = SonareColor.TextPrimary,
                                            style = InsightCaptionStyle, modifier = Modifier.testTag("hoerbuch_shadowing_evidence_scope"))
                                        ShadowingResultCard(current.result, current.marks)
                                        val aligned = remember(item.sentence.text, current) {
                                            WordAlignment.alignOrdered(item.sentence.text, current.transcript,
                                                unclearTargets = current.marks.filter { it.acoustic == PhonemeStatus.FOCUS || it.acoustic == PhonemeStatus.BORDERLINE }
                                                    .flatMap { WordAlignment.words(it.text) }.toSet())
                                        }
                                        SpeakingFeedbackSection(SpeakingFeedbackKind.SHADOWING, aligned, WordAlignment.nextStepShadowing(aligned),
                                            item.sentence.text, current.transcript, attemptKey = "shadow-${cue}-${current.id}", unclearIsAcoustic = true)
                                        SpeakingRhythmCard(current.rhythm, tagPrefix = "hoerbuch_shadowing_rhythm")
                                    }
                                }
                            }
                        }
                    }
                    if (session.finished || item != null) {
                        Column(Modifier.fillMaxWidth().background(Immersive.Base).padding(start = 21.dp, end = 21.dp, top = 6.dp, bottom = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (session.finished) {
                                ImmersiveButton("Noch eine Runde", { stopTake(); stopModel(); modelHeardFor = null; saved = null; round++ },
                                    "hoerbuch_shadowing_again", accent = ac)
                                ImmersiveButton("Fertig", { leave() }, "hoerbuch_shadowing_done", primary = false, accent = ac)
                            } else {
                                val message = when {
                                    takeError != null -> takeError
                                    model == ShadowModelState.FAILED -> "Vorbild nicht abgespielt. Erneut versuchen oder überspringen."
                                    mic.waiting -> "Wortlaut wird erkannt …"
                                    pendingTake -> "Mikrofon ist an."
                                    model == ShadowModelState.OPENING -> "Vorbild wird geöffnet …"
                                    model == ShadowModelState.PLAYING -> "Vorbild läuft."
                                    cue != modelHeardFor && percent == null -> "Hör zuerst das Vorbild."
                                    else -> consentProblem
                                }
                                message?.let { Text(it, style = InsightCaptionStyle, color = SonareColor.TextSecondary,
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag(
                                        if (model == ShadowModelState.FAILED) "hoerbuch_shadowing_model_error" else if (takeError != null) "hoerbuch_shadowing_error" else "shadow_status")) }
                                if (mic.listening) MicLevelMeter(mic.level, true)
                                val modelButton: @Composable (Modifier, Boolean) -> Unit = { m, primary ->
                                    ImmersiveButton(when (model) {
                                            ShadowModelState.PLAYING, ShadowModelState.OPENING -> "Vorbild stoppen"
                                            ShadowModelState.FAILED -> "Erneut anhören"
                                            else -> "Vorbild anhören"
                                        }, { playModel() }, "hoerbuch_shadowing_model", m, primary = primary, accent = ac, enabled = !pendingTake)
                                }
                                val ready = cue != null && cue == modelHeardFor && consent == true && mic.available
                                val retryAvailable = ready && model != ShadowModelState.PLAYING && model != ShadowModelState.OPENING
                                when {
                                    mic.waiting -> ImmersiveButton("Aufnahme verwerfen", { stopTake() }, "shadow_cancel_take", primary = false, accent = ac)
                                    mic.listening -> ImmersiveButton("Aufnahme stoppen", { record() }, "hoerbuch_shadowing_record", accent = ac)
                                    percent != null -> ImmersiveButton("Nächster Satz", { advance() }, "hoerbuch_shadowing_next", accent = ac)
                                    retryAvailable -> ImmersiveButton("Nachsprechen", { record() }, "hoerbuch_shadowing_record", accent = ac)
                                    else -> modelButton(Modifier.fillMaxWidth(), true)
                                }
                                if (!pendingTake) {
                                    val showModel = percent != null || retryAvailable
                                    val companion: @Composable (Modifier) -> Unit = { m ->
                                        if (percent == null) ImmersiveButton("Überspringen", { advance() },
                                            "hoerbuch_shadowing_skip", m, primary = false, accent = ac)
                                        else if (retryAvailable) ImmersiveButton("Noch mal sprechen", { record() }, "hoerbuch_shadowing_record", m, primary = false, accent = ac)
                                    }
                                    if (compact) {
                                        if (showModel) modelButton(Modifier.fillMaxWidth(), false)
                                        companion(Modifier.fillMaxWidth())
                                    } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (showModel) modelButton(Modifier.weight(1f), false)
                                        companion(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
