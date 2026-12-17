package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import com.example.audio.rememberPlacementSpeakingRecognizer
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import com.example.domain.engine.PlacementDictation
import com.example.domain.engine.PlacementProduction
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.width
import com.example.domain.engine.CheckIn
import com.example.domain.engine.PlacementCat
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.ui.ds.GlassChip
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.PlacementEngine
import com.example.ui.MainViewModel
import com.example.ui.ds.BigScore
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.DsSkeletonLines
import com.example.ui.ds.GlassState
import com.example.ui.ds.GlassTile
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import androidx.compose.foundation.layout.heightIn
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif
import com.example.ui.theme.VibePalette

/**
 * Sonare placement, adaptive (8 Dec 2026; UNCOMPILED until CI). One calm question per screen on the
 * Immersive backdrop. Which question comes next depends on the answers so far ([PlacementCat]), so the
 * screen never shows a fixed total: it shows "Frage n" and a bar for how precisely the level is pinned
 * down. After every answer the learner sees the explanation; earlier questions can be reopened (read
 * only). The whole state is one string (seed + answers) kept with rememberSaveable and in the view
 * model, so it survives process death and "Später". The result is an estimate of a band, never a
 * certificate. Tags kept from the earlier screen: placement, placement_prompt, placement_option_N,
 * placement_progress, placement_previous, placement_later, placement_restart, placement_continue.
 */

private val LabelBody = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)

@Composable
internal fun PlacementResultScreen(
    r: PlacementEngine.PlacementResult,
    palette: VibePalette,
    onFinished: () -> Unit,
    /** True for the 4-week Check-in: other heading, an honest note that it only adds to the Verlauf line. */
    checkIn: Boolean = false,
    /** Check-in only: one sentence on what the blend moved in the learner model. */
    blendNote: String? = null,
    /** Check-in only (12 Dec 2026): what moved since the check before, per [com.example.domain.engine.CheckInProgress]. */
    comparison: List<String> = emptyList(),
    /** Check-in only (14 Dec 2026): before/after level range per skill, never a single number ([com.example.domain.engine.CheckInProgress.rangeLines]). */
    rangeLines: List<String> = emptyList(),
    demonstration: PlacementEngine.PlacementItem? = null
) {
    val ac = SkillAccent.Schreiben // violet: Pruefung indigo read as flat navy in renders
    val cat = r.cat
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(18.dp))
        if (!r.hasMeasuredEvidence) {
            Text("KEINE AUSWERTUNG", style = DaylightLabel, color = ac.glow, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Text("Es wurden keine Antworten ausgewertet. Dein bisheriger Stand bleibt unverändert.",
                style = LabelBody, color = Color.White, modifier = Modifier.fillMaxWidth().testTag("placement_no_evidence"))
        } else if (cat != null) {
            Text(if (checkIn) "DEIN CHECK-IN · SCHÄTZUNG" else "DEINE EINSTUFUNG · SCHÄTZUNG", style = DaylightLabel, color = ac.glow, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(18.dp))
            Text(
                cat.band.labelDe,
                modifier = Modifier.fillMaxWidth().testTag("placement_band"),
                style = daylightSerif(72.sp),
                color = Color.White
            )
            Spacer(Modifier.height(14.dp))
            Text(
                placementBandSentence(cat),
                modifier = Modifier.fillMaxWidth().testTag("placement_band_note"),
                style = LabelBody,
                color = Color.White.copy(alpha = 0.85f)
            )
            val range = CheckIn.rangeSentence(cat.theta.toDouble(), cat.standardError.toDouble())
            if (range != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    range,
                    modifier = Modifier.fillMaxWidth().testTag("placement_confidence_range"),
                    style = LabelBody,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            Spacer(Modifier.height(18.dp))
            PlacementBandStrip(cat, ac)
            Spacer(Modifier.height(14.dp))
            Text(
                "Schätzung zu den bearbeiteten Aufgaben (${cat.answered} Antworten). " +
                    "Kein allgemeines Sprachniveau, keine GER-Prüfung und kein Zertifikat.",
                modifier = Modifier.fillMaxWidth(),
                style = LabelBody,
                color = Color.White.copy(alpha = 0.75f)
            )
        } else {
            Text("GRAMMATIK · ORIENTIERUNGSINDEX", style = DaylightLabel, color = ac.glow)
            Spacer(Modifier.height(20.dp))
            BigScore(r.overallGrammarMastery.toInt(), 100, ac, "placement_score")
            Spacer(Modifier.height(16.dp))
            Text(
                "Orientierung, keine Note und keine GER-Einstufung.",
                style = LabelBody,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
        if (checkIn && r.hasMeasuredEvidence) {
            Spacer(Modifier.height(10.dp))
            Text(
                (blendNote ?: "Das Check-in wertet die bearbeiteten Aufgaben aus.") +
                    " Weil es kürzer ist als die erste Einstufung, ist die Spanne größer.",
                modifier = Modifier.fillMaxWidth().testTag("checkin_result_note"),
                style = LabelBody,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
        if (checkIn && r.hasMeasuredEvidence && rangeLines.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Text("DEIN NIVEAU, VORHER UND JETZT", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth())
            rangeLines.forEach { line ->
                Spacer(Modifier.height(6.dp))
                Text(line, modifier = Modifier.fillMaxWidth().testTag("checkin_result_range"), style = LabelBody, color = Color.White)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                com.example.domain.engine.CheckInProgress.RANGE_NOTE,
                modifier = Modifier.fillMaxWidth().testTag("checkin_result_range_note"),
                style = LabelBody,
                color = Color.White.copy(alpha = 0.75f)
            )
        }
        if (checkIn && r.hasMeasuredEvidence && comparison.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Text("SEIT DEM CHECK DAVOR", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth())
            comparison.forEach { line ->
                Spacer(Modifier.height(6.dp))
                Text(line, modifier = Modifier.fillMaxWidth().testTag("checkin_result_compare"), style = LabelBody, color = Color.White)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                com.example.domain.engine.CheckInProgress.NOT_MEASURED_NOTE,
                modifier = Modifier.fillMaxWidth(),
                style = LabelBody,
                color = Color.White.copy(alpha = 0.75f)
            )
        }
        if (r.hasMeasuredEvidence && !r.calibrated) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Vorläufig: Nicht alle Grammatikbereiche haben genug Antworten für eine Einstufung.",
                modifier = Modifier.fillMaxWidth(),
                style = LabelBody,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
        val measuredSkills = cat?.skills.orEmpty().filter { it.answered > 0 }
        if (measuredSkills.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text("WAS DIE AUFGABEN MESSEN", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            measuredSkills.forEach { sk ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).testTag("placement_skill_${sk.skill.name.lowercase()}"), verticalAlignment = Alignment.CenterVertically) {
                    Text(sk.skill.operationDe, modifier = Modifier.weight(1f).padding(end = 12.dp), style = LabelBody, color = Color.White)
                    Text(placementSkillLabel(sk), style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f))
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        Text("${r.placedPillars.size} BEREICHE", style = DaylightLabel, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        r.placedPillars.sortedByDescending { it.answered > 0 }.forEach { pillar ->
            Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pillar.pillar.titleDe,
                        modifier = Modifier.weight(1f),
                        style = LabelBody.copy(lineHeight = 22.sp),
                        color = Color.White
                    )
                    Text(
                        placementPillarLabel(pillar),
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
                if (pillar.answered > 0) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.14f))) {
                        Box(
                            Modifier.fillMaxWidth((pillar.masteryScore / 100f).coerceIn(0f, 1f)).fillMaxHeight()
                                .background(ac.glow)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (cat != null && (cat.realItems > 0 || cat.modelDraftedItems > 0)) {
            Text(
                placementProvenanceLine(cat),
                modifier = Modifier.fillMaxWidth().testTag("placement_provenance_note"),
                style = LabelBody.copy(fontSize = 14.sp),
                color = Color.White.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(10.dp))
        }
        Text(
            placementNotAssessedLine(cat),
            style = LabelBody,
            color = Color.White.copy(alpha = 0.75f),
            modifier = Modifier.fillMaxWidth()
        )
        if (demonstration != null) {
            var showDemonstration by rememberSaveable(demonstration.id) { mutableStateOf(false) }
            Spacer(Modifier.height(10.dp))
            DsButton(if (showDemonstration) "Transkript-Demo schließen" else "Vorlesen ausprobieren (ohne Wertung)",
                { showDemonstration = !showDemonstration }, tone = DsButtonTone.Text, tag = "placement_demo_toggle")
            if (showDemonstration) {
                Text(demonstration.referenceTextDe.orEmpty(), style = LabelBody, color = Color.White,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
                PlacementSpeakingDemonstration(demonstration, ac)
            }
        }
        Spacer(Modifier.height(18.dp))
        ImmersiveButton(if (checkIn) "Zurück zu Fortschritt" else "Weiter zu Heute", onFinished, "placement_continue", accent = ac)
        Spacer(Modifier.height(28.dp))
    }
}

/** Skill row label: the band, "vorläufig" with a single answer (a skill's estimate rests on a handful of questions). */
internal fun placementSkillLabel(sk: PlacementCat.SkillEstimate): String = when {
    sk.answered == 0 -> "nicht gemessen"
    sk.answered == 1 -> "1 Antwort"
    else -> "${sk.answered} Antworten"
}

/** One honest feedback line after a scored production: how much of the target answer was hit, target form present. */
internal fun placementProductionFeedback(v: PlacementProduction.Verdict, requiredWords: List<String>): String {
    val base = "${(v.share * 100).toInt()} % der Zielantwort getroffen."
    if (requiredWords.isEmpty()) return base
    return base + if (v.requiredPresent) " Die Zielstruktur ist enthalten." else " Die Zielstruktur fehlt."
}

/** Optional post-result demonstration. No result callback, writes or numerical placement. */
@Composable
private fun PlacementSpeakingDemonstration(item: PlacementEngine.PlacementItem, ac: SkillAccent) {
    val context = LocalContext.current
    val speech = rememberPlacementSpeakingRecognizer()
    var consent by remember { mutableStateOf<Boolean?>(null) }
    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val scope = rememberCoroutineScope()
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> hasPerm = granted }
    LaunchedEffect(Unit) {
        consent = runCatching {
            context.applicationContext.contentDataStore.data.first()[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
        }.getOrDefault(false)
    }
    if (!speech.isAvailable) {
        Text("Spracherkennung auf dem Gerät ist nicht verfügbar.", style = LabelBody,
            color = Color.White.copy(alpha = 0.8f), modifier = Modifier.testTag("placement_speaking_unavailable"))
        return
    }
    if (consent != true) {
        Text("Die Erkennung läuft auf diesem Gerät. Die Aufnahme zählt nicht zur Einstufung.",
            style = LabelBody, color = Color.White.copy(alpha = 0.8f))
        ImmersiveButton("Mikrofon erlauben", {
            scope.launch {
                context.applicationContext.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true }
                consent = true
                if (!hasPerm) micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }, "placement_speaking_consent", accent = ac)
        return
    }
    val transcript = speech.finalTranscription.ifBlank { speech.liveTranscription }
    if (speech.isListening) {
        ImmersiveButton("Aufnahme stoppen", { speech.stopListening() }, "placement_speaking_stop", accent = ac)
    } else {
        ImmersiveButton(if (transcript.isBlank()) "Aufnahme starten" else "Neu aufnehmen", {
            if (hasPerm) speech.startListening() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }, "placement_speaking_record", accent = ac)
    }
    speech.errorMessage?.let { Text(it, style = LabelBody, color = Color.White.copy(alpha = 0.8f)) }
    if (transcript.isNotBlank()) {
        Text("Erkannt: „$transcript“", style = LabelBody, color = Color.White,
            modifier = Modifier.testTag("placement_speaking_transcript"))
    }
    if (!speech.isListening && speech.finalTranscription.isNotBlank() && speech.errorMessage == null) {
        val matches = PlacementProduction.confirmedTranscript(item, speech.finalTranscription, null) != null
        Text(if (matches) "Das Transkript stimmt mit der Vorlage überein. Ohne Wertung."
            else "Das Transkript stimmt nicht eindeutig mit der Vorlage überein. Ohne Wertung.",
            style = LabelBody, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.testTag("placement_transcript_demo_result"))
    }
}

/**
 * Which skills the placement did not measure (15 Dec 2026, data-driven): any skill with no scored answer, e.g.
 * Schreiben/Sprechen on the old banks, Sprechen without a speech recogniser, or a skill whose bank file failed.
 */
internal fun placementNotAssessedLine(cat: PlacementCat.Summary?): String {
    val measured = cat?.skills.orEmpty().filter { it.answered > 0 }.map { it.skill }.toSet()
    val missing = PlacementEngine.PlacementSkill.entries.filter { it !in measured }.map { it.labelDe }
    if (missing.isEmpty()) return "Alle Bereiche wurden gemessen."
    return "Nicht bewertet: ${missing.joinToString(", ")}."
}

/** Five band cells shaded by posterior probability; the estimated band is marked with a bar underneath. */
@Composable
private fun PlacementBandStrip(cat: PlacementCat.Summary, ac: SkillAccent) {
    Column(Modifier.fillMaxWidth().testTag("placement_band_strip")) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PlacementCat.Band.entries.forEachIndexed { i, band ->
                val p = cat.bandProbabilities.getOrElse(i) { 0f }.coerceIn(0f, 1f)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(8.dp))
                            .background(ac.glow.copy(alpha = 0.10f + 0.80f * p))
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        band.labelDe.substringBefore(' '),
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 12.sp, fontWeight = if (band == cat.band) FontWeight.Bold else FontWeight.Normal),
                        color = Color.White.copy(alpha = if (band == cat.band) 1f else 0.65f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp))
                            .background(if (band == cat.band) Color.White else Color.Transparent)
                    )
                }
            }
        }
    }
}

/** One honest sentence about the band: how sure the estimate is, or which neighbour it leans to. */
internal fun placementBandSentence(cat: PlacementCat.Summary): String {
    val pct = (cat.bandProbability * 100f).toInt().coerceIn(0, 100)
    val neighbour = cat.neighbourBand
    return if (neighbour != null) {
        "Du liegst zwischen ${cat.band.labelDe} und ${neighbour.labelDe}. Dein Band ist nur zu etwa $pct % sicher."
    } else {
        "Das Band ${cat.band.labelDe} ist die wahrscheinlichste Einordnung, mit etwa $pct % Sicherheit."
    }
}

/** Right-hand label of a pillar row: band when measured adaptively, else the legacy "NN / 100". */
internal fun placementPillarLabel(p: PlacementEngine.PlacedPillar): String {
    if (p.answered == 0) return "nicht gemessen"
    val band = p.band ?: return "${p.masteryScore.toInt()} / 100"
    return when {
        p.answered < 2 -> "vorläufig"
        p.limitedByBank -> "mind. ${band.labelDe}"
        else -> band.labelDe
    }
}

internal fun placementProvenanceLine(cat: PlacementCat.Summary): String = when {
    cat.modelDraftedItems == 0 -> "Alle ${cat.realItems} Fragen stammen aus echten Texten (Wikipedia, Tatoeba)."
    cat.realItems == 0 -> "Alle ${cat.modelDraftedItems} Fragen sind modellgeschätzt: von einem Modell entworfen und nicht von Menschen geprüft."
    else -> "${cat.realItems} Fragen stammen aus echten Texten (Wikipedia, Tatoeba), ${cat.modelDraftedItems} sind modellgeschätzt: " +
        "von einem Modell entworfen und nicht von Menschen geprüft."
}

/** How far the level estimate has been narrowed (0..1); drives the bar. */
internal fun placementPrecisionProgress(precision: Double): Float = precision.toFloat().coerceIn(0f, 1f)

@Composable
private fun PlacementLoadingScreen() {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("SONARE · EINSTUFUNG", style = DaylightLabel, color = SkillAccent.Pruefung.glow)
        Spacer(Modifier.height(10.dp))
        Text("Dein Ausgangspunkt.", style = daylightSerif(30.sp), color = Color.White)
        Spacer(Modifier.height(20.dp))
        DsSkeletonLines(Modifier.fillMaxWidth(0.7f), lineCount = 4)
    }
}

@Composable
private fun PlacementResumeMessage(title: String, message: String, onLeave: () -> Unit) {
    BackHandler(onBack = onLeave)
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(22.dp)) {
        Text(title, style = daylightSerif(30.sp), color = Color.White, modifier = Modifier.testTag("placement_legacy_receipt"))
        Text(message, style = LabelBody, color = Color.White.copy(alpha = 0.8f))
        DsButton("Weiter", onLeave, tone = DsButtonTone.Text, tag = "placement_later")
    }
}

@Composable
private fun PlacementUnmeasuredBankScreen(onLater: () -> Unit) {
    BackHandler(onBack = onLater)
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(22.dp)) {
        Text("Keine bewertbaren Aufgaben verfügbar", style = daylightSerif(30.sp), color = Color.White,
            modifier = Modifier.testTag("placement_unmeasured_bank"))
        Text("Es wurde nichts gemessen.", style = LabelBody, color = Color.White.copy(alpha = 0.8f))
        DsButton("Später", onLater, tone = DsButtonTone.Text, tag = "placement_later")
    }
}

/** Shown for the moment between the last answer and the result; "Später" stays available in case scoring fails. */
@Composable
private fun PlacementFinishingScreen(onLater: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("SONARE · EINSTUFUNG", style = DaylightLabel, color = SkillAccent.Schreiben.glow)
        Spacer(Modifier.height(10.dp))
        Text("Ich werte aus …", style = daylightSerif(30.sp), color = Color.White, modifier = Modifier.testTag("placement_finishing"))
        Spacer(Modifier.height(20.dp))
        DsSkeletonLines(Modifier.fillMaxWidth(0.7f), lineCount = 4)
        Spacer(Modifier.height(20.dp))
        DsButton("Später", onLater, tone = DsButtonTone.Text, tag = "placement_later")
    }
}

@Composable
private fun PlacementStaleScreen(onRestart: () -> Unit) {
    val ac = SkillAccent.Schreiben // violet: Pruefung indigo read as flat navy in renders
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("EINSTUFUNG", style = DaylightLabel, color = ac.glow)
        Spacer(Modifier.height(10.dp))
        Text("Die Aufgaben haben sich geändert.", style = daylightSerif(30.sp), color = Color.White)
        Spacer(Modifier.height(10.dp))
        Text(
            "Die Aufgabenfolge hat sich geändert. Starte die Einstufung neu.",
            style = LabelBody,
            color = Color.White.copy(alpha = 0.8f)
        )
        Spacer(Modifier.height(22.dp))
        ImmersiveButton("Von vorn beginnen", onRestart, "placement_restart", accent = ac)
    }
}

/**
 * One question. [chosenOption] null = open question (tiles tappable); non-null = feedback or review:
 * the keyed answer is marked, a wrong choice is marked, and the explanation plus [onNext] appear.
 */
@Composable
internal fun PlacementQuestionContent(
    item: PlacementEngine.PlacementItem,
    number: Int,
    progress: Float,
    chosenOption: Int?,
    nextLabel: String,
    onPrevious: (() -> Unit)?,
    onLater: () -> Unit,
    onOptionChosen: (Int) -> Unit,
    onNext: () -> Unit
) {
    val ac = SkillAccent.Schreiben // violet: Pruefung indigo read as flat navy in renders
    var typed by rememberSaveable(item.id) { mutableStateOf("") }
    val context = LocalContext.current
    var player by remember(item.id) { mutableStateOf<android.media.MediaPlayer?>(null) }
    // Playback credit is deliberately not restored after process death or reused across items.
    var heardFullClip by remember(item.id) { mutableStateOf(false) }
    var playbackError by remember(item.id) { mutableStateOf(false) }
    DisposableEffect(item.id) { onDispose { runCatching { player?.release() }; player = null } }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp)) {
        // Exit and undo (7 Dec 2026, UX audit P1-9): Zurück reopens the previous question read-only
        // (an answered question is final once its explanation was shown), Später leaves without scoring;
        // the answers given so far stay saved.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (onPrevious != null) {
                DsButton("Vorherige Frage", onPrevious, tone = DsButtonTone.Text, tag = "placement_previous")
            } else {
                Spacer(Modifier.height(1.dp))
            }
            DsButton("Später", onLater, tone = DsButtonTone.Text, tag = "placement_later")
        }
        Spacer(Modifier.height(6.dp))
        Text("SONARE · EINSTUFUNG", style = DaylightLabel, color = ac.glow)
        Spacer(Modifier.height(6.dp))
        Text("Frage $number", style = daylightSerif(44.sp), color = Color.White, modifier = Modifier.testTag("placement_number"))
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.14f)).testTag("placement_progress")) {
            Box(Modifier.fillMaxWidth(com.example.ui.ds.rememberSonareFill(progress, durationMs = 400)).fillMaxHeight().background(Brush.horizontalGradient(listOf(ac.glow, Color.White))))
        }
        Spacer(Modifier.height(26.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text((if (item.skill == PlacementEngine.PlacementSkill.GRAMMATIK) item.pillar.titleDe else item.skill.labelDe).uppercase(), style = DaylightLabel, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(10.dp))
            GlassChip(if (item.modelDrafted) "modellgeschätzt" else "Originaltext", Modifier.testTag("placement_provenance"))
        }
        item.instructionDe?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = LabelBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f))
        }
        item.passageDe?.let { passage ->
            Spacer(Modifier.height(12.dp))
            Text(
                passage,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.07f)).padding(14.dp).testTag("placement_passage"),
                style = LabelBody.copy(fontSize = 15.sp, lineHeight = 23.sp),
                color = Color.White.copy(alpha = 0.92f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            item.promptDe,
            modifier = Modifier.testTag("placement_prompt"),
            style = daylightSerif(if (item.promptDe.length > 140) 21.sp else 27.sp).copy(lineHeight = if (item.promptDe.length > 140) 29.sp else 34.sp),
            color = Color.White
        )
        Spacer(Modifier.height(22.dp))
        if (item.isDictation) {
            DsButton("Aufnahme abspielen", {
                runCatching { player?.release() }
                player = null
                heardFullClip = false
                playbackError = false
                player = item.audioAsset?.let { asset ->
                    playAssetAudio(context, asset,
                        onCompleted = { if (player === it) heardFullClip = true },
                        onPlaybackError = {
                            if (player === it) {
                                player = null
                                heardFullClip = false
                                playbackError = true
                            }
                        })
                }
                playbackError = player == null
            }, tone = DsButtonTone.Text, tag = "placement_audio_play")
            if (chosenOption == null) {
                val playbackNote = when {
                    playbackError -> "Die Aufnahme konnte nicht abgespielt werden. Versuche es erneut oder fahre später fort."
                    !heardFullClip -> "Höre die Aufnahme bis zum Ende, bevor du deine Antwort prüfst."
                    else -> null
                }
                playbackNote?.let {
                    Text(it, style = LabelBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.testTag("placement_dictation_playback_note"))
                }
            }
            Spacer(Modifier.height(10.dp))
            BasicTextField(
                value = typed,
                onValueChange = { if (chosenOption == null) typed = it },
                readOnly = chosenOption != null,
                textStyle = LabelBody.copy(color = Color.White, fontSize = 17.sp, lineHeight = 26.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp).clip(RoundedCornerShape(12.dp))
                    .background(Immersive.Surface2).padding(16.dp).testTag("placement_dictation_input")
            )
            if (chosenOption == null) {
                Spacer(Modifier.height(12.dp))
                ImmersiveButton("Antwort prüfen", {
                    if (heardFullClip && typed.isNotBlank()) {
                        onOptionChosen(PlacementDictation.chosenIndex(item.referenceTextDe.orEmpty(), typed))
                    }
                }, "placement_dictation_submit", accent = ac, enabled = heardFullClip && typed.isNotBlank())
            } else if (typed.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                val pct = (PlacementDictation.wordShare(item.referenceTextDe.orEmpty(), typed) * 100).toInt()
                Text("$pct % Übereinstimmung mit dem gesprochenen Satz.", style = LabelBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("placement_dictation_share"))
            }
        } else if (item.skill == PlacementEngine.PlacementSkill.SCHREIBEN) {
            // Schreiben (15 Dec 2026): one short guided production, typed, scored deterministically against the
            // acceptable answers (PlacementProduction) and fed to the CAT as right/wrong, like the dictation.
            BasicTextField(
                value = typed,
                onValueChange = { if (chosenOption == null) typed = it },
                readOnly = chosenOption != null,
                textStyle = LabelBody.copy(color = Color.White, fontSize = 17.sp, lineHeight = 26.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp).clip(RoundedCornerShape(12.dp))
                    .background(Immersive.Surface2).padding(16.dp).testTag("placement_production_input")
            )
            if (chosenOption == null) {
                Spacer(Modifier.height(12.dp))
                ImmersiveButton("Antwort prüfen", {
                    onOptionChosen(PlacementProduction.chosenIndex(item.acceptableAnswersDe, item.requiredWordsDe, typed))
                }, "placement_production_submit", accent = ac, enabled = typed.isNotBlank())
            } else if (typed.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    placementProductionFeedback(PlacementProduction.verdict(item.acceptableAnswersDe, item.requiredWordsDe, typed), item.requiredWordsDe),
                    style = LabelBody.copy(fontSize = 14.sp),
                    color = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.testTag("placement_production_share")
                )
            }
        } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item.options.forEachIndexed { optionIndex, option ->
                val state = when {
                    chosenOption == null -> GlassState.Idle
                    optionIndex == item.correctIndex -> GlassState.Right
                    optionIndex == chosenOption -> GlassState.Wrong
                    else -> GlassState.Dim
                }
                GlassTile(
                    ('A'.code + optionIndex).toChar().toString(), option, state, ac,
                    { if (chosenOption == null) onOptionChosen(optionIndex) }, "placement_option_$optionIndex"
                )
            }
        }
        if (chosenOption != null) {
            Spacer(Modifier.height(20.dp))
            Text(
                if (chosenOption == item.correctIndex) (if (item.isDictation) "Der Wortlaut stimmt überein." else "Richtig.") else "Nicht ganz.",
                style = daylightSerif(24.sp),
                color = Color.White,
                modifier = Modifier.testTag("placement_verdict")
            )
            Spacer(Modifier.height(6.dp))
            Text(
                item.explanationDe,
                style = LabelBody,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.testTag("placement_explanation")
            )
            item.sourceLabel?.let {
                Spacer(Modifier.height(6.dp))
                Text("Quelle: $it", style = LabelBody.copy(fontSize = 13.sp, lineHeight = 18.sp), color = Color.White.copy(alpha = 0.6f))
            }
            Spacer(Modifier.height(18.dp))
            ImmersiveButton(nextLabel, onNext, "placement_next", accent = ac)
        }
        Spacer(Modifier.height(18.dp))
        Text(
            when {
                item.modelDrafted -> "Diese Frage ist modellgeschätzt: von einem Modell entworfen, nicht von Menschen geprüft."
                item.isDictation -> "Originalaufnahme von Tatoeba. Das Diktat prüft den Wortlaut, nicht das allgemeine Hörverstehen."
                item.skill == PlacementEngine.PlacementSkill.LESEN -> "Ein echter Text aus einer freien Quelle (Wikipedia), nur die Aufgabe ist gesetzt."
                else -> "Ein echter Satz aus einer freien Quelle, nur die Lücke ist gesetzt."
            },
            style = LabelBody.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = Color.White.copy(alpha = 0.6f)
        )
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * The adaptive flow. `saved` is the encoded [PlacementCat.State]; `viewIndex` is -1 for the open
 * question, or the index of the answered question being shown (feedback right after answering, or
 * review through "Vorherige Frage"). Both are rememberSaveable, so a killed process resumes here.
 */
@Composable
private fun PlacementAdaptiveFlow(
    items: List<PlacementEngine.PlacementItem>,
    viewModel: MainViewModel,
    onLater: () -> Unit,
    config: PlacementCat.Config = PlacementCat.Config(),
    checkIn: Boolean = false
) {
    var saved by rememberSaveable { mutableStateOf(viewModel.placementDraft(checkIn) ?: PlacementCat.State(System.nanoTime()).encode()) }
    var viewIndex by rememberSaveable { mutableStateOf(-1) }
    val askable = remember(items) { PlacementCat.assessedBank(items) }
    if (askable.isEmpty()) {
        PlacementUnmeasuredBankScreen(onLater)
        return
    }
    val itemById = remember(askable) { askable.associateBy { it.id } }
    val draft = remember(saved) { PlacementCat.State.decode(saved) }
    val state = remember(draft, items) { draft?.let { PlacementCat.assessedState(items, it) } }
    val usable = state != null && state.responses.all { r ->
        itemById[r.itemId]?.let { r.chosenIndex in it.options.indices } == true
    }
    if (state == null || !usable) {
        PlacementStaleScreen(
            onRestart = {
                saved = PlacementCat.State(System.nanoTime()).encode()
                viewIndex = -1
                viewModel.savePlacementDraft(null, checkIn)
            }
        )
        return
    }
    if (draft != null && draft != state) {
        // Look up the old answer digest before dropping now-retired items from a completed draft.
        val prior by produceState<Result<Boolean>?>(null, draft, checkIn) {
            value = null
            value = try {
                Result.success(viewModel.wasLegacyPlacementCompleted(draft, checkIn))
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Result.failure(failure)
            }
        }
        val found = prior
        when {
            found == null -> PlacementLoadingScreen()
            found.isFailure -> PlacementResumeMessage(
                "Gespeicherter Stand nicht verfügbar",
                "Die alte Einstufung konnte nicht geprüft werden. Deine Antworten wurden nicht verändert.", onLater
            )
            found.getOrThrow() -> PlacementResumeMessage(
                "Bereits abgeschlossen",
                "Diese Einstufung wurde bereits ausgewertet. Sie wird nicht erneut bewertet."
            ) {
                viewModel.savePlacementDraft(null, checkIn)
                onLater()
            }
            else -> {
                // The old feedback index may point to the wrong item after filtering.
                LaunchedEffect(saved, state) {
                    viewIndex = -1
                    saved = state.encode()
                }
                PlacementLoadingScreen()
            }
        }
        return
    }
    val answered = state.responses
    val current = remember(saved, askable) { PlacementCat.nextItem(askable, state, config) }
    val estimate = remember(saved, askable) { PlacementCat.estimate(askable, state, config) }
    val reviewing = viewIndex in answered.indices
    val finished = !reviewing && current == null

    if (finished) {
        LaunchedEffect(saved) { viewModel.submitPlacement(state, config, checkIn) }
        PlacementFinishingScreen(onLater)
        return
    }

    val shownItem: PlacementEngine.PlacementItem? =
        if (reviewing) itemById[answered[viewIndex].itemId] else current
    if (shownItem == null) {
        PlacementLoadingScreen()
        return
    }
    val chosen: Int? = if (reviewing) answered[viewIndex].chosenIndex else null
    val number = if (reviewing) viewIndex + 1 else answered.size + 1
    val lastAnswered = reviewing && viewIndex == answered.size - 1
    val endsHere = lastAnswered && estimate.stopReason != null
    val previous: (() -> Unit)? = when {
        reviewing && viewIndex > 0 -> ({ viewIndex -= 1 })
        !reviewing && answered.isNotEmpty() -> ({ viewIndex = answered.size - 1 })
        else -> null
    }
    // Hardware Back steps back through the answered questions first, then leaves.
    BackHandler { previous?.invoke() ?: onLater() }
    // Time from the question appearing to the answer, for the response log (reset after a process restart: logged as short).
    val shownAt = remember(shownItem.id) { android.os.SystemClock.elapsedRealtime() }
    PlacementQuestionContent(
        item = shownItem,
        number = number,
        progress = placementPrecisionProgress(estimate.precision),
        chosenOption = chosen,
        nextLabel = if (endsHere) "Ergebnis ansehen" else "Weiter",
        onPrevious = previous,
        onLater = onLater,
        onOptionChosen = { optionIndex ->
            val next = state.with(PlacementCat.Response(shownItem.id, optionIndex))
            saved = next.encode()
            viewModel.savePlacementDraft(saved, checkIn)
            viewModel.logPlacementResponse(state, next, checkIn, android.os.SystemClock.elapsedRealtime() - shownAt, config)
            viewIndex = next.responses.size - 1
        },
        onNext = { viewIndex = if (viewIndex < answered.size - 1) viewIndex + 1 else -1 }
    )
}

@Composable
fun PlacementScreen(
    viewModel: MainViewModel,
    onFinished: () -> Unit,
    /** "Später": leave without finishing; defaults to [onFinished] (back to Heute). */
    onLater: () -> Unit = onFinished,
    /** The 4-week Check-in: same engine, shorter, seen items de-prioritised, result only adds a level-history point. */
    checkIn: Boolean = false
) {
    val items by viewModel.placementItems.collectAsStateWithLifecycle()
    val bankLoaded by viewModel.placementBankLoaded.collectAsStateWithLifecycle()
    val result by viewModel.placementResult.collectAsStateWithLifecycle()
    val blendNote by viewModel.checkInBlendNote.collectAsStateWithLifecycle()
    val ac = SkillAccent.Schreiben // violet: Pruefung indigo read as flat navy in renders
    // Keep showing the result while the screen is being left, so clearing it for a retake does not flash question 1.
    var held by remember { mutableStateOf<PlacementEngine.PlacementResult?>(null) }
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(result) { if (result != null) held = result }

    Box(Modifier.fillMaxSize().testTag("placement")) {
        ImmersiveBackdrop(ac, decor = HeroDecor.Dots) {
            val r = result ?: if (leaving) held else null
            when {
                r != null -> PlacementResultScreen(
                    r = r,
                    demonstration = items.firstOrNull { it.skill == PlacementEngine.PlacementSkill.SPRECHEN && it.referenceTextDe != null },
                    palette = com.example.ui.theme.LocalVibePalette.current,
                    checkIn = checkIn,
                    blendNote = blendNote,
                    comparison = if (checkIn) rememberCheckInComparison(r) else emptyList(),
                    rangeLines = if (checkIn) rememberCheckInRanges(r) else emptyList(),
                    onFinished = {
                        leaving = true
                        viewModel.clearPlacementResult()
                        onFinished()
                    }
                )
                !bankLoaded -> PlacementLoadingScreen()
                items.isEmpty() -> PlacementUnmeasuredBankScreen(onLater)
                checkIn -> {
                    // Items from earlier runs come from the response log; wait for it so the order is stable for the whole run.
                    val seen by produceState<Set<String>?>(null, viewModel) {
                        value = withContext(Dispatchers.IO) { viewModel.seenPlacementItemIds() }
                    }
                    val loaded = seen
                    if (loaded == null) PlacementLoadingScreen()
                    else PlacementAdaptiveFlow(items, viewModel, onLater, CheckIn.config(loaded), checkIn = true)
                }
                else -> PlacementAdaptiveFlow(items, viewModel, onLater)
            }
        }
    }
}

/** The check-in comparison, read once the result exists (the ViewModel stores the new point before publishing it). */
@Composable
private fun rememberCheckInComparison(r: PlacementEngine.PlacementResult): List<String> {
    val context = LocalContext.current
    val lines by produceState(emptyList<String>(), r) {
        value = withContext(Dispatchers.IO) {
            runCatching { checkInComparisonLines(com.example.domain.engine.ListeningTime.progressDir(context.applicationContext.filesDir), latestOnly = true) }
                .getOrDefault(emptyList())
        }
    }
    return lines
}

/** Before/after level ranges of the check that just finished (14 Dec 2026), read once the new point is stored. */
@Composable
private fun rememberCheckInRanges(r: PlacementEngine.PlacementResult): List<String> {
    val context = LocalContext.current
    val lines by produceState(emptyList<String>(), r) {
        value = withContext(Dispatchers.IO) {
            runCatching { checkInRangeLines(com.example.domain.engine.ListeningTime.progressDir(context.applicationContext.filesDir)) }
                .getOrDefault(emptyList())
        }
    }
    return lines
}
