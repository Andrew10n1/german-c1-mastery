package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.GoetheMockLoader
import com.example.data.curriculum.GoetheSchreiben2Training
import com.example.data.curriculum.GoetheSprechen1VortragBank
import com.example.data.curriculum.GoetheSprechen2Partner
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
import com.example.ui.ds.LocalEditorialWorldBackdropSlot
import com.example.ui.ds.SonareVoiceOrb
import com.example.ui.ds.SonareRooms
import com.example.ui.ds.SceneKind
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Teil 2 training entries (5 Dec 2026, redesign worker 1, UNCOMPILED). Flat, one violet accent, spec 4 / 5 / 6.
// Texts, answers and model replies come from GoetheMockLoader and are written by Instinct, not checked by humans.

private val T2Body = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal)
private val T2Small = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal)
private const val T2_SOURCE_NOTE = "Aufgaben und Lösungen sind KI-entworfen (modellgeschätzt), nicht von Menschen geprüft."

@Composable
private fun T2Panel(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun T2Input(
    value: String, placeholder: String, tag: String, minHeight: Int,
    singleLine: Boolean = false, label: String? = null, onChange: (String) -> Unit,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        keyboardOptions = if (singleLine) KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Next) else KeyboardOptions.Default,
        textStyle = T2Body.copy(color = Color.White),
        cursorBrush = SolidColor(Immersive.Violet),
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface2).padding(14.dp).testTag(tag).then(if (label == null) Modifier else Modifier.semantics { contentDescription = label }),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(placeholder, style = T2Body, color = Color.White.copy(alpha = 0.55f))
                }
                inner()
            }
        }
    )
}

/** Schreiben Teil 2: read the two letters, fill the gaps, then check locally. */
@Composable
fun Schreiben2TrainingRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val tasks by produceState<List<GoetheSchreiben2Training>?>(null, context) {
        value = withContext(Dispatchers.IO) { GoetheMockLoader.loadSchreiben2Training(context.applicationContext) }
    }
    Schreiben2TrainingRoom(tasks = tasks, onBack = onBack)
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun Schreiben2TrainingRoom(tasks: List<GoetheSchreiben2Training>?, onBack: () -> Unit) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = tasks?.firstOrNull { it.id == selectedId }
    var enterGaps by rememberSaveable(selectedId) { mutableStateOf(false) }
    val taskStates = rememberSaveableStateHolder()
    val pickerScroll = rememberScrollState()
    val goBack = { if (selected != null) selectedId = null else onBack() }
    BackHandler(enabled = selected != null, onBack = goBack)
    EditorialWritingRoom(if (selected == null) .29f else if (enterGaps) .92f else .68f, goBack, backTag = "s2t_back_btn") {
        if (selected == null) {
            ImmersivePicker(
                kicker = "SCHREIBEN · TEIL 2", title = "Formelle E-Mail",
                scene = SceneKind.Schreiben, accent = SkillAccent.Schreiben,
                backTag = "s2t_back_btn", onBack = onBack,
                loading = tasks == null, loadingText = "Aufgaben werden geladen …", loadingTag = "s2t_loading",
                emptyText = "Keine Aufgaben verfügbar.", listTag = "s2t_list",
                rows = tasks.orEmpty().mapIndexed { i, t ->
                    Triple(t.topicDe.ifBlank { "Aufgabe ${i + 1}" }, "${t.task.items.size} Lücken · ${t.task.minutes} Min. · KI-entworfen (modellgeschätzt)", { selectedId = t.id })
                },
                embedded = true, scrollState = pickerScroll, showRoomScene = false,
            )
        } else taskStates.SaveableStateProvider(selected.id) {
            val task = selected.task
            var answers by rememberSaveable { mutableStateOf(ArrayList(List(task.items.size) { "" })) }
            var checked by rememberSaveable { mutableStateOf(false) }
            val lettersScroll = rememberScrollState()
            val gapsScroll = rememberScrollState()
            val compact = LocalDensity.current.fontScale > 1.2f
            Column(Modifier.fillMaxSize().verticalScroll(if (enterGaps) gapsScroll else lettersScroll)
                .padding(horizontal = 20.dp).padding(top = if (compact) 50.dp else 76.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("TEIL 2 · ${task.minutes} MIN.", style = DaylightLabel, color = Immersive.Violet)
                Text(selected.topicDe, style = daylightSerif(32.sp).copy(lineHeight = 38.sp), color = Color.White,
                    modifier = Modifier.semantics { heading() })
                Text(T2_SOURCE_NOTE, style = T2Small, color = Color.White.copy(alpha = .72f), modifier = Modifier.testTag("s2t_authorship"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Briefe", "Lücken").forEachIndexed { i, label ->
                        val gaps = i == 1
                        FilterChip(selected = enterGaps == gaps, onClick = { enterGaps = gaps },
                            label = { Text(label) }, shape = CircleShape, modifier = Modifier.heightIn(min = 48.dp).testTag(if (gaps) "s2t_gaps_tab" else "s2t_letters_tab"),
                            colors = FilterChipDefaults.filterChipColors(containerColor = Immersive.Surface2, labelColor = Color.White,
                                selectedContainerColor = Immersive.Violet, selectedLabelColor = Immersive.Base))
                    }
                }
                if (!enterGaps) {
                    Text(task.instructionDe, style = T2Body, color = Color.White.copy(alpha = .85f))
                    T2Panel {
                        Text("Privater Brief", style = DaylightLabel, color = Immersive.Violet)
                        Text(task.letter1De, style = T2Body, color = Color.White, modifier = Modifier.testTag("s2t_letter1"))
                    }
                    T2Panel {
                        Text("Formeller Brief", style = DaylightLabel, color = Immersive.Violet)
                        Text(task.letter2De, style = T2Body, color = Color.White, modifier = Modifier.testTag("s2t_letter2"))
                    }
                    AppButton("Zu den Lücken", { enterGaps = true }, tag = "s2t_go_to_gaps")
                } else {
                    val entered = answers.count { it.isNotBlank() }
                    Text("$entered von ${task.items.size} Lücken ausgefüllt", style = T2Small, color = Color.White.copy(alpha = .75f),
                        modifier = Modifier.testTag("s2t_progress"))
                    if (task.exampleAnswer.isNotBlank()) Text("Beispiel (0): ${task.exampleAnswer}", style = T2Small, color = Color.White.copy(alpha = .75f))
                    val contexts = remember(task.letter2De) { schreiben2GapContexts(task.letter2De) }
                    task.items.forEachIndexed { i, gap ->
                        val value = answers.getOrNull(i).orEmpty()
                        val label = "Lücke ${gap.n}"
                        Text(label, style = DaylightLabel, color = Color.White.copy(alpha = .8f))
                        contexts[gap.n]?.let { excerpt ->
                            Text(excerpt, style = T2Small, color = Color.White.copy(alpha = .78f), modifier = Modifier.testTag("s2t_context_${gap.n}"))
                        }
                        T2Input(value, "Fehlende Wörter", "s2t_input_${gap.n}", 52, singleLine = true, label = label) { input ->
                            answers = ArrayList(List(task.items.size) { j -> if (i == j) input else answers.getOrNull(j).orEmpty() })
                            checked = false
                        }
                        if (checked) {
                            if (GoetheMockLoader.isCorrect(value, gap.answers)) {
                                Text("Richtig", style = T2Small, color = Immersive.Good, modifier = Modifier.testTag("s2t_correct_${gap.n}"))
                            } else {
                                Text("Lösung: ${gap.answers.joinToString(" / ")}", style = T2Small, color = Color.White.copy(alpha = .8f), modifier = Modifier.testTag("s2t_solution_${gap.n}"))
                            }
                        }
                    }
                    AppButton("Prüfen", { checked = true }, enabled = entered > 0, tag = "s2t_check")
                    if (checked) {
                        val right = task.items.indices.count { i -> GoetheMockLoader.isCorrect(answers.getOrNull(i).orEmpty(), task.items[i].answers) }
                        Text("$right von ${task.items.size} richtig · anhand der hinterlegten Lösungen", style = T2Body.copy(fontWeight = FontWeight.SemiBold), color = Color.White,
                            modifier = Modifier.testTag("s2t_score"))
                    }
                    if (task.scoringNoteDe.isNotBlank()) Text(task.scoringNoteDe, style = T2Small, color = Color.White.copy(alpha = .72f))
                    AppButton("Zurück zu den Briefen", { enterGaps = false }, style = AppButtonStyle.Secondary, tag = "s2t_return_to_letters")
                }
            }
        }
    }
}

/** Keep each gap in the context of the app's original letter, without exposing any answers. */
private fun schreiben2GapContexts(letter: String): Map<Int, String> {
    val marks = Regex("__\\((\\d+)\\)__")
    val words = Regex("\\s+")
    return marks.findAll(letter).mapNotNull { mark ->
        val n = mark.groupValues[1].toIntOrNull() ?: return@mapNotNull null
        val before = marks.replace(letter.substring(0, mark.range.first)) { "[${it.groupValues[1].toIntOrNull() ?: "…"}]" }.trim().split(words)
        val after = marks.replace(letter.substring(mark.range.last + 1)) { "[${it.groupValues[1].toIntOrNull() ?: "…"}]" }.trim().split(words)
        val leading = if (before.size > 7) "… " else ""
        val trailing = if (after.size > 7) " …" else ""
        val excerpt = (before.takeLast(7) + "⟦$n⟧" + after.take(7)).filter { it.isNotEmpty() }.joinToString(" ")
            .replace(Regex(" +([,.;:!?])"), "$1")
        n to (leading + excerpt + trailing)
    }.toMap()
}

/** Scripted partner preparation. It has no microphone, live agent, or assessment. */
@Composable
fun Sprechen2PartnerRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val scenarios by produceState<List<GoetheSprechen2Partner>?>(null, context) {
        value = withContext(Dispatchers.IO) { GoetheMockLoader.loadSprechen2Partner(context.applicationContext) }
    }
    Sprechen2PartnerRoom(scenarios, onBack)
}

@Composable
internal fun Sprechen2PartnerRoom(scenarios: List<GoetheSprechen2Partner>?, onBack: () -> Unit) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = scenarios?.firstOrNull { it.id == selectedId && it.turns.isNotEmpty() }
    val drafts = rememberSaveableStateHolder()
    val shelfScroll = rememberScrollState()
    if (selected == null) {
        SpeakingRehearsalFrame("s2p_back_btn", onBack) {
            ImmersivePicker(
                kicker = "SPRECHEN · TEIL 2", title = "Gespräch proben",
                scene = SceneKind.Sprechen, accent = SkillAccent.Sprechen,
                backTag = "s2p_back_btn", onBack = onBack,
                loading = scenarios == null, loadingText = "Szenarien werden geladen …", loadingTag = "s2p_loading",
                emptyText = "Keine Szenarien verfügbar.", listTag = "s2p_list",
                rows = scenarios.orEmpty().filter { it.turns.isNotEmpty() }.mapIndexed { i, s ->
                    Triple(s.topicDe.ifBlank { "Szenario ${i + 1}" }, "${s.turns.size} Gesprächszüge · KI-entworfen (modellgeschätzt)", { selectedId = s.id })
                },
                embedded = true, scrollState = shelfScroll, showRoomScene = false,
            )
        }
        return
    }
    drafts.SaveableStateProvider("partner:${selected.id}") {
        var activeTurn by rememberSaveable { mutableStateOf(-1) }
        var answers by rememberSaveable { mutableStateOf(ArrayList(List(selected.turns.size) { "" })) }
        var revealed by rememberSaveable { mutableStateOf(arrayListOf<Int>()) }
        val index = activeTurn.coerceIn(-1, selected.turns.lastIndex)
        val setup = index < 0
        val goBack = { if (setup) selectedId = null else activeTurn = index - 1 }
        val compact = LocalDensity.current.fontScale > 1.2f
        val isRevealed = index in revealed
        BackHandler(onBack = goBack)
        FocusVoiceRoomArtwork(if (setup) .44f else (.61f + .23f * index / selected.turns.size + if (isRevealed) .08f else 0f))
        androidx.compose.runtime.key(index) {
          val scroll = rememberScrollState()
          SpeakingRehearsalFrame("s2p_back_btn", goBack, showPhoto = true) {
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp)
                    .padding(top = if (compact) 52.dp else 78.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (setup) {
                    Text("GESPRÄCH · ${selected.turns.size} ZÜGE", style = DaylightLabel, color = Immersive.Violet)
                    Text(selected.topicDe, style = daylightSerif(32.sp).copy(lineHeight = 37.sp), color = Color.White,
                        modifier = Modifier.semantics { heading() })
                } else {
                    Text("ZUG ${index + 1} VON ${selected.turns.size}", style = DaylightLabel, color = Immersive.Violet, modifier = Modifier.testTag("s2p_counter"))
                    Text(selected.turns[index].moveDe.ifBlank { selected.topicDe }, style = daylightSerif(30.sp).copy(lineHeight = 36.sp), color = Color.White,
                        modifier = Modifier.semantics { heading() })
                }
                Text("KI-entworfen (modellgeschätzt), nicht von Menschen geprüft. Keine Aufnahme oder Bewertung.",
                    style = T2Small, color = Color.White.copy(alpha = .74f), modifier = Modifier.testTag("s2p_authorship"))
                Text("Foto: Bahnfrend · CC BY-SA 4.0", style = T2Small, color = Color.White.copy(alpha = .65f), modifier = Modifier.testTag("s2p_room_photo_credit"))
                if (setup) {
                    val task = selected.task
                    T2Panel {
                        Text(task.situationDe, style = T2Body, color = Color.White, modifier = Modifier.testTag("s2p_situation"))
                        task.options.forEachIndexed { i, option -> Text("${i + 1}. $option", style = T2Body, color = Color.White) }
                        Text(task.instructionDe, style = T2Body, color = Color.White)
                        if (task.contentPoints.isNotEmpty()) {
                            Text("Sprechen Sie über: ${task.contentPoints.joinToString(", ")}", style = T2Body, color = Color.White,
                                modifier = Modifier.testTag("s2p_points"))
                        }
                    }
                    AppButton("Gespräch starten", { activeTurn = 0 }, tag = "s2p_start")
                } else {
                    val turn = selected.turns[index]
                    T2Panel {
                        Text("GEGENÜBER · VORGEGEBENER ZUG", style = DaylightLabel, color = Color.White.copy(alpha = .75f))
                        Text(turn.partnerDe, style = T2Body.copy(fontSize = 17.sp), color = Color.White, modifier = Modifier.testTag("s2p_partner"))
                    }
                    Text("Antworten Sie laut oder halten Sie Ihre Antwort hier fest.", style = T2Small, color = Color.White.copy(alpha = .74f))
                    T2Input(answers.getOrNull(index).orEmpty(), "Ihre Antwort", "s2p_input", 92, label = "Ihre eigene Antwort") { answer ->
                        answers = ArrayList(List(selected.turns.size) { i -> if (i == index) answer.take(2_000) else answers.getOrNull(i).orEmpty() })
                    }
                    val hasNext = index < selected.turns.lastIndex
                    AppButton(if (hasNext) "Nächster Zug" else "Gespräch beenden", {
                        if (hasNext) activeTurn = index + 1 else { drafts.removeState("partner:${selected.id}"); selectedId = null }
                    }, tag = if (hasNext) "s2p_next" else "s2p_done")
                    if (turn.modelDe.isNotBlank()) {
                        AppButton(if (isRevealed) "Musterantwort ausblenden" else "Musterantwort zeigen", {
                            revealed = ArrayList(if (isRevealed) revealed - index else revealed + index)
                        }, style = AppButtonStyle.Secondary, tag = "s2p_reveal")
                        if (isRevealed) {
                            T2Panel {
                                Text("MUSTERANTWORT · MODELLGESCHÄTZT", style = DaylightLabel, color = Immersive.Violet)
                                Text(turn.modelDe, style = T2Body, color = Color.White, modifier = Modifier.testTag("s2p_model"))
                            }
                        }
                    }
                    AppButton("Zu den Szenarien", { selectedId = null }, style = AppButtonStyle.Tertiary, tag = "s2p_scenarios")
                }
            }
        }
        }
    }
}

/** The mounted voice scene and the Back target stay in place while content scrolls. */
@Composable
internal fun SpeakingRehearsalFrame(backTag: String, onBack: () -> Unit, showPhoto: Boolean = false, content: @Composable () -> Unit) {
    val backdrop = LocalEditorialWorldBackdropSlot.current
    val compact = LocalDensity.current.fontScale > 1.2f
    EditorialPinnedPracticeRoom(backTag = backTag, onBack = onBack, artwork = {
        Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(.78f).height(if (compact) 185.dp else 260.dp).padding(top = 42.dp, end = 8.dp)) {
            if (showPhoto) Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(.74f).height(if (compact) 138.dp else 205.dp).clip(RoundedCornerShape(24.dp))) {
                Image(painterResource(com.example.R.drawable.photo_speak_munich), contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize().alpha(if (compact) .22f else .38f))
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Immersive.Base))))
            }
            if (backdrop != null) backdrop(Modifier.matchParentSize(), Immersive.Base)
            else SonareVoiceOrb(SonareRooms.Sprechen, active = false, modifier = Modifier.matchParentSize())
        }
    }, content = content)
}

/** Presentation rehearsal from the bundled topic bank. The learner's notes never leave the room. */
@Composable
fun Sprechen1VortragRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val bank by produceState<GoetheSprechen1VortragBank?>(null, context) {
        value = withContext(Dispatchers.IO) { GoetheMockLoader.loadSprechen1Vortrag(context.applicationContext) }
    }
    Sprechen1VortragRoom(bank, onBack)
}

@Composable
internal fun Sprechen1VortragRoom(bank: GoetheSprechen1VortragBank?, onBack: () -> Unit) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = bank?.topics?.firstOrNull { it.id == selectedId }
    val shelfScroll = rememberScrollState()
    val drafts = rememberSaveableStateHolder()
    if (bank == null || selected == null) {
        SpeakingRehearsalFrame("s1v_back_btn", onBack) {
            ImmersivePicker(
                kicker = "SPRECHEN · TEIL 1", title = "Vortrag vorbereiten",
                scene = SceneKind.Sprechen, accent = SkillAccent.Sprechen,
                backTag = "s1v_back_btn", onBack = onBack,
                loading = bank == null, loadingText = "Themen werden geladen …", loadingTag = "s1v_loading",
                emptyText = "Keine Vortragsthemen verfügbar.", listTag = "s1v_list",
                rows = bank?.topics.orEmpty().mapIndexed { i, topic ->
                    Triple(topic.topicDe.ifBlank { "Thema ${i + 1}" }, "${topic.points.size} Inhaltspunkte · KI-entworfen (modellgeschätzt)", { selectedId = topic.id })
                },
                embedded = true, scrollState = shelfScroll, showRoomScene = false,
            )
        }
        return
    }
    drafts.SaveableStateProvider("vortrag:${selected.id}") {
        var showIdeas by rememberSaveable { mutableStateOf(false) }
        var showPhrases by rememberSaveable { mutableStateOf(false) }
        var showModel by rememberSaveable { mutableStateOf(false) }
        var notes by rememberSaveable { mutableStateOf("") }
        val hasPhrases = bank.redemittel.values.any { it.isNotEmpty() }
        val close = { selectedId = null }
        val compact = LocalDensity.current.fontScale > 1.2f
        BackHandler(onBack = close)
        FocusVoiceRoomArtwork(when { showModel -> .94f; showPhrases || showIdeas -> .74f; else -> .5f })
        SpeakingRehearsalFrame("s1v_back_btn", close, showPhoto = true) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
                .padding(top = if (compact) 52.dp else 78.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("VORTRAG · CA. 3–4 MINUTEN", style = DaylightLabel, color = Immersive.Violet)
                Text(selected.topicDe, style = daylightSerif(32.sp).copy(lineHeight = 38.sp), color = Color.White,
                    modifier = Modifier.semantics { heading() })
                Text("KI-entworfen (modellgeschätzt), nicht von Menschen geprüft. Keine Aufnahme oder Bewertung.", style = T2Small,
                    color = Color.White.copy(alpha = .74f), modifier = Modifier.testTag("s1v_authorship"))
                Text("Foto: Bahnfrend · CC BY-SA 4.0", style = T2Small, color = Color.White.copy(alpha = .65f), modifier = Modifier.testTag("s1v_room_photo_credit"))
                T2Panel {
                    Text("Vorbereitung: ${selected.prepMinutes} Minuten", style = T2Small, color = Immersive.Violet, modifier = Modifier.testTag("s1v_prep"))
                    Text(selected.stimulusDe, style = T2Body, color = Color.White, modifier = Modifier.testTag("s1v_stimulus"))
                    selected.points.forEachIndexed { i, item -> Text("${i + 1}. $item", style = T2Body, color = Color.White) }
                }
                Text("Ihre Stichpunkte", style = daylightSerif(25.sp), color = Color.White,
                    modifier = Modifier.semantics { heading() })
                T2Input(notes, "Notizen für den Vortrag", "s1v_input", 96, label = "Ihre Stichpunkte") { notes = it.take(2_000) }
                if (selected.ideas.isNotEmpty()) {
                    AppButton(if (showIdeas) "Ideen ausblenden" else "Ideen zu den Punkten zeigen", { showIdeas = !showIdeas },
                        style = AppButtonStyle.Secondary, tag = "s1v_reveal")
                    if (showIdeas) T2Panel {
                        Text("IDEEN · MODELLGESCHÄTZT", style = DaylightLabel, color = Immersive.Violet)
                        selected.ideas.forEach { Text("· $it", style = T2Body, color = Color.White, modifier = Modifier.testTag("s1v_ideas")) }
                    }
                }
                if (hasPhrases) {
                    AppButton(if (showPhrases) "Redemittel ausblenden" else "Redemittel zeigen", { showPhrases = !showPhrases },
                        style = AppButtonStyle.Secondary, tag = "s1v_phrase_toggle")
                    if (showPhrases) bank.redemittel.forEach { (phase, phrases) ->
                        if (phrases.isNotEmpty()) T2Panel {
                            Text(phaseLabelDe(phase), style = DaylightLabel, color = Immersive.Violet)
                            phrases.forEach { Text("· $it", style = T2Body, color = Color.White, modifier = Modifier.testTag("s1v_redemittel_$phase")) }
                        }
                    }
                }
                selected.modelVortragDe?.takeIf { it.isNotBlank() }?.let { model ->
                    AppButton(if (showModel) "Muster-Vortrag ausblenden" else "Muster-Vortrag zeigen", { showModel = !showModel },
                        style = AppButtonStyle.Secondary, tag = "s1v_model_reveal")
                    if (showModel) T2Panel {
                        Text("MUSTER-VORTRAG · MODELLGESCHÄTZT", style = DaylightLabel, color = Immersive.Violet)
                        Text(model, style = T2Body, color = Color.White, modifier = Modifier.testTag("s1v_model"))
                    }
                }
                AppButton("Zu den Themen", close, style = AppButtonStyle.Tertiary, tag = "s1v_topics")
            }
        }
    }
}

private fun phaseLabelDe(phase: String): String = when (phase) {
    "einleitung" -> "REDEMITTEL · EINLEITUNG"
    "ueberleitung" -> "REDEMITTEL · ÜBERLEITUNG"
    "abwaegen" -> "REDEMITTEL · ABWÄGEN"
    "schluss" -> "REDEMITTEL · SCHLUSS"
    else -> "REDEMITTEL · ${phase.uppercase()}"
}
