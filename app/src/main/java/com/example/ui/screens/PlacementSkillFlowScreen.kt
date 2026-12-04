package com.example.ui.screens

import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.curriculum.PlacementSkillBankLoader
import com.example.data.curriculum.PlacementSkillFlowPlan
import com.example.domain.engine.CanDoRating
import com.example.domain.engine.ObjectiveAnswer
import com.example.domain.engine.PlacementSkillProfile
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.DsButton
import com.example.ui.ds.DsButtonTone
import com.example.ui.ds.PaletteB
import com.example.ui.ds.daylightSerif

/**
 * Per-skill placement flow (4 Dec 2026, Instinct): Lesen (and Hören when [playAudio] is given) as
 * multiple choice, then Sprechen and Schreiben as can-do self-ratings, then the five-row result.
 * Nothing is saved; [onFinished] hands the profile to the caller. PaletteB only, du-form, flat.
 */
@Composable
fun PlacementSkillFlowScreen(
    grammarMastery: Float?,
    onFinished: () -> Unit,
    playAudio: ((PlacementSkillBankLoader.SkillItem) -> Unit)? = null,
    playableAudioIds: Set<String> = emptySet(),
    plan: PlacementSkillFlowPlan.Plan? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activePlan = remember(plan) {
        plan ?: PlacementSkillFlowPlan.build(PlacementSkillBankLoader.load(context), System.currentTimeMillis(), audioPlayable = { playAudio != null && it in playableAudioIds }, ttsAvailable = playAudio != null)
    }
    val objective = remember { mutableStateListOf<ObjectiveAnswer>() }
    val ratings = remember { mutableStateListOf<CanDoRating>() }
    var step by remember { mutableStateOf(0) }
    val nQ = activePlan.questions.size
    val total = nQ + activePlan.canDo.size

    if (step >= total) {
        val profile = remember(step) { PlacementSkillProfile.build(objective.toList(), ratings.toList(), grammarMastery, null) }
        androidx.compose.runtime.LaunchedEffect(profile) {
            runCatching { com.example.data.curriculum.PlacementSkillResultStore.save(context.applicationContext, profile) }
        }
        PlacementSkillResultScreen(profile, onContinue = onFinished, modifier = modifier)
        return
    }
    Box(modifier.fillMaxSize().background(PaletteB.BgBase).testTag("placement_skill_flow")) {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp)) {
            com.example.ui.ds.ExamHero(com.example.ui.ds.SkillAccent.Lesen, androidx.compose.material.icons.Icons.Rounded.CheckCircle, "Einstufung", "Frage ${step + 1} von $total", com.example.ui.ds.HeroDecor.Dots, "placement_skill_progress", height = 170)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(PaletteB.ElevatedSurface)) {
                Box(Modifier.fillMaxWidth((step + 1f) / total.coerceAtLeast(1)).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(com.example.ui.ds.SkillAccent.Lesen.deep, com.example.ui.ds.SkillAccent.Lesen.bright))))
            }
            Spacer(Modifier.height(24.dp))
            if (step < nQ) {
                val q = activePlan.questions[step]
                var chosen by remember(step) { mutableStateOf<Int?>(null) }
                q.item.passageDe?.let {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(PaletteB.CardSurface).padding(18.dp)) {
                        Text(it, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp), color = PaletteB.TextPrimary, modifier = Modifier.testTag("placement_skill_passage"))
                    }
                    Spacer(Modifier.height(20.dp))
                }
                if ((q.item.transcriptDe != null || q.item.audioUnitId != null) && playAudio != null) {
                    DsButton("Anhören oder pausieren", { playAudio(q.item) }, tone = DsButtonTone.Secondary, tag = "placement_skill_play")
                    Spacer(Modifier.height(16.dp))
                }
                Text(q.item.promptDe, style = daylightSerif(28.sp).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = PaletteB.TextPrimary)
                Spacer(Modifier.height(20.dp))
                q.shuffledOptions.forEachIndexed { i, text ->
                    com.example.ui.ds.ExamOptionTile(('A' + i).toString(), text, if (chosen == i) com.example.ui.ds.ExamTileState.Selected else com.example.ui.ds.ExamTileState.Idle, { chosen = i }, "placement_skill_option_$i", accent = com.example.ui.ds.SkillAccent.Lesen)
                    Spacer(Modifier.height(12.dp))
                }
                Spacer(Modifier.height(12.dp))
                com.example.ui.ds.AccentButton("Weiter", com.example.ui.ds.SkillAccent.Lesen, {
                    val c = chosen ?: return@AccentButton
                    objective += ObjectiveAnswer(q.item.skill, q.item.difficultyTier, c == q.correctShuffledIndex)
                    step++
                }, "placement_skill_next")
            } else {
                val s = activePlan.canDo[step - nQ]
                Text(s.skill.labelDe, style = DaylightLabel, color = PaletteB.TextSecondary.copy(alpha = 0.7f))
                Spacer(Modifier.height(8.dp))
                Text(s.statementDe, style = daylightSerif(24.sp), color = PaletteB.TextPrimary, modifier = Modifier.testTag("placement_skill_statement"))
                Spacer(Modifier.height(20.dp))
                listOf("Noch nicht" to 0, "Teilweise" to 1, "Sicher" to 2).forEach { (label, value) ->
                    com.example.ui.ds.ExamOptionTile(label.take(1), label, com.example.ui.ds.ExamTileState.Idle, {
                        ratings += CanDoRating(s.skill, s.tier, value)
                        step++
                    }, "placement_skill_rate_$value")
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ChoiceRow(text: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (selected) PaletteB.ElevatedSurface else PaletteB.CardSurface)
            .clickable(onClick = onClick).semantics { role = Role.Button }
            .padding(horizontal = 16.dp, vertical = 14.dp).testTag(tag),
        horizontalArrangement = Arrangement.Start
    ) {
        Text(text, style = DaylightLabel.copy(letterSpacing = 0.sp, lineHeight = 20.sp), color = if (selected) PaletteB.AccentVioletLight else PaletteB.TextPrimary)
    }
}
