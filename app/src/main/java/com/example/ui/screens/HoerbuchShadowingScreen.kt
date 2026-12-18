package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import com.example.audio.GermanPhonemeReport
import com.example.audio.GermanPhonemeAnalyzer
import com.example.audio.PhonemeStatus
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchLoader
import com.example.data.settings.ContentPrefs
import com.example.data.settings.PodcastSpeedPrefs
import com.example.data.settings.contentDataStore
import com.example.data.settings.podcastDataStore
import com.example.domain.engine.ShadowingCue
import com.example.domain.engine.ShadowingCueAttempt
import com.example.domain.engine.ShadowingCueResult
import com.example.domain.engine.ShadowingSessionEngine
import com.example.domain.engine.WordAlignment
import com.example.domain.engine.ListeningTime
import com.example.domain.engine.SentenceAttemptStore
import com.example.domain.engine.SpeakingRetry
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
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
import kotlin.random.Random
import com.example.ui.theme.renderAnimationsStatic

internal const val SHADOWING_SESSION_SIZE = 5

internal fun shadowPronunciationScore(report: GermanPhonemeReport): Int? =
    report.overallAccuracyPercent?.takeIf { report.hasModelEstimatedPhonemeAlignment }

/**
 * The scored sentences of the running round are persisted as their coverage percents (a plain
 * string, so it survives process death in rememberSaveable). The rich per-word results stay in
 * memory only; after a restore the counter and the mean are still right, only the focus-word
 * list of the summary can be shorter.
 */
internal fun encodeCoverages(values: List<Int>): String = values.joinToString(",")

internal fun decodeCoverages(encoded: String): List<Int> =
    if (encoded.isBlank()) emptyList() else encoded.split(',').mapNotNull { it.trim().toIntOrNull() }

/** Integer mean like [ShadowingSessionEngine.summarize]; 0 when nothing was scored. */
internal fun meanCoverage(values: List<Int>): Int = if (values.isEmpty()) 0 else values.sum() / values.size

/**
 * Sentences of the Hörbuch clips that suit shadowing: 6-22 words and at most 12 s long, in a fixed
 * shuffle (seed 11). The model voice is the real recording, the text is the book's own sentence.
 */
internal fun hoerbuchShadowItems(lib: HoerbuchLibrary): List<HoerbuchDiktatItem> =
    lib.clips.flatMap { c ->
        c.sentences.filter { s ->
            val words = s.text.trim().split(Regex("\\s+")).size
            words in 6..22 && (s.endMs - s.startMs) <= 12_000L
        }.map { HoerbuchDiktatItem(c, it) }
    }.shuffled(Random(11))

/**
 * Nachsprechen mit echter Stimme (7 Dec 2026; UNCOMPILED until CI). The model is a real human
 * recording, not the app voice: hear one sentence, say it, get an honest score. Scoring is
 * ShadowingSessionEngine: transcript coverage (what the recogniser understood) plus word-level
 * pronunciation hints only when alignment evidence exists, always labelled "modellgeschätzt". Five
 * sentences make a session with a summary. Recording needs the consent given in Profil → Datenschutz.
 */
@Composable
fun HoerbuchShadowingScreen(
    onBack: () -> Unit,
    library: HoerbuchLibrary? = null,
    onPronunciationResult: (line: String, accuracyPercent: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ac = SkillAccent.Sprechen
    val lib by produceState(library, library) {
        if (library == null) value = withContext(Dispatchers.IO) { HoerbuchLoader.load(context) }
    }
    val items = remember(lib) { lib?.let { hoerbuchShadowItems(it) }.orEmpty() }
    var index by rememberSaveable { mutableStateOf(0) }
    val item = items.getOrNull(index % items.size.coerceAtLeast(1))
    // Round progress survives process death (coverage percents of the scored sentences, like index).
    // results/current hold the rich per-word detail and stay in memory. armedFor is bound to the
    // live recogniser, which is gone after a restore, so it deliberately starts at -1 again.
    var coverageLog by rememberSaveable { mutableStateOf("") }
    val coverages = decodeCoverages(coverageLog)
    val results = remember { mutableStateListOf<ShadowingCueResult>() }
    var current by remember { mutableStateOf<ShadowingCueResult?>(null) }
    var armedFor by remember { mutableIntStateOf(-1) }
    var speedIndex by rememberSaveable { mutableIntStateOf(AudioTransportLogic.DEFAULT_SPEED_INDEX) }
    // Per-word marks of the current attempt (what the recogniser heard, plus aligned word hints when they exist).
    var currentMarks by remember { mutableStateOf<List<MarkedWord>>(emptyList()) }
    var currentSpoken by remember { mutableStateOf("") }
    val haptic = rememberResultHaptics()
    // null = still reading the setting; false = no consent yet (inline card); true = may record.
    var consent by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()
    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }

    val speech = rememberGermanSpeechRecognizerController()
    // Rhythmus & Klang (12 Dec 2026): measured rhythm against the real voice, and before/after per sentence.
    val attemptStore = remember { SentenceAttemptStore(ListeningTime.progressDir(context.applicationContext.filesDir)) }
    var previousAttempt by remember(index) { mutableStateOf<SpeakingRetry.Snapshot?>(null) }
    var previousFromRound by remember(index) { mutableStateOf(false) }
    var rhythmFeedback by remember(index) { mutableStateOf<RhythmFeedback?>(null) }
    LaunchedEffect(item?.sentence?.text) {
        val text = item?.sentence?.text ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) { attemptStore.load(SpeakingRetry.sentenceKey(text)) }
        if (!previousFromRound) previousAttempt = loaded
    }
    var modelPlaying by remember { mutableStateOf(false) }
    var modelError by remember { mutableStateOf(false) }
    val player = remember { HoerbuchPlayer(context, onCompleted = { modelPlaying = false }, onError = {
        modelError = true; modelPlaying = false
    }) }
    fun stopModel() {
        player.pause()
        player.clearSegment()
        modelPlaying = false
    }
    var loadedClipId by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { player.release() } }
    // Same persisted speed as the other audio players; applied once, unless the learner already picked one.
    var speedTouched by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val saved = PodcastSpeedPrefs.read(context.applicationContext.podcastDataStore)
        if (!speedTouched) {
            speedIndex = AudioTransportLogic.indexOfSpeed(saved)
            player.setSpeed(AudioTransportLogic.speedAt(speedIndex))
        }
    }
    LaunchedEffect(Unit) {
        // Bug sweep 8 Dec 2026: a corrupt DataStore must degrade to "no consent yet", not crash.
        consent = try {
            context.applicationContext.contentDataStore.data.first()[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
        } catch (error: java.io.IOException) {
            false
        }
    }
    // Parked under Robolectric (10 Dec 2026): the endless 60 ms ticker keeps the main
    // scheduler busy forever, so Compose never idles and the fork hangs for the next test.
    if (!renderAnimationsStatic) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(60)
                if (player.tickSegment()) modelPlaying = false
            }
        }
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        if (granted && item != null && consent == true) {
            stopModel()
            armedFor = index
            speech.startListening()
        }
    }

    // Score once the recogniser delivers its final text for the sentence the learner armed.
    LaunchedEffect(speech.isListening, speech.finalTranscription, armedFor) {
        val it = item ?: return@LaunchedEffect
        val spoken = speech.finalTranscription
        if (armedFor == index && !speech.isListening && spoken.isNotBlank()) {
            val report = GermanPhonemeAnalyzer.analyzeTranscriptAndAudio(transcript = spoken, targetReference = it.sentence.text)
            val result = ShadowingSessionEngine.scoreCue(
                ShadowingCue("hb-$index", it.sentence.text, it.clip.audioFile, "LibriVox · ${it.clip.reader}"),
                ShadowingCueAttempt("hb-$index", spoken, report.wordBreakdown)
            )
            armedFor = -1
            current = result
            currentMarks = ShadowingResultLogic.markWords(it.sentence.text, spoken, report.wordBreakdown)
            currentSpoken = spoken

            // 14 Dec 2026: transcript coverage of this attempt, kept locally for "Verstehen und Nachsprechen" (Check-in, Fortschritt).
            run {
                val dir = com.example.domain.engine.ListeningTime.progressDir(context.applicationContext.filesDir)
                val now = System.currentTimeMillis()
                val heardWords = ShadowingResultLogic.heardCount(currentMarks)
                val scoredWords = ShadowingResultLogic.scoredWordCount(currentMarks)
                // Plain thread, not a suspend call: this effect restarts when armedFor changes, which would cancel the write.
                kotlin.concurrent.thread(name = "speech-coverage") {
                    runCatching { com.example.domain.engine.SpeechCoverageStore(dir).append(now, "hoerbuch_nachsprechen", heardWords, scoredWords) }
                }
            }
            haptic(ShadowingResultLogic.hapticFor(result.coverage.coveragePercent))
            results.add(result)
            coverageLog = encodeCoverages(decodeCoverages(coverageLog) + result.coverage.coveragePercent)
            // Keep transcript coverage on its own ledger. Missing timed phoneme alignment does not yield a pronunciation score.
            shadowPronunciationScore(report)?.let { score ->
                onPronunciationResult(it.sentence.text, score)
            }
            val (feedback, snapshot) = RhythmFeedback.build(
                target = it.sentence.text,
                spokenWords = WordAlignment.words(spoken).size,
                trace = speech.lastLoudnessTrace,
                modelMs = (it.sentence.endMs - it.sentence.startMs).takeIf { ms -> ms > 0 },
                previous = previousAttempt,
                previousFromThisRound = previousFromRound,
                heardPercent = result.coverage.coveragePercent,
                missed = WordAlignment.alignOrdered(it.sentence.text, spoken).missed,
                nowMs = System.currentTimeMillis()
            )
            rhythmFeedback = feedback
            previousAttempt = snapshot
            previousFromRound = true
            val key = SpeakingRetry.sentenceKey(it.sentence.text)
            withContext(Dispatchers.IO) { attemptStore.save(key, snapshot) }
        }
    }

    fun playModel(it: HoerbuchDiktatItem) {
        if (speech.isListening) return
        if (modelPlaying) { stopModel(); return }
        modelError = false
        if (loadedClipId != it.clip.id || !player.loaded) {
            if (!player.load("${HoerbuchLoader.DIR}/${it.clip.audioFile}")) { modelError = true; return }
            loadedClipId = it.clip.id
        }
        player.setSpeed(AudioTransportLogic.speedAt(speedIndex))
        modelPlaying = player.playSegment(it.sentence.startMs, it.sentence.endMs)
        if (!modelPlaying) modelError = true
    }

    fun toggleRecord() {
        when {
            speech.isListening -> speech.stopListening()
            consent != true -> Unit // the inline consent card explains and offers the button
            hasPerm -> { stopModel(); armedFor = index; speech.startListening() }
            else -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val finished = coverages.size >= SHADOWING_SESSION_SIZE
    val compact = LocalDensity.current.fontScale > 1.2f
    val chamber = rememberSonareCinematicChapter(when {
        finished -> .92f
        current != null -> .80f
        speech.isListening -> .61f
        modelPlaying -> .45f
        item == null -> .14f
        else -> .25f + ((index % SHADOWING_SESSION_SIZE) * .03f)
    })
    Box(modifier.fillMaxSize().background(Immersive.Base)) {
        SonareCinematicBay(chamber, if (compact) 186.dp else 239.dp, if (compact) .43f else .71f,
            modifier = Modifier.statusBarsPadding().padding(top = 58.dp, start = 14.dp, end = 14.dp),
            photoRes = null, textLegibilityFade = if (compact) .81f else .61f)
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp).testTag("hoerbuch_shadowing")) {
            ImmersiveTopBar("Nachsprechen", coverages.size.coerceAtMost(SHADOWING_SESSION_SIZE), SHADOWING_SESSION_SIZE, onBack, "hoerbuch_shadowing", accent = ac)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 18.dp)) {
                when {
                    lib == null -> Text("Wird geladen …", style = daylightSerif(26.sp), color = Color.White)
                    item == null -> {
                        Text("Noch keine Sätze", style = daylightSerif(30.sp), color = Color.White, modifier = Modifier.testTag("hoerbuch_shadowing_empty"))
                        Spacer(Modifier.height(8.dp))
                        Text("Die Hörbuch-Clips sind in diesem Build nicht enthalten.", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp), color = Color.White.copy(alpha = 0.7f))
                    }
                    finished -> {
                        val summary = ShadowingSessionEngine.summarize(results.toList(), SHADOWING_SESSION_SIZE)
                        ShadowingSummaryCard(
                            meanPercent = meanCoverage(coverages), completed = coverages.size.coerceAtMost(SHADOWING_SESSION_SIZE),
                            total = SHADOWING_SESSION_SIZE, focusWords = summary.topFocusWords, noteDe = summary.noteDe
                        )
                    }
                    else -> {
                        Text("LibriVox · ${item.clip.reader}", color = AccentText, style = InsightCaptionStyle)
                        lib?.work(item.clip.workId)?.title?.takeIf { it.isNotBlank() }?.let {
                            Text(it, color = Color.White, style = InsightBodyStyle, modifier = Modifier.testTag("hoerbuch_shadowing_source"))
                        }
                        Spacer(Modifier.height(16.dp))
                        if (current != null && currentMarks.isNotEmpty()) {
                            // After an attempt the sentence itself shows what was heard, word by word.
                            MarkedSentenceText(currentMarks, Modifier.testTag("hoerbuch_shadowing_sentence"))
                        } else {
                            Text(item.sentence.text, style = daylightReading(if (compact) 25.sp else 32.sp, 1.33f), color = Color.White, modifier = Modifier.testTag("hoerbuch_shadowing_sentence"))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Hör zu, dann sprich nach.",
                            style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                            color = Color.White.copy(alpha = 0.62f)
                        )
                        if (modelError) Text("Das Vorbild ließ sich nicht abspielen. Du kannst es erneut versuchen oder den Satz überspringen.",
                            color = Color.White, style = InsightBodyStyle, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                                .testTag("hoerbuch_shadowing_model_error"))
                        if (current == null) {
                            Spacer(Modifier.height(14.dp))
                            SpeedChips(speedIndex, {
                                speedTouched = true
                                speedIndex = it
                                player.setSpeed(AudioTransportLogic.speedAt(it))
                                scope.launch { PodcastSpeedPrefs.write(context.applicationContext.podcastDataStore, AudioTransportLogic.speedAt(it)) }
                            }, "hoerbuch_shadowing")
                        }
                        if (consent == false) {
                            Spacer(Modifier.height(18.dp))
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(16.dp).testTag("hoerbuch_shadowing_consent_card"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Sprachaufnahme erlauben?", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 17.sp), color = Color.White)
                                Text(
                                    "Die App nimmt kurz auf und lässt deine Sprache erkennen. Nur mit deiner Zustimmung, widerrufbar unter Profil → Datenschutz.",
                                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                // Same setting the Profil switch writes (ContentPrefs.VOICE_RECORDING_CONSENT).
                                ImmersiveButton(
                                    "Sprachaufnahme erlauben",
                                    {
                                        consent = true
                                        scope.launch { context.applicationContext.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true } }
                                    },
                                    "hoerbuch_shadowing_consent", accent = ac
                                )
                            }
                        }
                        current?.let { r ->
                            Spacer(Modifier.height(18.dp))
                            Text("Erkannter Wortlaut. Keine Lautbewertung ohne passende Audioevidenz.", color = Color.White,
                                style = InsightCaptionStyle, modifier = Modifier.testTag("hoerbuch_shadowing_evidence_scope"))
                            ShadowingResultCard(r, currentMarks)
                            // Word-level feedback (8 Dec 2026): rule-based, works without any key; KI-Einschätzung only on tap.
                            val spokenText = currentSpoken
                            val align = remember(item.sentence.text, spokenText, currentMarks) {
                                WordAlignment.alignOrdered(
                                    item.sentence.text, spokenText,
                                    unclearTargets = currentMarks.filter { it.acoustic == PhonemeStatus.FOCUS || it.acoustic == PhonemeStatus.BORDERLINE }
                                        .flatMap { WordAlignment.words(it.text) }.toSet()
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            SpeakingFeedbackSection(
                                kind = SpeakingFeedbackKind.SHADOWING, report = align, nextStepDe = WordAlignment.nextStepShadowing(align),
                                target = item.sentence.text, spoken = spokenText, attemptKey = "shadow-$index-${spokenText.hashCode()}",
                                unclearIsAcoustic = true
                            )
                            rhythmFeedback?.let { f ->
                                Spacer(Modifier.height(12.dp))
                                SpeakingRhythmCard(f, tagPrefix = "hoerbuch_shadowing_rhythm")
                            }
                        }
                        // armedFor == index only while this sentence's attempt is unscored; a skip resets it, so an old error never leaks onto the next sentence.
                        speech.errorMessage?.takeIf { armedFor == index }?.let {
                            Spacer(Modifier.height(10.dp))
                            Text(it, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Start, modifier = Modifier.testTag("hoerbuch_shadowing_error"))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            when {
                lib == null || item == null -> ImmersiveButton("Zurück", onBack, "hoerbuch_shadowing_back2", accent = ac)
                finished -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ImmersiveButton("Noch eine Runde", { stopModel(); modelError = false; results.clear(); coverageLog = ""; current = null; currentMarks = emptyList(); index += 1 }, "hoerbuch_shadowing_again", accent = ac)
                    ImmersiveButton("Fertig", onBack, "hoerbuch_shadowing_done", primary = false, accent = ac)
                }
                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Live microphone level: fixed height so the layout does not jump when recording starts.
                    MicLevelMeter(speech.rmsLevel, speech.isListening)
                    // One primary action (record), two quiet companions beneath it.
                    ImmersiveButton(
                        if (speech.isListening) "Aufnahme stoppen" else "Nachsprechen",
                        { toggleRecord() }, "hoerbuch_shadowing_record", accent = ac,
                        enabled = consent == true || speech.isListening,
                        icon = if (speech.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic
                    )
                    val model: @Composable (Modifier) -> Unit = { button ->
                        ImmersiveButton(if (modelPlaying) "Vorbild pausieren" else "Vorbild anhören", { playModel(item) },
                            "hoerbuch_shadowing_model", button, primary = false, accent = ac,
                            icon = if (modelPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, enabled = !speech.isListening)
                    }
                    val next: @Composable (Modifier) -> Unit = { button ->
                        ImmersiveButton(
                            if (current != null) "Nächster Satz" else "Überspringen",
                            {
                                if (speech.isListening) speech.stopListening()
                                stopModel(); modelError = false
                                index += 1; current = null; currentMarks = emptyList(); armedFor = -1
                            },
                            if (current != null) "hoerbuch_shadowing_next" else "hoerbuch_shadowing_skip",
                            button, primary = false, accent = ac
                        )
                    }
                    if (compact) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        model(Modifier.fillMaxWidth()); next(Modifier.fillMaxWidth())
                    } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        model(Modifier.weight(1f)); next(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
