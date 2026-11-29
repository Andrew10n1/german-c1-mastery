package com.example.ui.components.visuallearning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1SpeakingPromptSpec
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PhoneticFocusWord
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

/**
 * Visual speaking scaffold (MASTER-SPEC §16).
 *
 * Visual structure for a conversation — NOT a chatbot: there is no
 * free-text AI reply here. The card shows the conversation structure
 * (opening / argument / response / closing), a turn-taking indicator
 * (whose turn it is, which stage the learner is in), useful phrases
 * progressing by stage, and response scaffolding with sentence starters.
 * The "partner" turn at RESPONSE shows a static follow-up question taken
 * from the lesson data (or nothing when the data has none) — it never
 * generates a reply.
 *
 * All content comes from the caller's data classes. The sentence starters
 * are generic C1 scaffolding (the same class of generic openers the
 * session optimizer itself uses in its speaking adaptations); lesson
 * content — topic, context, target sentence, useful expressions — always
 * comes from data, and stage phrases can be overridden per stage.
 */

/** The four stages of a C1 conversation turn. */
enum class ConversationStage(val labelDe: String, val isLearnerTurn: Boolean) {
    OPENING("Einstieg", true),
    ARGUMENT("Argument", true),
    RESPONSE("Reaktion", false),
    CLOSING("Schluss", true)
}

data class SpeakingStage(
    val stage: ConversationStage,
    val purposeDe: String,
    val starters: List<String>,
    val usefulPhrases: List<String>
)

data class SpeakingScaffoldData(
    val topicDe: String,
    val contextDe: String,
    val stages: List<SpeakingStage>,
    val targetSentence: String? = null,
    val phoneticFocus: List<PhoneticFocusWord> = emptyList(),
    /** Static follow-up shown at the RESPONSE stage; null = no partner turn text. */
    val followUpDe: String? = null
)

/** Stage order. */
fun conversationStages(): List<ConversationStage> = ConversationStage.entries.toList()

/** The stage after [current], or null after CLOSING. Pure. */
fun nextStage(current: ConversationStage): ConversationStage? {
    val stages = conversationStages()
    val index = stages.indexOf(current)
    return if (index < 0 || index >= stages.lastIndex) null else stages[index + 1]
}

/**
 * Generic C1 sentence starters per stage. These are scaffolding, not lesson
 * content: they contain no topic, no claim and no answer. Callers override
 * them by passing their own [SpeakingStage]s.
 */
fun defaultStarters(stage: ConversationStage): List<String> = when (stage) {
    ConversationStage.OPENING -> listOf(
        "Ich schätze mal, …",
        "Meiner Erfahrung nach …"
    )
    ConversationStage.ARGUMENT -> listOf(
        "Zwar …, allerdings …",
        "Unterm Strich …",
        "Das Entscheidende ist, dass …"
    )
    ConversationStage.RESPONSE -> listOf(
        "Da hast du einen Punkt, aber …",
        "Wenn ich das richtig verstehe, …",
        "Dem würde ich zustimmen, mit einer Einschränkung: …"
    )
    ConversationStage.CLOSING -> listOf(
        "Zusammenfassend lässt sich sagen, dass …",
        "Insgesamt bin ich der Meinung, dass …"
    )
}

private fun stagePurpose(stage: ConversationStage): String = when (stage) {
    ConversationStage.OPENING -> "Gespräch eröffnen und eigene Haltung andeuten."
    ConversationStage.ARGUMENT -> "Position begründen — zwei Argumente, ein Beispiel."
    ConversationStage.RESPONSE -> "Auf den Einwand eingehen: zustimmen, einschränken, nachsteuern."
    ConversationStage.CLOSING -> "Position zusammenfassen, ohne neue Argumente einzuführen."
}

private fun stagesWithPhrases(
    argumentPhrases: List<String>,
    responsePhrases: List<String>
): List<SpeakingStage> = conversationStages().map { stage ->
    SpeakingStage(
        stage = stage,
        purposeDe = stagePurpose(stage),
        starters = defaultStarters(stage),
        usefulPhrases = when (stage) {
            ConversationStage.ARGUMENT -> argumentPhrases
            ConversationStage.RESPONSE -> responsePhrases
            else -> emptyList()
        }
    )
}

/** Scaffold from a lesson production prompt (SPEAKING skill). */
fun speakingScaffoldFromPrompt(prompt: AdaptiveProductionPrompt): SpeakingScaffoldData =
    SpeakingScaffoldData(
        topicDe = prompt.titleDe,
        contextDe = prompt.contextDe,
        stages = stagesWithPhrases(argumentPhrases = emptyList(), responsePhrases = emptyList()),
        targetSentence = null,
        followUpDe = null
    )

/** Scaffold from a personalized exercise: its useful expressions become stage phrases. */
fun speakingScaffoldFromExercise(exercise: PersonalizedExercise): SpeakingScaffoldData {
    val phrases = exercise.usefulExpressions.filter { it.isNotBlank() }.distinct()
    return SpeakingScaffoldData(
        topicDe = exercise.title,
        contextDe = exercise.learningObjective,
        stages = stagesWithPhrases(
            argumentPhrases = phrases.take(3),
            responsePhrases = phrases.drop(3)
        ),
        targetSentence = exercise.speakingTask.ifBlank { null },
        followUpDe = exercise.interactionTask.ifBlank { null }
    )
}

/** Scaffold from a speaking prompt spec: target sentence + phonetic focus. */
fun speakingScaffoldFromSpeakingSpec(spec: C1SpeakingPromptSpec): SpeakingScaffoldData =
    SpeakingScaffoldData(
        topicDe = spec.title,
        contextDe = spec.contextBrief,
        stages = stagesWithPhrases(argumentPhrases = emptyList(), responsePhrases = emptyList()),
        targetSentence = spec.targetSentence,
        phoneticFocus = spec.phoneticFocusWords,
        followUpDe = null
    )

/** Turn-taking indicator: which stage, and whose turn it is. */
@Composable
fun SpeakingTurnIndicator(
    currentStage: ConversationStage,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(
        modifier = modifier.testTag("speaking_turn_indicator"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            DsPill(
                text = if (currentStage.isLearnerTurn) "Du sprichst" else "Gesprächspartner",
                mood = if (currentStage.isLearnerTurn) DsMood.PRIMARY else DsMood.NEUTRAL
            )
            Text(
                text = "Schritt ${conversationStages().indexOf(currentStage) + 1} von ${conversationStages().size} · ${currentStage.labelDe}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }
        conversationStages().forEach { stage ->
            val isCurrent = stage == currentStage
            val isPast = conversationStages().indexOf(stage) < conversationStages().indexOf(currentStage)
            Surface(
                shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
                color = when {
                    isCurrent -> palette.primaryAccent.copy(alpha = 0.16f)
                    isPast -> palette.elevatedSurface
                    else -> palette.cardSurface
                },
                border = BorderStroke(1.dp, if (isCurrent) palette.primaryAccent else palette.borderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "${conversationStages().indexOf(stage) + 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isCurrent) palette.primaryAccent else palette.textSecondary
                    )
                    Text(
                        text = stage.labelDe + if (isCurrent) " — jetzt" else "",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

/** One stage card: purpose, sentence starters, useful phrases for that stage. */
@Composable
fun SpeakingStageCard(stage: SpeakingStage, isCurrent: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("speaking_stage_${stage.stage.name.lowercase()}")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                DsIconChip(icon = AppIcon.CONVERSATION, mood = if (isCurrent) DsMood.PRIMARY else DsMood.NEUTRAL, contentDescription = "Sprechen")
                Text(
                    text = stage.stage.labelDe.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentFor(if (isCurrent) DsMood.PRIMARY else DsMood.NEUTRAL)
                )
            }
            Text(text = stage.purposeDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            if (stage.starters.isNotEmpty()) {
                Text(text = "Satzanfänge", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                stage.starters.forEach { starter ->
                    Text(text = "• $starter", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }
            if (stage.usefulPhrases.isNotEmpty()) {
                Text(text = "Nützliche Wendungen für diese Phase", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                stage.usefulPhrases.forEach { phrase ->
                    Text(text = "• $phrase", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }
        }
    }
}

/**
 * Full speaking scaffold: turn indicator, current stage card with starters
 * and phrases, target sentence and phonetic focus when the data has them.
 * Owns the current-stage state; [onStageChange] reports stage advances.
 */
@Composable
fun SpeakingScaffoldCard(
    data: SpeakingScaffoldData,
    onStageChange: (ConversationStage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var stageIndex by rememberSaveable { mutableIntStateOf(0) }
    val stages = data.stages.ifEmpty { stagesWithPhrases(emptyList(), emptyList()) }
    val safeIndex = stageIndex.coerceIn(0, stages.lastIndex)
    val current = stages[safeIndex]
    // B-P1-6 (29 Nov 2026): the next stage comes from data.stages itself, not
    // from enum order via nextStage(). With a custom/subset list (e.g.
    // [OPENING, CLOSING]) the old code labelled the button with a stage the
    // UI would never show (ARGUMENT) and reported that stage to onStageChange
    // while displaying CLOSING. nextStage() stays as the pure enum-order
    // helper (covered by SpeakingScaffoldTest); the card no longer uses it.
    val next = stages.getOrNull(safeIndex + 1)?.stage
    Column(
        modifier = modifier.testTag("speaking_scaffold"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        DsCard {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                Text(
                    text = "GESPRÄCHSSTRUKTUR",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentFor(DsMood.PRIMARY)
                )
                Text(text = data.topicDe, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                if (data.contextDe.isNotBlank()) {
                    Text(text = data.contextDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }
        }
        SpeakingTurnIndicator(currentStage = current.stage)
        if (!current.stage.isLearnerTurn && data.followUpDe != null) {
            DsCard(modifier = Modifier.testTag("speaking_partner_turn")) {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(
                        text = "GESPRÄCHSPARTNER (AUS DER AUFGABE)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.NEUTRAL)
                    )
                    Text(text = data.followUpDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text(
                        text = "Keine Chat-Antwort — das ist die vorgegebene Gegenfrage aus der Aufgabe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
        SpeakingStageCard(stage = current, isCurrent = true)
        if (data.targetSentence != null) {
            DsCard {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(
                        text = "ZIELSATZ",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                    Text(text = data.targetSentence, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    data.phoneticFocus.forEach { word ->
                        Text(
                            text = "${word.word} [${word.ipa}]: ${word.tipDe}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
        if (next != null) {
            DsGhostAction(
                text = "Weiter: ${next.labelDe}",
                onClick = {
                    stageIndex = (stageIndex + 1).coerceAtMost(stages.lastIndex)
                    onStageChange(next)
                }
            )
        } else {
            Text(
                text = "Struktur abgeschlossen — jetzt frei sprechen.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}
