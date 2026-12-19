package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ConversationPartner
import com.example.ConversationScenario
import com.example.PartnerBackend
import com.example.PartnerCorrection
import com.example.PartnerChange
import com.example.PartnerFailure
import com.example.PartnerTurn
import com.example.ai.AiOrchestrator
import com.example.ai.AiTask
import com.example.ai.GeminiApiKeyStore
import com.example.domain.alltag.AlltagExpression
import com.example.domain.alltag.AlltagDrillPlanner
import com.example.domain.alltag.AlltagLibrary
import com.example.domain.alltag.AlltagMatcher
import com.example.domain.alltag.NaturalnessCheck
import com.example.domain.alltag.SpokenNaturalness
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Job
import com.example.domain.lebenstag.LifeDay
import com.example.domain.lebenstag.LifeDayBook
import com.example.domain.lebenstag.LifeDayParser
import com.example.domain.lebenstag.LifeDayPlanner
import com.example.domain.lebenstag.LifeDayProgress
import com.example.domain.lebenstag.LifeDayRecap
import com.example.domain.lebenstag.LifeScene
import com.example.domain.lebenstag.LifeSceneOutcome
import com.example.domain.lebenstag.SceneLine
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lebenstage (13 Dec 2026): story-style practice days that walk through Andrés's real week (shift at the plant,
 * training evening, match day, a free day in Stuttgart). Each scene: people talk to you (KI-written lines, voiced by a
 * KI voice at up to 1.5x, text hidden until you want it), a quick "what's going on?" check, your spoken or typed
 * answer, the rule-based naturalness check with the situation's native phrases (Wiktionary), and an optional
 * KI continuation of the conversation. The listening breaks are real podcasts with the publisher's transcript.
 *
 * Owner rule 1: everything the characters say is labelled KI on screen; the phrases and listening breaks are real and
 * credited as such.
 */
@Composable
fun LebenstageScreen(
    onBack: () -> Unit,
    /** Voices the scene's lines (KI voice); null when there is no voice (tests). */
    onPlayScene: ((LifeScene, Float) -> Unit)? = null,
    onStopScene: () -> Unit = {},
    isScenePlaying: (LifeScene) -> Boolean = { false },
    sceneAudioError: (LifeScene) -> String? = { null },
    onSpeak: (String) -> Unit = {},
    onMissedPhrase: (String, String, String) -> Unit = { _, _, _ -> },
    onUsedPhrase: (String) -> Unit = {},
    onDictationMiss: (String, String) -> Unit = { _, _ -> },
    /** KI corrections the learner sends to the Fehler-Journal: category, wrong, correct, context. */
    onJournal: (suspend (MistakeCategory, String, String, String) -> Boolean)? = null,
    backend: PartnerBackend? = lebenstagBackend,
    hasKey: () -> Boolean = { GeminiApiKeyStore.hasApiKey() },
    isoWeekday: Int = java.util.Calendar.getInstance().let { ((it.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7) + 1 },
    loadBook: suspend (Context) -> LifeDayBook = ::loadLifeDayBook,
    loadLibrary: suspend (Context) -> AlltagLibrary = ::loadAlltagLibrary,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var loadRevision by remember { mutableIntStateOf(0) }
    val data by produceState<Result<Pair<LifeDayBook, AlltagLibrary>>?>(null, loadRevision) {
        value = null
        value = try { Result.success(loadBook(context) to loadLibrary(context)) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) { Result.failure(error) }
    }
    var dayId by rememberSaveable { mutableStateOf<String?>(null) }
    val accent = SkillAccent.Sprechen
    val loaded = data?.getOrNull()
    val states = rememberSaveableStateHolder()
    val pickerScroll = rememberScrollState()
    val day = loaded?.first?.let { b -> dayId?.let { b.day(it) } }

    var activeChapter by remember(dayId) { mutableStateOf(.39f) }
    androidx.activity.compose.BackHandler(enabled = day != null) { onStopScene(); dayId = null }
    EverydayRoomBackdrop(chapter = if (day == null) .22f else activeChapter, modifier = modifier,
        photo = com.example.ui.ds.DaylightPlaces.stuttgartSchillerplatz) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 14.dp).testTag("lebenstag_screen")) {
            when {
                data == null -> {
                    ImmersiveTopBar("Lebenstage", 0, 1, onBack, "lebenstag", accent = accent, showProgress = false)
                    Text("Wird geladen …", style = daylightSerif(24.sp), color = Color.White, modifier = Modifier.padding(top = 18.dp))
                }
                loaded == null -> {
                    ImmersiveTopBar("Lebenstage", 0, 1, onBack, "lebenstag", accent = accent, showProgress = false)
                    Text("Der Tag oder seine Wendungen konnten nicht geladen werden.", style = ltBody(), color = Color.White,
                        modifier = Modifier.padding(vertical = 14.dp).testTag("lebenstag_load_error"))
                    ImmersiveButton("Erneut laden", { loadRevision++ }, "lebenstag_load_retry", accent = accent)
                }
                loaded.first.days.isEmpty() -> {
                    ImmersiveTopBar("Lebenstage", 0, 1, onBack, "lebenstag", accent = accent, showProgress = false)
                    Text("Die Lebenstage sind in diesem Build nicht enthalten.", style = ltBody(), color = Color.White, modifier = Modifier.padding(top = 18.dp).testTag("lebenstag_empty"))
                }
                day == null -> DayPicker(loaded.first, isoWeekday, pickerScroll, onPick = { dayId = it }, onBack = onBack)
                else -> states.SaveableStateProvider(day.id) { DayRun(
                    book = loaded.first, day = day, library = loaded.second,
                    onExit = { onStopScene(); dayId = null },
                    onChapter = { activeChapter = it },
                    onPlayScene = onPlayScene, onStopScene = onStopScene, isScenePlaying = isScenePlaying, sceneAudioError = sceneAudioError,
                    onSpeak = onSpeak, onMissedPhrase = onMissedPhrase, onUsedPhrase = onUsedPhrase, onDictationMiss = onDictationMiss,
                    onJournal = onJournal, backend = backend, hasKey = hasKey
                ) }
            }
        }
    }
}

suspend fun loadLifeDayBook(context: Context): LifeDayBook = withContext(Dispatchers.IO) {
    LifeDayParser.parse(context.assets.open(LifeDayParser.ASSET).bufferedReader().use { it.readText() })
}

/** One orchestrator per process for the scene conversations, like Gesprächspartner (KI). */
private object LebenstagAi { val orchestrator: AiOrchestrator by lazy { AiOrchestrator() } }

private val lebenstagBackend = PartnerBackend { prompt ->
    LebenstagAi.orchestrator.run(
        AiTask.COACH_CONVERSATION, prompt,
        promptId = ConversationPartner.PROMPT_ID, temperature = 0.7, maxRetries = 0,
    ).text
}

internal fun readLifeDayProgress(context: Context, dayId: String): LifeDayProgress =
    lifeDayProgressStorage(context).load(dayId)

private fun lifeDayLocalDate(): Long = java.time.LocalDate.now().toEpochDay()

/** The KI partner plays the scene's character; the scene's own lines are the conversation so far. */
internal fun sceneScenario(scene: LifeScene): ConversationScenario = ConversationScenario(
    id = "lebenstag_${scene.id}",
    titleDe = scene.place,
    taskDe = "${scene.setup} ${scene.task} Sprich so, wie man es im echten Leben sagt: locker, umgangssprachlich, kurze Sätze.",
    partnerRoleDe = scene.partnerRole
)

private fun ltBody() = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
private fun ltSmall() = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
private fun ltLabel() = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp)

private val WEEKDAY_NAMES = listOf("", "Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")

private fun weekdaysLabel(days: List<Int>): String = days.filter { it in 1..7 }.joinToString(", ") { WEEKDAY_NAMES[it] }

@Composable
private fun LtPanel(tag: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Immersive.Surface1).padding(16.dp).testTag(tag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

/** Small "KI" tag next to everything a character says. */
@Composable
private fun KiTag(tag: String? = null) {
    Text(
        "KI", style = ltLabel().copy(fontSize = 11.sp), color = Color.White,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(SkillAccent.Sprechen.dot.copy(alpha = 0.35f))
            .padding(horizontal = 8.dp, vertical = 2.dp).let { if (tag != null) it.testTag(tag) else it }
    )
}

@Composable
private fun ColumnScope.DayPicker(book: LifeDayBook, isoWeekday: Int, scroll: androidx.compose.foundation.ScrollState, onPick: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val compact = LocalDensity.current.fontScale > 1.2f
    val today = lifeDayLocalDate()
    val progress = remember(book) { book.days.associate { d -> d.id to runCatching { readLifeDayProgress(context, d.id) }.getOrNull() } }
    val suggested = remember(book, isoWeekday, today, progress) {
        LifeDayPlanner.suggested(book, isoWeekday, today) { progress[it] ?: LifeDayProgress() }
    }
    ImmersiveTopBar("Lebenstage", 0, 1, onBack, "lebenstag", accent = SkillAccent.Sprechen, showProgress = false)
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("DEIN TAG AUF DEUTSCH", style = DaylightLabel, color = SkillAccent.Sprechen.glow)
        Text(
            "Werk. Platz.\nStuttgart.", style = daylightSerif(44.sp, lineHeightEm = 1.02f), color = Color.White,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            "Szenen für Werk, Training und Stadt. Hör eine KI-Figur, antworte und übe echte Wendungen.",
            style = ltBody(), color = Color.White.copy(alpha = 0.8f)
        )
        book.days.forEach { d ->
            val p = progress[d.id]
            val isSuggested = d.id == suggested?.id
            val doneToday = if (p?.lastDay == today) d.scenes.count { it.id in p.doneScenes } else 0
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(if (isSuggested) SkillAccent.Sprechen.dot.copy(alpha = 0.18f) else Immersive.Surface1)
                    .let { if (isSuggested) it.border(1.dp, SkillAccent.Sprechen.dot.copy(alpha = 0.6f), RoundedCornerShape(18.dp)) else it }
                    .clickable(role = Role.Button) { onPick(d.id) }
                    .padding(18.dp)
                    .testTag("lebenstag_day_${d.id}"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (compact) {
                    if (isSuggested) Text("Heute empfohlen", style = ltSmall(), color = SkillAccent.Sprechen.glow)
                    Text(d.kicker, style = ltLabel(), color = SkillAccent.Sprechen.glow)
                    Text("${d.scenes.size} Szenen", style = ltSmall(), color = Color.White.copy(alpha = .70f))
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    Text((if (isSuggested) "HEUTE · " else "") + d.kicker.uppercase(), style = DaylightLabel,
                        color = SkillAccent.Sprechen.glow, modifier = Modifier.weight(1f))
                    Text("${d.scenes.size} Szenen", style = ltSmall(), color = Color.White.copy(alpha = .70f))
                }
                Text(d.title, style = daylightSerif(32.sp), color = Color.White)
                Text(d.intro, style = ltBody(), color = Color.White.copy(alpha = 0.78f))
                val meta = buildList {
                    if (d.weekdays.isNotEmpty()) add("Wie dein ${weekdaysLabel(d.weekdays)}")
                    if (doneToday in 1 until d.scenes.size) add("Bei Szene ${doneToday + 1} fortsetzen")
                    if ((p?.finishedRuns ?: 0) > 0) add("${p?.finishedRuns} beendete Durchläufe")
                    if (p == null) add("Fortschritt nicht lesbar")
                }
                if (meta.isNotEmpty()) Text(meta.joinToString(" · "), style = ltSmall(), color = Color.White.copy(alpha = 0.6f))
            }
        }
        Text(book.note, style = ltSmall(), color = Color.White.copy(alpha = 0.72f), modifier = Modifier.testTag("lebenstag_provenance"))
        LifeDayPhotoCredit()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ColumnScope.DayRun(
    book: LifeDayBook,
    day: LifeDay,
    library: AlltagLibrary,
    onExit: () -> Unit,
    onChapter: (Float) -> Unit,
    onPlayScene: ((LifeScene, Float) -> Unit)?,
    onStopScene: () -> Unit,
    isScenePlaying: (LifeScene) -> Boolean,
    sceneAudioError: (LifeScene) -> String?,
    onSpeak: (String) -> Unit,
    onMissedPhrase: (String, String, String) -> Unit,
    onUsedPhrase: (String) -> Unit,
    onDictationMiss: (String, String) -> Unit,
    onJournal: (suspend (MistakeCategory, String, String, String) -> Boolean)?,
    backend: PartnerBackend?,
    hasKey: () -> Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today by rememberSaveable(day.id) { mutableStateOf(lifeDayLocalDate()) }
    val initial = remember(day.id) { runCatching { readLifeDayProgress(context, day.id) } }
    var saved by remember(day.id) { mutableStateOf(initial.getOrDefault(LifeDayProgress())) }
    var activeId by rememberSaveable(day.id) { mutableStateOf(day.scenes.getOrNull(LifeDayPlanner.resumeIndex(day, saved, today))?.id) }
    var finished by rememberSaveable(day.id) { mutableStateOf(saved.lastDay == today && day.scenes.all { it.id in saved.doneScenes }) }
    var saving by remember(day.id) { mutableStateOf(false) }
    var saveError by remember(day.id) { mutableStateOf(initial.isFailure) }
    var replies by rememberSaveable(day.id) { mutableIntStateOf(0) }
    var gistRight by rememberSaveable(day.id) { mutableIntStateOf(0) }
    var gistAsked by rememberSaveable(day.id) { mutableIntStateOf(0) }
    var used by rememberSaveable(day.id) { mutableStateOf(arrayListOf<String>()) }
    var scores by rememberSaveable(day.id) { mutableStateOf(arrayListOf<Int>()) }

    val scene = day.scenes.firstOrNull { it.id == activeId }
    val index = day.scenes.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
    androidx.compose.runtime.SideEffect {
        onChapter(if (finished || scene == null) .98f else .36f + .52f * index / (day.scenes.size - 1).coerceAtLeast(1))
    }
    fun commitProgress(make: (LifeDayProgress) -> LifeDayProgress, onSaved: () -> Unit) {
        if (saving) return
        saving = true
        saveError = false
        onStopScene()
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { lifeDayProgressStorage(context).update(day.id, make) }
                saved = result
                onSaved()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { saveError = true }
            finally { saving = false }
        }
    }
    androidx.activity.compose.BackHandler { if (!saving) onExit() }
    ImmersiveTopBar(if (finished || scene == null) day.title else "${day.title} · ${scene.time}",
        if (finished) day.scenes.size else index, day.scenes.size, { if (!saving) onExit() }, "lebenstag", accent = SkillAccent.Sprechen, showProgress = !finished)
    if (finished || scene == null) {
        RecapView(LifeDayRecap.of(day, saved.practiced, replies, used, gistRight, gistAsked, scores),
            day, skipped = saved.skipped.size, legacy = (saved.doneScenes - saved.practiced - saved.skipped).size,
            saveError = saveError, saving = saving, onAgain = {
                commitProgress({ LifeDayPlanner.restart(it, today) }) {
                    activeId = day.scenes.firstOrNull()?.id; finished = false; replies = 0; gistRight = 0; gistAsked = 0
                    used = arrayListOf(); scores = arrayListOf()
                }
            }, onExit = { if (!saving) onExit() })
        return
    }
    androidx.compose.runtime.key(scene.id) {
        var checkedOriginal by rememberSaveable { mutableStateOf(false) }
        var answered by rememberSaveable { mutableStateOf<String?>(null) }
        val scroll = rememberScrollState()
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(top = 16.dp).testTag("lebenstag_scene_scroll"),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (scene.isListening) {
                ListeningScene(scene, library, onDictationMiss, onCheckedOriginal = { checkedOriginal = true })
            } else {
                SpeakingScene(scene = scene, library = library, onPlayScene = onPlayScene, onStopScene = onStopScene,
                    isScenePlaying = isScenePlaying(scene), sceneAudioError = sceneAudioError(scene), onSpeak = onSpeak, onMissedPhrase = onMissedPhrase,
                    onUsedPhrase = { phrase -> used = ArrayList(used + phrase); onUsedPhrase(phrase) },
                    onReply = { answer, score ->
                        if (answered == null) { answered = answer; replies++; scores = ArrayList(scores + score) }
                    }, onGist = { right -> gistAsked++; if (right) gistRight++ }, onJournal = onJournal, backend = backend,
                    hasKey = hasKey, answered = answered)
            }
            Text(book.note, style = ltSmall(), color = Color.White.copy(alpha = .72f), modifier = Modifier.testTag("lebenstag_scene_provenance"))
            LifeDayPhotoCredit()
            Spacer(Modifier.height(10.dp))
        }
        val practiced = if (scene.isListening) checkedOriginal else answered != null
        if (saveError) Text("Fortschritt nicht gespeichert. Du kannst es noch einmal versuchen.", style = ltSmall(),
            color = Color(0xFFFFB4A8), modifier = Modifier.testTag("lebenstag_save_error"))
        val last = index + 1 >= day.scenes.size
        val outcome = if (practiced) LifeSceneOutcome.Practiced else LifeSceneOutcome.Skipped
        ImmersiveButton(when {
            saving -> "Wird gespeichert …"
            scene.isListening && !practiced -> "Ohne Hörvergleich weiter"
            !practiced -> "Szene überspringen"
            last -> "Zum Rückblick"
            else -> "Nächste Szene"
        }, {
            if (activeId == scene.id && !finished) commitProgress({ LifeDayPlanner.recordScene(it, day, scene.id, today, outcome) }) {
                if (last) finished = true else activeId = day.scenes[index + 1].id
            }
        }, if (scene.isListening || practiced) "lebenstag_next" else "lebenstag_skip", primary = practiced,
            accent = SkillAccent.Sprechen, enabled = !saving, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun SceneHeader(scene: LifeScene) {
    if (LocalDensity.current.fontScale > 1.2f) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(scene.place.uppercase(), style = DaylightLabel, color = SkillAccent.Sprechen.glow)
        Text(scene.time, style = daylightSerif(36.sp, lineHeightEm = 1.08f), color = Color.White, modifier = Modifier.testTag("lebenstag_scene_time"))
    } else Row(verticalAlignment = Alignment.Bottom) {
        Text(scene.time, style = daylightSerif(48.sp, lineHeightEm = 1f), color = Color.White, modifier = Modifier.testTag("lebenstag_scene_time"))
        Spacer(Modifier.width(12.dp))
        Text(scene.place.uppercase(), style = DaylightLabel, color = SkillAccent.Sprechen.glow, modifier = Modifier.padding(bottom = 8.dp).weight(1f))
    }
    Text(scene.setup, style = daylightReading(18.sp, 1.45f), color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("lebenstag_scene_setup"))
}

@Composable
private fun LifeDayPhotoCredit() {
    Text("Schillerplatz, Stuttgart · Foto: Julian Herzog · CC BY 4.0", style = ltSmall(),
        color = Color.White.copy(alpha = .69f), modifier = Modifier.testTag("lebenstag_photo_credit"))
}

private val SPEEDS = listOf(1.0f to "1×", 1.25f to "1,25×", 1.5f to "1,5×")

@Composable
private fun SpeakingScene(
    scene: LifeScene,
    library: AlltagLibrary,
    onPlayScene: ((LifeScene, Float) -> Unit)?,
    onStopScene: () -> Unit,
    isScenePlaying: Boolean,
    sceneAudioError: String?,
    onSpeak: (String) -> Unit,
    onMissedPhrase: (String, String, String) -> Unit,
    onUsedPhrase: (String) -> Unit,
    onReply: (String, Int) -> Unit,
    onGist: (Boolean) -> Unit,
    onJournal: (suspend (MistakeCategory, String, String, String) -> Boolean)?,
    backend: PartnerBackend?,
    hasKey: () -> Boolean,
    answered: String?
) {
    val context = LocalContext.current
    val today = alltagToday()
    // Listen first: with a voice the text starts hidden (the fast-listening part); without one it shows at once.
    var showText by rememberSaveable(scene.id) { mutableStateOf(onPlayScene == null) }
    var showStandard by rememberSaveable(scene.id) { mutableStateOf(false) }
    var speed by rememberSaveable(scene.id) { mutableStateOf(1.25f) }
    var gistPick by rememberSaveable(scene.id) { mutableStateOf<Int?>(null) }
    var reply by rememberSaveable(scene.id) { mutableStateOf("") }
    var submitting by remember(scene.id) { mutableStateOf(false) }
    val targets = remember(scene.id, library) { LifeDayPlanner.targets(scene, library, { readAlltagProgress(context, it) }, today) }
    LaunchedEffect(scene.id, targets) {
        targets.forEach { writeAlltagProgress(context, it.id, AlltagDrillPlanner.recordSeen(readAlltagProgress(context, it.id), today)) }
    }

    SceneHeader(scene)

    // 1) Listen.
    LtPanel("lebenstag_lines") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Hör zu", style = ltLabel(), color = Color.White, modifier = Modifier.weight(1f))
            KiTag("lebenstag_ki_tag")
        }
        if (onPlayScene != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SPEEDS.forEach { (s, label) ->
                    val on = speed == s
                    Text(
                        label, style = ltLabel(), color = if (on) Color.White else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(if (on) SkillAccent.Sprechen.dot.copy(alpha = 0.45f) else Immersive.Surface2)
                            .clickable(role = Role.RadioButton) { speed = s }
                            .heightIn(min = 40.dp).padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("lebenstag_speed_$label")
                    )
                }
            }
            ImmersiveButton(
                if (isScenePlaying) "Stopp" else "Anhören (KI-Stimme)",
                { if (isScenePlaying) onStopScene() else onPlayScene(scene, speed) },
                "lebenstag_play", primary = !showText, accent = SkillAccent.Sprechen,
                icon = if (isScenePlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow
            )
            sceneAudioError?.let { Text(it, style = ltSmall(), color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("lebenstag_audio_error")) }
        }
        if (showText) {
            scene.lines.forEachIndexed { i, line -> LineBubble(line, i, showStandard) }
            if (scene.hasDialect) {
                Text(
                    if (showStandard) "Hochdeutsch ausblenden" else "Auf Hochdeutsch zeigen",
                    style = ltLabel(), color = SkillAccent.Sprechen.glow,
                    modifier = Modifier.clickable(role = Role.Button) { showStandard = !showStandard }.heightIn(min = 44.dp).padding(vertical = 12.dp).testTag("lebenstag_standard_toggle")
                )
            }
        } else {
            Text(
                "Hör zuerst zu oder öffne direkt den Text.",
                style = ltSmall(), color = Color.White.copy(alpha = 0.65f)
            )
            ImmersiveButton("Text zeigen", { showText = true }, "lebenstag_show_text", primary = false, accent = SkillAccent.Sprechen)
        }
        Text("Figuren und Sätze: KI-geschrieben, KI-Stimme. Keine echte Aufnahme.", style = ltSmall(), color = Color.White.copy(alpha = 0.5f))
    }

    // 2) React: what is going on?
    scene.gist?.let { g ->
        LtPanel("lebenstag_gist") {
            Text(g.question, style = ltLabel().copy(fontSize = 16.sp), color = Color.White)
            // Options in a fixed per-scene shuffle, so the right one is not always first.
            val order = remember(scene.id) { g.options.indices.sortedBy { (scene.id + it).hashCode() } }
            order.forEach { i ->
                val picked = gistPick
                val bg = when {
                    picked == null -> Immersive.Surface2
                    i == g.answer -> Immersive.Good.copy(alpha = 0.35f)
                    i == picked -> Color.White.copy(alpha = 0.08f)
                    else -> Immersive.Surface2
                }
                Text(
                    g.options[i], style = ltBody(), color = Color.White,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg)
                        .clickable(enabled = picked == null, role = Role.Button) {
                            if (gistPick == null) { gistPick = i; onGist(i == g.answer) }
                        }
                        .heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 12.dp).testTag("lebenstag_gist_$i")
                )
            }
            gistPick?.let { p ->
                Text(
                    if (p == g.answer) "Genau." else "Nicht ganz. Hör nochmal rein oder deck den Text auf.",
                    style = ltSmall(), color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("lebenstag_gist_result")
                )
            }
        }
    }

    // 3) Answer.
    LtPanel("lebenstag_task") {
        Text("DU BIST DRAN", style = DaylightLabel, color = SkillAccent.Sprechen.glow)
        Text(scene.task, style = daylightReading(19.sp, 1.4f), color = Color.White, modifier = Modifier.testTag("lebenstag_task_text"))
        if (answered == null) {
            if (targets.isNotEmpty()) {
                Text(
                    "Wenn's passt, nimm: " + targets.joinToString(" · ") { it.expression },
                    style = ltSmall(), color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("lebenstag_hint_phrases")
                )
            }
            AlltagSpeakOrType(reply, { reply = it }, "lebenstag_reply")
            ImmersiveButton("Antworten", {
                val text = reply.trim()
                if (text.isBlank() || submitting || answered != null) return@ImmersiveButton
                submitting = true
                val c = SpokenNaturalness.check(text, library.expressions)
                onReply(text, c.score)
                // A pack phrase the learner used of his own accord counts as own use, like in the drill.
                targets.filter { AlltagMatcher.occursIn(it.expression, AlltagMatcher.stems(text)) }.forEach { t ->
                    writeAlltagProgress(context, t.id, AlltagDrillPlanner.recordUsed(readAlltagProgress(context, t.id), today))
                    onUsedPhrase(t.expression)
                }
            }, "lebenstag_answer", enabled = reply.isNotBlank(), accent = SkillAccent.Sprechen)
        } else {
            Text(answered.orEmpty(), style = ltBody(), color = Color.White, modifier = Modifier.testTag("lebenstag_reply_shown"))
        }
    }

    val mine = answered ?: return
    val check = remember(mine, library) { SpokenNaturalness.check(mine, library.expressions) }
    LtPanel("lebenstag_check") { AlltagCheckView(check) }

    // 4) Native phrases for this moment, then say it again with one.
    val alternatives = remember(mine, scene.id, library) {
        AlltagMatcher.alternativesFor(mine, LifeDayPlanner.scenePool(scene, library), max = 3).filter { alt -> targets.none { it.id == alt.second.id } }
    }
    if (targets.isNotEmpty()) {
        targets.forEachIndexed { i, t -> PhraseRetry(scene, t, i, check, onSpeak, onUsedPhrase, onMissedPhrase) }
    }
    if (alternatives.isNotEmpty()) {
        LtPanel("lebenstag_alternatives") {
            Text("Zu deinem Satz passt auch", style = ltSmall(), color = Color.White.copy(alpha = 0.6f))
            alternatives.forEach { (word, e) ->
                Text("statt „$word“: ${e.expression}", style = ltLabel().copy(fontSize = 16.sp), color = Color.White)
                e.firstExample?.let { Text("„${it.text}“", style = daylightReading(16.sp, 1.4f), color = Color.White.copy(alpha = 0.88f)) }
            }
            Text("Wendungen und Beispiele: Wiktionary (CC BY-SA 4.0).", style = ltSmall(), color = Color.White.copy(alpha = 0.5f))
        }
    }

    // 5) Optional: keep the conversation going with the KI playing the character.
    if (backend != null) SceneConversation(scene, mine, backend, hasKey, onJournal)

}

@Composable
private fun LineBubble(line: SceneLine, index: Int, showStandard: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(end = 28.dp).clip(RoundedCornerShape(16.dp)).background(Immersive.Glass).padding(14.dp).testTag("lebenstag_line_$index"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(line.who.uppercase(), style = DaylightLabel, color = SkillAccent.Sprechen.glow)
        Text(line.text, style = daylightReading(18.sp, 1.4f), color = Color.White)
        if (showStandard && line.standard != null) {
            Text("Hochdeutsch: ${line.standard}", style = ltBody(), color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("lebenstag_line_std_$index"))
        }
    }
}

/** The native phrase (real, Wiktionary) and a second try with it in this scene. */
@Composable
private fun PhraseRetry(
    scene: LifeScene,
    target: AlltagExpression,
    index: Int,
    firstCheck: NaturalnessCheck,
    onSpeak: (String) -> Unit,
    onUsedPhrase: (String) -> Unit,
    onMissedPhrase: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val alreadyUsed = target.expression in firstCheck.usedExpressions
    var open by rememberSaveable(scene.id, target.id) { mutableStateOf(index == 0 && !alreadyUsed) }
    var again by rememberSaveable(scene.id, target.id) { mutableStateOf("") }
    var result by remember(scene.id, target.id) { mutableStateOf<NaturalnessCheck?>(null) }
    LtPanel("lebenstag_phrase_$index") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (alreadyUsed) "Hast du schon benutzt" else "So sagt man's hier", style = ltSmall(), color = Color.White.copy(alpha = 0.6f))
                Text(target.expression, style = daylightSerif(24.sp), color = Color.White, modifier = Modifier.testTag("lebenstag_phrase_expr_$index"))
            }
            androidx.compose.material3.IconButton(onClick = { onSpeak(target.expression) }, modifier = Modifier.testTag("lebenstag_phrase_speak_$index")) {
                androidx.compose.material3.Icon(Icons.Rounded.PlayArrow, contentDescription = "Vorlesen (Sprachausgabe)", tint = Color.White)
            }
        }
        Text(target.firstSense.meaning, style = ltBody(), color = Color.White.copy(alpha = 0.8f))
        target.firstExample?.let { Text("„${it.text}“", style = daylightReading(17.sp, 1.4f), color = Color.White.copy(alpha = 0.92f)) }
        if (!open) {
            if (!alreadyUsed) {
                Text(
                    "Nochmal mit dieser Wendung", style = ltLabel(), color = SkillAccent.Sprechen.glow,
                    modifier = Modifier.clickable(role = Role.Button) { open = true }.heightIn(min = 44.dp).padding(vertical = 12.dp).testTag("lebenstag_phrase_open_$index")
                )
            }
        } else if (result == null) {
            Text("Sag deine Antwort nochmal, diesmal mit „${target.expression}“.", style = ltBody(), color = Color.White.copy(alpha = 0.85f))
            AlltagSpeakOrType(again, { again = it }, "lebenstag_again_$index")
            ImmersiveButton("Prüfen", {
                val today = alltagToday()
                val c = SpokenNaturalness.check(again, emptyList(), target)
                result = c
                if (c.usedTarget == true) {
                    writeAlltagProgress(context, target.id, AlltagDrillPlanner.recordUsed(readAlltagProgress(context, target.id), today))
                    onUsedPhrase(target.expression)
                } else if (again.isNotBlank()) {
                    onMissedPhrase(again, target.firstExample?.text ?: target.expression, "Lebenstag ${scene.place}: ${target.expression}")
                }
            }, "lebenstag_again_check_$index", enabled = again.isNotBlank(), accent = SkillAccent.Sprechen)
        } else {
            val r = result!!
            Text(
                if (r.usedTarget == true) "Sitzt drin. Zählt als eigener Gebrauch." else "Die Wendung fehlt noch. Sie kommt wieder.",
                style = ltLabel(), color = if (r.usedTarget == true) Immersive.Good else Color.White, modifier = Modifier.testTag("lebenstag_again_result_$index")
            )
            val p = readAlltagProgress(context, target.id)
            Text(
                "Selbst benutzt an ${p.usedDays} von ${AlltagDrillPlanner.MASTERED_AFTER_DAYS} Tagen.",
                style = ltSmall(), color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

/** Up to three more turns with the KI playing the scene's character; corrections are KI-Einschätzung. */
@Composable
private fun SceneConversation(
    scene: LifeScene,
    firstReply: String,
    backend: PartnerBackend,
    hasKey: () -> Boolean,
    onJournal: (suspend (MistakeCategory, String, String, String) -> Boolean)?
) {
    val scope = rememberCoroutineScope()
    val app = LocalContext.current.applicationContext
    val turns = remember(scene.id) { mutableStateListOf<PartnerTurn>() }
    val corrections = remember(scene.id) { mutableStateListOf<PartnerCorrection>() }
    var input by rememberSaveable(scene.id) { mutableStateOf("") }
    var busy by remember(scene.id) { mutableStateOf(false) }
    var failure by remember(scene.id) { mutableStateOf<PartnerFailure?>(null) }
    var review by remember(scene.id) { mutableStateOf<String?>(null) }
    var journalReview by remember(scene.id) { mutableStateOf<PartnerChange?>(null) }
    var journalBusy by remember(scene.id) { mutableStateOf<PartnerChange?>(null) }
    var journalFailed by remember(scene.id) { mutableStateOf<PartnerChange?>(null) }
    val journaled = remember(scene.id) { mutableStateListOf<PartnerChange>() }
    var request by remember(scene.id) { mutableStateOf<Job?>(null) }
    var generation by remember(scene.id) { mutableStateOf(0L) }
    val maxTurns = 3
    fun cancelReply() {
        generation++
        request?.cancel()
        request = null
        review = null
        busy = false
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, scene.id) {
        val listener = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_STOP || e == Lifecycle.Event.ON_DESTROY) cancelReply()
        }
        lifecycle.addObserver(listener)
        onDispose { lifecycle.removeObserver(listener); cancelReply() }
    }
    fun propose(text: String) {
        val clean = ConversationPartner.sanitize(text, ConversationPartner.MAX_LEARNER_CHARS)
        if (!busy && clean.isNotBlank()) review = clean
    }
    fun send(clean: String) {
        if (busy || review != clean || clean.isBlank() || turns.count { it.fromLearner } >= maxTurns) return
        review = null
        failure = null
        busy = true
        val ticket = ++generation
        val history = scene.lines.map { PartnerTurn(false, it.text) } + turns.toList()
        request = scope.launch {
            try {
                if (!withContext(Dispatchers.IO) { hasKey() }) {
                    if (generation == ticket) failure = PartnerFailure.NO_KEY
                    return@launch
                }
                val response = backend.ask(ConversationPartner.buildPrompt(sceneScenario(scene), history, clean, wantCorrection = true))
                if (generation != ticket) return@launch
                val parsed = ConversationPartner.parse(response, clean)
                if (parsed == null) failure = PartnerFailure.BAD_REPLY
                else {
                    turns += PartnerTurn(true, clean)
                    turns += PartnerTurn(false, parsed.reply)
                    parsed.correction?.let { corrections += it }
                    input = ""
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { if (generation == ticket) failure = ConversationPartner.classify(error) }
            finally { if (generation == ticket) { busy = false; request = null } }
        }
    }
    fun save(ch: PartnerChange) {
        if (journalReview != ch || journalBusy != null || ch in journaled) return
        journalReview = null
        journalFailed = null
        journalBusy = ch
        scope.launch {
            try {
                val context = "KI-Vorschlag, Lebenstag: ${scene.place}"
                val ok = if (onJournal != null) onJournal(ch.category, ch.original, ch.corrected, context)
                else withContext(Dispatchers.IO) {
                    val result = ErrorJournalStore.saveModelSuggestion(app.errorJournalDataStore,
                        MistakeObservation(ch.category, MistakeSkill.SPEAKING, ch.original, ch.corrected, context, System.currentTimeMillis() / 1000))
                    result != ErrorJournalStore.SuggestionReceipt.Unavailable
                }
                if (ok) journaled += ch else journalFailed = ch
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { journalFailed = ch }
            finally { journalBusy = null }
        }
    }

    LtPanel("lebenstag_ki") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Weiterreden", style = ltLabel(), color = Color.White, modifier = Modifier.weight(1f))
            KiTag()
        }
        if (turns.isEmpty()) {
            Text(
                "Optional: Die Figur antwortet mit Gemini. Prüfe deinen Satz vor dem Senden. Korrekturen sind KI-Vorschläge.",
                style = ltSmall(), color = Color.White.copy(alpha = 0.7f)
            )
            ImmersiveButton("Mit KI weiterreden", { propose(firstReply) }, "lebenstag_ki_start", primary = false, enabled = !busy, accent = SkillAccent.Sprechen)
        }
        turns.forEachIndexed { i, t ->
            Column(Modifier.fillMaxWidth().padding(start = if (t.fromLearner) 28.dp else 0.dp, end = if (t.fromLearner) 0.dp else 28.dp)
                .clip(RoundedCornerShape(14.dp)).background(if (t.fromLearner) Immersive.Surface2 else Immersive.Glass).padding(12.dp)
                .testTag("lebenstag_ki_turn_$i")) {
                Text(if (t.fromLearner) "DU" else "KI · ${scene.lines.firstOrNull()?.who ?: "Figur"}", style = DaylightLabel, color = SkillAccent.Sprechen.glow)
                Text(t.text, style = ltBody(), color = Color.White)
            }
        }
        corrections.forEach { c ->
            c.changes.forEach { ch ->
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("„${ch.original}“ → „${ch.corrected}“", style = ltBody(), color = Color.White)
                    when {
                        ch in journaled -> Text("Im Journal", style = ltLabel(), color = Color.White)
                        else -> ImmersiveButton(if (journalBusy == ch) "Wird gespeichert …" else "Ins Journal", { journalReview = ch },
                            "lebenstag_journal_open_${ch.original.hashCode()}", primary = false, enabled = journalBusy == null,
                            accent = SkillAccent.Sprechen)
                    }
                    if (ch == journalFailed) Text("Nicht gespeichert. Versuch es noch einmal.", style = ltSmall(), color = Color(0xFFFFB4A8))
                }
            }
        }
        if (corrections.isNotEmpty()) Text("Korrekturen: KI-Einschätzung (modellgeschätzt).", style = ltSmall(), color = Color.White.copy(alpha = 0.5f))
        if (busy) ImmersiveButton("KI-Anfrage abbrechen", ::cancelReply, "lebenstag_ki_cancel", primary = false, accent = SkillAccent.Sprechen)
        failure?.let { Text(it.messageDe, style = ltBody(), color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("lebenstag_ki_error")) }
        val learnerTurns = turns.count { it.fromLearner }
        if (turns.isNotEmpty() && learnerTurns < maxTurns) {
            AlltagSpeakOrType(input, { input = it }, "lebenstag_ki_input")
            ImmersiveButton("Nachricht prüfen", { propose(input) }, "lebenstag_ki_send", enabled = !busy && input.isNotBlank(), accent = SkillAccent.Sprechen)
        }
        val preview = review
        if (preview != null) LtPanel("lebenstag_ki_review") {
            Text("An Gemini senden?", style = daylightSerif(23.sp), color = Color.White)
            Text("Gemini erhält diesen Satz sowie die letzten Beiträge und die Rollenbeschreibung.", style = ltSmall(), color = Color.White)
            Text(preview, style = ltBody(), color = Color.White, modifier = Modifier.testTag("lebenstag_ki_preview"))
            ImmersiveButton("Bestätigen und senden", { send(preview) }, "lebenstag_ki_confirm", accent = SkillAccent.Sprechen)
            ImmersiveButton("Nicht senden", { review = null }, "lebenstag_ki_keep_private", primary = false, accent = SkillAccent.Sprechen)
        }
        val suggestion = journalReview
        if (suggestion != null) LtPanel("lebenstag_journal_review") {
            Text("Textstelle ins Journal?", style = daylightSerif(23.sp), color = Color.White)
            Text("Diese Textstelle und der KI-Vorschlag können in einer Sicherung deiner Lerndaten enthalten sein.", style = ltSmall(), color = Color.White)
            Text("„${suggestion.original}“ → „${suggestion.corrected}“", style = ltBody(), color = Color.White)
            ImmersiveButton("Textstelle speichern", { save(suggestion) }, "lebenstag_journal_confirm", accent = SkillAccent.Sprechen)
            ImmersiveButton("Nicht übernehmen", { journalReview = null }, "lebenstag_journal_cancel", primary = false, accent = SkillAccent.Sprechen)
        }
    }
}

/** A real listening break: the Alltagsdeutsch fast dictation over a talk podcast of the scene's pack. */
@Composable
private fun ListeningScene(scene: LifeScene, library: AlltagLibrary, onDictationMiss: (String, String) -> Unit, onCheckedOriginal: () -> Unit) {
    SceneHeader(scene)
    Text("ORIGINALAUDIO", style = DaylightLabel, color = SkillAccent.Hoeren.dot, modifier = Modifier.testTag("lebenstag_real_tag"))
    val pool = remember(scene.pack, library) { library.inPack(scene.pack) }
    AlltagListeningRoom(scene.pack, pool, onDictationMiss, onCheckedOriginal = onCheckedOriginal)
}

@Composable
private fun ColumnScope.RecapView(recap: LifeDayRecap, day: LifeDay, skipped: Int, legacy: Int, saveError: Boolean,
    saving: Boolean, onAgain: () -> Unit, onExit: () -> Unit) {
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 18.dp).testTag("lebenstag_recap"), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("FEIERABEND", style = DaylightLabel, color = SkillAccent.Sprechen.glow)
        Text(day.title, style = daylightSerif(44.sp, lineHeightEm = 1.02f), color = Color.White, modifier = Modifier.semantics { heading() })
        LtPanel("lebenstag_recap_numbers") {
            Text("${recap.scenesDone} von ${recap.scenesTotal} Szenen geübt", style = ltLabel().copy(fontSize = 18.sp), color = Color.White)
            if (skipped > 0) Text("$skipped ohne gewertete Übung", style = ltBody(), color = Color.White.copy(alpha = .80f))
            if (legacy > 0) Text("$legacy frühere Szenen ohne getrennten Übungsnachweis", style = ltBody(), color = Color.White.copy(alpha = .80f))
            Text(if (recap.replies == 1) "1 Antwort in diesem Besuch" else "${recap.replies} Antworten in diesem Besuch", style = ltBody(), color = Color.White.copy(alpha = 0.85f))
            if (recap.gistAsked > 0) Text("Situationsfragen: ${recap.gistRight} von ${recap.gistAsked} richtig", style = ltBody(), color = Color.White.copy(alpha = 0.85f))
            recap.averageNaturalness?.let { Text("Merkmale im Antworttext: $it/100 (Regeln, keine Aussprachebewertung)", style = ltBody(), color = Color.White.copy(alpha = 0.85f)) }
        }
        LtPanel("lebenstag_recap_phrases") {
            Text("Wendungen, die du selbst benutzt hast", style = ltSmall(), color = Color.White.copy(alpha = 0.6f))
            if (recap.phrasesUsed.isEmpty()) Text("In diesem Besuch noch keine.", style = ltBody(), color = Color.White.copy(alpha = 0.85f))
            recap.phrasesUsed.forEach { Text(it, style = daylightSerif(22.sp), color = Color.White) }
        }
        LifeDayPhotoCredit()
        Spacer(Modifier.height(14.dp))
    }
    if (saveError) Text("Der Neustart konnte nicht gespeichert werden.", color = Color(0xFFFFB4A8), style = ltSmall())
    ImmersiveButton(if (saving) "Wird gespeichert …" else "Den Tag nochmal", onAgain, "lebenstag_again",
        primary = false, accent = SkillAccent.Sprechen, enabled = !saving)
    Spacer(Modifier.height(8.dp))
    ImmersiveButton("Anderer Tag", onExit, "lebenstag_back_to_days", accent = SkillAccent.Sprechen)
}
