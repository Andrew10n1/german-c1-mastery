package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.SceneKind
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif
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
private fun T2Input(value: String, placeholder: String, tag: String, minHeight: Int, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = T2Body.copy(color = Color.White),
        cursorBrush = SolidColor(Immersive.Violet),
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface2).padding(14.dp).testTag(tag),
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

@Composable
private fun T2Page(backTag: String, onBack: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    FocusVoiceRoomArtwork()
    // Dots draws nothing: the Waves bars must not show through between panels.
    ImmersiveBackdrop(accent = SkillAccent.Schreiben, decor = com.example.ui.ds.HeroDecor.Dots) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            com.example.ui.ds.DsBackAction(text = "Zurück", onClick = onBack, testTag = backTag)
            content()
        }
    }
}

/** Schreiben Teil 2 Übung: formelle E-Mail (Lückentext), picker then task. */
@Composable
fun Schreiben2TrainingRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val tasks by produceState<List<GoetheSchreiben2Training>?>(null, context) {
        value = withContext(Dispatchers.IO) { GoetheMockLoader.loadSchreiben2Training(context.applicationContext) }
    }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val loaded = tasks
    val selected = loaded?.firstOrNull { it.id == selectedId }
    if (selected == null) {
        ImmersivePicker(
            kicker = "SCHREIBEN · TEIL 2", title = "Teil 2 Übung: formelle E-Mail",
            scene = SceneKind.Schreiben, accent = SkillAccent.Schreiben,
            backTag = "s2t_back_btn", onBack = onBack,
            loading = loaded == null, loadingText = "Aufgaben werden geladen …", loadingTag = "s2t_loading",
            emptyText = "Keine Aufgaben verfügbar.", listTag = "s2t_list",
            rows = loaded.orEmpty().mapIndexed { i, t ->
                Triple(t.topicDe.ifBlank { "Aufgabe ${i + 1}" }, "${t.task.items.size} Lücken · ${t.task.minutes} Min. · KI-entworfen (modellgeschätzt)", { selectedId = t.id })
            },
        )
        return
    }
    val t = selected.task
    val ans = remember(selected.id) { mutableStateMapOf<Int, String>() }
    var checked by remember(selected.id) { mutableStateOf(false) }
    T2Page(backTag = "s2t_back_btn", onBack = { selectedId = null }) {
        Text("TEIL 2 · ${t.minutes} MIN.", style = DaylightLabel, color = Immersive.Violet)
        Text(
            selected.topicDe,
            style = daylightSerif(28.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 32.sp),
            color = Color.White
        )
        Text(t.instructionDe, style = T2Body, color = Color.White.copy(alpha = 0.85f))
        T2Panel { Text(t.letter1De, style = T2Body, color = Color.White, modifier = Modifier.testTag("s2t_letter1")) }
        T2Panel { Text(t.letter2De, style = T2Body, color = Color.White, modifier = Modifier.testTag("s2t_letter2")) }
        if (t.exampleAnswer.isNotBlank()) {
            Text("Beispiel (0): ${t.exampleAnswer}", style = T2Small, color = Color.White.copy(alpha = 0.65f))
        }
        t.items.forEach { gap ->
            Text("Lücke ${gap.n}", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
            T2Input(ans[gap.n].orEmpty(), "Fehlende Wörter", "s2t_input_${gap.n}", 52) { v -> ans[gap.n] = v; checked = false }
            if (checked && !GoetheMockLoader.isCorrect(ans[gap.n].orEmpty(), gap.answers)) {
                Text("Lösung: ${gap.answers.joinToString(" / ")}", style = T2Small, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("s2t_solution_${gap.n}"))
            }
        }
        AppButton("Prüfen", { checked = true }, Modifier.fillMaxWidth(), AppButtonStyle.Primary, tag = "s2t_check")
        if (checked) {
            val right = t.items.count { GoetheMockLoader.isCorrect(ans[it.n].orEmpty(), it.answers) }
            Text("$right von ${t.items.size} richtig", style = T2Body.copy(fontWeight = FontWeight.SemiBold), color = Immersive.Good, modifier = Modifier.testTag("s2t_score"))
        }
        if (t.scoringNoteDe.isNotBlank()) {
            Text(t.scoringNoteDe, style = T2Small, color = Color.White.copy(alpha = 0.6f))
        }
        Text(T2_SOURCE_NOTE, style = T2Small, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("s2t_authorship"))
    }
}

/** Sprechen Teil 2 Gespräch: Partner. Situation first, then six scripted partner turns with a model reply each. */
@Composable
fun Sprechen2PartnerRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val scenarios by produceState<List<GoetheSprechen2Partner>?>(null, context) {
        value = withContext(Dispatchers.IO) { GoetheMockLoader.loadSprechen2Partner(context.applicationContext) }
    }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var turnIndex by rememberSaveable(selectedId) { mutableStateOf(-1) }
    val loaded = scenarios
    val selected = loaded?.firstOrNull { it.id == selectedId }
    if (selected == null) {
        ImmersivePicker(
            kicker = "SPRECHEN · TEIL 2", title = "Teil 2 Gespräch: Partner",
            scene = SceneKind.Sprechen, accent = SkillAccent.Sprechen,
            backTag = "s2p_back_btn", onBack = onBack,
            loading = loaded == null, loadingText = "Szenarien werden geladen …", loadingTag = "s2p_loading",
            emptyText = "Keine Szenarien verfügbar.", listTag = "s2p_list",
            rows = loaded.orEmpty().mapIndexed { i, s ->
                Triple(s.topicDe.ifBlank { "Szenario ${i + 1}" }, "${s.turns.size} Gesprächszüge · KI-entworfen (modellgeschätzt)", { selectedId = s.id })
            },
        )
        return
    }
    val t = selected.task
    T2Page(backTag = "s2p_back_btn", onBack = { selectedId = null }) {
        if (turnIndex < 0) {
            Text("GESPRÄCH · ${selected.turns.size} ZÜGE", style = DaylightLabel, color = Immersive.Violet)
            Text(
                selected.topicDe,
                style = daylightSerif(28.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 32.sp),
                color = Color.White
            )
            // One body style and one 10dp rhythm for situation, options, instruction and points.
            T2Panel {
                Text(t.situationDe, style = T2Body, color = Color.White, modifier = Modifier.testTag("s2p_situation"))
                t.options.forEachIndexed { i, o -> Text("${i + 1}. $o", style = T2Body, color = Color.White) }
                Text(t.instructionDe, style = T2Body, color = Color.White)
                if (t.contentPoints.isNotEmpty()) {
                    Text("Sprechen Sie über: ${t.contentPoints.joinToString(", ")}", style = T2Body, color = Color.White, modifier = Modifier.testTag("s2p_points"))
                }
            }
            AppButton("Gespräch starten", { turnIndex = 0 }, Modifier.fillMaxWidth(), AppButtonStyle.Primary, tag = "s2p_start")
            Text(T2_SOURCE_NOTE.replace("Aufgaben und Lösungen", "Szenarien und Musterantworten"), style = T2Small, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("s2p_authorship"))
            return@T2Page
        }
        val turn = selected.turns[turnIndex.coerceIn(0, selected.turns.lastIndex)]
        var answer by remember(selected.id, turnIndex) { mutableStateOf("") }
        var revealed by remember(selected.id, turnIndex) { mutableStateOf(false) }
        Text("ZUG ${turnIndex + 1} VON ${selected.turns.size}", style = DaylightLabel, color = Immersive.Violet, modifier = Modifier.testTag("s2p_counter"))
        if (turn.moveDe.isNotBlank()) {
            Text(turn.moveDe, style = T2Small, color = Color.White.copy(alpha = 0.65f))
        }
        T2Panel {
            Text("Gesprächspartner", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
            Text(turn.partnerDe, style = T2Body.copy(fontSize = 17.sp), color = Color.White, modifier = Modifier.testTag("s2p_partner"))
        }
        Text("Antworten Sie laut oder tippen Sie Ihre Antwort.", style = T2Small, color = Color.White.copy(alpha = 0.65f))
        T2Input(answer, "Ihre Antwort", "s2p_input", 96) { answer = it }
        if (!revealed) {
            AppButton("Musterantwort zeigen", { revealed = true }, Modifier.fillMaxWidth(), AppButtonStyle.Secondary, tag = "s2p_reveal")
        } else {
            T2Panel {
                Text("Musterantwort", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
                Text(turn.modelDe, style = T2Body, color = Color.White, modifier = Modifier.testTag("s2p_model"))
            }
            if (turnIndex < selected.turns.lastIndex) {
                AppButton("Nächster Zug", { turnIndex += 1 }, Modifier.fillMaxWidth(), AppButtonStyle.Primary, tag = "s2p_next")
            } else {
                AppButton("Gespräch beenden", { selectedId = null }, Modifier.fillMaxWidth(), AppButtonStyle.Primary, tag = "s2p_done")
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

// 9 Dec 2026 (Instinct): Sprechen Teil 1 Vortrag training, wired to the
// c1_sprechen_teil1_vortrag.json bank. Mirrors Sprechen2PartnerRoute: picker ->
// prep page with stimulus, points, phase Redemittel and revealable idea bullets.
@Composable
fun Sprechen1VortragRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val bank by produceState<GoetheSprechen1VortragBank?>(null, context) {
        value = withContext(Dispatchers.IO) { GoetheMockLoader.loadSprechen1Vortrag(context.applicationContext) }
    }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val loaded = bank
    val selected = loaded?.topics?.firstOrNull { it.id == selectedId }
    if (selected == null) {
        ImmersivePicker(
            kicker = "SPRECHEN · TEIL 1", title = "Teil 1 Vortrag: Themen",
            scene = SceneKind.Sprechen, accent = SkillAccent.Sprechen,
            backTag = "s1v_back_btn", onBack = onBack,
            loading = loaded == null, loadingText = "Themen werden geladen …", loadingTag = "s1v_loading",
            emptyText = "Keine Vortragsthemen verfügbar.", listTag = "s1v_list",
            rows = loaded?.topics.orEmpty().mapIndexed { i, t ->
                Triple(t.topicDe.ifBlank { "Thema ${i + 1}" }, "${t.points.size} Inhaltspunkte · KI-entworfen (modellgeschätzt)", { selectedId = t.id })
            },
        )
        return
    }
    T2Page(backTag = "s1v_back_btn", onBack = { selectedId = null }) {
        var ideasShown by remember(selected.id) { mutableStateOf(false) }
        var notes by remember(selected.id) { mutableStateOf("") }
        Text("VORTRAG · CA. 3-4 MINUTEN", style = DaylightLabel, color = Immersive.Violet)
        Text(
            selected.topicDe,
            style = daylightSerif(28.sp).copy(fontWeight = FontWeight.Normal, lineHeight = 32.sp),
            color = Color.White
        )
        T2Panel {
            Text(selected.stimulusDe, style = T2Body, color = Color.White, modifier = Modifier.testTag("s1v_stimulus"))
            Text("Vorbereitung: ${selected.prepMinutes} Minuten", style = T2Small, color = Color.White.copy(alpha = 0.65f), modifier = Modifier.testTag("s1v_prep"))
            selected.points.forEachIndexed { i, p -> Text("${i + 1}. $p", style = T2Body, color = Color.White) }
        }
        loaded?.redemittel.orEmpty().forEach { (phase, phrases) ->
            if (phrases.isNotEmpty()) {
                T2Panel {
                    Text(phaseLabelDe(phase), style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
                    phrases.forEach { Text("· $it", style = T2Small, color = Color.White, modifier = Modifier.testTag("s1v_redemittel_$phase")) }
                }
            }
        }
        Text("Notieren Sie Stichpunkte für Ihren Vortrag.", style = T2Small, color = Color.White.copy(alpha = 0.65f))
        T2Input(notes, "Ihre Stichpunkte", "s1v_input", 96) { notes = it }
        if (!ideasShown) {
            AppButton("Ideen zu den Punkten zeigen", { ideasShown = true }, Modifier.fillMaxWidth(), AppButtonStyle.Secondary, tag = "s1v_reveal")
        } else {
            T2Panel {
                Text("Ideen (modellgeschätzt)", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
                selected.ideas.forEach { Text("· $it", style = T2Body, color = Color.White, modifier = Modifier.testTag("s1v_ideas")) }
            }
        }
        val model = selected.modelVortragDe
        if (!model.isNullOrBlank()) {
            var modelShown by remember(selected.id) { mutableStateOf(false) }
            if (!modelShown) {
                AppButton("Muster-Vortrag zeigen", { modelShown = true }, Modifier.fillMaxWidth(), AppButtonStyle.Secondary, tag = "s1v_model_reveal")
            } else {
                T2Panel {
                    Text("Muster-Vortrag (modellgeschätzt)", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f))
                    Text(model, style = T2Body, color = Color.White, modifier = Modifier.testTag("s1v_model"))
                }
            }
        }
        Text(T2_SOURCE_NOTE.replace("Aufgaben und Lösungen", "Themen, Punkte und Redemittel"), style = T2Small, color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("s1v_authorship"))
        Spacer(Modifier.height(4.dp))
    }
}

private fun phaseLabelDe(phase: String): String = when (phase) {
    "einleitung" -> "REDEMITTEL · EINLEITUNG"
    "ueberleitung" -> "REDEMITTEL · ÜBERLEITUNG"
    "abwaegen" -> "REDEMITTEL · ABWÄGEN"
    "schluss" -> "REDEMITTEL · SCHLUSS"
    else -> "REDEMITTEL · ${phase.uppercase()}"
}
