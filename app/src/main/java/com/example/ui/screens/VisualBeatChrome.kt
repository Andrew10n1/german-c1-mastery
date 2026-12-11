package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.SessionActivityDurationEstimator
import com.example.domain.engine.MasterControlState
import com.example.domain.model.C1Pillar
import com.example.ui.components.VisualConceptInfographic
import com.example.ui.ds.DsShape
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.icons.AppIcon
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBodyCompact
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.MonoTelemetryStyle
import androidx.compose.foundation.layout.aspectRatio
import com.example.ui.components.TopicImageWithCredit
import com.example.ui.components.SourceGenreVisualCard
import com.example.ui.components.sourceGenreFor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
internal fun VisualBeatTopBar(
    beat: DailySessionBeat,
    controlState: MasterControlState,
    pillarColor: Color,
    onClose: () -> Unit,
    onEngineSettings: () -> Unit
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = palette.visualStyle.stageRadiusDp.dp, bottomEnd = palette.visualStyle.stageRadiusDp.dp),
        color = androidx.compose.ui.graphics.Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.md, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                DsLinearProgress(
                    // N-A-10: a goal of 0 made this NaN (0/0), and a NaN
                    // progress is not drawable; treat "no goal" as 0 %.
                    progress = if (controlState.dailyGoalMinutes <= 0) 0f else
                        (controlState.minutesToday.toFloat() / controlState.dailyGoalMinutes).coerceIn(0f, 1f),
                    mood = pillarMood(beat.targetPillar),
                    modifier = Modifier.weight(1f).height(1.dp).testTag("session_progress_bar")
                )

            }

            // 2 Dec 2026: the pillar pill and the minutes estimate row is gone; the wrapper header
            // already shows "TEIL x / y · ≈ n min", so the step card gets the space.
        }
    }
}

@Composable
internal fun AdaptiveProductionPracticeCard(
    prompt: com.example.domain.model.AdaptiveProductionPrompt,
    pillar: C1Pillar,
    pillarColor: Color,
    anchorImageUrl: String? = null,
    anchorImageCreditDe: String? = null,
    badge: String? = null,
    expandContextInitially: Boolean = false,
    onOpenArticle: (() -> Unit)? = null,
    taskFirst: Boolean = false,
    predictionOpening: Boolean = false,
    allowNote: Boolean = false
) {
    val palette = LocalVibePalette.current
    // Visual-first (Imprint directive): a cover band carries the anchor, one
    // idea per card. Provenance notes (public-page text, missing images) stay
    // one tap away behind the Kontext toggle — accessible, never deleted.
    var contextExpanded by androidx.compose.runtime.remember(prompt.promptId) {
        androidx.compose.runtime.mutableStateOf(expandContextInitially)
    }
    if (taskFirst) {
        val genreAid = sourceGenreFor(prompt.sourceResourceTitle, prompt.sourceResourceUrl, prompt.sourceResourceId)
        val insight = com.example.domain.engine.SourceInsightExtractor.from(prompt)
        val hasDetails = prompt.contextDe.isNotBlank() || prompt.targetObjectiveDe.isNotBlank() || insight != null || genreAid != null || onOpenArticle != null
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            com.example.ui.ds.EditorialScene(
                imageRes = if (prompt.skill == com.example.domain.model.C1SkillDomain.SPEAKING)
                    com.example.R.drawable.photo_speak_munich else com.example.R.drawable.photo_heute_stuttgart,
                modifier = Modifier.clip(RoundedCornerShape(18.dp)), textOverArt = true
            ) {
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 48.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (predictionOpening) "LAUT VORHERSAGEN" else prompt.skill.labelDe.uppercase(),
                        style = com.example.ui.ds.DaylightLabel, color = com.example.ui.ds.DaylightColors.Ivory)
                    val instruction = if (predictionOpening) "Worum könnte es gehen?" else prompt.instructionDe.ifBlank { prompt.titleDe }
                    Text(instruction, style = com.example.ui.ds.daylightSerif(29.sp, lineHeightEm = 1.13f),
                        color = Color.White, modifier = Modifier.testTag("session_authentic_task"))
                    if (predictionOpening) {
                        prompt.sourceResourceTitle?.takeIf(String::isNotBlank)?.let { title ->
                            Text(title, color = Color.White, style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (predictionOpening) {
                Text("Nenne zwei Vermutungen mit Begründung und eine Frage an die Quelle.",
                    color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = DsSpace.xs))
            }
            if (allowNote) {
                var noteOpen by rememberSaveable(prompt.promptId) { mutableStateOf(false) }
                var note by rememberSaveable(prompt.promptId) { mutableStateOf("") }
                com.example.ui.ds.AppButton(
                    text = if (noteOpen) "Notiz schließen" else "Antwort notieren",
                    onClick = { noteOpen = !noteOpen }, style = com.example.ui.ds.AppButtonStyle.Secondary,
                    fullWidth = false, tag = "session_prompt_note_toggle"
                )
                if (noteOpen) {
                    androidx.compose.material3.OutlinedTextField(
                        value = note, onValueChange = { note = it.take(1500) },
                        label = { Text("Deine Antwort") },
                        supportingText = { Text("Nur für diesen Schritt, ohne Bewertung.") },
                        modifier = Modifier.fillMaxWidth().testTag("session_prompt_note"), minLines = 2
                    )
                }
            }
            if (hasDetails) {
                com.example.ui.ds.AppButton(if (contextExpanded) "Kontext ausblenden" else "Quelle und Hinweise",
                    { contextExpanded = !contextExpanded }, style = com.example.ui.ds.AppButtonStyle.Tertiary,
                    fullWidth = false, tag = "session_authentic_context")
                if (contextExpanded) {
                    if (insight != null) com.example.ui.components.SourceInsightVisual(insight) else genreAid?.let { SourceGenreVisualCard(it) }
                    prompt.contextDe.takeIf(String::isNotBlank)?.let { Text(it, color = palette.textPrimary) }
                    prompt.targetObjectiveDe.takeIf(String::isNotBlank)?.let { Text(it, color = palette.textSecondary) }
                    if (onOpenArticle != null) BeatGhost(text = "Artikel lesen", onClick = onOpenArticle)
                }
            }
        }
        return
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
        color = palette.imprintStageBg,
        border = null
    ) {
        Column {
            // Anchor-article image as a 16:9 hero; absent without a credited
            // image the pattern's own teaching graphic leads (never a
            // substitute photo, never an icon band).
            TopicImageWithCredit(
                imageUrl = anchorImageUrl,
                creditDe = anchorImageCreditDe,
                creditUrl = null,
                imageModifier = Modifier.aspectRatio(16f / 9f)
            )
            Column(modifier = Modifier.padding(DsSpace.xl), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val genreAid = sourceGenreFor(prompt.sourceResourceTitle, prompt.sourceResourceUrl, prompt.sourceResourceId)
            // Feature review #1: teach the ACTUAL source with labelled, sourced
            // lines instead of the blank-prompt genre template. Falls back to
            // the genre card when no real source context is present.
            val sourceInsight = com.example.domain.engine.SourceInsightExtractor.from(prompt)
            if (sourceInsight != null) {
                com.example.ui.components.SourceInsightVisual(insight = sourceInsight)
            } else {
                genreAid?.let { SourceGenreVisualCard(it) }
            }
            // The pillar fallback diagram only leads when no source aid is shown.
            if (sourceInsight == null && genreAid == null && (anchorImageUrl == null || anchorImageCreditDe == null)) {
                val (diagram, before, after) = practiceDiagramFor(pillar)
                VisualConceptInfographic(
                    diagramType = diagram,
                    formulaBefore = before,
                    formulaAfter = after,
                    highlightRule = prompt.targetObjectiveDe.ifBlank { prompt.instructionDe }
                )
            }
            Text(
                (badge ?: "ÜBUNG") + " · ${prompt.skill.labelDe.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = pillarColor
            )
            // No type token (28 Nov 2026): 22.sp/28.sp matches headlineMedium except letterSpacing (-0.1 vs -0.25sp); left as an override rather than silently changing spacing.
            Text(prompt.titleDe, style = DsArticleTitle.copy(fontSize = 22.sp, lineHeight = 28.sp, hyphens = androidx.compose.ui.text.style.Hyphens.Auto, lineBreak = androidx.compose.ui.text.style.LineBreak.Heading), color = palette.imprintStageText)
            Text(prompt.instructionDe, style = DsReadingBodyCompact, color = palette.textPrimary)
            if (prompt.contextDe.isNotBlank()) {
                Row(
                    modifier = Modifier.clickable { contextExpanded = !contextExpanded },
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (contextExpanded) "Kontext ausblenden" else "Kontext & Quellenhinweis",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillarColor
                    )
                }
                if (contextExpanded) {
                    Text(prompt.contextDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            if (prompt.targetObjectiveDe.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm), verticalAlignment = Alignment.CenterVertically) {
                    Text("ZIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillarColor)
                    Text(prompt.targetObjectiveDe, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                }
            }
            if (onOpenArticle != null) {
                BeatGhost(text = "Artikel in der Leseansicht öffnen", onClick = onOpenArticle)
            }
            }
        }
    }
}
