package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import com.example.audio.LiveFeedRegistryLoader
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastRssClient
import com.example.audio.PodcastTranscriptRepository
import com.example.audio.PublishedTranscript
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.alltag.AlltagDrillPlanner
import com.example.domain.alltag.AlltagExpression
import com.example.domain.alltag.AlltagLibrary
import com.example.domain.alltag.AlltagListening
import com.example.domain.alltag.AlltagMatcher
import com.example.domain.alltag.AlltagPackParser
import com.example.domain.alltag.AlltagProgress
import com.example.domain.alltag.NaturalnessCheck
import com.example.domain.alltag.SpokenNaturalness
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Alltagsdeutsch (12 Dec 2026, owner direction: everyday spoken German is the core). Three rooms over the same packs
 * (Arbeit, Fußball, Alltag incl. Stuttgart/Schwäbisch):
 *  - Üben: "Sag's wie ein Muttersprachler". The learner says or types his own basic version first, then sees how
 *    Wiktionary records the native phrase with real example sentences, then says it again with the phrase. The
 *    naturalness check is rule-based and labelled so; the optional KI-Coach (Gemini, the learner's own free key) is
 *    labelled as AI.
 *  - Ausdrücke: browse the pack.
 *  - Hören: fast informal speech from real talk podcasts, the lines with pack expressions, particles and short forms
 *    as a speed-controlled dictation ([FastSpeechDiktatSection]).
 * Every expression, meaning and example is Wiktionary editors' text (CC BY-SA 4.0); the app writes no learner content.
 */
@Composable
fun AlltagsdeutschScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit = {},
    /** A sentence without the target phrase: journalled as a speaking register mistake (wrong, natural, context). */
    onMissedPhrase: (String, String, String) -> Unit = { _, _, _ -> },
    /** The phrase used in the learner's own sentence. */
    onUsedPhrase: (String) -> Unit = {},
    onDictationMiss: (String, String) -> Unit = { _, _ -> },
    naturalnessState: NaturalnessCoachUiState = NaturalnessCoachUiState.Idle,
    onCoachNaturalness: ((String, String) -> Unit)? = null,
    onResetCoach: () -> Unit = {},
    initialPack: String = "arbeit",
    /** 13 Dec 2026: the same packs as whole story days (Lebenstage); null hides the link. */
    onOpenLebenstage: (() -> Unit)? = null,
    loadLibrary: suspend (Context) -> AlltagLibrary = ::loadAlltagLibrary,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lib by produceState<AlltagLibrary?>(null) { value = runCatching { loadLibrary(context) }.getOrDefault(AlltagLibrary.EMPTY) }
    var pack by rememberSaveable { mutableStateOf(initialPack) }
    var situation by rememberSaveable { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf("ueben") }
    val accent = SkillAccent.Sprechen

    val depth = when (tab) { "eigen" -> .47f; "hoeren" -> .73f; "ausdruecke" -> .53f; else -> .27f }
    val compact = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.20f ||
        androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 650
    EverydayRoomBackdrop(chapter = depth) {
        Column(modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp).testTag("alltag_screen")) {
            ImmersiveTopBar("Alltagsdeutsch", 0, 1, onBack, "alltag", accent = accent, showProgress = false)
            val library = lib
            if (library == null) {
                Text("Wird geladen …", style = daylightSerif(24.sp), color = Color.White, modifier = Modifier.padding(top = 18.dp))
                return@Column
            }
            if (library.expressions.isEmpty()) {
                Text("Die Pakete sind in diesem Build nicht enthalten.", style = body(), color = Color.White, modifier = Modifier.padding(top = 18.dp).testTag("alltag_empty"))
                return@Column
            }
            val filters: @Composable () -> Unit = {
                Spacer(Modifier.height(10.dp))
                Text("Gesprochenes Deutsch für Werk, Platz und Stuttgart", style = daylightSerif(24.sp), color = Color.White)
                if (onOpenLebenstage != null) {
                    Text(
                        "Ganzen Tag erleben: Lebenstage →", style = label(), color = SkillAccent.Sprechen.glow,
                        modifier = Modifier.clickable(role = Role.Button) { onOpenLebenstage() }.heightIn(min = 44.dp)
                            .padding(vertical = 12.dp).testTag("alltag_open_lebenstage")
                    )
                } else {
                    Spacer(Modifier.height(12.dp))
                }
                ChipRow(library.packs.map { it.id to shortPackTitle(it.id, it.titleDe) }, pack, "alltag_pack") { pack = it; situation = null }
                Spacer(Modifier.height(8.dp))
                val sits = library.packs.firstOrNull { it.id == pack }?.situations.orEmpty()
                ChipRow(listOf("" to "Alle") + sits.map { it.id to it.titleDe }, situation ?: "", "alltag_sit") { situation = it.ifEmpty { null } }
                Spacer(Modifier.height(10.dp))
                ChipRow(listOf("ueben" to "Sag's natürlich", "eigen" to "Mein Satz", "hoeren" to "Hören", "ausdruecke" to "Ausdrücke"), tab, "alltag_tab") { tab = it }
            }
            val pool = remember(library, pack, situation) {
                situation?.let { library.inSituation(it) } ?: library.inPack(pack)
            }
            if (!compact) filters()
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 14.dp)) {
                if (compact) filters()
                when (tab) {
                    "ueben" -> NativeDrill(
                        library, pool, onSpeak, onMissedPhrase, onUsedPhrase,
                        naturalnessState, onCoachNaturalness, onResetCoach,
                        contextDe = situation?.let { library.situationTitle(it) } ?: shortPackTitle(pack, "")
                    )
                    "eigen" -> OwnSentence(
                        library, pool, onSpeak, naturalnessState, onCoachNaturalness, onResetCoach,
                        contextDe = situation?.let { library.situationTitle(it) } ?: shortPackTitle(pack, "")
                    )
                    "hoeren" -> AlltagListeningRoom(pack, pool, onDictationMiss)
                    else -> ExpressionList(pool, onSpeak)
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    "Ausdrücke, Bedeutungen und Beispielsätze: Wiktionary (CC BY-SA 4.0), unverändert.",
                    style = small(), color = Color.White.copy(alpha = 0.55f), modifier = Modifier.testTag("alltag_source_note")
                )
            }
        }
    }
}

suspend fun loadAlltagLibrary(context: Context): AlltagLibrary = withContext(Dispatchers.IO) {
    AlltagPackParser.parse(context.assets.open(AlltagPackParser.ASSET).bufferedReader().use { it.readText() })
}

private fun shortPackTitle(id: String, fallback: String): String = when (id) {
    "arbeit" -> "Arbeit"
    "fussball" -> "Fußball"
    "alltag" -> "Alltag"
    else -> fallback
}

private fun body() = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
private fun small() = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
private fun label() = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp)

@Composable
private fun ChipRow(items: List<Pair<String, String>>, selected: String, tag: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (id, title) ->
            val on = id == selected
            Text(
                title, style = label(), color = if (on) Color.White else Color.White.copy(alpha = 0.75f),
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(if (on) SkillAccent.Sprechen.dot.copy(alpha = 0.45f) else Immersive.Surface2)
                    .clickable(role = Role.Tab) { onPick(id) }
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("${tag}_${id.ifEmpty { "alle" }}")
            )
        }
    }
}

@Composable
private fun Panel(tag: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Immersive.Surface1).padding(16.dp).testTag(tag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

private const val PREFS = "alltag_progress"

internal fun readAlltagProgress(context: Context, id: String): AlltagProgress =
    AlltagProgress.decode(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(id, null))

internal fun writeAlltagProgress(context: Context, id: String, p: AlltagProgress) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(id, p.encode()).apply()
}

internal fun alltagToday(): Long = System.currentTimeMillis() / 86_400_000L

/** Expressions practised before and due again today (for the Heute stint); unseen ones are not "due". */
internal fun alltagDueCount(context: Context): Int {
    val t = alltagToday()
    return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.values.count { raw ->
        val p = AlltagProgress.decode(raw as? String)
        p.lastDay >= 0 && AlltagDrillPlanner.isDue(p, t)
    }
}

/**
 * "Sag's wie ein Muttersprachler": 1) your version, 2) the native phrase, 3) your sentence with the phrase.
 */
@Composable
private fun NativeDrill(
    library: AlltagLibrary,
    pool: List<AlltagExpression>,
    onSpeak: (String) -> Unit,
    onMissedPhrase: (String, String, String) -> Unit,
    onUsedPhrase: (String) -> Unit,
    naturalnessState: NaturalnessCoachUiState,
    onCoachNaturalness: ((String, String) -> Unit)?,
    onResetCoach: () -> Unit,
    contextDe: String
) {
    val context = LocalContext.current
    var round by rememberSaveable { mutableIntStateOf(0) }
    val deck = remember(pool, round) { AlltagDrillPlanner.deck(pool, { readAlltagProgress(context, it) }, alltagToday()) }
    var index by rememberSaveable(pool, round) { mutableIntStateOf(0) }
    val item = deck.getOrNull(index)
    if (item == null) {
        Panel("alltag_drill_empty") {
            Text("Für heute ist hier alles geübt.", style = daylightSerif(22.sp), color = Color.White)
            Text("Wähl eine andere Situation oder hör im Raum „Hören“ echte Gespräche.", style = body(), color = Color.White.copy(alpha = 0.8f))
            ImmersiveButton("Neue Runde", { round++ }, "alltag_drill_restart", accent = SkillAccent.Sprechen)
        }
        return
    }
    var step by rememberSaveable(item.id) { mutableIntStateOf(0) }
    var mine by rememberSaveable(item.id) { mutableStateOf("") }
    var reuse by rememberSaveable(item.id) { mutableStateOf("") }
    var firstCheck by remember(item.id) { mutableStateOf<NaturalnessCheck?>(null) }
    var secondCheck by remember(item.id) { mutableStateOf<NaturalnessCheck?>(null) }
    LaunchedEffect(item.id) {
        writeAlltagProgress(context, item.id, AlltagDrillPlanner.recordSeen(readAlltagProgress(context, item.id), alltagToday()))
        onResetCoach()
    }
    val sense = item.firstSense
    val siblings = remember(item, library) {
        // Other native ways to say the same: entries sharing a plain synonym or the communicative function.
        val plain = item.plainWords.map { it.lowercase() }.toSet()
        library.expressions.filter { o ->
            o.id != item.id && o.kind != "partikel" &&
                (o.plainWords.any { it.lowercase() in plain } || (item.functions.isNotEmpty() && o.functions.firstOrNull() == item.functions.first() && o.packs.any { it in item.packs }))
        }.sortedBy { if (it.plainWords.any { p -> p.lowercase() in plain }) 0 else 1 }.take(3)
    }

    Text("${index + 1} von ${deck.size} · ${contextDe}".uppercase(), style = DaylightLabel, color = SkillAccent.Sprechen.glow)
    Spacer(Modifier.height(8.dp))
    Panel("alltag_drill_basic") {
        Text("Einfach gesagt", style = small(), color = Color.White.copy(alpha = 0.6f))
        val basic = if (item.plainWords.isNotEmpty()) item.plainWords.take(3).joinToString(" · ") else sense.meaning
        Text(basic, style = daylightReading(22.sp, 1.35f), color = Color.White, modifier = Modifier.testTag("alltag_drill_plain"))
        if (item.plainWords.isNotEmpty()) Text(sense.meaning, style = body(), color = Color.White.copy(alpha = 0.7f))
    }
    Spacer(Modifier.height(12.dp))
    when (step) {
        0 -> {
            Text("Wie würdest du das jetzt sagen? Sprich oder tipp einen ganzen Satz, so wie du redest.", style = body(), color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(8.dp))
            AlltagSpeakOrType(mine, { mine = it }, "alltag_drill_mine")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ImmersiveButton("Wie sagt man's natürlich?", {
                    firstCheck = if (mine.isBlank()) null else SpokenNaturalness.check(mine, library.expressions)
                    step = 1
                }, "alltag_drill_reveal", Modifier.weight(1f), accent = SkillAccent.Sprechen)
            }
        }
        else -> {
            if (mine.isNotBlank()) {
                Panel("alltag_drill_yours") {
                    Text("Deine Version", style = small(), color = Color.White.copy(alpha = 0.6f))
                    Text(mine, style = body(), color = Color.White)
                    firstCheck?.let { AlltagCheckView(it) }
                }
                Spacer(Modifier.height(10.dp))
            }
            Panel("alltag_drill_native") {
                Text("So sagt man's im Alltag", style = small(), color = Color.White.copy(alpha = 0.6f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.expression, style = daylightSerif(26.sp), color = Color.White, modifier = Modifier.weight(1f).testTag("alltag_drill_expression"))
                    SpeakButton { onSpeak(item.expression) }
                }
                Text(item.register, style = small(), color = SkillAccent.Sprechen.glow)
                sense.examples.take(2).forEach { ex ->
                    Text("„${ex.text}“", style = daylightReading(18.sp, 1.4f), color = Color.White.copy(alpha = 0.92f))
                    ex.quotedFrom?.let { Text("Beleg: $it", style = small(), color = Color.White.copy(alpha = 0.5f)) }
                }
                if (siblings.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Genauso natürlich", style = small(), color = Color.White.copy(alpha = 0.6f))
                    siblings.forEach { s ->
                        Text("${s.expression}  ·  ${s.firstSense.meaning.take(70)}", style = body(), color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (step == 1) {
                Text("Jetzt du: sag einen eigenen Satz mit „${item.expression}“, gern über deinen Tag.", style = body(), color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(8.dp))
                AlltagSpeakOrType(reuse, { reuse = it }, "alltag_drill_reuse")
                Spacer(Modifier.height(10.dp))
                ImmersiveButton("Prüfen", {
                    val c = SpokenNaturalness.check(reuse, library.expressions, item)
                    secondCheck = c
                    val p = readAlltagProgress(context, item.id)
                    if (c.usedTarget == true) {
                        writeAlltagProgress(context, item.id, AlltagDrillPlanner.recordUsed(p, alltagToday()))
                        onUsedPhrase(item.expression)
                    } else if (reuse.isNotBlank()) {
                        onMissedPhrase(reuse, item.firstExample?.text ?: item.expression, "Alltagsdeutsch: ${item.expression}")
                    }
                    step = 2
                }, "alltag_drill_check", enabled = reuse.isNotBlank(), accent = SkillAccent.Sprechen)
            } else {
                Panel("alltag_drill_result") {
                    Text("Dein Satz", style = small(), color = Color.White.copy(alpha = 0.6f))
                    Text(reuse, style = body(), color = Color.White)
                    secondCheck?.let { AlltagCheckView(it) }
                    val p = readAlltagProgress(context, item.id)
                    Text(
                        if (p.mastered) "Sitzt: an ${p.usedDays} Tagen selbst benutzt."
                        else "Selbst benutzt an ${p.usedDays} von ${AlltagDrillPlanner.MASTERED_AFTER_DAYS} Tagen. Die Wendung kommt wieder.",
                        style = small(), color = Color.White.copy(alpha = 0.7f)
                    )
                }
                if (onCoachNaturalness != null) {
                    Spacer(Modifier.height(10.dp))
                    AiCoachPanel(reuse.ifBlank { mine }, contextDe, naturalnessState, onCoachNaturalness)
                }
                Spacer(Modifier.height(12.dp))
                ImmersiveButton("Weiter", { index++ }, "alltag_drill_next", accent = SkillAccent.Sprechen)
            }
        }
    }
}

/**
 * "Mein Satz": the learner's own basic sentence; native phrases found through the Wiktionary synonyms of its words,
 * the rule-based check, and the optional AI coach for the correct and the natural version.
 */
@Composable
private fun OwnSentence(
    library: AlltagLibrary,
    pool: List<AlltagExpression>,
    onSpeak: (String) -> Unit,
    naturalnessState: NaturalnessCoachUiState,
    onCoachNaturalness: ((String, String) -> Unit)?,
    onResetCoach: () -> Unit,
    contextDe: String
) {
    var text by rememberSaveable { mutableStateOf("") }
    var checked by rememberSaveable { mutableStateOf<String?>(null) }
    Text("Sag oder tipp, was du sagen willst, so einfach wie du es sonst sagst.", style = body(), color = Color.White.copy(alpha = 0.85f))
    Spacer(Modifier.height(8.dp))
    AlltagSpeakOrType(text, { text = it }, "alltag_own")
    Spacer(Modifier.height(10.dp))
    ImmersiveButton("Natürlicher machen", { checked = text.trim(); onResetCoach() }, "alltag_own_check", enabled = text.isNotBlank(), accent = SkillAccent.Sprechen)
    val sentence = checked ?: return
    // Pack expressions first, then the whole library, so the chosen world leads.
    val alts = remember(sentence, pool, library) {
        (AlltagMatcher.alternativesFor(sentence, pool) + AlltagMatcher.alternativesFor(sentence, library.expressions))
            .distinctBy { it.second.id }.take(5)
    }
    val check = remember(sentence, library) { SpokenNaturalness.check(sentence, library.expressions) }
    Spacer(Modifier.height(12.dp))
    Panel("alltag_own_result") {
        Text(sentence, style = body(), color = Color.White)
        AlltagCheckView(check)
    }
    Spacer(Modifier.height(10.dp))
    Panel("alltag_own_alternatives") {
        Text("Wendungen zu deinem Satz", style = small(), color = Color.White.copy(alpha = 0.6f))
        if (alts.isEmpty()) {
            Text("Dazu steht in den Paketen keine Wendung. Probier ein anderes Wort oder frag den KI-Coach.", style = body(), color = Color.White.copy(alpha = 0.8f))
        }
        alts.forEach { (word, e) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("statt „$word“: ${e.expression}", style = label().copy(fontSize = 16.sp), color = Color.White)
                    Text(e.firstSense.meaning.take(90), style = small(), color = Color.White.copy(alpha = 0.7f))
                    e.firstExample?.let { Text("„${it.text}“", style = daylightReading(16.sp, 1.4f), color = Color.White.copy(alpha = 0.9f)) }
                }
                SpeakButton { onSpeak(e.firstExample?.text ?: e.expression) }
            }
        }
    }
    if (onCoachNaturalness != null) {
        Spacer(Modifier.height(10.dp))
        AiCoachPanel(sentence, contextDe, naturalnessState, onCoachNaturalness)
    }
}

@Composable
internal fun AlltagCheckView(c: NaturalnessCheck) {
    Text("${c.verdictDe} · ${c.score}/100", style = label(), color = if (c.score >= 75) Immersive.Good else Color.White, modifier = Modifier.testTag("alltag_check_verdict"))
    val found = buildList {
        if (c.usedExpressions.isNotEmpty()) add("Wendung: " + c.usedExpressions.joinToString(", "))
        if (c.particles.isNotEmpty()) add("Partikel: " + c.particles.joinToString(", "))
        if (c.shortForms.isNotEmpty()) add("Kurzformen: " + c.shortForms.joinToString(", "))
        if (c.discourseMarkers.isNotEmpty()) add("Gesprächswörter: " + c.discourseMarkers.joinToString(", "))
        if (c.stiffForms.isNotEmpty()) add("Klingt geschrieben: " + c.stiffForms.joinToString(", "))
    }
    found.forEach { Text(it, style = small(), color = Color.White.copy(alpha = 0.8f)) }
    c.hints.forEach { Text("→ $it", style = body(), color = Color.White.copy(alpha = 0.9f)) }
    Text("Regelbasierte Rückmeldung, keine KI. Grammatik prüft sie nicht.", style = small(), color = Color.White.copy(alpha = 0.5f))
}

/** Optional AI coach (the learner's own free Gemini key): correct version and native versions, labelled as AI. */
@Composable
private fun AiCoachPanel(
    sentence: String,
    contextDe: String,
    state: NaturalnessCoachUiState,
    onCoach: (String, String) -> Unit
) {
    Panel("alltag_ai_coach") {
        Text("KI-Coach: korrekt und natürlich", style = label(), color = Color.White)
        when (state) {
            NaturalnessCoachUiState.Idle -> {
                Text("Eine KI schlägt vor, wie dein Satz richtig und wie er locker klingt. Vorschläge sind modellgeschätzt.", style = small(), color = Color.White.copy(alpha = 0.7f))
                ImmersiveButton("KI fragen", { onCoach(sentence, "Alltag, gesprochen: $contextDe") }, "alltag_ai_ask", primary = false, enabled = sentence.isNotBlank(), accent = SkillAccent.Sprechen)
            }
            NaturalnessCoachUiState.Loading -> Text("KI denkt nach …", style = body(), color = Color.White.copy(alpha = 0.8f))
            is NaturalnessCoachUiState.Error -> Text(state.message, style = body(), color = Color.White.copy(alpha = 0.8f))
            is NaturalnessCoachUiState.Success -> {
                state.guidance.unnaturalFormDe?.let { Text("Klingt unnatürlich: „$it“", style = body(), color = Color.White) }
                Text(state.guidance.whyDe, style = body(), color = Color.White.copy(alpha = 0.85f))
                state.guidance.options.forEach { o ->
                    Text("${o.labelDe}: ${o.textDe}", style = body(), color = Color.White)
                }
                Text("KI-Vorschlag (modellgeschätzt), kein Muttersprachler-Urteil.", style = small(), color = Color.White.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun SpeakButton(onClick: () -> Unit) {
    androidx.compose.material3.IconButton(onClick = onClick, modifier = Modifier.testTag("alltag_speak")) {
        androidx.compose.material3.Icon(Icons.Rounded.PlayArrow, contentDescription = "Vorlesen (Sprachausgabe)", tint = Color.White)
    }
}

/** A text field with a microphone: speech recognition fills the field, the learner can still edit it. */
@Composable
internal fun AlltagSpeakOrType(value: String, onValue: (String) -> Unit, tag: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val speech = rememberGermanSpeechRecognizerController()
    var armed by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf<Boolean?>(null) }
    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    LaunchedEffect(Unit) {
        consent = try {
            context.applicationContext.contentDataStore.data.first()[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
        } catch (error: java.io.IOException) {
            false
        }
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        if (granted) { armed = true; speech.startListening() }
    }
    LaunchedEffect(speech.isListening, speech.finalTranscription) {
        if (armed && !speech.isListening && speech.finalTranscription.isNotBlank()) {
            onValue(speech.finalTranscription)
            armed = false
        }
    }
    OutlinedTextField(
        value = if (speech.isListening && armed) speech.liveTranscription else value,
        onValueChange = onValue,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        placeholder = { Text("Dein Satz …", color = Color.White.copy(alpha = 0.4f)) },
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SkillAccent.Sprechen.dot, unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
            cursorColor = Color.White
        ),
        minLines = 2
    )
    Spacer(Modifier.height(8.dp))
    if (speech.isAvailable) {
        if (consent == false) {
            ImmersiveButton("Sprachaufnahme erlauben", {
                consent = true
                scope.launch { context.applicationContext.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true } }
            }, "${tag}_consent", primary = false, accent = SkillAccent.Sprechen)
        } else {
            ImmersiveButton(
                if (speech.isListening) "Aufnahme stoppen" else "Einsprechen",
                {
                    when {
                        speech.isListening -> speech.stopListening()
                        hasPerm -> { armed = true; speech.startListening() }
                        else -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                "${tag}_mic", primary = false, accent = SkillAccent.Sprechen,
                icon = if (speech.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic
            )
        }
        speech.errorMessage?.takeIf { armed }?.let { Text(it, style = small(), color = Color.White.copy(alpha = 0.7f)) }
    }
}

@Composable
private fun ExpressionList(pool: List<AlltagExpression>, onSpeak: (String) -> Unit) {
    var shown by rememberSaveable(pool) { mutableIntStateOf(40) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val sorted = remember(pool) { pool.sortedWith(compareBy<AlltagExpression> { if (it.kind == "redewendung") 0 else 1 }.thenBy { it.expression.lowercase() }) }
    Text("${pool.size} Ausdrücke", style = small(), color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("alltag_list_count"))
    Spacer(Modifier.height(6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sorted.take(shown).forEach { e ->
            val isOpen = open == e.id
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1)
                    .clickable { open = if (isOpen) null else e.id }.padding(14.dp).testTag("alltag_expr_${e.id}"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.expression, style = label().copy(fontSize = 17.sp), color = Color.White, modifier = Modifier.weight(1f))
                    if (e.isSwabian) Text("schwäbisch", style = small(), color = SkillAccent.Sprechen.glow)
                }
                Text(e.firstSense.meaning, style = body(), color = Color.White.copy(alpha = 0.8f), maxLines = if (isOpen) 6 else 2)
                if (isOpen) {
                    e.senses.forEach { s ->
                        s.examples.take(2).forEach { ex -> Text("„${ex.text}“", style = daylightReading(16.sp, 1.4f), color = Color.White.copy(alpha = 0.92f)) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Quelle: Wiktionary · ${e.register}", style = small(), color = Color.White.copy(alpha = 0.5f), modifier = Modifier.weight(1f))
                        SpeakButton { onSpeak(e.firstExample?.text ?: e.expression) }
                    }
                }
            }
        }
    }
    if (shown < sorted.size) {
        Spacer(Modifier.height(10.dp))
        ImmersiveButton("Mehr zeigen", { shown += 40 }, "alltag_list_more", primary = false, accent = SkillAccent.Sprechen)
    }
}

private sealed interface ListenState {
    data object Loading : ListenState
    data class Ready(val episode: PodcastEpisodeItem, val transcript: PublishedTranscript, val feedTitle: String) : ListenState
    data class Failed(val message: String) : ListenState
}

/** Fast informal speech from a real talk podcast that fits the pack, as a speed-controlled dictation. */
@Composable
internal fun AlltagListeningRoom(packId: String, pool: List<AlltagExpression>, onMiss: (String, String) -> Unit,
    onCheckedOriginal: () -> Unit = {}) {
    val context = LocalContext.current
    var attempt by rememberSaveable(packId) { mutableIntStateOf(0) }
    val state by produceState<ListenState>(ListenState.Loading, packId, attempt) {
        value = ListenState.Loading
        value = withContext(Dispatchers.IO) { findInformalEpisode(context, packId, skip = attempt) }
    }
    Text("Schnell und umgangssprachlich", style = daylightSerif(22.sp), color = Color.White)
    Text(
        "Echte Gespräche aus Podcasts, passend zum Paket. Geübt werden die Stellen mit Wendungen, Partikeln und Kurzformen. " +
            "Tempo 0,75× bis 1,25×.",
        style = body(), color = Color.White.copy(alpha = 0.8f)
    )
    Spacer(Modifier.height(10.dp))
    when (val s = state) {
        ListenState.Loading -> Text("Suche eine Folge mit Transkript …", style = body(), color = Color.White.copy(alpha = 0.8f), modifier = Modifier.testTag("alltag_listen_loading"))
        is ListenState.Failed -> {
            Text(s.message, style = body(), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.testTag("alltag_listen_failed"))
            Spacer(Modifier.height(8.dp))
            ImmersiveButton("Nochmal versuchen", { attempt++ }, "alltag_listen_retry", primary = false, accent = SkillAccent.Sprechen)
        }
        is ListenState.Ready -> {
            val tagged = remember(s.transcript, pool) { AlltagListening.tag(s.transcript.cues, pool) }
            val heard = remember(tagged) { tagged.flatMap { it.expressions }.distinct().take(8) }
            Panel("alltag_listen_episode") {
                Text(s.feedTitle.uppercase(), style = DaylightLabel, color = SkillAccent.Sprechen.glow)
                Text(s.episode.title, style = label().copy(fontSize = 17.sp), color = Color.White)
                Text(
                    if (s.transcript.provenance == "AI_GENERATED") "Transkript: automatische Mitschrift, kann Fehler enthalten."
                    else "Transkript: vom Anbieter veröffentlicht.",
                    style = small(), color = Color.White.copy(alpha = 0.6f)
                )
                if (heard.isNotEmpty()) Text("Kommt in der Folge vor: " + heard.joinToString(", "), style = body(), color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("alltag_listen_heard"))
            }
            Spacer(Modifier.height(12.dp))
            val cues = remember(s.transcript, pool) { AlltagListening.dictationCues(s.transcript.cues, pool) }
            val publisher = s.transcript.provenance == "PUBLISHER_SUPPLIED_UNVERIFIED_TRANSCRIPT"
            FastSpeechDiktatSection(s.episode.audioUrl, cues, seedKey = "alltag:" + s.transcript.sourceUrl,
                onMiss = onMiss, publisherEvidence = publisher, onCheckedOriginal = onCheckedOriginal,
                noteDe = if (publisher) null else "Text: automatische Mitschrift, modellgeschätzt. Der Vergleich zählt nicht als Hörergebnis.")
            Spacer(Modifier.height(12.dp))
            ImmersiveButton("Andere Folge", { attempt++ }, "alltag_listen_next", primary = false, accent = SkillAccent.Sprechen)
        }
    }
}

/** First episode with a published transcript in the pack's informal feeds; [skip] steps to later ones. */
private suspend fun findInformalEpisode(context: Context, packId: String, skip: Int): ListenState {
    val registry = LiveFeedRegistryLoader.load(context).getOrNull()?.feeds.orEmpty()
    if (registry.isEmpty()) return ListenState.Failed("Keine Podcast-Quellen in diesem Build.")
    val order = AlltagListening.feedOrder(packId, registry.map { it.id to it.register })
    var skipped = 0
    for (id in order.take(6)) {
        val feed = registry.firstOrNull { it.id == id } ?: continue
        val episodes = PodcastRssClient.fetchFeed(context, feed.toFeedSpec()).getOrNull().orEmpty()
        for (ep in episodes.filter { !it.transcriptUrl.isNullOrBlank() && it.audioUrl.startsWith("https://") }.take(4)) {
            val t = PodcastTranscriptRepository.load(ep).getOrNull() ?: continue
            if (t.cues.none { it.startMs != null }) continue
            if (skipped++ < skip) continue
            return ListenState.Ready(ep, t, feed.title)
        }
    }
    return ListenState.Failed(
        "Gerade keine umgangssprachliche Folge mit Transkript erreichbar. Ohne Internet geht dieser Raum nicht."
    )
}
